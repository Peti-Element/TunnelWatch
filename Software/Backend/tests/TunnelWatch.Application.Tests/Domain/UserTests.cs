using TunnelWatch.Domain.Users;

namespace TunnelWatch.Application.Tests.Domain; 
public class UserTests {
    [Fact]
    public void Constructor_ValidValues_SetsFields() {
        var user = new User("tin", "hash");

        Assert.Equal("tin", user.Username);
        Assert.Equal("hash", user.PasswordHash);
    }

    [Theory]
    [InlineData("")]
    [InlineData("   ")]
    public void Constructor_EmptyUsername_ThrowsArgumentException(string username) {
        Assert.Throws<ArgumentException>(() => new User(username, "hash"));
    }

    [Theory]
    [InlineData("")]
    [InlineData("   ")]
    public void Constructor_EmptyPasswordHash_ThrowsArgumentException(string passwordHash) {
        Assert.Throws<ArgumentException>(() => new User("tin", passwordHash));
    }
}