---
title: CRecipeImpl
---

## What is CRecipeImpl

`CRecipeImpl` is the standard implementation class for the `CRecipe` interface.
It can be used to create both shaped and shapeless recipes.
Since it is defined as an `open class`, you can also extend it to create recipes with custom fields.

---

## Constructor

```kotlin
open class CRecipeImpl @JvmOverloads constructor(
    override val name: String,
    override val items: Map<CoordinateComponent, CMatter>,
    override val type: CRecipe.Type,
    override val predicates: List<CRecipePredicate>? = null,
    override val results: List<ResultSupplier>? = null,
) : CRecipe
```

| Parameter | Default | Description |
|-----------|---------|-------------|
| `name` | — | Identifier name for the recipe |
| `items` | — | Mapping of coordinates to item conditions |
| `type` | — | `CRecipe.Type.SHAPED` or `CRecipe.Type.SHAPELESS` |
| `predicates` | `null` | Additional validation logic applied to the whole recipe |
| `results` | `null` | List of `ResultSupplier` instances that produce the output |

---

## Factory Method: `shapeless()`

A factory method for concisely creating shapeless recipes.
Pass a list of `CMatter` instances to `items` and coordinates will be assigned automatically.
Internally calls `validate()` for validation and returns `null` if it fails. Pass an `explainer` to find out why.
An `IllegalArgumentException` is thrown if the size of `items` is out of range.

```kotlin
@JvmStatic
fun shapeless(
    name: String,
    items: List<CMatter>,
    predicates: List<CRecipePredicate>? = null,
    results: List<ResultSupplier>? = null,
    explainer: Explainer? = null,
): CRecipeImpl?
```

The size of `items` must be between 1 and 36 (inclusive).

```kotlin
val stone = CMatterImpl.of(Material.STONE)
val result = ResultSupplier.timesSingle(ItemStack.of(Material.GRAVEL))

// A shapeless recipe requiring 4 stone
val recipe = CRecipeImpl.shapeless(
    name = "stone-to-gravel",
    items = List(4) { stone },
    results = listOf(result)
)
```

---

## Usage Examples

### Shaped Recipe

```kotlin
val stone = CMatterImpl.of(Material.STONE)
val result = ResultSupplier.timesSingle(ItemStack.of(Material.CHISELED_STONE_BRICKS))

// A recipe that arranges stone in a 2x2 square
val shaped = CRecipeImpl(
    name = "chiseled-stone-bricks",
    items = CoordinateComponent.squareFill(2).associateWith { stone },
    results = listOf(result),
    type = CRecipe.Type.SHAPED
)
```

### Shapeless Recipe

```kotlin
val apple = CMatterImpl.of(Material.APPLE)
val result = ResultSupplier.single(ItemStack.of(Material.ENCHANTED_GOLDEN_APPLE))

// A recipe requiring 8 apples in any arrangement
val shapeless = CRecipeImpl.shapeless(
    name = "apple-to-notch-apple",
    items = List(8) { apple },
    results = listOf(result)
)
```

### Shaped Recipe Using String Layout

`CoordinateComponent.recipeMapFromStringList()` lets you declare the recipe grid as a list of comma-separated strings, which is often easier to read than specifying each coordinate manually.

```kotlin
val gold = CMatterImpl.of(Material.GOLD_BLOCK)
val apple = CMatterImpl.of(Material.APPLE)
val result = ResultSupplier.timesSingle(ItemStack.of(Material.ENCHANTED_GOLDEN_APPLE))

// g → gold block, a → apple, _ → empty slot (skipped)
val items = CoordinateComponent.recipeMapFromStringList(
    lines = listOf(
        "g,g,g",
        "g,a,g",
        "g,g,g"
    ),
    map = mapOf("g" to gold, "a" to apple)
)

val recipe = CRecipeImpl(
    name = "golden-apple",
    items = items,
    type = CRecipe.Type.SHAPED,
    results = listOf(result)
)
```

Alternatively, `CoordinateComponent.mapToRecipeMap()` takes the inverse form — mapping each `CMatter` to the set of coordinates it occupies:

```kotlin
val items = CoordinateComponent.mapToRecipeMap(
    mapOf(
        gold to setOf(
            CoordinateComponent(0, 0), CoordinateComponent(1, 0), CoordinateComponent(2, 0),
            CoordinateComponent(0, 1),                            CoordinateComponent(2, 1),
            CoordinateComponent(0, 2), CoordinateComponent(1, 2), CoordinateComponent(2, 2)
        ),
        apple to setOf(CoordinateComponent(1, 1))
    )
)
```

---

### Using predicates for Restrictions

```kotlin
val diamond = CMatterImpl.of(Material.DIAMOND)
val result = ResultSupplier.single(ItemStack.of(Material.NETHER_STAR))

// A recipe that can only be crafted by OP players
val opRecipe = CRecipeImpl(
    name = "op-only-star",
    items = CoordinateComponent.squareFill(3).associateWith { diamond },
    type = CRecipe.Type.SHAPED,
    results = listOf(result),
    predicates = listOf(CRecipePredicate { ctx ->
        ctx.player?.isOp ?: false
    })
)
```

### Extending with Custom Fields

```kotlin
// An example of adding category information to a recipe
open class CategorizedRecipe(
    name: String,
    items: Map<CoordinateComponent, CMatter>,
    type: CRecipe.Type,
    val category: String,
    predicates: List<CRecipePredicate>? = null,
    results: List<ResultSupplier>? = null,
) : CRecipeImpl(name, items, type, predicates, results)
```

---

## Validation

You can check whether a recipe is in a registrable state using `CRecipeImpl.validate()`.
`CustomCrafterAPI.registerRecipe()` calls this method internally, and returns `ValidationResult.Invalid` without registering if validation fails.

```kotlin
val recipe = CRecipeImpl(/* ... */)
val validation: ValidationResult = recipe.validate()
if (!validation.isValid) {
    validation.reasons.forEach { println("Recipe is invalid: ${it.message}") }
    return
}
CustomCrafterAPI.registerRecipe(listOf(recipe))
```
