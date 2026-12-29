using Microsoft.AspNetCore.Mvc;
using TunnelWatch.Api.Dtos;
using TunnelWatch.Application.Alarms;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Api.Controllers
{
    [ApiController]
    [Route("api/alarms")]
    [Produces("application/json")]
    public sealed class AlarmsController(IAlarmRepository alarms, AlarmAcknowledgementService acknowledgements) : ControllerBase
    {
        [HttpGet]
        [EndpointSummary("Povijest alarma")]
        [EndpointDescription("Aktivni i riješeni alarmi, od najnovijeg. Svi filteri su neobavezni: uređaj (gatewayId), razina ozbiljnosti (severity: Info, Warning, Critical), stanje (state: Active, Resolved) i razdoblje nastanka (from uključivo, to isključivo, ISO 8601). 400 ako je from nakon to.")]
        [ProducesResponseType<IReadOnlyList<AlarmDto>>(StatusCodes.Status200OK)]
        [ProducesResponseType<ValidationProblemDetails>(StatusCodes.Status400BadRequest)]
        public async Task<ActionResult<IReadOnlyList<AlarmDto>>> GetHistory(
            [FromQuery] string? gatewayId,
            [FromQuery] AlarmSeverity? severity,
            [FromQuery] AlarmState? state,
            [FromQuery] DateTimeOffset? from,
            [FromQuery] DateTimeOffset? to,
            CancellationToken cancellationToken)
        {
            if (from is not null && to is not null && from > to)
            {
                ModelState.AddModelError(nameof(from), "Početak razdoblja mora biti prije kraja.");
                return ValidationProblem(ModelState);
            }

            var filter = new AlarmHistoryFilter(gatewayId, severity, state, from, to);
            var history = await alarms.GetHistoryAsync(filter, cancellationToken);

            return Ok(history.Select(ToDto).ToList());
        }

        [HttpGet("active")]
        [EndpointSummary("Aktivni alarmi")]
        [EndpointDescription("Vraća listu svih aktivnih alarma, sortiranu po datumu i vremenu podizanja alarma (od najnovijeg ka najstarijem).")]
        [ProducesResponseType<IReadOnlyList<AlarmDto>>(StatusCodes.Status200OK)]
        public async Task<ActionResult<IReadOnlyList<AlarmDto>>> GetActive(CancellationToken cancellationToken)
        {
            var active = await alarms.GetActiveAsync(cancellationToken);
            return Ok(active.Select(ToDto).ToList());
        }

        [HttpPost("{id:int}/acknowledge")]
        [EndpointSummary("Potvrda alarma")]
        [EndpointDescription("Označava aktivni alarm kao potvrđen i sprema prijavljenog korisnika i vrijeme poslužitelja. 404 ako alarm ne postoji, 409 ako je alarm riješen ili već potvrđen.")]
        [ProducesResponseType<AlarmDto>(StatusCodes.Status200OK)]
        [ProducesResponseType<ProblemDetails>(StatusCodes.Status404NotFound)]
        [ProducesResponseType<ProblemDetails>(StatusCodes.Status409Conflict)]
        public async Task<ActionResult<AlarmDto>> Acknowledge(int id, CancellationToken cancellationToken)
        {
            var username = User.Identity?.Name;
            if (string.IsNullOrWhiteSpace(username))
            {
                return Unauthorized();
            }

            var result = await acknowledgements.AcknowledgeAsync(id, username, cancellationToken);

            return result.Outcome switch
            {
                AcknowledgeOutcome.Acknowledged => Ok(ToDto(result.Alarm!)),
                AcknowledgeOutcome.NotFound => Problem(title: "Alarm ne postoji", detail: $"Alarm s ID-om {id} ne postoji.", statusCode: StatusCodes.Status404NotFound),
                AcknowledgeOutcome.NotActive => Problem(title: "Alarm nije aktivan", detail: $"Alarm {id} je riješen i ne može se potvrditi.", statusCode: StatusCodes.Status409Conflict),
                AcknowledgeOutcome.AlreadyAcknowledged => Problem(title: "Alarm je već potvrđen", detail: $"Alarm {id} je već potvrdio korisnik {result.Alarm!.AcknowledgedBy}.", statusCode: StatusCodes.Status409Conflict),
                _ => throw new InvalidOperationException($"Nepoznat ishod potvrde: {result.Outcome}."),
            };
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
                a.IsSimulated,
                a.AcknowledgedBy,
                a.AcknowledgedAt
            );
    }
}
