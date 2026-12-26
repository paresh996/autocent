package com.pennywiseai.tracker.data.repository

import com.pennywiseai.tracker.domain.model.rule.withCategoryRenamed
import com.pennywiseai.tracker.data.database.dao.RuleApplicationDao
import com.pennywiseai.tracker.data.database.dao.RuleDao
import com.pennywiseai.tracker.data.database.entity.RuleApplicationEntity
import com.pennywiseai.tracker.data.database.entity.RuleEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import com.pennywiseai.tracker.domain.model.rule.*
import com.pennywiseai.tracker.domain.repository.RuleRepository
import com.pennywiseai.tracker.domain.service.RuleEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class RuleRepositoryImpl @Inject constructor(
    private val ruleDao: RuleDao,
    private val ruleApplicationDao: RuleApplicationDao,
    private val ruleEngine: RuleEngine,
    private val demoModeManager: com.pennywiseai.tracker.data.demo.DemoModeManager? = null,
    private val demoDataStore: com.pennywiseai.tracker.data.demo.DemoDataStore? = null
) : RuleRepository {

    private fun isDemo(): Boolean = demoModeManager?.isDemoActive == true && demoDataStore != null

    override fun getAllRules(): Flow<List<TransactionRule>> {
        val dmm = demoModeManager
        val dds = demoDataStore
        if (dmm == null || dds == null) {
            return ruleDao.getAllRules().map { entities -> entities.map { entityToRule(it) } }
        }
        return dmm.isDemoModeActive.flatMapLatest { demo ->
            if (demo) dds.rules
            else ruleDao.getAllRules().map { entities -> entities.map { entityToRule(it) } }
        }
    }

    override suspend fun getActiveRules(): List<TransactionRule> {
        if (isDemo()) return demoDataStore!!.rules.value.filter { it.isActive }
        return ruleDao.getActiveRules().map { entity ->
            entityToRule(entity)
        }
    }

    override suspend fun getActiveRulesByType(type: TransactionType): List<TransactionRule> {
        val rules = if (isDemo()) {
            demoDataStore!!.rules.value.filter { it.isActive }
        } else {
            ruleDao.getActiveRules().map { entityToRule(it) }
        }
        return rules.filter { rule -> isRuleApplicableToTransactionType(rule, type) }
    }

    override suspend fun getActiveRulesByTypes(types: List<TransactionType>): List<TransactionRule> {
        val rules = if (isDemo()) {
            demoDataStore!!.rules.value.filter { it.isActive }
        } else {
            ruleDao.getActiveRules().map { entityToRule(it) }
        }
        return rules.filter { rule ->
            types.any { type -> isRuleApplicableToTransactionType(rule, type) }
        }
    }

    override suspend fun getRuleById(ruleId: String): TransactionRule? {
        if (isDemo()) return demoDataStore!!.rules.value.firstOrNull { it.id == ruleId }
        return ruleDao.getRuleById(ruleId)?.let { entityToRule(it) }
    }

    override suspend fun insertRule(rule: TransactionRule) {
        if (isDemo()) { demoDataStore!!.upsertRule(rule); return }
        ruleDao.insertRule(ruleToEntity(rule))
    }

    override suspend fun insertRules(rules: List<TransactionRule>) {
        if (isDemo()) { rules.forEach { demoDataStore!!.upsertRule(it) }; return }
        ruleDao.insertRules(rules.map { ruleToEntity(it) })
    }

    override suspend fun updateRule(rule: TransactionRule) {
        if (isDemo()) { demoDataStore!!.upsertRule(rule); return }
        ruleDao.updateRule(ruleToEntity(rule))
    }

    override suspend fun renameCategory(oldName: String, newName: String) {
        if (isDemo()) {
            demoDataStore!!.rules.value.forEach { rule ->
                val renamed = rule.withCategoryRenamed(oldName, newName)
                if (renamed != rule) demoDataStore.upsertRule(renamed)
            }
            return
        }
        ruleDao.getAllRules().first().map(::entityToRule).forEach { rule ->
            val renamed = rule.withCategoryRenamed(oldName, newName)
            if (renamed != rule) ruleDao.updateRule(ruleToEntity(renamed))
        }
    }

    override suspend fun deleteRule(ruleId: String) {
        if (isDemo()) { demoDataStore!!.deleteRule(ruleId); return }
        ruleDao.deleteRuleById(ruleId)
    }

    override suspend fun deleteAllRules() {
        if (isDemo()) { demoDataStore!!.clearRules(); return }
        ruleDao.deleteAllRules()
    }

    override suspend fun setRuleActive(ruleId: String, isActive: Boolean) {
        if (isDemo()) { demoDataStore!!.setRuleActive(ruleId, isActive); return }
        ruleDao.setRuleActive(ruleId, isActive)
    }

    override suspend fun updateRulePriority(ruleId: String, priority: Int) {
        if (isDemo()) { demoDataStore!!.updateRulePriority(ruleId, priority); return }
        ruleDao.updateRulePriority(ruleId, priority)
    }

    override suspend fun saveRuleApplication(application: RuleApplication) {
        if (isDemo()) { demoDataStore!!.addRuleApplication(application); return }
        ruleApplicationDao.insertApplication(applicationToEntity(application))
    }

    override suspend fun saveRuleApplications(applications: List<RuleApplication>) {
        if (isDemo()) { applications.forEach { demoDataStore!!.addRuleApplication(it) }; return }
        ruleApplicationDao.insertApplications(
            applications.map { applicationToEntity(it) }
        )
    }

    override suspend fun getRuleApplicationsForTransaction(transactionId: String): List<RuleApplication> {
        if (isDemo()) return demoDataStore!!.ruleApplications.value.filter { it.transactionId == transactionId }
        return ruleApplicationDao.getApplicationsByTransaction(transactionId)
            .map { entityToApplication(it) }
    }

    override fun getRuleApplicationsForRule(ruleId: String): Flow<List<RuleApplication>> {
        val dmm = demoModeManager
        val dds = demoDataStore
        if (dmm == null || dds == null) {
            return ruleApplicationDao.getApplicationsByRule(ruleId).map { entities -> entities.map { entityToApplication(it) } }
        }
        return dmm.isDemoModeActive.flatMapLatest { demo ->
            if (demo) dds.ruleApplications.map { list -> list.filter { it.ruleId == ruleId } }
            else ruleApplicationDao.getApplicationsByRule(ruleId).map { entities -> entities.map { entityToApplication(it) } }
        }
    }

    override suspend fun getRuleApplicationCount(ruleId: String): Int {
        if (isDemo()) return demoDataStore!!.ruleApplications.value.count { it.ruleId == ruleId }
        return ruleApplicationDao.getApplicationCountForRule(ruleId)
    }

    override fun observeRuleNamesForTransaction(transactionId: Long): Flow<List<String>> {
        val dmm = demoModeManager
        val dds = demoDataStore
        if (dmm == null || dds == null) {
            return ruleApplicationDao.observeRuleNamesForTransaction(transactionId.toString())
        }
        return dmm.isDemoModeActive.flatMapLatest { demo ->
            if (demo) dds.ruleApplications.map { list ->
                list.filter { it.transactionId == transactionId.toString() }.map { it.ruleName }.distinct()
            }
            else ruleApplicationDao.observeRuleNamesForTransaction(transactionId.toString())
        }
    }

    override suspend fun deleteRuleApplicationsForTransaction(transactionId: String) {
        if (isDemo()) { demoDataStore!!.deleteRuleApplicationsForTransaction(transactionId); return }
        ruleApplicationDao.deleteApplicationsByTransaction(transactionId)
    }

    private fun ruleToEntity(rule: TransactionRule): RuleEntity {
        return RuleEntity(
            id = rule.id,
            name = rule.name,
            description = rule.description,
            priority = rule.priority,
            conditions = ruleEngine.serializeConditions(rule.conditions),
            actions = ruleEngine.serializeActions(rule.actions),
            isActive = rule.isActive,
            isSystemTemplate = rule.isSystemTemplate,
            createdAt = LocalDateTime.ofEpochSecond(rule.createdAt / 1000, 0, ZoneOffset.UTC),
            updatedAt = LocalDateTime.ofEpochSecond(rule.updatedAt / 1000, 0, ZoneOffset.UTC)
        )
    }

    private fun entityToRule(entity: RuleEntity): TransactionRule {
        return TransactionRule(
            id = entity.id,
            name = entity.name,
            description = entity.description,
            priority = entity.priority,
            conditions = ruleEngine.deserializeConditions(entity.conditions),
            actions = ruleEngine.deserializeActions(entity.actions),
            isActive = entity.isActive,
            isSystemTemplate = entity.isSystemTemplate,
            createdAt = entity.createdAt.toEpochSecond(ZoneOffset.UTC) * 1000,
            updatedAt = entity.updatedAt.toEpochSecond(ZoneOffset.UTC) * 1000
        )
    }

    private fun applicationToEntity(application: RuleApplication): RuleApplicationEntity {
        return RuleApplicationEntity(
            id = application.id,
            ruleId = application.ruleId,
            ruleName = application.ruleName,
            transactionId = application.transactionId,
            fieldsModified = ruleEngine.serializeFieldModifications(application.fieldsModified),
            appliedAt = LocalDateTime.ofEpochSecond(application.appliedAt / 1000, 0, ZoneOffset.UTC)
        )
    }

    private fun entityToApplication(entity: RuleApplicationEntity): RuleApplication {
        return RuleApplication(
            id = entity.id,
            ruleId = entity.ruleId,
            ruleName = entity.ruleName,
            transactionId = entity.transactionId,
            fieldsModified = ruleEngine.deserializeFieldModifications(entity.fieldsModified),
            appliedAt = entity.appliedAt.toEpochSecond(ZoneOffset.UTC) * 1000
        )
    }
}
