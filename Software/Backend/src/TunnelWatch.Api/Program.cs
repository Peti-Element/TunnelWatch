using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.EntityFrameworkCore;
using Microsoft.IdentityModel.Tokens;
using System.Text;
using System.Text.Json.Serialization;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Application.Auth;
using TunnelWatch.Application.Gateways;
using TunnelWatch.Application.Signals;
using TunnelWatch.Domain.Users;
using TunnelWatch.Infrastructure.Auth;
using TunnelWatch.Infrastructure.Mqtt;
using TunnelWatch.Infrastructure.Persistence;

var builder = WebApplication.CreateBuilder(args);

// Add services to the container.

// MQTT: postavke iz sekcije "Mqtt", parser poruka i pozadinska pretplata na broker.
builder.Services.AddOptions<MqttOptions>()
    .Bind(builder.Configuration.GetSection(MqttOptions.SectionName))
    .Validate(o => !string.IsNullOrWhiteSpace(o.Host) && o.Port > 0 && !string.IsNullOrWhiteSpace(o.TopicFilter), "Sekcija 'Mqtt' mora imati Host, Port i TopicFilter.")
    .ValidateOnStart();
builder.Services.AddSingleton<IMachineMessageParser, MachineMessageParser>();
builder.Services.AddHostedService<MqttSubscriptionService>();

builder.Services.AddDbContext<TunnelWatchDbContext>(options => options.UseNpgsql(builder.Configuration.GetConnectionString("Default")));
builder.Services.AddScoped<IMachineSignalStore, MachineSignalStore>();
builder.Services.AddScoped<IGatewayQueries, GatewayQueries>();
builder.Services.AddScoped<IAlarmRuleRepository, AlarmRuleRepository>();
builder.Services.AddScoped<IAlarmRepository, AlarmRepository>();

// Uređaji čiji ID počinje nekim od ovih prefiksa šalju simulirane podatke, pa su i njihovi alarmi označeni kao simulirani.
var simulatedGatewayPrefixes = builder.Configuration.GetSection("Alarms:SimulatedGatewayPrefixes").Get<string[]>() ?? [];
builder.Services.AddSingleton(new SimulatedGatewayDetector(simulatedGatewayPrefixes));
builder.Services.AddSingleton<AlarmConditionTracker>();
builder.Services.AddScoped<AlarmEvaluationService>();
builder.Services.AddScoped<RuleChangeHandler>();
builder.Services.AddScoped<IUserRepository, UserRepository>();
builder.Services.AddScoped<LoginService>();

// JWT: jedan izvor istine za izdavanje i validaciju. Ključ dolazi iz user-secrets (dev) ili env varijable (prod).
builder.Services.AddOptions<JwtOptions>()
    .Bind(builder.Configuration.GetSection(JwtOptions.SectionName))
    .Validate(o => !string.IsNullOrWhiteSpace(o.Issuer)
                && !string.IsNullOrWhiteSpace(o.Audience)
                && o.ExpiryDays > 0
                && Encoding.UTF8.GetByteCount(o.Key) >= 32,
              "Sekcija 'Jwt' mora imati Issuer, Audience, ExpiryDays > 0 i Key od barem 32 bajta.")
    .ValidateOnStart();

builder.Services.AddSingleton(TimeProvider.System);
builder.Services.AddScoped<IPasswordHasher, PasswordHasher>();
builder.Services.AddScoped<ITokenService, JwtTokenService>();

// Validacija čita iste vrijednosti kao izdavanje. IOptions<T> još ne postoji pa se container gradi u Build().
var jwt = builder.Configuration.GetSection(JwtOptions.SectionName).Get<JwtOptions>()
          ?? throw new InvalidOperationException("Sekcija 'Jwt' ne postoji u konfiguraciji.");

builder.Services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
    .AddJwtBearer(o => {
        // Bez mapiranja zasad
        o.MapInboundClaims = false;
        o.TokenValidationParameters = new TokenValidationParameters {
            ValidateIssuer = true,
            ValidIssuer = jwt.Issuer,
            ValidateAudience = true,
            ValidAudience = jwt.Audience,
            ValidateLifetime = true,
            ValidateIssuerSigningKey = true,
            IssuerSigningKey = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(jwt.Key)),
            NameClaimType = "name"   // da User.Identity.Name radi uz MapInboundClaims = false
        };
    });
builder.Services.AddAuthorization();

// Enumi u JSON-u kao tekst ("Critical", ">"), a ne kao brojevi.
builder.Services.AddControllers().AddJsonOptions(o => o.JsonSerializerOptions.Converters.Add(new JsonStringEnumConverter(allowIntegerValues: false)));
// Iste postavke za OpenAPI dokument, da Swagger prikaže enume kao tekst (">", "Critical").
builder.Services.ConfigureHttpJsonOptions(o => o.SerializerOptions.Converters.Add(new JsonStringEnumConverter(allowIntegerValues: false)));
// Learn more about configuring OpenAPI at https://aka.ms/aspnet/openapi
builder.Services.AddOpenApi();

var app = builder.Build();

// Configure the HTTP request pipeline.
if (app.Environment.IsDevelopment())
{
    using (var scope = app.Services.CreateScope())
    {
        var dbContext = scope.ServiceProvider.GetRequiredService<TunnelWatchDbContext>();
        await dbContext.Database.MigrateAsync();
        var seedPassword = app.Configuration["Seed:AdminPassword"];
        if (!string.IsNullOrWhiteSpace(seedPassword) && !await dbContext.Users.AnyAsync()) {
            var hasher = scope.ServiceProvider.GetRequiredService<IPasswordHasher>();
            dbContext.Users.Add(new User("admin", hasher.HashPassword(seedPassword)));
            await dbContext.SaveChangesAsync();
        }
    }

    app.MapOpenApi();
    app.UseSwaggerUI(o => o.SwaggerEndpoint("/openapi/v1.json", "TunnelWatch API"));
}

app.UseHttpsRedirection();

app.UseAuthentication();
app.UseAuthorization();

app.MapControllers();

await app.RunAsync();
