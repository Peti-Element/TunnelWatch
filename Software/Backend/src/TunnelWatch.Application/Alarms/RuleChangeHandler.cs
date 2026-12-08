using System;
using System.Collections.Generic;
using System.Text;

namespace TunnelWatch.Application.Alarms
{
    public sealed class RuleChangeHandler(IAlarmRepository alarms, AlarmConditionTracker tracker)
    {
        public async Task ResolveActiveAlarmAsync(int ruleId, CancellationToken cancellationToken)
        {
            var lastSignalAt = tracker.LastSeen(ruleId);
            tracker.Forget(ruleId);

            var active = await alarms.FindActiveRuleAsync(ruleId, cancellationToken);
            if (active is null)
            {
                return;
            }

            var resolvedAt = lastSignalAt is { } seen && seen > active.RaisedAt ? seen : active.RaisedAt;
            active.Resolve(resolvedAt);
        }
    }
}
