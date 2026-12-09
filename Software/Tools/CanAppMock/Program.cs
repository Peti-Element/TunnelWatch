using System.Net.WebSockets;
using System.Text;
using System.Text.Json;

var builder = WebApplication.CreateBuilder(args);

builder.WebHost.UseUrls("http://127.0.0.1:8765");

var app = builder.Build();

app.UseWebSockets();

// STVARNI CAN APP API FORMAT
app.MapGet("/api/v1/can/ports", () =>
{
    return Results.Json(new
    {
        ports = new[]
        {
            new
            {
                name = "can0",
                halName = "CAN1",
                enabled = true
            },
            new
            {
                name = "can1",
                halName = "CAN2",
                enabled = true
            }
        }
    });
});

// Privremena kompatibilnost sa starim Android klijentom
app.MapGet("/can/ports", () =>
{
    return new[] { "can0", "can1" };
});

// WEBSOCKET ZA CAN SIGNALE
app.Map("/api/v1/can/{port}/ws", async context =>
{
    if (!context.WebSockets.IsWebSocketRequest)
    {
        context.Response.StatusCode = 400;
        return;
    }

    var port = context.Request.RouteValues["port"]?.ToString();

    if (port != "can0" && port != "can1")
    {
        context.Response.StatusCode = 404;
        return;
    }

    using var socket =
        await context.WebSockets.AcceptWebSocketAsync();

    var counter = 0;

    try
    {
        while (socket.State == WebSocketState.Open)
        {
            var timestamp =
                DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();

            var engineSpeed = 750.0 + (counter % 20) * 25.0;

            var data = new
            {
                type = "parsed",
                port = port,
                timestamp = timestamp,
                messages = new[]
                {
                    new
                    {
                        id = 217056256,
                        category = "known",
                        group = "ELECTRONIC ENGINE CONTROLLER 1",
                        timestamp = timestamp,
                        variables = new[]
                        {
                            new
                            {
                                name = "Drivers's demand engine - percent torque",
                                tag = "drivers_demand_engine_percent_torque",
                                type = "BYTE",
                                value = 9.0,
                                unit = "%"
                            },
                            new
                            {
                                name = "Engine speed",
                                tag = "engine_speed",
                                type = "WORD",
                                value = engineSpeed,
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

            counter++;

            await Task.Delay(
                1000,
                context.RequestAborted
            );
        }
    }
    catch (OperationCanceledException)
    {
        // Klijent je prekinuo vezu.
    }
    catch (WebSocketException)
    {
        // WebSocket veza je prekinuta.
    }
});

// WEBSOCKET ZA STATUS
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
            var data = new
            {
                type = "status",
                timestamp =
                    DateTimeOffset.UtcNow.ToUnixTimeMilliseconds(),
                status = "ok",
                version = "2.0.0"
            };

            var bytes = Encoding.UTF8.GetBytes(
                JsonSerializer.Serialize(data)
            );

            await socket.SendAsync(
                new ArraySegment<byte>(bytes),
                WebSocketMessageType.Text,
                true,
                context.RequestAborted
            );

            await Task.Delay(
                2000,
                context.RequestAborted
            );
        }
    }
    catch (OperationCanceledException)
    {
    }
    catch (WebSocketException)
    {
    }
});

app.Run();
