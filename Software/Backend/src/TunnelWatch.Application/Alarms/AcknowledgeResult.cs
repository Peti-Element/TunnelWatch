using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Alarms
{
    public sealed record AcknowledgeResult(AcknowledgeOutcome Outcome, Alarm? Alarm);
}
