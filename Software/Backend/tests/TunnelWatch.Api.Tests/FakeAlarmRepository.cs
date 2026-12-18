using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Api.Tests
{
    internal sealed class FakeAlarmRepository : IAlarmRepository
    {
        public static readonly DateTimeOffset RaisedAt = new(2026, 12, 18, 10, 0, 0, TimeSpan.Zero);

        public List<Alarm> Alarms { get; } = [
            new(1, "tdce-sim", "engine_coolant_temperature", 97, "degC", AlarmSeverity.Critical, RaisedAt, true),
    ];

        public AlarmHistoryFilter? LastFilter { get; private set; }

        public Task<IReadOnlyList<Alarm>> GetActiveAsync(CancellationToken cancellationToken) =>
            Task.FromResult<IReadOnlyList<Alarm>>(Alarms.Where(a => a.State == AlarmState.Active).ToList());

        public Task<IReadOnlyList<Alarm>> GetHistoryAsync(AlarmHistoryFilter filter, CancellationToken cancellationToken)
        {
            LastFilter = filter;
            return Task.FromResult<IReadOnlyList<Alarm>>(Alarms.ToList());
        }

        public Task<Alarm?> FindAsync(int id, CancellationToken cancellationToken) =>
            Task.FromResult(Alarms.ElementAtOrDefault(id - 1));

        public Task<Alarm?> FindActiveRuleAsync(int ruleId, CancellationToken cancellationToken) =>
            Task.FromResult(Alarms.FirstOrDefault(a => a.RuleId == ruleId && a.State == AlarmState.Active));

        public Task<DateTimeOffset?> GetLastResolvedAtAsync(int ruleId, CancellationToken cancellationToken) =>
            Task.FromResult<DateTimeOffset?>(null);

        public Task AddAsync(Alarm alarm, CancellationToken cancellationToken)
        {
            Alarms.Add(alarm);
            return Task.CompletedTask;
        }

        public Task SaveChangesAsync(CancellationToken cancellationToken) => Task.CompletedTask;
    }
}
