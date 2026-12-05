using Microsoft.Extensions.Logging;
using System;
using System.Collections.Generic;
using System.Diagnostics.CodeAnalysis;
using System.Text;
using TunnelWatch.Domain.Alarms;
using TunnelWatch.Domain.Signals;

namespace TunnelWatch.Application.Alarms
{
    public sealed class AlarmEvaluationService(IAlarmRuleRepository rules, IAlarmRepository alarms, AlarmConditionTracker tracker, SimulatedGatewayDetector simulatedGateway, ILogger<AlarmEvaluationService> logger)
    {
        public async Task EvaluateAsync(IReadOnlyList<MachineSignal> signals, CancellationToken cancellationToken)
        {
            if(signals.Count == 0)
            {
                return;
            }

            var enabledRules = (await rules.GetAllAsync(cancellationToken)).Where(r => r.Enabled).ToList();
            if(enabledRules.Count == 0)
            {
                return;
            }

            foreach(var signal in signals.OrderBy(s => s.Timestamp))
            {
                foreach (var rule in enabledRules.Where(r => r.GatewayId == signal.GatewayId && r.SignalName == signal.Name))
                {
                    await EvaluationRuleAsync(rule, signal, cancellationToken);
                }
            }
        }

        private async Task EvaluationRuleAsync(AlarmRule rule, MachineSignal signal, CancellationToken cancellationToken)
        {
            if(tracker.IsStale(rule.Id, signal.Timestamp))
            {
                return;
            }

            var heldFor = tracker.Observe(rule.Id, rule.IsConditionMet(signal.Value), signal.Timestamp);

            var active = await alarms.FindActiveRuleAsync(rule.Id, cancellationToken);
            if(active != null)
            {
                if(signal.Timestamp >= active.RaisedAt && rule.IsClearedBy(signal.Value))
                {
                    active.Resolve(signal.Timestamp);
                    await alarms.SaveChangesAsync(cancellationToken);
                    logger.LogInformation("Alarm {AlarmId} riješen: {Gateway}/{Signal} = {Value}", active.Id, rule.GatewayId, rule.SignalName, signal.Value);
                }
                return;
            }

            if(heldFor == null || heldFor < TimeSpan.FromSeconds(rule.DurationSeconds))
            {
                return;
            }

            var lastResolvedAt = await alarms.GetLastResolvedAtAsync(rule.Id, cancellationToken);
            if(lastResolvedAt != null && signal.Timestamp - lastResolvedAt.Value < TimeSpan.FromSeconds(rule.RepeatSuppressionSeconds))
            {
                return;
            }

            var alarm = new Alarm(rule.Id, rule.GatewayId, rule.SignalName, signal.Value, rule.Severity, signal.Timestamp, simulatedGateway.IsSimulated(signal.GatewayId));
            await alarms.AddAsync(alarm, cancellationToken);
            logger.LogInformation("Alarm {AlarmId} podignut: {Gateway}/{Signal} = {Value} ({Severity})", alarm.Id, rule.GatewayId, rule.SignalName, signal.Value, rule.Severity);
        }
    }
}
