package hr.foi.tunnelwatch.alarm_rules

import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmRulesViewModel
import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleRepository
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmRulesViewModelTest {
    private class FakeAlarmRuleRepository(var rules: MutableList<AlarmRule>) : AlarmRuleRepository {
        var fail = false

        private fun failIfNeeded() {
            if (fail) throw IOException("Nema mreže")
        }

        override suspend fun getAll(): List<AlarmRule> {
            failIfNeeded()
            return rules.toList()
        }

        override suspend fun getById(id: Int): AlarmRule? {
            failIfNeeded()
            return rules.firstOrNull { it.id == id }
        }

        override suspend fun create(rule: AlarmRule): AlarmRule {
            failIfNeeded()
            val created = rule.copy(id = (rules.maxOfOrNull { it.id } ?: 0) + 1)
            rules.add(created)
            return created
        }

        override suspend fun update(rule: AlarmRule): AlarmRule {
            failIfNeeded()
            rules.replaceAll { if (it.id == rule.id) rule else it }
            return rule
        }

        override suspend fun delete(id: Int) {
            failIfNeeded()
            rules.removeAll { it.id == id }
        }
    }

    private val rule = AlarmRule(
        id = 1,
        gatewayId = "tdce-01",
        signalName = "engine_speed",
        operator = ComparisonOperator.GREATER_THAN,
        threshold = 1600.0,
        durationSeconds = 10,
        hysteresis = 50.0,
        severity = AlarmSeverity.WARNING,
        repeatSuppressionSeconds = 300
    )
    private val otherRule = rule.copy(id = 2, signalName = "engine_coolant_temperature")

    private val repository = FakeAlarmRuleRepository(mutableListOf(rule, otherRule))
    private val viewModel = AlarmRulesViewModel(repository)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun load_success_showsRules() {
        viewModel.load()

        assertEquals(listOf(rule, otherRule), viewModel.state.rules)
        assertFalse(viewModel.state.isLoading)
        assertFalse(viewModel.state.loadFailed)
    }

    @Test
    fun load_failure_setsLoadFailed() {
        repository.fail = true

        viewModel.load()

        assertTrue(viewModel.state.loadFailed)
        assertFalse(viewModel.state.isLoading)
    }

    @Test
    fun load_afterFailure_retryClearsError() {
        repository.fail = true
        viewModel.load()
        repository.fail = false

        viewModel.load()

        assertFalse(viewModel.state.loadFailed)
        assertEquals(2, viewModel.state.rules.size)
    }

    @Test
    fun setEnabled_success_updatesRuleAndSavesIt() {
        viewModel.load()

        viewModel.setEnabled(rule, false)

        assertFalse(viewModel.state.rules.first { it.id == 1 }.enabled)
        assertFalse(repository.rules.first { it.id == 1 }.enabled)
        assertFalse(viewModel.state.actionFailed)
    }

    @Test
    fun setEnabled_failure_revertsSwitchAndReportsError() {
        viewModel.load()
        repository.fail = true

        viewModel.setEnabled(rule, false)

        assertTrue(viewModel.state.rules.first { it.id == 1 }.enabled)
        assertTrue(viewModel.state.actionFailed)
    }

    @Test
    fun delete_success_removesRule() {
        viewModel.load()

        viewModel.delete(rule)

        assertEquals(listOf(otherRule), viewModel.state.rules)
        assertEquals(listOf(otherRule), repository.rules)
    }

    @Test
    fun delete_failure_keepsRuleAndReportsError() {
        viewModel.load()
        repository.fail = true

        viewModel.delete(rule)

        assertEquals(listOf(rule, otherRule), viewModel.state.rules)
        assertTrue(viewModel.state.actionFailed)
    }

    @Test
    fun actionFailedShown_clearsError() {
        viewModel.load()
        repository.fail = true
        viewModel.delete(rule)

        viewModel.actionFailedShown()

        assertFalse(viewModel.state.actionFailed)
    }
}