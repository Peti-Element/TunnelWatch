using System;
using System.Collections.Generic;
using System.Text;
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

        private RuleChangeHandler Handler(DateTimeOffset now) => new(alarms, tracker, new FixedTimeProvider(now));

        private Alarm AddActiveAlarm(int ruleId = RuleId)
        {
            var alarm = new Alarm(ruleId, "tdce-01", "engine_coolant_temperature", 97, AlarmSeverity.Critical, RaisedAt, false);
            alarms.Alarms.Add(alarm);
            return alarm;
        }

        [Fact]
        public async Task ActiveAlarm_IsResolvedWithCurrentTime()
        {
            var alarm = AddActiveAlarm();
            var now = RaisedAt.AddMinutes(5);

            await Handler(now).ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(AlarmState.Resolved, alarm.State);
            Assert.Equal(now, alarm.ResolvedAt);
        }

        [Fact]
        public async Task ServerClockBehindAlarm_ResolvedAtRaisedTime()
        {
            var alarm = AddActiveAlarm();

            await Handler(RaisedAt.AddSeconds(-30)).ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(AlarmState.Resolved, alarm.State);
            Assert.Equal(RaisedAt, alarm.ResolvedAt);
        }

        [Fact]
        public async Task OtherRulesAlarm_StaysActive()
        {
            var other = AddActiveAlarm(ruleId: 2);

            await Handler(RaisedAt.AddMinutes(5)).ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(AlarmState.Active, other.State);
        }

        [Fact]
        public async Task NoActiveAlarm_DoesNothing()
        {
            var resolved = AddActiveAlarm();
            resolved.Resolve(RaisedAt.AddMinutes(1));

            await Handler(RaisedAt.AddMinutes(5)).ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(RaisedAt.AddMinutes(1), resolved.ResolvedAt);
        }

        [Fact]
        public async Task ConditionDuration_StartsOver()
        {
            tracker.Observe(RuleId, true, RaisedAt);
            tracker.Observe(RuleId, true, RaisedAt.AddSeconds(8));

            await Handler(RaisedAt.AddSeconds(9)).ResolveActiveAlarmAsync(RuleId, CancellationToken.None);

            Assert.Equal(TimeSpan.Zero, tracker.Observe(RuleId, true, RaisedAt.AddSeconds(10)));
        }

        private sealed class FixedTimeProvider(DateTimeOffset now) : TimeProvider
        {
            public override DateTimeOffset GetUtcNow() => now;
        }
    }
}
