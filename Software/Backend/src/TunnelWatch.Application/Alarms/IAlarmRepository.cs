using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Application.Alarms
{
    public interface IAlarmRepository
    {
        Task<IReadOnlyList<Alarm>> GetActiveAsync(CancellationToken cancellationToken);
        Task<Alarm?> FindActiveRuleAsync(int ruleId, CancellationToken cancellationToken);
        Task<DateTimeOffset?> GetLastResolvedAtAsync(int ruleId, CancellationToken cancellationToken);
        Task AddAsync(Alarm alarm, CancellationToken cancellationToken);
        Task SaveChangesAsync(CancellationToken cancellationToken);
        Task<IReadOnlyList<Alarm>> GetHistoryAsync(AlarmHistoryFilter filter, CancellationToken cancellationToken);
        Task<Alarm?> FindAsync(int id, CancellationToken cancellationToken);
    }
}
