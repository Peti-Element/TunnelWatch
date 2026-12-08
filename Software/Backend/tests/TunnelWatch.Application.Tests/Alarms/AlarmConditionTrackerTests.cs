using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Application.Alarms;

namespace TunnelWatch.Application.Tests.Alarms
{
    public class AlarmConditionTrackerTests
    {
        private const int RuleId = 1;
        private static readonly DateTimeOffset Start = new(2026, 12, 4, 10, 0, 0, TimeSpan.Zero);

        private readonly AlarmConditionTracker tracker = new();

        private TimeSpan? ObserveAt(int seconds, bool conditionMet, int ruleId = RuleId) =>
            tracker.Observe(ruleId, conditionMet, Start.AddSeconds(seconds));

        [Fact]
        public void FirstMatchingSample_HeldForZero()
        {
            Assert.Equal(TimeSpan.Zero, ObserveAt(0, true));
        }

        [Fact]
        public void ConditionHeldContinuously_DurationGrows()
        {
            ObserveAt(0, true);
            ObserveAt(5, true);

            Assert.Equal(TimeSpan.FromSeconds(10), ObserveAt(10, true));
        }

        [Fact]
        public void ConditionNotMet_ReturnsNull()
        {
            Assert.Null(ObserveAt(0, false));
        }

        [Fact]
        public void ConditionInterrupted_DurationStartsOver()
        {
            ObserveAt(0, true);
            ObserveAt(8, true);
            ObserveAt(9, false);

            Assert.Equal(TimeSpan.Zero, ObserveAt(10, true));
            Assert.Equal(TimeSpan.FromSeconds(5), ObserveAt(15, true));
        }

        [Fact]
        public void OlderSample_IsStaleAndDoesNotInterrupt()
        {
            ObserveAt(0, true);
            ObserveAt(10, true);

            Assert.True(tracker.IsStale(RuleId, Start.AddSeconds(5)));
            Assert.Null(ObserveAt(5, false));
            Assert.Equal(TimeSpan.FromSeconds(12), ObserveAt(12, true));
        }

        [Fact]
        public void SameTimestampAsLast_IsNotStale()
        {
            ObserveAt(10, true);

            Assert.False(tracker.IsStale(RuleId, Start.AddSeconds(10)));
        }

        [Fact]
        public void UnknownRule_IsNotStale()
        {
            Assert.False(tracker.IsStale(99, Start));
        }

        [Fact]
        public void LastSeen_IsTimestampOfNewestSample()
        {
            Assert.Null(tracker.LastSeen(RuleId));

            tracker.Observe(RuleId, true, Start);
            tracker.Observe(RuleId, false, Start.AddSeconds(5));
            tracker.Observe(RuleId, true, Start.AddSeconds(2));

            Assert.Equal(Start.AddSeconds(5), tracker.LastSeen(RuleId));
        }

        [Fact]
        public void Forget_ClearsLastSeen()
        {
            tracker.Observe(RuleId, true, Start);

            tracker.Forget(RuleId);

            Assert.Null(tracker.LastSeen(RuleId));
        }

        [Fact]
        public void Rules_AreTrackedSeparately()
        {
            ObserveAt(0, true, ruleId: 1);
            ObserveAt(5, true, ruleId: 2);
            ObserveAt(6, false, ruleId: 2);

            Assert.Equal(TimeSpan.FromSeconds(10), ObserveAt(10, true, ruleId: 1));
        }

        [Fact]
        public void Forget_StartsOverAndForgetsLastSeen()
        {
            ObserveAt(0, true);
            ObserveAt(10, true);

            tracker.Forget(RuleId);

            Assert.False(tracker.IsStale(RuleId, Start.AddSeconds(5)));
            Assert.Equal(TimeSpan.Zero, ObserveAt(5, true));
        }
    }
}
