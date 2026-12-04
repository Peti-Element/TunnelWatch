using TunnelWatch.Application.Auth;
using TunnelWatch.Domain.Users;

namespace TunnelWatch.Application.Tests.Application;

public class LoginServiceTests {
    [Fact]
    public async Task Login_UnknownUser_Fails() {
        // Arrange
        var repo = new FakeUserRepository();
        var service = new LoginService(repo, new FakePasswordHasher(), new FakeTokenService());

        // Act
        var result = await service.LoginAsync("unknown", "password", CancellationToken.None);

        // Assert
        Assert.False(result.Success);
        Assert.Null(result.Token);
    }

    [Fact]
    public async Task Login_WrongPassword_Fails() {
        // Arrange
        var repo = new FakeUserRepository();
        repo.Users.Add(new User("user", "hash:password"));
        var service = new LoginService(repo, new FakePasswordHasher(), new FakeTokenService());
        // Act
        var result = await service.LoginAsync("user", "wrong", CancellationToken.None);
        // Assert
        Assert.False(result.Success);
        Assert.Null(result.Token);
    }

    private sealed class FakeUserRepository : IUserRepository {
        public List<User> Users { get; } = [];

        public Task<User?> FindByUsernameAsync(string username, CancellationToken cancellationToken) {
            return Task.FromResult(Users.FirstOrDefault(u => u.Username == username));
        }
    }

    [Fact]
    public async Task Login_CorrectPassword_ReturnsToken() {
        // Arrange
        var repo = new FakeUserRepository();
        repo.Users.Add(new User("user", "hash:password"));
        var service = new LoginService(repo, new FakePasswordHasher(), new FakeTokenService());
        // Act
        var result = await service.LoginAsync("user", "password", CancellationToken.None);
        // Assert
        Assert.True(result.Success);
        Assert.Equal("token-za-user", result.Token);
    }

    [Fact]
    public async Task Login_UnknownUser_StillVerifiesPassword() {
        var repo = new FakeUserRepository();
        var hasher = new FakePasswordHasher();
        var service = new LoginService(repo, hasher, new FakeTokenService());

        await service.LoginAsync("nepostoji", "password", CancellationToken.None);

        Assert.Equal(1, hasher.VerifyCallCount);
    }

    private sealed class FakePasswordHasher : IPasswordHasher {
        public int VerifyCallCount { get; private set; }

        public string DummyHash => "dummy-hash";

        public string HashPassword(string password) {
            return "hash:" + password;
        }

        public bool VerifyPassword(string password, string passwordHash) {
            VerifyCallCount++;
            return passwordHash == "hash:" + password;
        }
    }

    private sealed class FakeTokenService : ITokenService {
        public string CreateToken(User user) {
            return "token-za-" + user.Username;
        }
    }
}