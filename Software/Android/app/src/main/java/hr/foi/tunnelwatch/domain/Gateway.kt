package hr.foi.tunnelwatch.domain

data class Gateway(
    val id: Long = 0,
    val name: String,
    val address: String,
    val port: Int = GatewayValidator.DEFAULT_PORT,
) {
    /** Naziv nije obavezan; ako je prazan, na popisu se prikazuje adresa. */
    val displayName: String get() = name.ifBlank { address }
}
