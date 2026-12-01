package com.example.math

import java.math.BigDecimal

enum class MathErrorType {
    DIVIDE_BY_ZERO,
    DOMAIN_ERROR,
    OVERFLOW,
    SYNTAX_ERROR
}

enum class DomainErrorDetail {
    GENERIC,
    INVERSE_TRIG_RANGE,
    LOG_NON_POSITIVE,
    LOG_INVALID_BASE,
    NEGATIVE_FACTORIAL,
    NEGATIVE_ROOT,
    ZERO_ROOT,
    TAN_UNDEFINED,
    ACOSH_RANGE,
    ATANH_RANGE,
    COMBINATORICS_DOMAIN
}

sealed interface EvaluationResult {
    data object Empty : EvaluationResult
    data object Incomplete : EvaluationResult
    data class Success(
        val value: BigDecimal,
        val displayFormatted: String,
        val copyFormatted: String,
        val expressionReady: String
    ) : EvaluationResult
    data class Error(
        val type: MathErrorType,
        val domainDetail: DomainErrorDetail? = null
    ) : EvaluationResult
}
