using Microsoft.AspNetCore.Identity;
using TunnelWatch.Application.Auth;
using TunnelWatch.Domain.Users;

namespace TunnelWatch.Infrastructure.Auth; 
public class PasswordHasher : IPasswordHasher {
    private readonly PasswordHasher<User> _passwordHasher = new();
    public string HashPassword(string password) {
        // PasswordHasher<T> ne koristi user parametar, a pri stvaranju korisnika User još ne postoji.
        return _passwordHasher.HashPassword(null!, password); // Sadrži sol.
    }
    public bool VerifyPassword(string password, string passwordHash) {
        var result = _passwordHasher.VerifyHashedPassword(null!, passwordHash, password);
        return result != PasswordVerificationResult.Failed; // Success i SuccessRehashNeeded oba znače točnu lozinku.
    }
}
