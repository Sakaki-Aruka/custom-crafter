# Changelog

# 5.5.0

## ⚠️ Breaking Changes

* The recipe name restriction in `CustomCrafterAPI.registerRecipe` has been removed; recipes sharing the same name can now always be registered. If you need to avoid duplicate names, use `CustomCrafterAPI.getRegisteredRecipeNames()` to check them before registering.
* `CustomCrafterAPI.getBaseBlock()`, `setBaseBlock()`, `DEFAULT_BASE_BLOCK`, and `CustomCrafterAPIPropertiesChangeEvent.PropertyKey.BASE_BLOCK` have been removed. Use `getBaseBlockChecker()`, `setBaseBlockChecker()`, `DEFAULT_BASE_BLOCK_CHECKER`, and `PropertyKey.BASE_BLOCK_CHECKER` instead. 
* The `/cc get base-block` command has been removed. 
* `CustomCrafterAPI.getRegisteredRecipeFromPlugin()` has been removed. Registered recipes no longer remember which plugin registered them.
* `CustomCrafterAPI.registerRecipe()` no longer takes a `plugin`: `registerRecipe(recipes, calledAsync = false)`.
* `RegisterCustomRecipeEvent.registererMeta()` and the `registeredBy` constructor parameter have been removed.
* `CustomCrafterAPI.unregisterRecipe()` no longer takes a `plugin`, and `name` is now required: `unregisterRecipe(name, calledAsync = false)`. It removes every recipe with that name, **including those registered by other plugins**. Use `unregisterAllRecipes()` to remove all recipes.
* `CMatter.isValidMatter()` and `CRecipe.isValidRecipe()` have been renamed to `validate()` and now return `ValidationResult` instead of throwing. Custom implementations must override `validate()`, and callers must check the returned value.
* `GroupRecipe.Context.isValidGroups()` and `ShapelessGroupRecipe.isValidGroups()` have been renamed to `validateGroups()` and now return `ValidationResult` instead of throwing.
* `CraftUIDesigner.Baked.isValid()` and `AllCandidateUIDesigner.Baked.isValid()` have been renamed to `validate()` and now return `ValidationResult` instead of throwing.
* `CustomCrafterAPI.registerRecipe()` now returns `ValidationResult` instead of throwing `IllegalStateException`. Nothing is registered when the result is invalid. An empty list is now reported as invalid. **Callers must check the returned value**: existing code that ignores it still compiles, but a failed registration now goes unnoticed. Call `registerRecipe(...).throwIfInvalid()` to throw `IllegalStateException` on failure (including for an empty list).
* `CustomCrafterAPI.setCraftUIDesigner()` and `setAllCandidateUIDesigner()` now return `ValidationResult` instead of throwing `IllegalArgumentException` / `IllegalStateException`. The designer is not changed when the result is invalid.
* Opening the crafting UI with a `CraftUIDesigner` that bakes to an invalid layout for that player now throws `IllegalArgumentException` instead of `IllegalStateException`.
* `CRecipeImpl.shapeless()` now returns `null` instead of throwing when the built recipe is invalid, and accepts an optional `Explainer` that receives the reasons.

## ✨ New Features and Enhancements

* **[New Feature]** Added `ValidationResult`, returned by the `validate()` family. Java can create one with `ValidationResult.valid()` / `invalid(...)` / `of(...)`, and read one with `messages()`, `ifInvalid(...)` and `throwIfInvalid()`.
* **[New Feature]** Added `Explainer.write(Log)`, which records an already created `Log`, and the factories `Explainer.Log.warn(...)` / `info(...)` / `debug(...)`.
* **[New Feature]** Added `Explainer.clear()`, which removes every recorded line so that an instance can be reused.
* **[New Feature]** Added `BaseBlockChecker` (`getBaseBlockChecker()`, `setBaseBlockChecker()`, `DEFAULT_BASE_BLOCK_CHECKER`, `PropertyKey.BASE_BLOCK_CHECKER`): a `BiFunction<UUID, Set<Block>, Boolean>` that receives the clicking player's UUID and the blocks beneath the crafting table and decides whether the Custom Craft UI opens.

# 5.4.0

## ⚠️ Breaking Changes

* `CMatter.isValidMatter()`, `CRecipe.isValidRecipe()`, `CraftUIDesigner.Baked.isValid()`, and `AllCandidateUIDesigner.Baked.isValid()` no longer return `Result<Unit>`; they now throw `IllegalStateException` directly on failure and return nothing on success.
* `CMatter.firstFailedPredicate()` and `CRecipe.firstFailedRecipePredicate()` now return `kotlin.Pair<Int, CMatterPredicate>` / `kotlin.Pair<Int, CRecipePredicate>` instead of `IndexedValue`.
* `AllCandidateUIDesigner.Baked.ungeneratedIconPlaceholderItem` changed from the Kotlin function type `(CRecipe) -> ItemStack` to `java.util.function.Function<CRecipe, ItemStack>`.
* `Explainer`'s constructor parameter order changed from `(name, verbosity)` to `(verbosity, name)`, since controlling the log level without naming the instance is the more common use case.

## ✨ New Features and Enhancements

* **[Enhancement]** Improved Java interoperability across the public API by replacing Kotlin-only return types (`Result`, `IndexedValue`) and lambda parameter types with plain exceptions and `java.util.function.Function`.

# 5.3.0

## ⚠️ Breaking Changes

* **[Dependency Removal]** Removed the **Choco-solver** dependency; shapeless matching now uses an in-house max-flow solver, so the `org.chocosolver` shaded relocation is gone.
* `CMatter.predicates` changed from `Collection<CMatterPredicate>?` to `List<CMatterPredicate>?`, making predicate order significant.
* `CMatterImpl.defaultMatterPredicates()` now returns `List<CMatterPredicate>` instead of `Set<CMatterPredicate>`.
* `CMatterPredicate.Context` and `CRecipePredicate.Context` gained a trailing `explainer` parameter; Kotlin source compatibility is preserved, but binary compatibility is not.

## ✨ New Features and Enhancements

* **[New Feature]** Added `Explainer`: an opt-in, thread-safe diagnostic recorder that reports why each recipe did or did not match during a search.
* **[New Feature]** Added `MatchGroup` and `CRecipe.matchGroups()`, generalising shapeless matching from "every slot is mandatory" into a min/max bounded assignment.
* **[New Feature]** Added `ShapelessGroupRecipe`: the shapeless counterpart of `GroupRecipe`, needing no `Material.AIR` placeholder to express an optional slot.
* **[New Feature]** Added the `CMatterPredicates` and `CRecipePredicates` utility objects, providing the `and`, `or`, `allOf`, and `nOf` combinators.
* **[New Feature]** Added `named()` and a `name()` default method on both predicate interfaces, so a predicate is reported by name instead of by index (combinators compose names automatically).
* **[Enhancement]** `CMatterPredicate.Context` and `CRecipePredicate.Context` now expose an `explainer` field, letting a predicate record why it rejected an input.
* **[Enhancement]** Added `CMatter.firstFailedPredicate()` and `CRecipe.firstFailedRecipePredicate()`, returning the first rejecting predicate instead of only whether one rejected.
* **[Enhancement]** `Search.search`, `Search.asyncSearch`, `PartialSearch.asyncPartialSearch`, and `VanillaSearch.search` now accept an optional `explainer`.
* **[Documentation]** Added the "Advanced Debugging for Recipe Search" page (EN / JA) and documented the `Predicates` utilities and predicate naming on the `CRecipePredicate` page.


# 5.2.1

## ✨ New Features and Enhancements

* **[Enhancement]** Added Javadoc so that Java users can browse API details in a familiar documentation format.
* **[Enhancement]** Several functions can now be called from Java in a more intuitive way.

# 5.2.0

## ⚠️ Breaking Changes

* The method for resetting `CustomCrafterAPI` properties to their default values has changed.
* `hasFullCompatibility()` has been deprecated. Use `MAJOR_VERSION`, `MINOR_VERSION`, `PATCH_VERSION`, and `VERSION_TYPE` instead.
* Several utility functions have been made private or relocated.
* Passing a plugin instance when registering recipes is now recommended.
* Several events are now non-cancellable.

## ✨ New Features and Enhancements

* **[New Feature]** Added `AllCandidateUIDesigner`: the AllCandidateUI appearance can now be customized.
* **[New Feature]** Added `NameStrictLevel`: recipe registration can now be restricted to prevent duplicate names.
* **[Enhancement]** Version information is now more accessible via `MAJOR_VERSION`, `MINOR_VERSION`, `PATCH_VERSION`, and `VERSION_TYPE`.
* **[Enhancement]** Recipe registration and deregistration APIs have been improved; recipes can now be filtered by registering plugin.
* **[Enhancement]** Added default implementations to `CraftUIDesigner`, reducing boilerplate for partial customization.

# 5.1.0

## ⚠️ Breaking Changes

* **[Package Rename]** Several packages have been significantly renamed and reorganized. Projects that reference specific package paths will require import updates.

## ✨ New Features and Enhancements

* **[New Feature]** Added `AdjacentRecipe`: a recipe that requires input items to be placed adjacent to one another — a weakly shape-constrained recipe type.
* **[Enhancement]** Simplified constructors for several classes to reduce boilerplate in common use cases.

## 🛠 Fix

* Fixed an issue where item replacement after a craft did not work correctly when a customized crafting UI layout was applied.
* Fixed a critical bug in shapeless recipe matching where a recipe slot with no valid candidates was silently skipped instead of causing the match to fail. This allowed invalid ingredient combinations to incorrectly succeed and prevented some inputs from being consumed.

# 5.0.21

## ✨ New Features and Enhancements
* **[New Feature]** Added `ReplaceableResultSupplier` interface: writes items back into crafting UI slots after a craft, enabling ingredient transformation (e.g. returning a modified tool) and byproduct placement patterns.
* **[New Feature]** Added `ResultSupplier.Context.CallMode` enum (`CRAFT` / `ICON`): allows `supply()` implementations to distinguish a real craft from an icon-generation call (e.g. in the AllCandidateUI display), replacing the old `isMultipleDisplayCall` field.
* **[New Feature]** Added `CraftInputInterruptEvent`: fired when a player interacts with input slots or closes the CraftUI while a craft process is in progress.
* **[New Feature]** Added `PreventDoubleCraftEvent`: fired when a player attempts to start a new craft while one is already running.
* **[Enhancement]** Added `PartialSearch` API: asynchronous partial recipe match search for crafting hints and autocomplete suggestions. Supports both shaped and shapeless recipes.
* **[New Feature]** Added `CVanillaRecipe.fromTransmute()`: converts a vanilla `TransmuteRecipe` into a `CVanillaRecipe`, enabling transmute recipes to be used with `PartialSearch` and other CustomCrafter features. Each ingredient's `RecipeChoice` is converted to a `CMatterPredicate` via `RecipeChoice.test()`, so NBT and exact-item constraints are preserved.

## 🛠 Fix
* Fixed a race condition in `ONLY_FIRST` search mode that could return an empty result even when a matching recipe existed.
* Fixed `isAsync()` returning an inverted value in `CMatterPredicate.Context` and `CRecipePredicate.Context`.
* `CompletableFuture` tasks now consistently run on virtual threads.

# 5.0.20-p1

## 🛠 Fix
* Fixed FoliaLib scheduler tasks not awaiting `CompletableFuture` completion (added `.get()` calls in `AllCandidateUI` and `CraftUI`)

# 5.0.20

## ✨ New Features and Enhancements
* **[Enhancement]** Async interruption support
* **[Enhancement]** Faster rendering in AllCandidateUI

# 5.0.19

## ✨ New Features and Enhancements
* **[Enhancement]** Search speed for shapeless recipes is now faster.

## 🛠 Fix
* Event internal fix

# 5.0.18

## ✨ New Features and Enhancements

* **[Enhancement]** MCKotlin-Paper is no longer required to run CustomCrafterAPI.

# 5.0.17-p2

## 🛠 Fix
* Result item give fix

# 5.0.17-p1

## ✨ New Features and Enhancements
* **[Enhancement]** Add recipe relation map utility functions on `CoordinateComponent`.

## 🛠 Fix
* Page close error fix

# 5.0.17

## ⚠️ Breaking Changes

* Refactored **`*Predicate`** and **`ResultSupplier`** interfaces as functional interfaces (**SAM**) and removed their default implementations. This allows for concise lambda expressions, but existing code relying on the previous inheritance structure will require updates.
* Removed internal utility and container classes, specifically **`CRecipeContainer`** and **`InventoryUtil`**. Logic depending on these classes must be migrated to the new API structure.
* The recipe evaluation system has been overhauled with the introduction of `CRecipePredicate`, which may require adjustments to how evaluation logic is invoked in your implementation.

---

## ✨ New Features and Enhancements

* **[New Feature]** Added **`CRecipePredicate`**, a new system that allows for comprehensive evaluation across the entire recipe. This enables the implementation of highly flexible and advanced recipe validation logic.
* **[New Feature]** Added support for **asynchronous operations**. This improves server performance by allowing heavy processing tasks to be handled off the main thread.

---

## 🛠 Fix

* Conducted internal cleanup by removing obsolete classes and optimizing interfaces to improve overall maintainability.

# 5.0.16

## ⚠️ Breaking Changes

* The Enums used for configuring `CMatter` and `CRecipe` have been moved from standalone classes to **nested classes** within their respective parent classes. This requires changes to how these Enums are referenced in existing code.
* Several functions within the `CustomCrafterAPI` have been relocated to more appropriate classes based on their role. Users consuming the API should review their function calls and make necessary adjustments.

---

## ✨ New Features and Enhancements

* **[New Feature]** Added a new feature that allows the customization of the recipe arrangement (layout) on the crafting screen. This enables more flexible UI design. (`CraftUIDesigner`)
* **[Enhancement]** Enhanced Java interoperability for static functions and values.
* **[Enhancement]** Users can now initialize several classes.

---

## 🛠 Fix

* We can now return correct answers for several search patterns.

# 5.0.15(-p1)

## ⚠️ Breaking Changes / Important Dependency Change

* The **MCKotlin-Paper** plugin is now **required** to be installed for the library to run, starting from this version.

---

## ✨ New Features and Enhancements

* **[New Feature]** Added a new recipe that allows the use of air items as inputs.
* **[Enhancement]** Subclasses of `CRecipe` can now override the required input item amount used during the recipe search process.
* **[Enhancement]** Several default implementation classes have been made `open` to allow for extension through inheritance.
* **[Other]** Added demonstration plugin code for the `CustomCrafterAPI` to the `demo` module.

# 5.0.14
Delete auto-crafting feature, internal changes.  

## Feature
- [Deleted] Auto-Crafting feature deleted.
## Code
- [Added] `CRecipeImpl` amorphous recipe init wrapper
- [Added] `VanillaSearch` new search function signature
- [Added] To `CustomCrafterAPI#registerRecipe`, recipe validation
- [Added] `CMatter` check function. `CMatter#isValidCMatter`
- [Added] `CRecipe` check function. `CRecipe#isValidCRecipe`
- [Changed] `Search#search` signatures
  - `items: List<ItemStack>` type changed to `Array<ItemStack>`
  - `inventory: Inventory` changed to `view: CraftView`
- [Deleted] Auto-Crafting settings, events, properties and more.

# 5.0.13-1
This version contains one change.
## Code
- [Added] Can control 'Custom Craft UI open ' enable or not.

# 5.0.13
This plugin changed to depend PaperAPI version from 1.21.3 to 1.21.4.
## Feature
- [Added] `cc get registered-recipe-names` command added. (Shows all registered recipe names.) 
## Code
- [Added] Added to set CustomCrafterAPI properties to default value commands.
- [Added] `CustomCrafterAPIPropertiesChangeEvent.PropertyKey#AUTO_CRAFTING_BASE_BLOCK` added.
- [Changed] `ResultSupplier` divided to `ResultSupplier` and `AutoCraftResultSupplier`.
  - [Changed] `ResultSupplier#func` renamed to `ResultSupplier#f`
  - [Changed] `AutoCraftRecipe#autoCraftResults` type changed. 
  - [Changed] `AutoCraftRecipeImpl#autoCraftResults` type changed.
  - [Changed] `ResultSupplier.NormalConfig` changed to `ResultSupplier.Config`
  - [Changed] `ResultSupplier.AutoCraftConfig` changed to `AutoCraftResultSupplier.Config`


# 5.0.12
## Code
- [Changed] `(Normal / AutoCraft)(Predicate / Consumer)` to `CRecipeContainer` and `CAutoCraftRecipeContainer`
- [Changed] `CustomCrafterAPIPropertiesChangeEvent` has come to accept async calls.

# 5.0.11
## Features
- [Added] an automatic crafting function.
- [Added] a command to get and change some of the properties of the CustomCrafterAPI (/cc).
- [Fixed] an issue with the multi-candidate display function.
## Code
- [Changed] some variables of the CustomCrafterAPI to be accessible via getters and setters.

- [Changed] the properties of AutoCraftRecipe.

- [Added] an event that is fired when some of the variables of the CustomCrafterAPI are changed (CustomCrafterAPIPropertiesChangeEvent).

## CI/CD
- [Fixed] Updated to support changes in the PaperMC Download API.

# 5.0.10-1
## Code
- [Fixed] CAssert log option arguments and a function
- [Added] CRecipeContainer.(Normal / AutoCraft)(Consumer / Predicate)
- [Changed] CRecipeContainer.Consumer / Predicate become marker interfaces
- [Deleted] CraftingGUIAccessor
## Document
- [Improved] Rewrite GitHub Wiki pages what are parts of fixed (ResultSupplier, CRecipeContainer and more...)
- [Added] GitHub Wiki pages what are added in 5.0.10*. (AutoCraftRecipe, ...)

## CI/CD
- [CI / Added] Test of Custom Crafter features on GitHub Actions

# 5.0.10
## Feature
- [Added] auto crafting
- [Fixed] vanilla recipe search
## Code
- [Added] An interface for auto crafting recipe feature added. (AutoCraftRecipe)
- [Added] An implementation class of AutoCraftRecipe added. (AutoCraftRecipeImpl)
- [Added] A class what is specified to auto crafting added to ResultSupplier config. (ResultSupplier#AutoCraftConfig)
- [Added] You can make custom implementation interfaces and classes to use ResultSupplier. ((interface) ResultSupplierConfig)
- [Changed] CRecipeContainer#Consumer has been begun an interface.
- [Added] Implementation classes of CRecipeContainer#Consumer added. (NormalConsumer and CraftingGUIAccessor)
- [Changed] ResultSupplier.Config moved to ResultSupplier#NormalConfig.
- [Changed] CAssert has been begun public from internal.
- [Changed] `api.object` to `api.objects`
- [Changed] Some classes what are named `*Impl`, them package moved to `impl` from `api.object`.
- [Changed] `api.processor` package moved to `impl.util`.
- [Changed] Search#search added new argument. (sourceRecipes)
- [Internal] GUI process all changed
- [Internal] DB accessor added
- [Internal] Some utilities removed

# 5.0.9
## Code
- [Added] Standard items used when there are no displayable items in the full candidate display function can now be set and retrieved.
- [Added] Default values have been set for the constructor of the default implementation class of CMatter.
- [Changed] Restrictions have been placed on the Material that can be set for BaseBlock.
- [Changed] ResultSupplier.Config can no longer be initialized by the user.
- [Changed] The recipeType in the CRecipeImpl constructor now comes before optional elements.
## Document
- [Added] GitHub Wiki