package com.independentapps.qrscanner.core.monetization

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Clean monetization extension boundary for future AdMob & Pro upgrades.
 *
 * Product policy enforced by design:
 * - Never show ads during active scanning.
 * - Never block scan results behind ads or paywalls.
 * - All core scanning, generation, history, and gallery features remain free.
 */
enum class EntitlementTier {
    FREE,
    PRO
}

enum class AdPlacement {
    HISTORY_BOTTOM_BANNER,
    GENERATOR_BOTTOM_BANNER
}

interface EntitlementRepository {
    val tier: Flow<EntitlementTier>
}

interface AdPolicyManager {
    fun shouldShowBanner(placement: AdPlacement, tier: EntitlementTier): Boolean
}

@Singleton
class FreeMvpEntitlementRepository @Inject constructor() : EntitlementRepository {
    override val tier: Flow<EntitlementTier> = MutableStateFlow(EntitlementTier.FREE)
}

@Singleton
class NoOpAdPolicyManager @Inject constructor() : AdPolicyManager {
    override fun shouldShowBanner(placement: AdPlacement, tier: EntitlementTier): Boolean = false
}
