using System;
using System.Collections.Generic;
using System.Text;

namespace TunnelWatch.Application.Alarms
{
    public sealed class RuleChangeHandler(IAlarmRepository alarms, AlarmConditionTracker tracker, TimeProvider time)
    {
        public async Task ResolveActiveAlarmAsync(int ruleId, CancellationToken cancellationToken)
        {
            tracker.Forget(ruleId);

            var active = await alarms.FindActiveRuleAsync(ruleId, cancellationToken);
            if (active is null)
            {
                return;
            }

            var now = time.GetUtcNow();
            active.Resolve(now < active.RaisedAt ? active.RaisedAt : now);
        }
    }
}
