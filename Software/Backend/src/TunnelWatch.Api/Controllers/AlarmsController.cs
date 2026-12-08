using Microsoft.AspNetCore.Mvc;
using TunnelWatch.Api.Dtos;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Api.Controllers
{
    [ApiController]
    [Route("api/alarms")]
    [Produces("application/json")]
    public sealed class AlarmsController(IAlarmRepository alarms) : ControllerBase
    {
        [HttpGet("active")]
        [EndpointSummary("Aktivni alarmi")]
        [EndpointDescription("Vraća listu svih aktivnih alarma, sortiranu po datumu i vremenu podizanja alarma (od najnovijeg ka najstarijem).")]
        [ProducesResponseType<IReadOnlyList<AlarmDto>>(StatusCodes.Status200OK)]
        public async Task<ActionResult<IReadOnlyList<AlarmDto>>> GetActive(CancellationToken cancellationToken)
        {
            var active = await alarms.GetActiveAsync(cancellationToken);
            return Ok(active.Select(ToDto).ToList());
        }

        private static AlarmDto ToDto(Alarm a) =>
            new AlarmDto(
                a.Id,
                a.RuleId,
                a.GatewayId,
                a.SignalName,
                a.Value,
                a.Unit,
                a.Severity,
                a.RaisedAt,
                a.ResolvedAt,
                a.State,
                a.IsSimulated
            );
    }
}
