package hr.foi.tunnelwatch.core.alarmrules

interface AlarmRuleRepository {
    suspend fun getAll(): List<AlarmRule>

    suspend fun getById(id: Int): AlarmRule?

    suspend fun create(rule: AlarmRule): AlarmRule

    suspend fun update(rule: AlarmRule): AlarmRule

    suspend fun delete(id: Int)
}