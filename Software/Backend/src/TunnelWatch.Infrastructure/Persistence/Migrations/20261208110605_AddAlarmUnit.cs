using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace TunnelWatch.Infrastructure.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddAlarmUnit : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<string>(
                name: "unit",
                table: "alarms",
                type: "character varying(50)",
                maxLength: 50,
                nullable: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropColumn(
                name: "unit",
                table: "alarms");
        }
    }
}
