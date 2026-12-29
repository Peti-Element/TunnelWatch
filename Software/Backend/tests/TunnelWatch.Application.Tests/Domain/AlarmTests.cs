using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Tests.Domain
{
    public class AlarmTests
    {
        private static readonly DateTimeOffset RaisedAt = new(2026, 12, 3, 10, 0, 0, TimeSpan.Zero);

        private static Alarm CoolantAlarm() =>
            new(7, "tdce-01", "engine_coolant_temperature", 96.5, "degC", AlarmSeverity.Critical, RaisedAt, false);

        [Fact]
        public void Constructor_ValidAlarm_IsActiveWithAllFields()
        {
            var alarm = CoolantAlarm();

            Assert.Equal(7, alarm.RuleId);
            Assert.Equal("tdce-01", alarm.GatewayId);
            Assert.Equal("engine_coolant_temperature", alarm.SignalName);
            Assert.Equal(96.5, alarm.Value);
            Assert.Equal("degC", alarm.Unit);
            Assert.Equal(AlarmSeverity.Critical, alarm.Severity);
            Assert.Equal(RaisedAt, alarm.RaisedAt);
            Assert.False(alarm.IsSimulated);
            Assert.Equal(AlarmState.Active, alarm.State);
            Assert.Null(alarm.ResolvedAt);
        }

        [Fact]
        public void Constructor_SimulatedAlarm_IsMarkedAsSimulated()
        {
            var alarm = new Alarm(7, "tdce-sim", "engine_coolant_temperature", 96.5, "degC", AlarmSeverity.Critical, RaisedAt, true);

            Assert.True(alarm.IsSimulated);
        }

        [Fact]
        public void Constructor_TrimsGatewayAndSignal()
        {
            var alarm = new Alarm(7, " tdce-01 ", " engine_speed ", 1, null, AlarmSeverity.Info, RaisedAt, false);

            Assert.Equal("tdce-01", alarm.GatewayId);
            Assert.Equal("engine_speed", alarm.SignalName);
        }

        [Fact]
        public void Constructor_TrimsUnit()
        {
            var alarm = new Alarm(7, "tdce-01", "engine_speed", 1, " rpm ", AlarmSeverity.Info, RaisedAt, false);

            Assert.Equal("rpm", alarm.Unit);
        }

        [Theory]
        [InlineData(null)]
        [InlineData("")]
        [InlineData("   ")]
        public void Constructor_SignalWithoutUnit_UnitIsNull(string? unit)
        {
            var alarm = new Alarm(7, "tdce-01", "parking_brake_switch", 1, unit, AlarmSeverity.Info, RaisedAt, false);

            Assert.Null(alarm.Unit);
        }

        [Theory]
        [InlineData("", "engine_speed")]
        [InlineData("   ", "engine_speed")]
        [InlineData("tdce-01", "")]
        public void Constructor_EmptyGatewayOrSignal_Throws(string gatewayId, string signalName)
        {
            Assert.ThrowsAny<ArgumentException>(() => new Alarm(7, gatewayId, signalName, 1, null, AlarmSeverity.Info, RaisedAt, false));
        }

        [Theory]
        [InlineData(double.NaN)]
        [InlineData(double.PositiveInfinity)]
        public void Constructor_ValueNotANumber_Throws(double value)
        {
            Assert.Throws<ArgumentOutOfRangeException>(() => new Alarm(7, "tdce-01", "engine_speed", value, null, AlarmSeverity.Info, RaisedAt, false));
        }

        [Fact]
        public void Constructor_UnknownSeverity_Throws()
        {
            Assert.Throws<ArgumentOutOfRangeException>(() => new Alarm(7, "tdce-01", "engine_speed", 1, null, (AlarmSeverity)99, RaisedAt, false));
        }

        [Fact]
        public void Resolve_ActiveAlarm_SetsStateAndTime()
        {
            var alarm = CoolantAlarm();
            var resolvedAt = RaisedAt.AddMinutes(3);

            alarm.Resolve(resolvedAt);

            Assert.Equal(AlarmState.Resolved, alarm.State);
            Assert.Equal(resolvedAt, alarm.ResolvedAt);
        }

        [Fact]
        public void Resolve_AtRaiseTime_IsAllowed()
        {
            var alarm = CoolantAlarm();

            alarm.Resolve(RaisedAt);

            Assert.Equal(AlarmState.Resolved, alarm.State);
        }

        [Fact]
        public void Resolve_AlreadyResolved_ThrowsAndKeepsFirstTime()
        {
            var alarm = CoolantAlarm();
            var firstResolvedAt = RaisedAt.AddMinutes(3);
            alarm.Resolve(firstResolvedAt);

            Assert.Throws<InvalidOperationException>(() => alarm.Resolve(RaisedAt.AddMinutes(5)));

            Assert.Equal(firstResolvedAt, alarm.ResolvedAt);
        }

        [Fact]
        public void TimesWithLocalOffset_AreStoredInUtc()
        {
            var local = new DateTimeOffset(2026, 12, 3, 11, 0, 0, TimeSpan.FromHours(1));
            var alarm = new Alarm(7, "tdce-01", "engine_speed", 1, null, AlarmSeverity.Info, local, false);

            alarm.Resolve(local.AddMinutes(3));

            Assert.Equal(TimeSpan.Zero, alarm.RaisedAt.Offset);
            Assert.Equal(new DateTimeOffset(2026, 12, 3, 10, 0, 0, TimeSpan.Zero), alarm.RaisedAt);
            Assert.Equal(TimeSpan.Zero, alarm.ResolvedAt!.Value.Offset);
        }

        [Fact]
        public void Resolve_BeforeRaiseTime_ThrowsAndStaysActive()
        {
            var alarm = CoolantAlarm();

            Assert.Throws<ArgumentOutOfRangeException>(() => alarm.Resolve(RaisedAt.AddSeconds(-1)));

            Assert.Equal(AlarmState.Active, alarm.State);
            Assert.Null(alarm.ResolvedAt);
        }


        [Fact]
        public void NewAlarm_IsNotAcknowledged()
        {
            var alarm = CoolantAlarm();

            Assert.False(alarm.IsAcknowledged);
            Assert.Null(alarm.AcknowledgedBy);
            Assert.Null(alarm.AcknowledgedAt);
        }

        [Fact]
        public void Acknowledge_ActiveAlarm_StoresUserAndTimeInUtc()
        {
            var alarm = CoolantAlarm();
            var local = new DateTimeOffset(2026, 12, 3, 11, 5, 0, TimeSpan.FromHours(1));

            alarm.Acknowledge(" admin ", local);

            Assert.True(alarm.IsAcknowledged);
            Assert.Equal("admin", alarm.AcknowledgedBy);
            Assert.Equal(RaisedAt.AddMinutes(5), alarm.AcknowledgedAt);
            Assert.Equal(TimeSpan.Zero, alarm.AcknowledgedAt!.Value.Offset);
            Assert.Equal(AlarmState.Active, alarm.State);
        }

        [Fact]
        public void Acknowledge_Twice_ThrowsAndKeepsFirstAcknowledgement()
        {
            var alarm = CoolantAlarm();
            alarm.Acknowledge("admin", RaisedAt.AddMinutes(1));

            Assert.Throws<InvalidOperationException>(() => alarm.Acknowledge("tin", RaisedAt.AddMinutes(2)));

            Assert.Equal("admin", alarm.AcknowledgedBy);
            Assert.Equal(RaisedAt.AddMinutes(1), alarm.AcknowledgedAt);
        }

        [Fact]
        public void Acknowledge_ResolvedAlarm_Throws()
        {
            var alarm = CoolantAlarm();
            alarm.Resolve(RaisedAt.AddMinutes(3));

            Assert.Throws<InvalidOperationException>(() => alarm.Acknowledge("admin", RaisedAt.AddMinutes(4)));

            Assert.False(alarm.IsAcknowledged);
        }

        [Theory]
        [InlineData("")]
        [InlineData("   ")]
        public void Acknowledge_WithoutUser_Throws(string username)
        {
            var alarm = CoolantAlarm();

            Assert.Throws<ArgumentException>(() => alarm.Acknowledge(username, RaisedAt.AddMinutes(1)));

            Assert.False(alarm.IsAcknowledged);
        }

        [Fact]
        public void AcknowledgedAlarm_KeepsAcknowledgementWhenResolved()
        {
            var alarm = CoolantAlarm();
            alarm.Acknowledge("admin", RaisedAt.AddMinutes(1));

            alarm.Resolve(RaisedAt.AddMinutes(3));

            Assert.Equal(AlarmState.Resolved, alarm.State);
            Assert.Equal("admin", alarm.AcknowledgedBy);
        }
    }
}
