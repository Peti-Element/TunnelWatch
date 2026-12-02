namespace TunnelWatch.Application.Auth;

public class LoginService {
    private readonly IUserRepository _userRepository;

    public LoginService(IUserRepository userRepository) {
        _userRepository = userRepository;
    }

    /// <summary>
    /// Prijavljuje korisnika. Za nepoznato ime ili krivu lozinku vraća Success = false bez tokena.
    /// </summary>
    public async Task<LoginResult> LoginAsync(string username, string password, CancellationToken ct) {
        var user = await _userRepository.FindByUsernameAsync(username, ct);
        if (user is null) {
            return new LoginResult(false, null);
        }

        // lozinka i token još nisu implementirani, sljedeći testovi ovo zamjenjuju
        return new LoginResult(false, null);
    }
}