using TunnelWatch.Application.Auth;
using TunnelWatch.Domain.Users;

namespace TunnelWatch.Application.Tests.Application;

public class LoginServiceTests {
    [Fact]
    public async Task Login_UnknownUser_Fails() {
        // Arrange
        var repo = new FakeUserRepository();
        var service = new LoginService(repo);

        // Act
        var result = await service.LoginAsync("unknown", "password", CancellationToken.None);

        // Assert
        Assert.False(result.Success);
        Assert.Null(result.Token);
    }

    private sealed class FakeUserRepository : IUserRepository {
        public List<User> Users { get; } = new();

        public Task<User?> FindByUsernameAsync(string username, CancellationToken cancellationToken) {
            return Task.FromResult(Users.FirstOrDefault(u => u.Username == username));
        }
    }
}