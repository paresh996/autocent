package com.pennywiseai.tracker.data.repository

import com.pennywiseai.tracker.data.database.dao.MerchantAliasDao
import com.pennywiseai.tracker.data.database.entity.MerchantAliasEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class MerchantAliasRepository @Inject constructor(
    private val merchantAliasDao: MerchantAliasDao,
    private val demoModeManager: com.pennywiseai.tracker.data.demo.DemoModeManager? = null,
    private val demoDataStore: com.pennywiseai.tracker.data.demo.DemoDataStore? = null
) {

    suspend fun getAliasForMerchant(merchantName: String): String? {
        if (demoModeManager?.isDemoActive == true && demoDataStore != null) {
            return demoDataStore.merchantAliases.value.firstOrNull {
                it.merchantName.equals(merchantName, ignoreCase = true)
            }?.alias
        }
        return merchantAliasDao.getAliasForMerchant(merchantName)
    }

    suspend fun setAlias(merchantName: String, alias: String) {
        if (demoModeManager?.isDemoActive == true && demoDataStore != null) {
            demoDataStore.setMerchantAlias(merchantName, alias)
            return
        }
        merchantAliasDao.insertOrUpdateAlias(
            MerchantAliasEntity(
                merchantName = merchantName,
                alias = alias,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    suspend fun removeAlias(merchantName: String) {
        if (demoModeManager?.isDemoActive == true && demoDataStore != null) {
            demoDataStore.removeMerchantAlias(merchantName)
            return
        }
        merchantAliasDao.deleteAlias(merchantName)
    }

    fun getAllAliases(): Flow<List<MerchantAliasEntity>> {
        val dmm = demoModeManager ?: return merchantAliasDao.getAllAliases()
        val dds = demoDataStore ?: return merchantAliasDao.getAllAliases()
        return dmm.isDemoModeActive.flatMapLatest { isDemo ->
            if (isDemo) dds.merchantAliases else merchantAliasDao.getAllAliases()
        }
    }

    suspend fun getAliasCount(): Int {
        if (demoModeManager?.isDemoActive == true && demoDataStore != null) {
            return demoDataStore.merchantAliases.value.size
        }
        return merchantAliasDao.getAliasCount()
    }

    /**
     * Returns all merchant→alias mappings as a plain Map for O(1) lookup.
     * Used by display-resolution code to pre-load the cache once instead of
     * hitting the DB once per transaction.
     */
    suspend fun getAllAliasesAsMap(): Map<String, String> {
        if (demoModeManager?.isDemoActive == true && demoDataStore != null) {
            return demoDataStore.merchantAliases.value.associate { it.merchantName to it.alias }
        }
        return merchantAliasDao.getAllAliasesList().associate { it.merchantName to it.alias }
    }
}
