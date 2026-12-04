using Microsoft.EntityFrameworkCore;
using TunnelWatch.Application.Auth;
using TunnelWatch.Domain.Users;

namespace TunnelWatch.Infrastructure.Persistence; 
public sealed class UserRepository(TunnelWatchDbContext db) : IUserRepository {
    public async Task<User?> FindByUsernameAsync(string username, CancellationToken cancellationToken) =>
        await db.Users.AsNoTracking().FirstOrDefaultAsync(u => u.Username == username, cancellationToken); // AsNoTracking tkd. je read-only i change tracker ne troši resurse.
}