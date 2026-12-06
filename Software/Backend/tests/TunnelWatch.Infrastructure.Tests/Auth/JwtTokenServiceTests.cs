using System.Text;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using TunnelWatch.Domain.Users;
using TunnelWatch.Infrastructure.Auth;

namespace TunnelWatch.Infrastructure.Tests.Auth;

public class JwtTokenServiceTests {
    /// <summary>Fiksno vrijeme, da se trajanje tokena može provjeriti točno, a ne s tolerancijom.</summary>
    private sealed class FakeTimeProvider(DateTimeOffset now) : TimeProvider {
        public override DateTimeOffset GetUtcNow() => now;
    }

    private static readonly DateTimeOffset Now = new(2026, 1, 1, 12, 0, 0, TimeSpan.Zero);

    private static readonly JwtOptions TestOptions = new() {
        Issuer = "TunnelWatch",
        Audience = "TunnelWatch",
        Key = "test-key-koji-ima-barem-trideset-dva-bajta",
        ExpiryDays = 7
    };

    private static JwtTokenService CreateService() =>
        new(Options.Create(TestOptions), new FakeTimeProvider(Now));

    [Fact]
    public void CreateToken_PutsUsernameInNameClaim() {
        var token = CreateService().CreateToken(new User("user", "hash"));

        var jwt = new JsonWebTokenHandler().ReadJsonWebToken(token);

        Assert.Equal("user", jwt.GetClaim(JwtRegisteredClaimNames.Name).Value);
        Assert.Equal("TunnelWatch", jwt.Issuer);
    }

    [Fact]
    public void CreateToken_ExpiresAfterConfiguredNumberOfDays() {
        var token = CreateService().CreateToken(new User("user", "hash"));

        var jwt = new JsonWebTokenHandler().ReadJsonWebToken(token);

        Assert.Equal(Now.UtcDateTime.AddDays(TestOptions.ExpiryDays), jwt.ValidTo);
    }

    [Fact]
    public async Task CreateToken_ValidatesWithMatchingParameters() {
        var token = CreateService().CreateToken(new User("user", "hash"));

        var result = await new JsonWebTokenHandler().ValidateTokenAsync(token, new TokenValidationParameters {
            ValidIssuer = TestOptions.Issuer,
            ValidAudience = TestOptions.Audience,
            IssuerSigningKey = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(TestOptions.Key)),
            // Token je izdan u prošlosti (fiksni Now), pa se trajanje provjerava u odnosu na njega.
            LifetimeValidator = (_, expires, _, _) => expires > Now.UtcDateTime
        });

        Assert.True(result.IsValid);
    }

    [Fact]
    public async Task CreateToken_DoesNotValidateWithDifferentKey() {
        var token = CreateService().CreateToken(new User("user", "hash"));

        var result = await new JsonWebTokenHandler().ValidateTokenAsync(token, new TokenValidationParameters {
            ValidIssuer = TestOptions.Issuer,
            ValidAudience = TestOptions.Audience,
            IssuerSigningKey = new SymmetricSecurityKey(Encoding.UTF8.GetBytes("drugi-kljuc-koji-ima-barem-trideset-dva-bajta")),
            LifetimeValidator = (_, expires, _, _) => expires > Now.UtcDateTime
        });

        Assert.False(result.IsValid);
    }
}
