using System.Text;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using TunnelWatch.Application.Auth;
using TunnelWatch.Domain.Users;

namespace TunnelWatch.Infrastructure.Auth;

/// <summary>
/// Izdaje JWT tokene potpisane HS256 simetričnim ključem.
/// Zatvoreni sustav: isti ključ potpisuje i provjerava, nema vanjskog izdavatelja.
/// </summary>
public sealed class JwtTokenService : ITokenService {
    private readonly JwtOptions _options;
    private readonly TimeProvider _timeProvider;
    private readonly JsonWebTokenHandler _handler = new();

    public JwtTokenService(IOptions<JwtOptions> options, TimeProvider timeProvider) {
        _options = options.Value;
        _timeProvider = timeProvider;
    }

    public string CreateToken(User user) {
        var now = _timeProvider.GetUtcNow().UtcDateTime;
        var key = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(_options.Key));

        var descriptor = new SecurityTokenDescriptor {
            Issuer = _options.Issuer,
            Audience = _options.Audience,
            IssuedAt = now,
            NotBefore = now,
            Expires = now.AddDays(_options.ExpiryDays),
            SigningCredentials = new SigningCredentials(key, SecurityAlgorithms.HmacSha256),

            Claims = new Dictionary<string, object> {
                [JwtRegisteredClaimNames.Sub] = user.Id.ToString(),
                [JwtRegisteredClaimNames.Name] = user.Username,
                [JwtRegisteredClaimNames.Jti] = Guid.NewGuid().ToString()
            }
        };

        return _handler.CreateToken(descriptor);
    }
}