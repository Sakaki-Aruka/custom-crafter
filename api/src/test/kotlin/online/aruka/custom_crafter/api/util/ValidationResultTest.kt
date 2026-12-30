package online.aruka.custom_crafter.api.util

import io.github.sakaki_aruka.customcrafter.util.ValidationResult
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

internal object ValidationResultTest {

    @Test
    fun ofReturnsValidForEmptyReasonsTest() {
        assertSame(ValidationResult.valid(), ValidationResult.of(emptyList()))
    }

    @Test
    fun invalidRequiresReasonsTest() {
        assertThrows<IllegalArgumentException> { ValidationResult.Invalid(emptyList()) }
    }

    @Test
    fun reasonsAreCopiedAndUnmodifiableTest() {
        val source: MutableList<Exception> = mutableListOf(IllegalStateException("a"), IllegalStateException("b"))
        val result: ValidationResult = ValidationResult.of(source)
        source.clear()

        assertEquals(listOf("a", "b"), result.messages())
        @Suppress("UNCHECKED_CAST")
        assertThrows<UnsupportedOperationException> { (result.reasons as MutableList<Exception>).clear() }
    }

    @Test
    fun ifInvalidRunsOnlyForInvalidTest() {
        val received: MutableList<String> = mutableListOf()

        ValidationResult.valid().ifInvalid { received.addAll(it.messages()) }
        assertTrue(received.isEmpty())

        ValidationResult.invalid(Exception("a")).ifInvalid { received.addAll(it.messages()) }
        assertEquals(listOf("a"), received)
    }

    @Test
    fun throwIfInvalidTest() {
        assertDoesNotThrow { ValidationResult.valid().throwIfInvalid() }

        val first = IllegalStateException("a")
        val second = IllegalArgumentException("b")
        val thrown = assertThrows<IllegalStateException> {
            ValidationResult.invalid(first, second).throwIfInvalid()
        }
        assertEquals("a${System.lineSeparator()}b", thrown.message)
        assertEquals(listOf<Throwable>(first, second), thrown.suppressed.toList())
    }
}
