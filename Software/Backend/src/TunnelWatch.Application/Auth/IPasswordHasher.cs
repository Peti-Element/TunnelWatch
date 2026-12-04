namespace TunnelWatch.Application.Auth;

public interface IPasswordHasher {

    string HashPassword(string password);
    bool VerifyPassword(string password, string passwordHash);
    /// <summary>
    /// Služi da se provjera lozinke odradi i kad korisnik ne postoji, pa vrijeme odgovora ne oda postoji li račun.
    /// Timing oracle fix.
    /// </summary>
    string DummyHash { get; }
}