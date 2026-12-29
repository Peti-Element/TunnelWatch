using System;
using System.Collections.Generic;
using System.Text;

namespace TunnelWatch.Domain.Alarms
{
    public sealed class Alarm
    {
        public int Id { get; private set; }
        public int? RuleId { get; private set; }
        public string GatewayId { get; private set; }
        public string SignalName { get; private set; }
        public double Value { get; private set; }
        public string? Unit { get; private set; }
        public AlarmSeverity Severity { get; private set; }
        public AlarmState State { get; private set; }
        public DateTimeOffset RaisedAt { get; private set; }
        public DateTimeOffset? ResolvedAt { get; private set; }
        public bool IsSimulated { get; private set; }
        public string? AcknowledgedBy { get; private set; }
        public DateTimeOffset? AcknowledgedAt { get; private set; }
        public bool IsAcknowledged => AcknowledgedAt is not null;

        public Alarm(int ruleId, string gatewayId, string signalName, double value, string? unit, AlarmSeverity severity, DateTimeOffset raisedAt, bool isSimulated)
        {
            ArgumentException.ThrowIfNullOrWhiteSpace(gatewayId);
            ArgumentException.ThrowIfNullOrWhiteSpace(signalName);

            if (!double.IsFinite(value))
            {
                throw new ArgumentOutOfRangeException(nameof(value), value, "Vrijednost mora biti broj.");
            }

            if (!Enum.IsDefined(severity))
            {
                throw new ArgumentOutOfRangeException(nameof(severity), severity, "Nepoznata razina ozbiljnosti.");
            }

            RuleId = ruleId;
            GatewayId = gatewayId.Trim();
            SignalName = signalName.Trim();
            Value = value;
            Unit = string.IsNullOrWhiteSpace(unit) ? null : unit.Trim();
            Severity = severity;
            RaisedAt = raisedAt.ToUniversalTime();
            IsSimulated = isSimulated;
            State = AlarmState.Active;
        }

        private Alarm()
        {
            GatewayId = string.Empty;
            SignalName = string.Empty;
        }

        /// <summary>
        /// Prebacuje alarm u stanje riješen. Baca iznimku ako je alarm već riješen ili je vrijeme prije nastanka.
        /// </summary>
        public void Resolve(DateTimeOffset resolvedAt)
        {
            if (State == AlarmState.Resolved)
            {
                throw new InvalidOperationException("Alarm je već riješen.");
            }

            if (resolvedAt < RaisedAt)
            {
                throw new ArgumentOutOfRangeException(nameof(resolvedAt), resolvedAt, "Vrijeme rješavanja ne smije biti prije nastanka alarma.");
            }

            State = AlarmState.Resolved;
            ResolvedAt = resolvedAt.ToUniversalTime();
        }


        /// <summary>
        /// Bilježi tko je i kada potvrdio alarm. Potvrditi se može samo aktivan alarm, i to samo jednom.
        /// </summary>
        public void Acknowledge(string username, DateTimeOffset acknowledgedAt)
        {
            ArgumentException.ThrowIfNullOrWhiteSpace(username);

            if (State != AlarmState.Active)
            {
                throw new InvalidOperationException("Potvrditi se može samo aktivan alarm.");
            }

            if (IsAcknowledged)
            {
                throw new InvalidOperationException("Alarm je već potvrđen.");
            }

            AcknowledgedBy = username.Trim();
            AcknowledgedAt = acknowledgedAt.ToUniversalTime();
        }
    }
}
