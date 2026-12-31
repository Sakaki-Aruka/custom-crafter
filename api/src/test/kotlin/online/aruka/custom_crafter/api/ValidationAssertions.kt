package online.aruka.custom_crafter.api

import io.github.sakaki_aruka.customcrafter.util.ValidationResult
import org.junit.jupiter.api.Assertions.assertTrue

fun assertValid(result: ValidationResult) {
    assertTrue(result.isValid) { "expected Valid, but was: ${result.reasons.map { it.message }}" }
}

inline fun <reified T : Exception> assertInvalid(result: ValidationResult) {
    assertTrue(!result.isValid) { "expected Invalid, but was Valid" }
    assertTrue(result.reasons.any { it is T }) { "expected ${T::class.simpleName}, but was: ${result.reasons}" }
}
