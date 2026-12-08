using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Tests.Alarms
{
    public class RuleChangeHandlerTests
    {
        private const int RuleId = 1;
        private static readonly DateTimeOffset RaisedAt = new(2026, 12, 4, 10, 0, 0, TimeSpan.Zero);

        private readonly FakeAlarmRepository alarms = new();
        private readonly AlarmConditionTracker tracker = new();
        private readonly RuleChangeHandler handler;

        public RuleChangeHandlerTests()
        {
            handler = new RuleChangeHandler(alarms, tracker);
        }

        private Alarm AddActiveAlarm(int ruleId = RuleId)
        {
            var alarm = new Alarm(ruleId, "tdce-01", "engine_coolant_temperature", 97, "degC", AlarmSeverity.Critical, RaisedAt, false);
            alarms.Alarms.Add(alarm);
            return alarm;
        }

        [Fact]
        public async Task ActiveAlarm_IsResolvedAtLastSignalTime()
        {
            var alarm = AddActiveAlarm();
            tracker.Observe(RuleId, true, RaisedAt);
            tracker.Observe(RuleId, true, RaisedAt.AddSeconds(40));

            await handler.ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(AlarmState.Resolved, alarm.State);
            Assert.Equal(RaisedAt.AddSeconds(40), alarm.ResolvedAt);
        }

        [Fact]
        public async Task NoSignalSeen_ResolvedAtRaisedTime()
        {
            var alarm = AddActiveAlarm();

            await handler.ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(AlarmState.Resolved, alarm.State);
            Assert.Equal(RaisedAt, alarm.ResolvedAt);
        }

        [Fact]
        public async Task LastSignalBeforeAlarm_ResolvedAtRaisedTime()
        {
            tracker.Observe(RuleId, true, RaisedAt.AddSeconds(-30));
            var alarm = AddActiveAlarm();

            await handler.ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(RaisedAt, alarm.ResolvedAt);
        }

        [Fact]
        public async Task OtherRulesAlarm_StaysActive()
        {
            var other = AddActiveAlarm(ruleId: 2);

            await handler.ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(AlarmState.Active, other.State);
        }

        [Fact]
        public async Task NoActiveAlarm_DoesNothing()
        {
            var resolved = AddActiveAlarm();
            resolved.Resolve(RaisedAt.AddMinutes(1));

            await handler.ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(RaisedAt.AddMinutes(1), resolved.ResolvedAt);
        }

        [Fact]
        public async Task ConditionDuration_StartsOver()
        {
            tracker.Observe(RuleId, true, RaisedAt);
            tracker.Observe(RuleId, true, RaisedAt.AddSeconds(8));

            await handler.ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(TimeSpan.Zero, tracker.Observe(RuleId, true, RaisedAt.AddSeconds(10)));
        }
    }
}