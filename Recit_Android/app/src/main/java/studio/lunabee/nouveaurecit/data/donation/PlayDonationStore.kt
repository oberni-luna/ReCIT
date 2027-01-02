package studio.lunabee.nouveaurecit.data.donation

import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesResult
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Google Play, through its billing library. Connected at the first question asked of it, off the main thread,
 * and again whenever the connection has dropped. A phone without Google Play refuses the connection.
 */
class PlayDonationStore(context: Context) : DonationStore {
    private val channel: Channel<DonationUpdate> = Channel(Channel.UNLIMITED)
    override val updates: Flow<DonationUpdate> = channel.receiveAsFlow()

    private val client: BillingClient by lazy {
        BillingClient.newBuilder(context.applicationContext)
            .setListener { result: BillingResult, purchases: List<Purchase>? -> channel.trySend(updateOf(result, purchases)) }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
    }
    private val connection: Mutex = Mutex()

    override suspend fun prices(productIds: List<String>): Map<String, DonationPrice> =
        productDetails(productIds).mapNotNull { details: ProductDetails ->
            details.oneTimePurchaseOfferDetails?.let { offer ->
                details.productId to DonationPrice(offer.priceAmountMicros, offer.priceCurrencyCode)
            }
        }.toMap()

    override suspend fun purchases(): List<DonationPurchase>? {
        val client: BillingClient = connectedClient() ?: return null
        val params: QueryPurchasesParams = QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        val answer: PurchasesResult = client.queryPurchasesAsync(params)
        if (!answer.billingResult.isOk) {
            Log.w(TAG, "purchases failed: ${answer.billingResult.responseCode} ${answer.billingResult.debugMessage}")
            return null
        }
        return answer.purchasesList.mapNotNull(::donationPurchase)
    }

    /** The product is asked for again: Google Play refuses a purchase made on details that have gone stale. */
    override suspend fun preparePurchase(productId: String): PurchaseSheet? {
        val details: ProductDetails = productDetails(listOf(productId)).firstOrNull() ?: return null
        val product: BillingFlowParams.ProductDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .apply { details.oneTimePurchaseOfferDetails?.offerToken?.let(::setOfferToken) }
            .build()
        val params: BillingFlowParams = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(product)).build()
        return PurchaseSheet { activity -> client.launchBillingFlow(activity, params).isOk }
    }

    override suspend fun consume(purchase: DonationPurchase) {
        val client: BillingClient = connectedClient() ?: return
        val result: BillingResult =
            client.consumePurchase(ConsumeParams.newBuilder().setPurchaseToken(purchase.token).build()).billingResult
        if (!result.isOk) Log.w(TAG, "consume failed: ${result.responseCode} ${result.debugMessage}")
    }

    private suspend fun productDetails(productIds: List<String>): List<ProductDetails> {
        val client: BillingClient = connectedClient() ?: return emptyList()
        val products: List<QueryProductDetailsParams.Product> = productIds.map { id: String ->
            QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(ProductType.INAPP).build()
        }
        val params: QueryProductDetailsParams = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        return client.queryProductDetails(params).productDetailsList.orEmpty()
    }

    /** The client, connected, or null when Google Play is missing, refuses, or has not answered in time. */
    private suspend fun connectedClient(): BillingClient? = withContext(Dispatchers.IO) {
        connection.withLock {
            if (client.isReady) return@withLock client
            val isConnected: CompletableDeferred<Boolean> = CompletableDeferred()
            client.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        isConnected.complete(result.isOk)
                    }

                    override fun onBillingServiceDisconnected() {
                        isConnected.complete(false)
                    }
                },
            )
            client.takeIf { withTimeoutOrNull(CONNECTION_TIMEOUT) { isConnected.await() } == true }
        }
    }

    private fun updateOf(result: BillingResult, purchases: List<Purchase>?): DonationUpdate = when (result.responseCode) {
        BillingResponseCode.OK -> DonationUpdate.Purchases(purchases.orEmpty().mapNotNull(::donationPurchase))
        BillingResponseCode.USER_CANCELED -> DonationUpdate.Cancelled
        else -> DonationUpdate.Failed
    }

    private fun donationPurchase(purchase: Purchase): DonationPurchase? =
        purchase.products.firstOrNull()?.let { productId: String ->
            DonationPurchase(
                productId = productId,
                token = purchase.purchaseToken,
                isPending = purchase.purchaseState != Purchase.PurchaseState.PURCHASED,
            )
        }

    private val BillingResult.isOk: Boolean get() = responseCode == BillingResponseCode.OK

    private companion object {
        const val TAG: String = "PlayDonationStore"
        val CONNECTION_TIMEOUT: Duration = 10.seconds
    }
}
