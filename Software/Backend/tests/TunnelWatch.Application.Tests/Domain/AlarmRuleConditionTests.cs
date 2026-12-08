using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Tests.Domain
{
    public class AlarmRuleConditionTests
    {
        private static AlarmRule Rule(ComparisonOperator @operator, double hysteresis = 3) =>
            new("tdce-01", "engine_coolant_temperature", @operator, 95, 10, hysteresis, AlarmSeverity.Critical, 300, true);

        [Theory]
        [InlineData(ComparisonOperator.GreaterThan, 95.1, true)]
        [InlineData(ComparisonOperator.GreaterThan, 95, false)]
        [InlineData(ComparisonOperator.GreaterThanOrEqual, 95, true)]
        [InlineData(ComparisonOperator.GreaterThanOrEqual, 94.9, false)]
        [InlineData(ComparisonOperator.LessThan, 94.9, true)]
        [InlineData(ComparisonOperator.LessThan, 95, false)]
        [InlineData(ComparisonOperator.LessThanOrEqual, 95, true)]
        [InlineData(ComparisonOperator.LessThanOrEqual, 95.1, false)]
        public void IsConditionMet_AtAndAroundThreshold(ComparisonOperator @operator, double value, bool expected)
        {
            Assert.Equal(expected, Rule(@operator).IsConditionMet(value));
        }

        [Theory]
        [InlineData(ComparisonOperator.GreaterThan, 94, false)]
        [InlineData(ComparisonOperator.GreaterThan, 92.1, false)]
        [InlineData(ComparisonOperator.GreaterThan, 92, true)]
        [InlineData(ComparisonOperator.GreaterThan, 80, true)]
        [InlineData(ComparisonOperator.GreaterThanOrEqual, 92, false)]
        [InlineData(ComparisonOperator.GreaterThanOrEqual, 91.9, true)]
        [InlineData(ComparisonOperator.LessThan, 97.9, false)]
        [InlineData(ComparisonOperator.LessThan, 98, true)]
        [InlineData(ComparisonOperator.LessThanOrEqual, 98, false)]
        [InlineData(ComparisonOperator.LessThanOrEqual, 98.1, true)]
        public void IsClearedBy_UsesThresholdShiftedByHysteresis(ComparisonOperator @operator, double value, bool expected)
        {
            Assert.Equal(expected, Rule(@operator).IsClearedBy(value));
        }

        [Theory]
        [InlineData(ComparisonOperator.GreaterThan, 95, true)]
        [InlineData(ComparisonOperator.GreaterThan, 95.1, false)]
        [InlineData(ComparisonOperator.LessThanOrEqual, 95, false)]
        [InlineData(ComparisonOperator.LessThanOrEqual, 95.1, true)]
        public void IsClearedBy_WithoutHysteresis_ClearsAsSoonAsConditionStops(ComparisonOperator @operator, double value, bool expected)
        {
            var rule = Rule(@operator, hysteresis: 0);

            Assert.Equal(expected, rule.IsClearedBy(value));
            Assert.Equal(!expected, rule.IsConditionMet(value));
        }
    }
}
