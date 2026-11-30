package hr.foi.tunnelwatch.ws.repositories

import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleRepository
import hr.foi.tunnelwatch.ws.NetworkService
import hr.foi.tunnelwatch.ws.services.AlarmRulesService
import retrofit2.HttpException

class WsAlarmRuleRepository(private val service: AlarmRulesService = NetworkService.alarmRulesService) : AlarmRuleRepository {

    override suspend fun getAll(): List<AlarmRule> = service.getRules().map(AlarmRuleMapper::toDomain)

    override suspend fun getById(id: Int): AlarmRule? {
        val response = service.getRule(id)
        if (response.code() == HTTP_NOT_FOUND) return null
        if (!response.isSuccessful) throw HttpException(response)
        return response.body()?.let(AlarmRuleMapper::toDomain)
    }

    override suspend fun create(rule: AlarmRule): AlarmRule = AlarmRuleMapper.toDomain(service.createRule(AlarmRuleMapper.toRequest(rule)))

    override suspend fun update(rule: AlarmRule): AlarmRule = AlarmRuleMapper.toDomain(service.updateRule(rule.id, AlarmRuleMapper.toRequest(rule)))

    override suspend fun delete(id: Int) {
        val response = service.deleteRule(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    private companion object {
        const val HTTP_NOT_FOUND = 404
    }
}