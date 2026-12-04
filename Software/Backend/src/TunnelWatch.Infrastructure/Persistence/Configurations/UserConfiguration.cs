using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using TunnelWatch.Domain.Users;

namespace TunnelWatch.Infrastructure.Persistence.Configurations; 

/// <summary>
/// Mapiranje korisnika na tablicu "users". Sprema se samo hash lozinke.
/// Korisničko ime je jedinstveno — index je jedino što to stvarno jamči.
/// </summary>
internal sealed class UserConfiguration : IEntityTypeConfiguration<User> {
    public void Configure(EntityTypeBuilder<User> builder) {
        builder.ToTable("users");
        builder.HasKey(u => u.Id);

        builder.Property(u => u.Id)
            .HasColumnName("id")
            .UseIdentityAlwaysColumn();

        builder.Property(u => u.Username)
            .HasColumnName("username")
            .HasMaxLength(100);

        builder.Property(u => u.PasswordHash)
            .HasColumnName("password_hash")
            .HasMaxLength(255);

        builder.HasIndex(u => u.Username).IsUnique();
    }
}