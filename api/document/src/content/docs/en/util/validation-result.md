---
title: ValidationResult
---

## What is ValidationResult

`ValidationResult` is a `sealed interface` that represents the outcome of a validation.
The library's validation functions, such as `CRecipe.validate()` and `CustomCrafterAPI.registerRecipe()`, return it.

These functions do not throw when they find an invalid value.
Instead, they return a `ValidationResult` that holds every problem they found.
Callers must check the returned value.

:::caution
If you ignore the returned value, nothing happens even when it is invalid.
For example, `registerRecipe()` registers nothing and just returns `Invalid`.
:::

---

## Types

| Type | Description |
|------|-------------|
| `ValidationResult.Valid` | No problem was found. An `object` (singleton) |
| `ValidationResult.Invalid` | One or more problems were found |

Members common to both:

| Member | Type | Description |
|--------|------|-------------|
| `isValid` | `Boolean` | `true` if no problem was found |
| `reasons` | `List<Exception>` | The problems found, one element each. Empty for `Valid`. Unmodifiable |
| `messages()` | `List<String>` | The `message` of each entry in `reasons`, in the same order. An empty string for an entry without a message |
| `ifInvalid(action)` | `Unit` | Runs `action` only when the result is `Invalid` |
| `throwIfInvalid()` | `Unit` | Throws when the result is `Invalid`. Does nothing for `Valid` |

- A validation does not stop at the first problem, so `reasons` holds every problem found.
- The exceptions are **not thrown**. They are stored as values that describe the reasons, so their stack traces are not useful.
- The `reasons` of an `Invalid` cannot be empty. An empty list causes an `IllegalArgumentException`.

---

## Functions that return a validation result

| Function | What it validates |
|----------|-------------------|
| `CMatter.validate()` | The settings of a `CMatter` (such as `amount`) |
| `CRecipe.validate()` | The settings of a `CRecipe` (`items`, each `CMatter`, and so on) |
| `GroupRecipe.Context.validateGroups()` | Group definitions |
| `ShapelessGroupRecipe.validateGroups()` | Group definitions of the shapeless variant |
| `CraftUIDesigner.Baked.validate()` | The design of the craft screen |
| `AllCandidateUIDesigner.Baked.validate()` | The design of the all-candidates screen |
| `CustomCrafterAPI.registerRecipe()` | Every recipe you try to register. Nothing is registered if even one is invalid |
| `CustomCrafterAPI.setCraftUIDesigner()` | The designer you try to set. Not changed if invalid |
| `CustomCrafterAPI.setAllCandidateUIDesigner()` | The designer you try to set. Not changed if invalid |

---

## Reading a result

### Kotlin

```kotlin
import io.github.sakaki_aruka.customcrafter.util.ValidationResult

val result: ValidationResult = CustomCrafterAPI.registerRecipe(listOf(recipe))
if (!result.isValid) {
    result.messages().forEach { logger.warning(it) }
    return
}
```

You can also branch with `when`.

```kotlin
when (val result: ValidationResult = recipe.validate()) {
    is ValidationResult.Valid -> println("OK")
    is ValidationResult.Invalid -> result.reasons.forEach { println(it) }
}
```

### Java

`ifInvalid()` takes a `Consumer`.

```java
ValidationResult result = CustomCrafterAPI.INSTANCE.registerRecipe(List.of(recipe));
result.ifInvalid(invalid -> invalid.messages().forEach(logger::warning));
```

You can also use a plain condition.

```java
if (!result.isValid()) {
    for (Exception reason : result.getReasons()) {
        logger.warning(reason.getMessage());
    }
}
```

---

## Converting an invalid result to an exception

Use `throwIfInvalid()` when you want to stop on an invalid value, for example in tests or startup checks.

```kotlin
recipe.validate().throwIfInvalid()
```

It throws an `IllegalStateException`.

- The message is every entry of `messages()`, joined by line breaks.
- Each entry of `reasons` is attached to it as a suppressed exception.

---

## Creating a ValidationResult yourself

When you implement `CRecipe` or similar and `override` `validate()`, you return a `ValidationResult` yourself.
The functions in the `companion object` are `@JvmStatic`, so Java can call them directly.

| Function | Description |
|----------|-------------|
| `ValidationResult.valid()` | Returns `Valid` |
| `ValidationResult.invalid(reason, vararg others)` | Returns an `Invalid` with the given reasons |
| `ValidationResult.of(reasons)` | Returns `Valid` if `reasons` is empty, otherwise `Invalid` |

### Kotlin

Collect the problems first and wrap them with `of()`. You then do not need to branch between `Valid` and `Invalid`.

```kotlin
class MyRecipe(/* ... */) : CRecipe {
    override fun validate(): ValidationResult {
        val reasons: MutableList<Exception> = super.validate().reasons.toMutableList()
        if (this.name.isBlank()) {
            reasons.add(IllegalStateException("'name' must not be blank."))
        }
        return ValidationResult.of(reasons)
    }
}
```

### Java

```java
@Override
public ValidationResult validate() {
    return this.amount > 0
            ? ValidationResult.valid()
            : ValidationResult.invalid(new IllegalStateException("'amount' must be 1 or more."));
}
```

:::note
`ValidationResult` is a `sealed interface`.
In Kotlin you cannot add implementations other than `Valid` / `Invalid`.
Use the factory functions above instead of adding your own implementation.
:::
