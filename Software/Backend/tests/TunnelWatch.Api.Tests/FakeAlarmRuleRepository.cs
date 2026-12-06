using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Api.Tests;

/// <summary>Prazno spremište pravila, da GET /api/rules ne traži Postgres.</summary>
internal sealed class FakeAlarmRuleRepository : IAlarmRuleRepository {
    public Task<IReadOnlyList<AlarmRule>> GetAllAsync(CancellationToken cancellationToken) =>
        Task.FromResult<IReadOnlyList<AlarmRule>>([]);

    public Task<AlarmRule?> FindAsync(int id, CancellationToken cancellationToken) =>
        Task.FromResult<AlarmRule?>(null);

    public Task AddAsync(AlarmRule rule, CancellationToken cancellationToken) => Task.CompletedTask;
    public Task RemoveAsync(AlarmRule rule, CancellationToken cancellationToken) => Task.CompletedTask;
    public Task SaveChangesAsync(CancellationToken cancellationToken) => Task.CompletedTask;
}