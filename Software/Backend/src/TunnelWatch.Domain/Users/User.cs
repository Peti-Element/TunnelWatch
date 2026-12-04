namespace TunnelWatch.Domain.Users;

/// <summary>Korisnik koji se može prijaviti. Sprema se samo hash lozinke, nikad lozinka.</summary>
public sealed class User {
    public User(string username, string passwordHash) {
        ArgumentException.ThrowIfNullOrWhiteSpace(username);
        ArgumentException.ThrowIfNullOrWhiteSpace(passwordHash);

        Username = username;
        PasswordHash = passwordHash;
    }
    /// <summary> Identifikator korisnika. Dodjeljuje ga baza podataka. </summary>
    public int Id { get; private set; }
    /// <summary> Korisničko ime korisnika. Mora biti unikatno u sustavu. Ne smije biti prazno. </summary>
    public string Username { get; set; }
    /// <summary> Lozinka korisnika u obliku hash-a. Ne smije biti prazno. </summary>
    public string PasswordHash { get; set; }

}
