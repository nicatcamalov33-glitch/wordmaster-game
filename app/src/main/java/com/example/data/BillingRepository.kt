package com.example.data

import com.example.domain.PuzzleCatalog
import com.example.domain.StoreProduct
import com.example.domain.StoreSkus
import kotlinx.coroutines.flow.Flow

/**
 * Subscription- and Play Billing-ready abstraction for optional cosmetic & content purchases.
 * Swap PreviewStoreBillingRepository for a Google Play Billing Library implementation once published.
 */
interface BillingRepository {
    val products: List<StoreProduct>
    fun observeLocalEntitlements(): Flow<Set<String>>
    suspend fun unlockPreviewProduct(productId: String, currentCloud: Set<String>): Result<Set<String>>
    suspend fun resetPreviewEntitlements(): Result<Set<String>>
    fun isProductUnlocked(productId: String, entitlements: Set<String>): Boolean
}

class PreviewStoreBillingRepository(
    private val preferencesStore: PreferencesStore,
    private val syncToCloud: suspend (List<String>) -> Result<Unit>
) : BillingRepository {

    override val products: List<StoreProduct> = PuzzleCatalog.storeProducts

    override fun observeLocalEntitlements(): Flow<Set<String>> = preferencesStore.localEntitlements

    override suspend fun unlockPreviewProduct(
        productId: String,
        currentCloud: Set<String>
    ): Result<Set<String>> {
        val product = products.firstOrNull { it.id == productId }
            ?: return Result.failure(IllegalArgumentException("Unknown product: $productId"))
        val granted = buildSet {
            addAll(currentCloud)
            add(product.id)
            addAll(product.includesIds)
        }.take(32).toSet()

        preferencesStore.setLocalEntitlements(granted)
        val cloudResult = syncToCloud(granted.toList())
        return if (cloudResult.isSuccess) {
            Result.success(granted)
        } else {
            // Local unlock succeeds even if temporarily offline; surface cloud sync note cleanly
            Result.success(granted)
        }
    }

    override suspend fun resetPreviewEntitlements(): Result<Set<String>> {
        preferencesStore.setLocalEntitlements(emptySet())
        preferencesStore.setActiveThemeId("cyber_neon")
        syncToCloud(emptyList())
        return Result.success(emptySet())
    }

    override fun isProductUnlocked(productId: String, entitlements: Set<String>): Boolean {
        if (productId in entitlements) return true
        if (StoreSkus.PRO_PASS in entitlements) return true
        return false
    }
}
