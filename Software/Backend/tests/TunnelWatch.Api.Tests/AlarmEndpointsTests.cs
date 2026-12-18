using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.DependencyInjection.Extensions;
using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Application.Auth;
using TunnelWatch.Domain.Alarms;
using TunnelWatch.Domain.Users;

namespace TunnelWatch.Api.Tests
{
    public sealed class AlarmEndpointsTests(TestApiFactory factory) : IClassFixture<TestApiFactory>
    {
        private readonly FakeAlarmRepository alarms = new();

        [Fact]
        public async Task History_WithoutToken_Returns401()
        {
            var client = factory.CreateClient();

            var response = await client.GetAsync("/api/alarms");

            Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
        }

        [Fact]
        public async Task Acknowledge_WithoutToken_Returns401()
        {
            var client = factory.CreateClient();

            var response = await client.PostAsync("/api/alarms/1/acknowledge", null);

            Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
        }

        [Fact]
        public async Task History_PassesFiltersToRepository()
        {
            var client = AuthenticatedClient();

            var response = await client.GetAsync(
                "/api/alarms?gatewayId=tdce-sim&severity=Critical&state=Resolved&from=2026-12-01T00:00:00Z&to=2026-12-31T00:00:00Z");

            Assert.Equal(HttpStatusCode.OK, response.StatusCode);
            Assert.Equal(
                new AlarmHistoryFilter("tdce-sim", AlarmSeverity.Critical, AlarmState.Resolved,
                    new DateTimeOffset(2026, 12, 1, 0, 0, 0, TimeSpan.Zero),
                    new DateTimeOffset(2026, 12, 31, 0, 0, 0, TimeSpan.Zero)),
                alarms.LastFilter);
        }

        [Fact]
        public async Task History_FromAfterTo_Returns400()
        {
            var client = AuthenticatedClient();

            var response = await client.GetAsync("/api/alarms?from=2026-12-31T00:00:00Z&to=2026-12-01T00:00:00Z");

            Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
        }

        [Fact]
        public async Task Acknowledge_ActiveAlarm_ReturnsAlarmWithLoggedInUser()
        {
            var client = AuthenticatedClient();

            var response = await client.PostAsync("/api/alarms/1/acknowledge", null);

            Assert.Equal(HttpStatusCode.OK, response.StatusCode);
            var body = await response.Content.ReadFromJsonAsync<AcknowledgedAlarm>();
            Assert.Equal("admin", body!.AcknowledgedBy);
            Assert.NotNull(body.AcknowledgedAt);
        }

        [Fact]
        public async Task Acknowledge_Twice_Returns409()
        {
            var client = AuthenticatedClient();
            await client.PostAsync("/api/alarms/1/acknowledge", null);

            var response = await client.PostAsync("/api/alarms/1/acknowledge", null);

            Assert.Equal(HttpStatusCode.Conflict, response.StatusCode);
        }

        [Fact]
        public async Task Acknowledge_UnknownAlarm_Returns404()
        {
            var client = AuthenticatedClient();

            var response = await client.PostAsync("/api/alarms/99/acknowledge", null);

            Assert.Equal(HttpStatusCode.NotFound, response.StatusCode);
        }

        private sealed record AcknowledgedAlarm(string? AcknowledgedBy, DateTimeOffset? AcknowledgedAt);

        private HttpClient AuthenticatedClient()
        {
            var app = factory.WithWebHostBuilder(builder => builder.ConfigureServices(services => {
                services.RemoveAll<IAlarmRepository>();
                services.AddSingleton<IAlarmRepository>(alarms);
            }));

            string token;
            using (var scope = app.Services.CreateScope())
            {
                token = scope.ServiceProvider.GetRequiredService<ITokenService>().CreateToken(new User("admin", "hash-nije-vazan"));
            }

            var client = app.CreateClient();
            client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);
            return client;
        }
    }
}
