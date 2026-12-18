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


        public async Task<IReadOnlyList<Alarm>> GetHistoryAsync(AlarmHistoryFilter filter, CancellationToken cancellationToken)
        {
            var query = db.Alarms.AsNoTracking();

            if (!string.IsNullOrWhiteSpace(filter.GatewayId))
            {
                var gatewayId = filter.GatewayId.Trim();
                query = query.Where(a => a.GatewayId == gatewayId);
            }

            if (filter.Severity is { } severity)
            {
                query = query.Where(a => a.Severity == severity);
            }

            if (filter.State is { } state)
            {
                query = query.Where(a => a.State == state);
            }

            if (filter.From is { } from)
            {
                var fromUtc = from.ToUniversalTime();
                query = query.Where(a => a.RaisedAt >= fromUtc);
            }

            if (filter.To is { } to)
            {
                var toUtc = to.ToUniversalTime();
                query = query.Where(a => a.RaisedAt < toUtc);
            }

            return await query.OrderByDescending(a => a.RaisedAt).ThenByDescending(a => a.Id).ToListAsync(cancellationToken);
        }

        public Task<Alarm?> FindAsync(int id, CancellationToken cancellationToken)
        {
            return db.Alarms.FirstOrDefaultAsync(a => a.Id == id, cancellationToken);
        }
    }
}
