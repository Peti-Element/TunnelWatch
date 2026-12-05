using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;
using TunnelWatch.Infrastructure.Mqtt;

namespace TunnelWatch.Api.Tests;

/// <summary>
/// Diže pravi Program.cs u memoriji, bez mrežnog porta.
/// Konfiguraciju mu moram dati jer ValidateOnStart() odbija start bez sekcija Jwt i Mqtt,
/// a one u repou postoje samo u appsettings.Development.json i user-secrets.
/// </summary>
public sealed class TestApiFactory : WebApplicationFactory<Program> {
    public const string Issuer = "TunnelWatch";
    public const string Audience = "TunnelWatch";

    public const string SigningKey = "test-key-samo-za-integracijske-testove";

    protected override void ConfigureWebHost(IWebHostBuilder builder) {
        // Da ne ovisi o tome što okolina slučajno postavi
        // Production preskače blok s MigrateAsync i seedom, pa test ne traži Postgres.
        builder.UseEnvironment(Environments.Production);

        builder.ConfigureAppConfiguration((_, config) =>
            config.AddInMemoryCollection(new Dictionary<string, string?> {
                ["Jwt:Issuer"] = Issuer,
                ["Jwt:Audience"] = Audience,
                ["Jwt:Key"] = SigningKey,
                ["Jwt:ExpiryDays"] = "7",
                ["Mqtt:Host"] = "localhost",
                ["Mqtt:Port"] = "1883",
                ["Mqtt:TopicFilter"] = "+/+/+",
            }));

        builder.ConfigureServices(services => {
            // Inace se u svakom testu u pozadini vrti petlja koja pokušava na broker.
            foreach (var hosted in services
                         .Where(d => d.ServiceType == typeof(IHostedService)
                                  && d.ImplementationType == typeof(MqttSubscriptionService))
                         .ToList()) {
                services.Remove(hosted);
            }
        });
    }
}