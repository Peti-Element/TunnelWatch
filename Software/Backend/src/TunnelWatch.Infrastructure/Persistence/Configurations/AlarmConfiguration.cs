using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using System;
using System.Collections.Generic;
using System.Text;
using TunnelWatch.Domain.Alarms;

namespace TunnelWatch.Infrastructure.Persistence.Configurations
{
    internal sealed class AlarmConfiguration : IEntityTypeConfiguration<Alarm>
    {
        public void Configure(EntityTypeBuilder<Alarm> builder)
        {
            builder.ToTable("alarms");
            builder.HasKey(a => a.Id);
            builder.Property(a => a.Id).HasColumnName("id").UseIdentityAlwaysColumn();
            builder.Property(a => a.RuleId).HasColumnName("rule_id");
            builder.Property(a => a.State).HasColumnName("state").HasConversion<string>().HasMaxLength(20);
            builder.Property(a => a.RaisedAt).HasColumnName("raised_at");
            builder.Property(a => a.ResolvedAt).HasColumnName("resolved_at");
            builder.Property(a => a.GatewayId).HasColumnName("gateway_id").HasMaxLength(100);
            builder.Property(a => a.SignalName).HasColumnName("signal_name").HasMaxLength(200);
            builder.Property(a => a.Value).HasColumnName("value");
            builder.Property(a => a.Unit).HasColumnName("unit").HasMaxLength(50);
            builder.Property(a => a.Severity).HasColumnName("severity").HasConversion<string>().HasMaxLength(20);
            builder.Property(a => a.IsSimulated).HasColumnName("is_simulated");
            builder.Property(a => a.AcknowledgedBy).HasColumnName("acknowledged_by").HasMaxLength(100);
            builder.Property(a => a.AcknowledgedAt).HasColumnName("acknowledged_at");
            builder.Ignore(a => a.IsAcknowledged);
            builder.HasOne<AlarmRule>().WithMany().HasForeignKey(a => a.RuleId).OnDelete(DeleteBehavior.SetNull);
            builder.HasIndex(a => a.RuleId).IsUnique().HasFilter("state = 'Active'").HasDatabaseName("ix_alarms_rule_id_active");
            builder.HasIndex(a => new { a.RuleId, a.ResolvedAt }).HasDatabaseName("ix_alarms_rule_id_resolved_at");
            builder.HasIndex(a => a.RaisedAt).HasDatabaseName("ix_alarms_raised_at");
        }
    }
}
