package tech.sharko.vpn.domain.model

data class ImportReport(
    val imported: List<ServerProfile> = emptyList(),
    val failures: List<ParseResult.Failure> = emptyList()
) {
    val isEmpty: Boolean get() = imported.isEmpty() && failures.isEmpty()
}
