namespace TunnelWatch.Application.Auth;

public class LoginService {
    private readonly IUserRepository _userRepository;
    private readonly IPasswordHasher _passwordHasher;
    private readonly ITokenService _tokenService;

    public LoginService(IUserRepository userRepository, IPasswordHasher passwordHasher, ITokenService tokenService) {
        _userRepository = userRepository;
        _passwordHasher = passwordHasher;
        _tokenService = tokenService;
    }

    /// <summary>
    /// Prijavljuje korisnika. Za nepoznato ime ili krivu lozinku vraća Success = false bez tokena.
    /// </summary>
    public async Task<LoginResult> LoginAsync(string username, string password, CancellationToken ct) {
        var user = await _userRepository.FindByUsernameAsync(username, ct);
        if (user is null) {
            return new LoginResult(false, null);
        }
        if (!_passwordHasher.VerifyPassword(password, user.PasswordHash)) {
            return new LoginResult(false, null);
        }
        // token još nije implementiran, sljedeći testovi ovo zamjenjuju
        return new LoginResult(false, null);
    }
}