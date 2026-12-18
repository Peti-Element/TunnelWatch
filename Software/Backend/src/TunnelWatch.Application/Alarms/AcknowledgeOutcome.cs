using System;
using System.Collections.Generic;
using System.Text;

namespace TunnelWatch.Application.Alarms
{
    public enum AcknowledgeOutcome
    {
        Acknowledged,
        NotFound,
        NotActive,
        AlreadyAcknowledged
    }
}
