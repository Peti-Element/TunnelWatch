using System;
using System.Collections.Generic;
using System.Text;

namespace TunnelWatch.Application.Alarms
{
    public sealed class SimulatedGatewayDetector
    {
        private IReadOnlyList<string> prefixes;

        public SimulatedGatewayDetector(IEnumerable<string> prefixes)
        {
            ArgumentNullException.ThrowIfNull(prefixes);
            this.prefixes = prefixes.Where(p => !string.IsNullOrWhiteSpace(p)).Select(p => p.Trim()).ToList();
        }

        /// <summary>
        /// True ako ID uređaja počinje nekim od prefiksa (velika i mala slova se ne razlikuju).
        /// </summary>
        public bool IsSimulated(string gatewayId)
        {
            ArgumentNullException.ThrowIfNull(gatewayId);
            return prefixes.Any(p => gatewayId.StartsWith(p, StringComparison.OrdinalIgnoreCase));
        }
    }
}
