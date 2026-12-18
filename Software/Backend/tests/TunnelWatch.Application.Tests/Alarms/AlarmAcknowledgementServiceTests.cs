using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Tests.Alarms
{
    public class AlarmAcknowledgementServiceTests
    {
        private static readonly DateTimeOffset RaisedAt = new(2026, 12, 18, 10, 0, 0, TimeSpan.Zero);
        private static readonly DateTimeOffset Now = RaisedAt.AddMinutes(2);

        private readonly FakeAlarmRepository alarms = new();
        private readonly AlarmAcknowledgementService service;

        public AlarmAcknowledgementServiceTests()
        {
            service = new AlarmAcknowledgementService(alarms, new FixedTimeProvider(Now));
        }

        private sealed class FixedTimeProvider(DateTimeOffset now) : TimeProvider
        {
            public override DateTimeOffset GetUtcNow() => now;
        }
        private Alarm AddAlarm()
        {
            var alarm = new Alarm(1, "tdce-sim", "engine_coolant_temperature", 97, "degC", AlarmSeverity.Critical, RaisedAt, true);
            alarms.Alarms.Add(alarm);
            return alarm;
        }

        [Fact]
        public async Task ActiveAlarm_IsAcknowledgedWithUserAndServerTime()
        {
            var alarm = AddAlarm();

            var result = await service.AcknowledgeAsync(1, "admin", CancellationToken.None);

            Assert.Equal(AcknowledgeOutcome.Acknowledged, result.Outcome);
            Assert.Same(alarm, result.Alarm);
            Assert.Equal("admin", alarm.AcknowledgedBy);
            Assert.Equal(Now, alarm.AcknowledgedAt);
            Assert.Equal(1, alarms.SaveCount);
        }

        [Fact]
        public async Task UnknownAlarm_ReturnsNotFound()
        {
            var result = await service.AcknowledgeAsync(42, "admin", CancellationToken.None);

            Assert.Equal(AcknowledgeOutcome.NotFound, result.Outcome);
            Assert.Null(result.Alarm);
            Assert.Equal(0, alarms.SaveCount);
        }

        [Fact]
        public async Task ResolvedAlarm_ReturnsNotActiveAndIsNotAcknowledged()
        {
            var alarm = AddAlarm();
            alarm.Resolve(RaisedAt.AddMinutes(1));

            var result = await service.AcknowledgeAsync(1, "admin", CancellationToken.None);

            Assert.Equal(AcknowledgeOutcome.NotActive, result.Outcome);
            Assert.False(alarm.IsAcknowledged);
            Assert.Equal(0, alarms.SaveCount);
        }

        [Fact]
        public async Task AlreadyAcknowledgedAlarm_KeepsFirstUser()
        {
            var alarm = AddAlarm();
            await service.AcknowledgeAsync(1, "admin", CancellationToken.None);

            var result = await service.AcknowledgeAsync(1, "tin", CancellationToken.None);

            Assert.Equal(AcknowledgeOutcome.AlreadyAcknowledged, result.Outcome);
            Assert.Equal("admin", alarm.AcknowledgedBy);
            Assert.Equal(1, alarms.SaveCount);
        }
    }
}
