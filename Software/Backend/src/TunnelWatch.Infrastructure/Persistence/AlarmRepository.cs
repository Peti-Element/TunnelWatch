using Microsoft.EntityFrameworkCore;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Infrastructure.Persistence
{
    public sealed class AlarmRepository(TunnelWatchDbContext db) : IAlarmRepository
    {
        public async Task<IReadOnlyList<Alarm>> GetActiveAsync(CancellationToken cancellationToken)
        {
            return await db.Alarms.AsNoTracking().Where(a => a.State == AlarmState.Active).OrderByDescending(a => a.RaisedAt).ToListAsync(cancellationToken);
        }

        public Task<Alarm?> FindActiveRuleAsync(int ruleId, CancellationToken cancellationToken)
        {
            return db.Alarms.FirstOrDefaultAsync(a => a.RuleId == ruleId && a.State == AlarmState.Active, cancellationToken);
        }

        public async Task<DateTimeOffset?> GetLastResolvedAtAsync(int ruleId, CancellationToken cancellationToken)
        {
            return await db.Alarms.Where(a => a.RuleId == ruleId && a.State == AlarmState.Resolved).MaxAsync(a => a.ResolvedAt, cancellationToken);
        }

        public async Task AddAsync(Alarm alarm, CancellationToken cancellationToken)
        {
            db.Alarms.Add(alarm);
            await db.SaveChangesAsync(cancellationToken);
        }

        public async Task SaveChangesAsync(CancellationToken cancellationToken)
        {
            await db.SaveChangesAsync(cancellationToken);
        }
    }
}
