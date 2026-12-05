using System.Net;
using System.Net.Http.Json;

namespace TunnelWatch.Api.Tests;

public sealed class ProtectedEndpointsTests(TestApiFactory factory) : IClassFixture<TestApiFactory> {
    [Fact]
    public async Task Gateways_WithoutToken_Returns401() {
        var client = factory.CreateClient();

        var response = await client.GetAsync("/api/gateways");

        Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
    }

    [Fact]
    public async Task Rules_WithoutToken_Returns401() {
        var client = factory.CreateClient();

        var response = await client.GetAsync("/api/rules");

        Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
    }

    [Fact]
    public async Task Login_WithoutToken_ReachesTheController() {
        var client = factory.CreateClient();

        // Prazno tijelo padne na [Required] validaciji i vrati 400 prije nego akcija dotakne bazu.
        // Dobijemo li 401, znači da ga je zaustavila autorizacija, a login mora biti otvoren.
        var response = await client.PostAsJsonAsync("/api/auth/login", new { });

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    [Fact]
    public async Task Health_WithoutToken_Returns200() {
        var client = factory.CreateClient();

        var response = await client.GetAsync("/health");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
    }
}