
using System.Net.WebSockets;
using System.Text;
using System.Text.Json;

var builder = WebApplication.CreateBuilder(args);
builder.WebHost.UseUrls("http://127.0.0.1:8765");

var app = builder.Build();
app.UseWebSockets();

// Testni popis CAN portova
app.MapGet("/can/ports", () =>
    new[] { "can0" }
);

// Simulirani CAN WebSocket
app.Map("/api/v1/can/{port}/ws", async context =>
{
    if (!context.WebSockets.IsWebSocketRequest)
    {
        context.Response.StatusCode = 400;
        return;
    }

    using var socket =
        await context.WebSockets.AcceptWebSocketAsync();

    var counter = 0;

    try
    {
        while (socket.State == WebSocketState.Open)
        {
            // Lokalni testni format temeljen na MQTT uzorcima
            var data = new
            {
                version = 1,
                port = "can0",
                profile = "j1939-default",
                messages = new[]
                {
                    new
                    {
                        id = 217056256,
                        timestamp =
                            DateTimeOffset.UtcNow
                                .ToUnixTimeMilliseconds(),
                        signals = new
                        {
                            engine_speed = new
                            {
                                value = 750 + (counter++ % 20) * 25,
                                unit = "rpm"
                            }
                        }
                    }
                }
            };

            var json = JsonSerializer.Serialize(data);
            var bytes = Encoding.UTF8.GetBytes(json);

            await socket.SendAsync(
                new ArraySegment<byte>(bytes),
                WebSocketMessageType.Text,
                true,
                context.RequestAborted
            );

            await Task.Delay(1000, context.RequestAborted);
        }
    }
    catch (OperationCanceledException) { }
    catch (WebSocketException) { }
});

// Simulirani status uređaja
app.Map("/api/v1/ws/status", async context =>
{
    if (!context.WebSockets.IsWebSocketRequest)
    {
        context.Response.StatusCode = 400;
        return;
    }

    using var socket =
        await context.WebSockets.AcceptWebSocketAsync();

    try
    {
        while (socket.State == WebSocketState.Open)
        {
            var bytes = Encoding.UTF8.GetBytes(
                "{\"status\":\"connected\"}"
            );

            await socket.SendAsync(
                new ArraySegment<byte>(bytes),
                WebSocketMessageType.Text,
                true,
                context.RequestAborted
            );

            await Task.Delay(2000, context.RequestAborted);
        }
    }
    catch (OperationCanceledException) { }
    catch (WebSocketException) { }
});

app.Run();
