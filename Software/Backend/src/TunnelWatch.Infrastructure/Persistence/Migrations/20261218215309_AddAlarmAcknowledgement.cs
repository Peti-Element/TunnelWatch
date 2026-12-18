using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace TunnelWatch.Infrastructure.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddAlarmAcknowledgement : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<DateTimeOffset>(
                name: "acknowledged_at",
                table: "alarms",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "acknowledged_by",
                table: "alarms",
                type: "character varying(100)",
                maxLength: 100,
                nullable: true);

            migrationBuilder.CreateIndex(
                name: "ix_alarms_raised_at",
                table: "alarms",
                column: "raised_at");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropIndex(
                name: "ix_alarms_raised_at",
                table: "alarms");

            migrationBuilder.DropColumn(
                name: "acknowledged_at",
                table: "alarms");

            migrationBuilder.DropColumn(
                name: "acknowledged_by",
                table: "alarms");
        }
    }
}
