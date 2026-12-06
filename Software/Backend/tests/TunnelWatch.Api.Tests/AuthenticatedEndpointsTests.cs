using System.Net;
using System.Net.Http.Headers;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.DependencyInjection.Extensions;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Application.Auth;
using TunnelWatch.Domain.Users;

namespace TunnelWatch.Api.Tests;

public sealed class AuthenticatedEndpointsTests(TestApiFactory factory) : IClassFixture<TestApiFactory> {
    [Fact]
    public async Task Rules_WithValidToken_Returns200() {
        var app = WithFakeRules();
        var client = app.CreateClient();
        client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", CreateToken(app));

        var response = await client.GetAsync("/api/rules");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
    }

    [Fact]
    public async Task Rules_WithTamperedToken_Returns401() {
        var app = WithFakeRules();
        var client = app.CreateClient();
        client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", Tamper(CreateToken(app)));

        var response = await client.GetAsync("/api/rules");

        Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
    }

    // Pravila ne dolaze iz baze, pa ni ovaj test ne traži Postgres.
    private WebApplicationFactory<Program> WithFakeRules() =>
        factory.WithWebHostBuilder(builder => builder.ConfigureServices(services => {
            services.RemoveAll<IAlarmRuleRepository>();
            services.AddScoped<IAlarmRuleRepository, FakeAlarmRuleRepository>();
        }));

    // Token izdaje pravi ITokenService, pa ga test potpisuje istim ključem kojim ga app provjerava.
    private static string CreateToken(WebApplicationFactory<Program> app) {
        using var scope = app.Services.CreateScope();
        var tokens = scope.ServiceProvider.GetRequiredService<ITokenService>();

        return tokens.CreateToken(new User("test", "hash-nije-vazan"));
    }

    // Mijenja prvi znak potpisa.
    private static string Tamper(string token) {
        var dot = token.LastIndexOf('.');
        var first = token[dot + 1];

        return string.Concat(token[..(dot + 1)], first == 'A' ? 'B' : 'A', token[(dot + 2)..]);
    }
}