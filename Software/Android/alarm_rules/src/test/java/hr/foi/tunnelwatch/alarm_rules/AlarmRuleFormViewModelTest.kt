package hr.foi.tunnelwatch.alarm_rules

import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmRuleFormViewModel
import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleField
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleFieldError
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleForm
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleRepository
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class AlarmRuleFormViewModelTest {
    private class FakeAlarmRuleRepository(val rules: MutableList<AlarmRule>) : AlarmRuleRepository {
        var fail = false
        var createCalls = 0
        var updateCalls = 0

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
            createCalls++
            val created = rule.copy(id = (rules.maxOfOrNull { it.id } ?: 0) + 1)
            rules.add(created)
            return created
        }

        override suspend fun update(rule: AlarmRule): AlarmRule {
            failIfNeeded()
            updateCalls++
            rules.replaceAll { if (it.id == rule.id) rule else it }
            return rule
        }

        override suspend fun delete(id: Int) {
            failIfNeeded()
            rules.removeAll { it.id == id }
        }
    }

    private val existingRule = AlarmRule(
        id = 5,
        gatewayId = "tdce-01",
        signalName = "engine_speed",
        operator = ComparisonOperator.GREATER_THAN,
        threshold = 1600.0,
        durationSeconds = 10,
        hysteresis = 50.0,
        severity = AlarmSeverity.WARNING,
        repeatSuppressionSeconds = 300
    )

    private val validForm = AlarmRuleForm(
        gatewayId = "tdce-01",
        signalName = "engine_coolant_temperature",
        operator = ComparisonOperator.GREATER_OR_EQUAL,
        threshold = "95,5",
        durationSeconds = "30",
        hysteresis = "3",
        severity = AlarmSeverity.CRITICAL,
        repeatSuppressionSeconds = "600"
    )

    private val repository = FakeAlarmRuleRepository(mutableListOf(existingRule))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun newRule_startsWithEmptyForm() {
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = null)

        assertFalse(viewModel.state.isEditing)
        assertEquals(AlarmRuleForm(), viewModel.state.form)
    }

    @Test
    fun editRule_loadsRuleIntoForm() {
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = 5)

        assertTrue(viewModel.state.isEditing)
        assertEquals(AlarmRuleForm.from(existingRule), viewModel.state.form)
        assertFalse(viewModel.state.isLoading)
    }

    @Test
    fun editRule_missingRule_setsLoadFailed() {
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = 99)

        assertTrue(viewModel.state.loadFailed)
    }

    @Test
    fun editRule_networkError_setsLoadFailedAndRetryWorks() {
        repository.fail = true
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = 5)
        assertTrue(viewModel.state.loadFailed)

        repository.fail = false
        viewModel.load()

        assertFalse(viewModel.state.loadFailed)
        assertEquals("engine_speed", viewModel.state.form.signalName)
    }

    @Test
    fun save_invalidForm_showsErrorsAndDoesNotCallRepository() {
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = null)

        viewModel.save()

        assertEquals(AlarmRuleFieldError.REQUIRED, viewModel.state.errors[AlarmRuleField.GATEWAY_ID])
        assertEquals(0, repository.createCalls)
        assertFalse(viewModel.state.isSaved)
    }

    @Test
    fun onFormChange_clearsOnlyErrorOfChangedField() {
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = null)
        viewModel.save()

        viewModel.onFormChange(viewModel.state.form.copy(gatewayId = "tdce-01"))

        assertFalse(AlarmRuleField.GATEWAY_ID in viewModel.state.errors)
        assertTrue(AlarmRuleField.SIGNAL_NAME in viewModel.state.errors)
    }

    @Test
    fun save_newRule_createsRule() {
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = null)
        viewModel.onFormChange(validForm)

        viewModel.save()

        assertTrue(viewModel.state.isSaved)
        assertEquals(1, repository.createCalls)
        assertEquals(95.5, repository.rules.last().threshold, 0.0)
    }

    @Test
    fun save_existingRule_updatesRule() {
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = 5)
        viewModel.onFormChange(viewModel.state.form.copy(threshold = "1800"))

        viewModel.save()

        assertTrue(viewModel.state.isSaved)
        assertEquals(1, repository.updateCalls)
        assertEquals(0, repository.createCalls)
        assertEquals(1800.0, repository.rules.single().threshold, 0.0)
    }

    @Test
    fun save_networkError_setsSaveFailedAndAllowsRetry() {
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = null)
        viewModel.onFormChange(validForm)
        repository.fail = true

        viewModel.save()

        assertTrue(viewModel.state.saveFailed)
        assertFalse(viewModel.state.isSaving)
        assertFalse(viewModel.state.isSaved)

        repository.fail = false
        viewModel.saveFailedShown()
        viewModel.save()

        assertFalse(viewModel.state.saveFailed)
        assertTrue(viewModel.state.isSaved)
    }

    @Test
    fun save_twiceWhileSaving_createsOnlyOnce() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        val viewModel = AlarmRuleFormViewModel(repository, ruleId = null)
        viewModel.onFormChange(validForm)

        viewModel.save()
        viewModel.save()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, repository.createCalls)
        assertTrue(viewModel.state.isSaved)
    }
}