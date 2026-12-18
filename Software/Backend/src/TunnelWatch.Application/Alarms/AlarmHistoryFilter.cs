using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Alarms
{
    public sealed record AlarmHistoryFilter(
        string? GatewayId = null,
        AlarmSeverity? Severity = null,
        AlarmState? State = null,
        DateTimeOffset? From = null,
        DateTimeOffset? To = null
    );
}
