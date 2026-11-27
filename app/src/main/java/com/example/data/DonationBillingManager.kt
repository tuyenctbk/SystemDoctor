package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.core.content.edit
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

data class DonationTier(
    val productId: String,
    val titleRes: Int,
    val fallbackPrice: String,
    val formattedPrice: String = fallbackPrice,
    val productDetails: ProductDetails? = null
)

data class BillingUiState(
    val isReady: Boolean = false,
    val isPurchasing: Boolean = false,
    val isSupporter: Boolean = false,
    val tiers: List<DonationTier> = DonationBillingManager.DEFAULT_TIERS
)

sealed class BillingFeedbackEvent {
    data class Success(val message: String) : BillingFeedbackEvent()
    data class Info(val message: String) : BillingFeedbackEvent()
}

/**
 * Safely unwraps any ContextWrapper hierarchy to recover the hosting Activity.
 * Prevents "Billing Activity requires an Activity session" errors when invoked from Compose.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Compatibility alias so callers referencing DonationManager share the same BillingClient manager.
 */
typealias DonationManager = DonationBillingManager

/**
 * Manages Google Play In-App Billing donations.
 * Accepts either a generic Context or a live Activity parameter for BillingClient initialization
 * and allows binding a live Activity session so launchBillingFlow always receives an active Activity.
 */
class DonationBillingManager(
    hostContext: Context,
    private val onSupporterUnlocked: () -> Unit = {}
) : PurchasesUpdatedListener {

    private val appContext: Context = hostContext.applicationContext
    private var hostActivityRef: WeakReference<Activity?> = WeakReference(hostContext.findActivity())
    private val connectionLock = Any()
    private var pendingConnection: CompletableDeferred<Boolean>? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(
        BillingUiState(
            isSupporter = appContext.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE)
                .getBoolean("is_active_supporter", false)
        )
    )
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<BillingFeedbackEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<BillingFeedbackEvent> = _events.asSharedFlow()

    // Always bind BillingClient to Application context to avoid leaking destroyed Activities
    // across configuration changes; pass live Activity strictly to launchBillingFlow().
    private val billingClient: BillingClient = buildBillingClient(appContext)

    init {
        connectAndQuery()
    }

    private fun buildBillingClient(initContext: Context): BillingClient {
        return BillingClient.newBuilder(initContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .enableAutoServiceReconnection()
            .build()
    }

    /**
     * Binds or updates the live Activity reference used when launching Play Billing flows.
     */
    fun bindHostContext(contextOrActivity: Context) {
        val resolvedActivity = contextOrActivity.findActivity()
        if (resolvedActivity != null && !resolvedActivity.isFinishing && !resolvedActivity.isDestroyed) {
            hostActivityRef = WeakReference(resolvedActivity)
            if (!billingClient.isReady) {
                connectAndQuery()
            }
        }
    }

    fun unbindHostActivity(activity: Activity) {
        if (hostActivityRef.get() === activity) {
            hostActivityRef.clear()
        }
    }

    fun connectAndQuery() {
        if (billingClient.isReady) {
            queryProductDetails()
            restoreExistingPurchases()
            return
        }
        startConnectionInternal(queryOnReady = true)
    }

    private fun startConnectionInternal(queryOnReady: Boolean): CompletableDeferred<Boolean> {
        synchronized(connectionLock) {
            if (billingClient.isReady) {
                if (queryOnReady) {
                    queryProductDetails()
                    restoreExistingPurchases()
                }
                return CompletableDeferred(true)
            }
            pendingConnection?.takeIf { !it.isCompleted }?.let { return it }
            val deferred = CompletableDeferred<Boolean>()
            pendingConnection = deferred
            try {
                billingClient.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        val ok = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                        if (ok) {
                            _uiState.update { it.copy(isReady = true) }
                            queryProductDetails()
                            restoreExistingPurchases()
                        } else {
                            Log.w(TAG, "Billing setup returned ${billingResult.responseCode}: ${billingResult.debugMessage}")
                            _uiState.update { it.copy(isReady = false) }
                        }
                        synchronized(connectionLock) {
                            if (pendingConnection === deferred) pendingConnection = null
                        }
                        deferred.complete(ok)
                    }

                    override fun onBillingServiceDisconnected() {
                        _uiState.update { it.copy(isReady = false) }
                        synchronized(connectionLock) {
                            if (pendingConnection === deferred) pendingConnection = null
                        }
                        deferred.complete(false)
                    }
                })
            } catch (e: Exception) {
                Log.w(TAG, "Billing connection error", e)
                _uiState.update { it.copy(isReady = false) }
                pendingConnection = null
                deferred.complete(false)
            }
            return deferred
        }
    }

    private fun queryProductDetails() {
        val productList = DEFAULT_TIERS.map { tier ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(tier.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val byId = queryResult.productDetailsList.associateBy { it.productId }
                val updatedTiers = DEFAULT_TIERS.map { tier ->
                    val details = byId[tier.productId]
                    val livePrice = details?.oneTimePurchaseOfferDetails?.formattedPrice
                    tier.copy(
                        formattedPrice = livePrice ?: tier.fallbackPrice,
                        productDetails = details
                    )
                }
                _uiState.update { it.copy(tiers = updatedTiers) }
            }
        }
    }

    private fun restoreExistingPurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val donationPurchases = purchases.filter { purchase ->
                    purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        purchase.products.any { prod -> DEFAULT_TIERS.any { it.productId == prod } }
                }
                donationPurchases.forEach { purchase ->
                    handleCompletedPurchase(purchase, notifyUser = false)
                }
            }
        }
    }

    /**
     * Launches Google Play Billing using a verified, live Activity session.
     * Resolves an Activity from either the passed hostContext or the previously bound Activity,
     * eliminating "Billing Activity requires an Activity session" errors.
     */
    fun launchDonationPurchase(hostContext: Context? = null, tier: DonationTier) {
        if (_uiState.value.isPurchasing) return

        val candidateActivity = hostContext?.findActivity() ?: hostActivityRef.get()
        if (candidateActivity == null || candidateActivity.isFinishing || candidateActivity.isDestroyed) {
            Log.e(TAG, "Cannot start billing flow: Billing Activity requires a live Activity session.")
            _events.tryEmit(
                BillingFeedbackEvent.Info(appContext.getString(R.string.donate_play_unavailable))
            )
            return
        }
        hostActivityRef = WeakReference(candidateActivity)

        scope.launch {
            _uiState.update { it.copy(isPurchasing = true) }

            val ready = ensureConnected()
            if (!ready) {
                _uiState.update { it.copy(isPurchasing = false) }
                _events.tryEmit(
                    BillingFeedbackEvent.Info(appContext.getString(R.string.donate_play_unavailable))
                )
                return@launch
            }

            // Ensure ProductDetails is fetched if not already cached
            val details = tier.productDetails ?: fetchSingleProductDetails(tier.productId)
            if (details == null) {
                _uiState.update { it.copy(isPurchasing = false) }
                _events.tryEmit(
                    BillingFeedbackEvent.Info(appContext.getString(R.string.donate_play_sku_unconfigured))
                )
                return@launch
            }

            val activeActivity = hostContext?.findActivity() ?: hostActivityRef.get()
            if (activeActivity == null || activeActivity.isFinishing || activeActivity.isDestroyed || !billingClient.isReady) {
                _uiState.update { it.copy(isPurchasing = false) }
                _events.tryEmit(
                    BillingFeedbackEvent.Info(appContext.getString(R.string.donate_play_unavailable))
                )
                return@launch
            }

            val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
                .build()

            val billingFlowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParams))
                .build()

            val launchResult = withContext(Dispatchers.Main.immediate) {
                billingClient.launchBillingFlow(activeActivity, billingFlowParams)
            }

            if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                _uiState.update { it.copy(isPurchasing = false) }
                Log.w(TAG, "launchBillingFlow failed: ${launchResult.responseCode} ${launchResult.debugMessage}")
                _events.tryEmit(
                    BillingFeedbackEvent.Info(appContext.getString(R.string.donate_play_unavailable))
                )
            }
        }
    }

    private suspend fun ensureConnected(): Boolean {
        if (billingClient.isReady) return true
        return withTimeoutOrNull(BILLING_TIMEOUT_MS) {
            startConnectionInternal(queryOnReady = false).await()
        } ?: false
    }

    private suspend fun fetchSingleProductDetails(productId: String): ProductDetails? =
        withTimeoutOrNull(BILLING_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val product = QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(productId)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
                val params = QueryProductDetailsParams.newBuilder()
                    .setProductList(listOf(product))
                    .build()
                billingClient.queryProductDetailsAsync(params) { result, queryResult ->
                    if (cont.isActive) {
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                            cont.resume(queryResult.productDetailsList.firstOrNull())
                        } else {
                            cont.resume(null)
                        }
                    }
                }
            }
        }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        _uiState.update { it.copy(isPurchasing = false) }

        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    when (purchase.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> {
                            handleCompletedPurchase(purchase, notifyUser = true)
                        }
                        Purchase.PurchaseState.PENDING -> {
                            _events.tryEmit(
                                BillingFeedbackEvent.Info(appContext.getString(R.string.donate_play_pending))
                            )
                        }
                        else -> Unit
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _events.tryEmit(
                    BillingFeedbackEvent.Info(appContext.getString(R.string.donate_play_canceled))
                )
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restoreExistingPurchases()
                unlockPermanentSupporter(notifyUser = true)
            }
            else -> {
                Log.w(TAG, "Purchase error ${billingResult.responseCode}: ${billingResult.debugMessage}")
                _events.tryEmit(
                    BillingFeedbackEvent.Info(appContext.getString(R.string.donate_play_unavailable))
                )
            }
        }
    }

    private fun handleCompletedPurchase(purchase: Purchase, notifyUser: Boolean) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return

        // Consume so supporters can tip again in the future while persisting permanent Active Supporter status locally
        val consumeParams = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        billingClient.consumeAsync(consumeParams) { consumeResult, _ ->
            if (consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                unlockPermanentSupporter(notifyUser = notifyUser)
            } else if (!purchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { ackResult ->
                    if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        unlockPermanentSupporter(notifyUser = notifyUser)
                    }
                }
            } else {
                unlockPermanentSupporter(notifyUser = notifyUser)
            }
        }
    }

    private fun unlockPermanentSupporter(notifyUser: Boolean) {
        appContext.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE).edit {
            putBoolean("is_active_supporter", true)
        }
        _uiState.update { it.copy(isSupporter = true, isPurchasing = false) }
        onSupporterUnlocked()
        if (notifyUser) {
            _events.tryEmit(
                BillingFeedbackEvent.Success(appContext.getString(R.string.donate_play_thank_you))
            )
        }
    }

    fun release() {
        scope.cancel()
        hostActivityRef.clear()
        synchronized(connectionLock) {
            pendingConnection?.complete(false)
            pendingConnection = null
        }
        try {
            billingClient.endConnection()
        } catch (_: Exception) { }
    }

    companion object {
        private const val TAG = "DonationBillingManager"
        private const val BILLING_TIMEOUT_MS = 8_000L

        val DEFAULT_TIERS = listOf(
            DonationTier("donate_tier_1", R.string.donate_play_tier_1, "$1.99"),
            DonationTier("donate_tier_2", R.string.donate_play_tier_2, "$4.99"),
            DonationTier("donate_tier_3", R.string.donate_play_tier_3, "$9.99"),
            DonationTier("donate_tier_4", R.string.donate_play_tier_4, "$19.99")
        )
    }
}
