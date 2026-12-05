using System.Net;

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
}