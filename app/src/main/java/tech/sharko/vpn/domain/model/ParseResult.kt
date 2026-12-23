package tech.sharko.vpn.domain.model

enum class ParseFailure {
    EMPTY,
    UNSUPPORTED_SCHEME,
    MALFORMED,
    MISSING_HOST,
    MISSING_PORT,
    MISSING_CREDENTIALS
}

sealed interface ParseResult {
    data class Success(val profile: ServerProfile) : ParseResult

    data class Failure(val reason: ParseFailure, val detail: String) : ParseResult {
        val code: String
            get() = when (reason) {
                ParseFailure.EMPTY -> "EMPTY_LINK"
                ParseFailure.UNSUPPORTED_SCHEME -> "UNSUPPORTED_SCHEME"
                ParseFailure.MALFORMED -> "MALFORMED_LINK"
                ParseFailure.MISSING_HOST -> "MISSING_HOST"
                ParseFailure.MISSING_PORT -> "INVALID_PORT"
                ParseFailure.MISSING_CREDENTIALS -> "MISSING_CREDENTIALS"
            }
    }
}
