using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Tests.Alarms
{
    internal sealed class FakeAlarmRepository : IAlarmRepository
    {
        public List<Alarm> Alarms { get; } = [];
        public int SaveCount { get; private set; }

        public Task<IReadOnlyList<Alarm>> GetActiveAsync(CancellationToken cancellationToken) => Task.FromResult<IReadOnlyList<Alarm>>(Alarms.Where(a => a.State == AlarmState.Active).ToList());

        public Task<Alarm?> FindActiveRuleAsync(int ruleId, CancellationToken cancellationToken) => Task.FromResult(Alarms.FirstOrDefault(a => a.RuleId == ruleId && a.State == AlarmState.Active));

        public Task<DateTimeOffset?> GetLastResolvedAtAsync(int ruleId, CancellationToken cancellationToken) => Task.FromResult(Alarms.Where(a => a.RuleId == ruleId && a.State == AlarmState.Resolved).Max(a => a.ResolvedAt));

        public Task AddAsync(Alarm alarm, CancellationToken cancellationToken)
        {
            Alarms.Add(alarm);
            return Task.CompletedTask;
        }

        public Task SaveChangesAsync(CancellationToken cancellationToken)
        {
            SaveCount++;
            return Task.CompletedTask;
        }

        public Task<IReadOnlyList<Alarm>> GetHistoryAsync(AlarmHistoryFilter filter, CancellationToken cancellationToken) => Task.FromResult<IReadOnlyList<Alarm>>(Alarms.OrderByDescending(a => a.RaisedAt).ToList());

        public Task<Alarm?> FindAsync(int id, CancellationToken cancellationToken) => Task.FromResult(Alarms.ElementAtOrDefault(id - 1));
    }
}
