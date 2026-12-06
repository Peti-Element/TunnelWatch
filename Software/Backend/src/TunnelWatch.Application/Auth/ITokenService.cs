using TunnelWatch.Domain.Users;

namespace TunnelWatch.Application.Auth;

public interface ITokenService {
    string CreateToken(User user);
}