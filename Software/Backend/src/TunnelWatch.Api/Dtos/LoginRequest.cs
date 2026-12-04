using System.ComponentModel.DataAnnotations;

namespace TunnelWatch.Api.Dtos; 
/// <summary>Tijelo zahtjeva za POST /api/auth/login.</summary>
public sealed class LoginRequest {
    [Required, StringLength(100)]
    public string Username { get; init; } = string.Empty;
    [Required]
    public string Password { get; init; } = string.Empty;
}