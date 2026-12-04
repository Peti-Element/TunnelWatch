using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Application.Alarms;

namespace TunnelWatch.Application.Tests.Alarms
{
    public class SimulatedGatewayDetectorTests
    {
        private readonly SimulatedGatewayDetector detector = new(["tdce-sim"]);

        [Theory]
        [InlineData("tdce-sim")]
        [InlineData("tdce-sim-2")]
        [InlineData("TDCE-SIM")]
        public void IsSimulated_GatewayWithPrefix_ReturnsTrue(string gatewayId)
        {
            Assert.True(detector.IsSimulated(gatewayId));
        }

        [Theory]
        [InlineData("tdce-01")]
        [InlineData("my-tdce-sim")]
        [InlineData("")]
        public void IsSimulated_OtherGateway_ReturnsFalse(string gatewayId)
        {
            Assert.False(detector.IsSimulated(gatewayId));
        }

        [Fact]
        public void IsSimulated_NoPrefixes_ReturnsFalse()
        {
            var noSimulators = new SimulatedGatewayDetector([]);

            Assert.False(noSimulators.IsSimulated("tdce-sim"));
        }

        [Fact]
        public void IsSimulated_EmptyPrefixIsIgnored_RealGatewayStaysReal()
        {
            var withEmpty = new SimulatedGatewayDetector(["", "  ", "tdce-sim"]);

            Assert.False(withEmpty.IsSimulated("tdce-01"));
            Assert.True(withEmpty.IsSimulated("tdce-sim"));
        }

        [Fact]
        public void IsSimulated_SeveralPrefixes_MatchesAny()
        {
            var several = new SimulatedGatewayDetector(["tdce-sim", " test-rig "]);

            Assert.True(several.IsSimulated("test-rig-1"));
            Assert.True(several.IsSimulated("tdce-sim"));
        }
    }
}
