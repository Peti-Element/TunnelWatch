using System;
using System.Collections.Generic;
using System.Text;

namespace TunnelWatch.Application.Alarms
{
    internal sealed class RuleConditionState
    {
        public DateTimeOffset LastSeen { get; set; }
        public DateTimeOffset? Since { get; set; }
    }
}
