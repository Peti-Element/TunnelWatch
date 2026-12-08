using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using TunnelWatch.Api.Dtos;
using TunnelWatch.Application.Auth;

namespace TunnelWatch.Api.Controllers; 
/// <summary>Prijava korisnika i izdavanje JWT tokena.</summary>
[ApiController]
[Route("api/auth")]
[Produces("application/json")]
[AllowAnonymous]
public sealed class AuthController(LoginService login) : ControllerBase {
    [HttpPost("login")]
    [EndpointSummary("Prijava korisnika")]
    [EndpointDescription("Vraća JWT token za točne podatke. 401 za nepoznatog korisnika i za krivu lozinku, s istom porukom.")]
    [ProducesResponseType<LoginResponse>(StatusCodes.Status200OK)]
    [ProducesResponseType<ProblemDetails>(StatusCodes.Status401Unauthorized)]
    [ProducesResponseType<ValidationProblemDetails>(StatusCodes.Status400BadRequest)]
    public async Task<ActionResult<LoginResponse>> Login(LoginRequest request, CancellationToken cancellationToken) {
        var result = await login.LoginAsync(request.Username, request.Password, cancellationToken);
        if (!result.Success) {
            return Problem(statusCode: 401, title: "Neispravno korisničko ime ili lozinka.");
        }
        return Ok(new LoginResponse(result.Token!));
    }
}