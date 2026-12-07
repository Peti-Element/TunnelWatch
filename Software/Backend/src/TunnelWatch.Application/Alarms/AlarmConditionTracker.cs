namespace TunnelWatch.Application.Alarms
{
    public sealed class AlarmConditionTracker
    {
        private readonly Dictionary<int, RuleConditionState> states = [];
        private readonly Lock gate = new();

        public bool IsStale(int ruleId, DateTimeOffset timestamp)
        {
            lock (gate)
            {
                return states.TryGetValue(ruleId, out var state) && timestamp < state.LastSeen;
            }
        }

        public TimeSpan? Observe(int ruleId, bool conditionMet, DateTimeOffset timestamp)
        {
            lock (gate)
            {
                if(!states.TryGetValue(ruleId, out var state))
                {
                    state = new RuleConditionState { LastSeen = timestamp };
                    states[ruleId] = state;
                }
                else if(timestamp < state.LastSeen)
                {
                    return null;
                }

                state.LastSeen = timestamp;

                if(!conditionMet)
                {
                    state.Since = null;
                    return null;
                }

                state.Since ??= timestamp;
                return timestamp - state.Since.Value;
            }
        }

        public DateTimeOffset? LastSeen(int ruleId)
        {
            lock (gate)
            {
                return states.TryGetValue(ruleId, out var state) ? state.LastSeen : null;
            }
        }

        public void Forget(int ruleId)
        {
            lock (gate)
            {
                states.Remove(ruleId);
            }
        }
    }
}
