using Microsoft.Extensions.Logging.Abstractions;
using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;
using TunnelWatch.Domain.Signals;

namespace TunnelWatch.Application.Tests.Alarms
{
    public class AlarmEvaluationServiceTests
    {
        private const string Gateway = "tdce-01";
        private const string Coolant = "engine_coolant_temperature";
        private static readonly DateTimeOffset Start = new(2026, 12, 4, 10, 0, 0, TimeSpan.Zero);

        private readonly FakeAlarmRuleRepository rules = new();
        private readonly FakeAlarmRepository alarms = new();
        private readonly AlarmEvaluationService service;

        public AlarmEvaluationServiceTests()
        {
            service = new AlarmEvaluationService(
                rules,
                alarms,
                new AlarmConditionTracker(),
                new SimulatedGatewayDetector(["tdce-sim"]),
                NullLogger<AlarmEvaluationService>.Instance);
        }

        private AlarmRule AddRule(int id = 1, int durationSeconds = 10, bool enabled = true, string gatewayId = Gateway)
        {
            var rule = new AlarmRule(gatewayId, Coolant, ComparisonOperator.GreaterThan, 95, durationSeconds, 3, AlarmSeverity.Critical, 300, enabled);
            typeof(AlarmRule).GetProperty(nameof(AlarmRule.Id))!.SetValue(rule, id);
            rules.Rules.Add(rule);
            return rule;
        }

        private static MachineSignal Signal(double seconds, double value, string gatewayId = Gateway, string name = Coolant) =>
            new(gatewayId, "can0", "j1939-default", name, value, "°C", Start.AddSeconds(seconds));

        private Task SendAsync(params MachineSignal[] signals) => service.EvaluateAsync(signals, CancellationToken.None);

        private async Task HoldAsync(int fromSecond, int toSecond, double value)
        {
            for (var s = fromSecond; s <= toSecond; s++)
            {
                await SendAsync(Signal(s, value));
            }
        }

        [Fact]
        public async Task ConditionHeldForWholeDuration_RaisesActiveAlarmWithValueAndTime()
        {
            AddRule();

            await HoldAsync(0, 9, 96);
            Assert.Empty(alarms.Alarms);

            await SendAsync(Signal(10, 97));

            var alarm = Assert.Single(alarms.Alarms);
            Assert.Equal(AlarmState.Active, alarm.State);
            Assert.Equal(97, alarm.Value);
            Assert.Equal(Start.AddSeconds(10), alarm.RaisedAt);
            Assert.Equal(1, alarm.RuleId);
            Assert.Equal(AlarmSeverity.Critical, alarm.Severity);
            Assert.False(alarm.IsSimulated);
        }

        [Fact]
        public async Task ConditionDropsBeforeDuration_NoAlarmAndMeasuringStartsOver()
        {
            AddRule();

            await HoldAsync(0, 8, 96);
            await SendAsync(Signal(9, 94));
            await HoldAsync(10, 19, 96);
            Assert.Empty(alarms.Alarms);

            await SendAsync(Signal(20, 96));

            Assert.Equal(Start.AddSeconds(20), Assert.Single(alarms.Alarms).RaisedAt);
        }

        [Fact]
        public async Task ConditionContinuesAfterAlarm_NoSecondAlarm()
        {
            AddRule();

            await HoldAsync(0, 30, 96);

            Assert.Single(alarms.Alarms);
        }

        [Fact]
        public async Task ZeroDuration_RaisesOnFirstMatchingValue()
        {
            AddRule(durationSeconds: 0);

            await SendAsync(Signal(0, 95.5));

            Assert.Single(alarms.Alarms);
        }

        [Fact]
        public async Task ValueExactlyAtThreshold_DoesNotMeetGreaterThan()
        {
            AddRule(durationSeconds: 0);

            await SendAsync(Signal(0, 95));

            Assert.Empty(alarms.Alarms);
        }

        [Fact]
        public async Task ValueBelowThresholdButWithinHysteresis_AlarmStaysActive()
        {
            AddRule();
            await HoldAsync(0, 10, 96);

            await SendAsync(Signal(11, 94), Signal(12, 92.1));

            Assert.Equal(AlarmState.Active, Assert.Single(alarms.Alarms).State);
        }

        [Fact]
        public async Task ValueAtThresholdMinusHysteresis_ResolvesWithTime()
        {
            AddRule();
            await HoldAsync(0, 10, 96);

            await SendAsync(Signal(15, 92));

            var alarm = Assert.Single(alarms.Alarms);
            Assert.Equal(AlarmState.Resolved, alarm.State);
            Assert.Equal(Start.AddSeconds(15), alarm.ResolvedAt);
        }

        [Fact]
        public async Task ConditionHeldAgainWithinSuppression_NoNewAlarm()
        {
            AddRule();
            await HoldAsync(0, 10, 96);
            await SendAsync(Signal(20, 90));

            await HoldAsync(140, 160, 96);

            Assert.Single(alarms.Alarms);
        }

        [Fact]
        public async Task ConditionStillHeldWhenSuppressionEnds_NewAlarmRaised()
        {
            AddRule();
            await HoldAsync(0, 10, 96);
            await SendAsync(Signal(20, 90));

            await HoldAsync(140, 319, 96);
            Assert.Single(alarms.Alarms);

            await SendAsync(Signal(320, 96));

            Assert.Equal(2, alarms.Alarms.Count);
            Assert.Equal(Start.AddSeconds(320), alarms.Alarms[1].RaisedAt);
            Assert.Equal(AlarmState.Active, alarms.Alarms[1].State);
        }

        [Fact]
        public async Task ConditionMetAfterSuppression_NeedsWholeDurationAgain()
        {
            AddRule();
            await HoldAsync(0, 10, 96);
            await SendAsync(Signal(20, 90));

            await HoldAsync(400, 409, 96);
            Assert.Single(alarms.Alarms);

            await SendAsync(Signal(410, 96));

            Assert.Equal(2, alarms.Alarms.Count);
        }


        [Fact]
        public async Task DisabledRule_DoesNotRaise()
        {
            AddRule(durationSeconds: 0, enabled: false);

            await SendAsync(Signal(0, 99));

            Assert.Empty(alarms.Alarms);
        }

        [Fact]
        public async Task OtherGatewayOrSignal_DoesNotRaise()
        {
            AddRule(durationSeconds: 0);

            await SendAsync(Signal(0, 99, gatewayId: "tdce-02"), Signal(1, 99, name: "engine_speed"));

            Assert.Empty(alarms.Alarms);
        }

        [Fact]
        public async Task SimulatedGateway_AlarmMarkedAsSimulated()
        {
            AddRule(durationSeconds: 0, gatewayId: "tdce-sim");

            await SendAsync(Signal(0, 99, gatewayId: "tdce-sim"));

            Assert.True(Assert.Single(alarms.Alarms).IsSimulated);
        }

        [Fact]
        public async Task RulesAreEvaluatedSeparately()
        {
            AddRule(id: 1, durationSeconds: 0);
            AddRule(id: 2, durationSeconds: 10);

            await SendAsync(Signal(0, 99));

            Assert.Equal(1, Assert.Single(alarms.Alarms).RuleId);
        }

        [Fact]
        public async Task SignalsInOneMessageOutOfOrder_AreEvaluatedByTime()
        {
            AddRule();
            await SendAsync(Signal(10, 96), Signal(0, 96), Signal(5, 96));

            Assert.Single(alarms.Alarms);
        }

        [Fact]
        public async Task LateSignal_DoesNotResolveAlarm()
        {
            AddRule();
            await HoldAsync(0, 10, 96);

            await SendAsync(Signal(3, 80));

            Assert.Equal(AlarmState.Active, Assert.Single(alarms.Alarms).State);
        }

        private sealed class FakeAlarmRuleRepository : IAlarmRuleRepository
        {
            public List<AlarmRule> Rules { get; } = [];

            public Task<IReadOnlyList<AlarmRule>> GetAllAsync(CancellationToken cancellationToken) =>
                Task.FromResult<IReadOnlyList<AlarmRule>>(Rules.ToList());

            public Task<AlarmRule?> FindAsync(int id, CancellationToken cancellationToken) =>
                Task.FromResult(Rules.FirstOrDefault(r => r.Id == id));

            public Task AddAsync(AlarmRule rule, CancellationToken cancellationToken)
            {
                Rules.Add(rule);
                return Task.CompletedTask;
            }

            public Task RemoveAsync(AlarmRule rule, CancellationToken cancellationToken)
            {
                Rules.Remove(rule);
                return Task.CompletedTask;
            }

            public Task SaveChangesAsync(CancellationToken cancellationToken) => Task.CompletedTask;
        }

        private sealed class FakeAlarmRepository : IAlarmRepository
        {
            public List<Alarm> Alarms { get; } = [];

            public Task<IReadOnlyList<Alarm>> GetActiveAsync(CancellationToken cancellationToken) =>
                Task.FromResult<IReadOnlyList<Alarm>>(Alarms.Where(a => a.State == AlarmState.Active).ToList());

            public Task<Alarm?> FindActiveRuleAsync(int ruleId, CancellationToken cancellationToken) =>
                Task.FromResult(Alarms.FirstOrDefault(a => a.RuleId == ruleId && a.State == AlarmState.Active));

            public Task<DateTimeOffset?> GetLastResolvedAtAsync(int ruleId, CancellationToken cancellationToken) =>
                Task.FromResult(Alarms.Where(a => a.RuleId == ruleId && a.State == AlarmState.Resolved).Max(a => a.ResolvedAt));

            public Task AddAsync(Alarm alarm, CancellationToken cancellationToken)
            {
                Alarms.Add(alarm);
                return Task.CompletedTask;
            }

            public Task SaveChangesAsync(CancellationToken cancellationToken) => Task.CompletedTask;
        }
    }
}
