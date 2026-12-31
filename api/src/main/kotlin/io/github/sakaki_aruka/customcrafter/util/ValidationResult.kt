package io.github.sakaki_aruka.customcrafter.util

import java.util.Collections
import java.util.function.Consumer

/**
 * The outcome of a validation.
 *
 * ```kotlin
 * // (Kotlin)
 * val result: ValidationResult = recipe.validate()
 * if (!result.isValid) {
 *     result.messages().forEach { println(it) }
 * }
 * ```
 *
 * ```java
 * // (Java) Reading a result
 * ValidationResult result = recipe.validate();
 * result.ifInvalid(invalid -> invalid.messages().forEach(logger::warning));
 *
 * // (Java) Returning a result from your own 'validate()'
 * return this.amount > 0
 *         ? ValidationResult.valid()
 *         : ValidationResult.invalid(new IllegalStateException("'amount' must be 1 or more."));
 * ```
 *
 * @since 5.5.0
 */
sealed interface ValidationResult {
    /** `true` when no violation was found. */
    val isValid: Boolean
    /** One entry for each violation found. Empty when [isValid] is `true`. Unmodifiable. */
    val reasons: List<Exception>
    /**
     * Returns the message of each entry in [reasons], in the same order.
     * An empty string is used for a reason without a message.
     *
     * @since 5.5.0
     */
    fun messages(): List<String> = this.reasons.map { it.message.orEmpty() }

    /**
     * Runs [action] only when this result is [Invalid].
     *
     * @param[action] Receives this result
     * @since 5.5.0
     */
    fun ifInvalid(action: Consumer<in Invalid>) {
        if (this is Invalid) {
            action.accept(this)
        }
    }

    /**
     * Does nothing when this result is [Valid], otherwise throws.
     *
     * The message of the thrown exception is all of [messages], one per line,
     * and each entry of [reasons] is attached as a suppressed exception.
     *
     * @throws[IllegalStateException] If this result is [Invalid]
     * @since 5.5.0
     */
    fun throwIfInvalid() {
        if (this.isValid) {
            return
        }
        val exception = IllegalStateException(this.joinedMessages())
        this.reasons.forEach { exception.addSuppressed(it) }
        throw exception
    }

    /**
     * No violation was found.
     *
     * Use [ValidationResult.valid] to get this instance from Java.
     *
     * @since 5.5.0
     */
    data object Valid: ValidationResult {
        override val isValid: Boolean get() = true
        override val reasons: List<Exception> get() = emptyList()
    }

    /**
     * One or more violations were found.
     *
     * @param[reasons] Violations found. Must not be empty. Copied on construction.
     * @throws[IllegalArgumentException] If [reasons] is empty
     * @since 5.5.0
     */
    class Invalid(reasons: List<Exception>): ValidationResult {
        override val isValid: Boolean get() = false
        override val reasons: List<Exception> = Collections.unmodifiableList(reasons.toList())

        init {
            require(this.reasons.isNotEmpty()) { "'reasons' must not be empty." }
        }

        override fun toString(): String = "Invalid(reasons=${this.reasons})"
    }

    companion object {
        /**
         * Returns [Valid].
         *
         * @since 5.5.0
         */
        @JvmStatic
        fun valid(): ValidationResult = Valid

        /**
         * Returns [Invalid] which contains the specified reasons.
         *
         * @param[reason] A violation
         * @param[others] Further violations
         * @since 5.5.0
         */
        @JvmStatic
        fun invalid(reason: Exception, vararg others: Exception): ValidationResult {
            return Invalid(listOf(reason, *others))
        }

        /**
         * Returns [Valid] when [reasons] is empty, otherwise [Invalid].
         *
         * @param[reasons] Violations found by a validation
         * @since 5.5.0
         */
        @JvmStatic
        fun of(reasons: List<Exception>): ValidationResult {
            return if (reasons.isEmpty()) Valid else Invalid(reasons)
        }
    }
}

@JvmSynthetic
internal fun ValidationResult.joinedMessages(): String {
    return this.messages().joinToString(System.lineSeparator())
}
