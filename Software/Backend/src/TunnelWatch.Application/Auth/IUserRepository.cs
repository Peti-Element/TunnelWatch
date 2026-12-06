using TunnelWatch.Domain.Users;

namespace TunnelWatch.Application.Auth;

public interface IUserRepository {
    /// <summary>Korisnik s tim korisničkim imenom ili null.</summary>
    Task<User?> FindByUsernameAsync(string username, CancellationToken cancellationToken);
}