using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Alarms
{
    public sealed class AlarmAcknowledgementService(IAlarmRepository alarms, TimeProvider timeProvider)
    {
        public async Task<AcknowledgeResult> AcknowledgeAsync(int alarmId, string username, CancellationToken cancellationToken)
        {
            ArgumentException.ThrowIfNullOrWhiteSpace(username);

            var alarm = await alarms.FindAsync(alarmId, cancellationToken);
            if (alarm is null)
            {
                return new AcknowledgeResult(AcknowledgeOutcome.NotFound, null);
            }

            if (alarm.State != AlarmState.Active)
            {
                return new AcknowledgeResult(AcknowledgeOutcome.NotActive, alarm);
            }

            if (alarm.IsAcknowledged)
            {
                return new AcknowledgeResult(AcknowledgeOutcome.AlreadyAcknowledged, alarm);
            }

            alarm.Acknowledge(username, timeProvider.GetUtcNow());
            await alarms.SaveChangesAsync(cancellationToken);

            return new AcknowledgeResult(AcknowledgeOutcome.Acknowledged, alarm);
        }
    }
}
