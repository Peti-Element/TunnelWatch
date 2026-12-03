namespace TunnelWatch.Infrastructure.Auth;

/// <summary>
/// Postavke za izdavanje i validaciju JWT tokena, učitane iz sekcije "Jwt".
/// Issuer, Audience i ExpiryDays dolaze iz appsettings; Key iz user-secrets ili env varijable.
/// </summary>
public sealed class JwtOptions {
    public const string SectionName = "Jwt";

    /// <summary>Izdavatelj tokena. Mora biti identičan pri izdavanju i validaciji.</summary>
    public string Issuer { get; set; } = string.Empty;

    /// <summary>Primatelj tokena. Mora biti identičan pri izdavanju i validaciji.</summary>
    public string Audience { get; set; } = string.Empty;

    /// <summary>Tajni ključ za HS256 potpis. Najmanje 32 bajta. Nikad u appsettings.json.</summary>
    public string Key { get; set; } = string.Empty;

    /// <summary>Koliko dana token vrijedi od izdavanja.</summary>
    public int ExpiryDays { get; set; } = 7;
}