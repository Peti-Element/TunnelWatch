using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace TunnelWatch.Infrastructure.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddAlarmResolvedAtIndex : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.CreateIndex(
                name: "ix_alarms_rule_id_resolved_at",
                table: "alarms",
                columns: new[] { "rule_id", "resolved_at" });
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropIndex(
                name: "ix_alarms_rule_id_resolved_at",
                table: "alarms");
        }
    }
}
