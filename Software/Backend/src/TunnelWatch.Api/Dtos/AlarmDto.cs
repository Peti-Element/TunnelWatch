using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Api.Dtos
{
    public sealed record AlarmDto(
        int Id,
        int? RuleId,
        string GatewayId,
        string SignalName,
        double Value,
        string? Unit,
        AlarmSeverity Severity,
        DateTimeOffset RaisedAt,
        DateTimeOffset? ResolvedAt,
        AlarmState State,
        bool IsSimulated,
        string? AcknowledgedBy,
        DateTimeOffset? AcknowledgedAt
    );
}
