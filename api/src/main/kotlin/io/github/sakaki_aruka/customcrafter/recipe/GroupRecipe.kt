package io.github.sakaki_aruka.customcrafter.recipe

import io.github.sakaki_aruka.customcrafter.matter.CMatter
import io.github.sakaki_aruka.customcrafter.matter.CMatterPredicate
import io.github.sakaki_aruka.customcrafter.result.ResultSupplier
import io.github.sakaki_aruka.customcrafter.matter.CMatterImpl
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import java.util.UUID
import io.github.sakaki_aruka.customcrafter.util.ValidationResult
import io.github.sakaki_aruka.customcrafter.util.joinedMessages

/**
 * Implementation of [CRecipe].
 *
 * This recipe only provides [CRecipe.Type.SHAPED].
 *
 * This recipe has [groups] what is a list of air-containable matter ([GroupRecipe.Matter]).
 *
 * This recipe has the constraint that "all Context#members to which the key that returns the smallest CoordinateComponent#toIndex value in items belongs cannot have an element in candidate that satisfies Material#isAir."
 *
 * ```
 * items = {
 *     (0, 0): [Material.AIR, Material.STONE],
 *     (0, 1): [Material.COBBLESTONE]
 * }
 *
 * // This is invalid groups. Group1 contains the minimum coordinate what keyed with a CMatter that contains Material.AIR.
 * groups = [Group1{ (0, 0) }, Group2{ (0, 1) }]
 * ```
 *
 * ```
 * // Other invalid pattern
 * items = {
 *     (0, 0): [Material.STONE],
 *     (0, 1): [Material.AIR, Material.COBBLESTONE]
 * }
 *
 * // This is invalid group.
 * groups = [Group1{ (0, 0), (0, 1) }]
 * ```
 *
 * ---
 *
 * [GroupRecipe.recipePredicate] is always appended to [GroupRecipe.predicates] automatically,
 * regardless of whether [predicates] is specified in the constructor.
 *
 * @param[name] Name of this recipe
 * @param[items] Item mapping
 * @param[groups] Air-containable context set. It can be empty.
 * @param[predicates] Additional predicates prepended before [recipePredicate]. Defaults to none.
 *   [recipePredicate] is always included automatically and does not need to be added manually.
 * @param[results] [ResultSupplier] list
 * @see[CRecipe]
 * @see[Matter]
 * @see[Context]
 * @since 5.0.15
 */
open class GroupRecipe @JvmOverloads constructor(
    override val name: String,
    override val items: Map<CoordinateComponent, CMatter>,
    val groups: Set<Context>,
    predicates: List<CRecipePredicate>? = null,
    override val results: List<ResultSupplier>? = null
): CRecipe, UnPartialSearchableRecipe {
    override val predicates: List<CRecipePredicate> = (predicates ?: emptyList()) + recipePredicate
    override val type: CRecipe.Type = CRecipe.Type.SHAPED

    companion object {
        /**
         * Creates a collection of GroupRecipe.Context s, which are grouping settings that can be set in GroupRecipe#groups.
         *
         * [missingGroups] is a collection of already created Context s; any Contexts for coordinates that are not included will be created with default settings and grouped into a single collection.
         *
         * If the resulting set is invalid, throws an exception.
         *
         * @param[items] Coordinate and CMatter mapping
         * @param[missingGroups] Set of GroupRecipe.Context what have already created
         * @throws[IllegalArgumentException] If the resulting set is invalid.
         * @see[GroupRecipe.Context.validateGroups]
         * @return[Set] A GroupRecipe.Context set what can use for GroupRecipe#groups
         * @since 5.0.15
         */
        @JvmStatic
        fun createGroups(
            items: Map<CoordinateComponent, CMatter>,
            missingGroups: Set<Context>
        ): Set<Context> {
            val grouped: Set<CoordinateComponent> = missingGroups.map { it.members }.flatten().toSet()
            val result: MutableSet<Context> = missingGroups.toMutableSet()
            for (c in items.keys - grouped) {
                result.add(Context.default(c))
            }

            val validation: ValidationResult = Context.validateGroups(result, items)
            if (!validation.isValid) {
                throw IllegalArgumentException(validation.joinedMessages())
            }
            return result
        }

        /**
         * GroupRecipe inspection Core
         * @since 5.0.17
         */
        @JvmField
        val recipePredicate = CRecipePredicate { ctx ->
            val recipe: GroupRecipe = ctx.recipe as? GroupRecipe
                ?: return@CRecipePredicate true
            val recipeFirstCoordinate: CoordinateComponent = recipe.items.keys.minBy { it.toIndex() }
            val inputFirstCoordinate: CoordinateComponent = ctx.input.materials.keys.minBy { it.toIndex() }
            val dx: Int = recipeFirstCoordinate.x - inputFirstCoordinate.x
            val dy: Int = recipeFirstCoordinate.y - inputFirstCoordinate.y
            val groupResult: MutableMap<Context, Int> = mutableMapOf()
            for ((c, matter) in recipe.items.entries) {
                val context: Context = recipe.groups.firstOrNull { c in it.members } ?: continue
                val input: ItemStack = ctx.input.materials[CoordinateComponent(c.x - dx, c.y - dy)]
                    ?: ItemStack.empty()
                val s: Int = if (input.type.isAir) 0 else 1
                groupResult[context] = groupResult.getOrDefault(context, 0) + s
            }

            return@CRecipePredicate groupResult.entries.all { (context, amount) -> context.min <= amount }
        }
    }

    /**
     * Context of GroupRecipe
     *
     * Configure minimum amount in crafting and relation of item placements.
     *
     * @param[members] Contained members. A set of coordinate in a recipe.
     * @param[min] The minimum number of members that must be present when crafting. It MUST be >= 0.
     * @param[name] Name of this context
     * @since 5.0.15
     */
    class Context internal constructor(
        val members: Set<CoordinateComponent>,
        val min: Int,
        val name: String = UUID.randomUUID().toString()
    ) {
        companion object {

            /**
             * Creates a Context with validations.
             *
             * ```Kotlin
             * // Example
             * val items = mapOf(
             *     CoordinateComponent(0, 0) to CMatterImpl.of(Material.STONE)
             * )
             *
             * val context = GroupRecipe.Context.of(
             *     members = items.keys,
             *     min = 1
             * )
             * // Context:
             * //   members: CoordinateComponent(0, 0)
             * //   min: 1
             * //   name: <Random UUID>
             * ```
             *
             * @param[members] Contained members. A set of coordinate in a recipe.
             * @param[min] Minimum amount of item placements
             * @param[name] Name of this context. Default value is a random UUID
             * @throws[IllegalArgumentException] If [members] is empty or [min] is lesser than 0
             * @return[GroupRecipe.Context] GroupRecipe.Context
             * @since 5.0.15
             */
            @JvmStatic
            @JvmOverloads
            fun of(
                members: Set<CoordinateComponent>,
                min: Int,
                name: String = UUID.randomUUID().toString()
            ): Context {
                if (members.isEmpty()) {
                    throw IllegalArgumentException("'members' must not be empty.")
                } else if (min < 0) {
                    throw IllegalArgumentException("'min' must be zero or positive number.")
                }
                return Context(members, min, name)
            }

            /**
             * Create default Context with specified coordinate.
             *
             * ```Kotlin
             * val context = GroupRecipe.Context.default(CoordinateComponent(0, 0))
             * // Context
             * //   members: CoordinateComponent(0, 0)
             * //   min: 1
             * //   name: <Random UUID>
             * ```
             *
             * @param[coordinate] A coordinate in a recipe
             * @return[GroupRecipe.Context] Context
             * @since 5.0.15
             */
            @JvmStatic
            fun default(
                coordinate: CoordinateComponent
            ): Context {
                return Context(
                    min = 1,
                    members = setOf(coordinate),
                    name = "DefaultContext: RandomId-${UUID.randomUUID().toString().take(5)}"
                )
            }

            /**
             * Validates the specified context set against the items mapping.
             *
             * @param[groups] Set of [GroupRecipe.Context]
             * @param[items] Item mapping on GroupRecipe
             * @return[ValidationResult] Violations found, or [ValidationResult.Valid]
             * @since 5.5.0
             */
            @JvmStatic
            fun validateGroups(
                groups: Set<Context>,
                items: Map<CoordinateComponent, CMatter>
            ): ValidationResult {
                if (groups.isEmpty()) {
                    return ValidationResult.Valid
                }

                val reasons: MutableList<Exception> = mutableListOf()
                if (groups.any { it.members.isEmpty() }) {
                    reasons.add(IllegalArgumentException("[GroupRecipe.Context.validateGroups] 'GroupRecipe.Context' must contains any coordinates."))
                }

                val counts: MutableMap<CoordinateComponent, Int> = mutableMapOf()
                for (group in groups) {
                    for (c in group.members) {
                        counts[c] = (counts[c] ?: 0) + 1
                    }
                }

                for (notContained in counts.keys - items.keys) {
                    reasons.add(IllegalArgumentException("[GroupRecipe.Context.validateGroups] All CoordinateComponents included in the members of the Context in 'groups' must exist as keys in 'items'. 'items' not contains: $notContained"))
                }

                for ((c, count) in counts.filter { (_, count) -> count > 1 }) {
                    reasons.add(IllegalArgumentException("[GroupRecipe.Context.validateGroups] GroupRecipe.Context is not allowed to contain duplicate coordinates. duplicated: (${c.x}, ${c.y}), times: $count"))
                }

                // The checks below look up every member in 'items', so they need a consistent structure.
                if (reasons.isNotEmpty()) {
                    return ValidationResult.of(reasons)
                }

                for (ctx in groups) {
                    val airContainableCount: Int = ctx.members.count { c ->
                        items.getValue(c).candidate.any { m -> m.isAir }
                    }
                    if (airContainableCount < ctx.members.size - ctx.min) {
                        reasons.add(IllegalArgumentException("[GroupRecipe.Context.validateGroups] There are not enough CMatters that are Air-Containable. (Required: ${ctx.members.size - ctx.min}, Provided: ${airContainableCount})"))
                    }
                }

                val minCoordinate: CoordinateComponent = items.entries.minBy { (c, _) -> c.toIndex() }.key

                if (items.getValue(minCoordinate).candidate.any { it.isAir }) {
                    reasons.add(IllegalArgumentException("[GroupRecipe.Context.validateGroups] The GroupRecipe.Matter with the smallest CoordinateComponent#toIndex in the recipe cannot have an element in candidate that satisfies Material#isAir."))
                }

                return ValidationResult.of(reasons)
            }
        }
    }

    /**
     * Air-containable [CMatter] implementation.
     *
     * Use [Matter.of] to initialize.
     * @see[CMatter]
     * @see[GroupRecipe]
     * @since 5.0.15
     */
    class Matter internal constructor(
        override val name: String,
        override val candidate: Set<Material>,
        override val amount: Int,
        override val anyAmount: Boolean,
        override val predicates: List<CMatterPredicate>? = CMatterImpl.defaultMatterPredicates().toList(),
        val original: CMatter
    ): CMatter {
        companion object {
            /**
             * Create [Matter] instance from [CMatter].
             *
             * @throws[IllegalArgumentException] If specified [matter] already has been [Matter]
             * @throws[IllegalStateException] If found some invalid part from specified matter. From [Matter.validate]
             * @param[matter] Base matter
             * @param[includeAir] Add 'Material.AIR' to [matter] candidate or not. (Default false)
             * @since 5.0.15
             */
            @JvmStatic
            @JvmOverloads
            fun of(
                matter: CMatter,
                includeAir: Boolean = false
            ): Matter {
                if (matter is Matter) {
                    throw IllegalArgumentException("'matter' must not be 'GroupRecipe.Matter'.")
                }
                val matter = Matter(
                    name = matter.name,
                    candidate = if (includeAir) matter.candidate + Material.AIR else matter.candidate,
                    amount = matter.amount,
                    anyAmount = matter.anyAmount,
                    predicates = listOf(originalChecker),
                    original = matter
                )

                val validation: ValidationResult = matter.validate()
                if (!validation.isValid) {
                    throw IllegalStateException(validation.joinedMessages())
                }
                return matter
            }

            /**
             * GroupRecipe.Matter 's IMPORTANT checker
             * @since 5.0.17
             */
            @JvmField
            val originalChecker = CMatterPredicate { ctx ->
                if (ctx.matter is Matter) {
                    ctx.matter.original.predicatesResult(ctx.copyWith(matter = ctx.matter.original))
                } else {
                    ctx.matter.predicatesResult(ctx)
                }
            }
        }

        /**
         * Validates this matter.
         *
         * Unlike [CMatter.validate], [Material.AIR] is allowed in [candidate] as long as
         * at least one other material is contained.
         *
         * @return[ValidationResult] Every violation found, or [ValidationResult.Valid]
         * @see[CMatter.validate]
         * @since 5.5.0
         */
        override fun validate(): ValidationResult {
            val reasons: MutableList<Exception> = mutableListOf()
            if (this.candidate.isEmpty()) {
                reasons.add(IllegalStateException("[GroupRecipe.Matter#validate] 'candidate' must contain correct materials at least one."))
            }
            if (this.candidate.any { !it.isAir && !it.isItem }) {
                reasons.add(IllegalStateException("[GroupRecipe.Matter#validate] 'candidate' not allowed to contain materials that are '!Material#isItem'."))
            }
            if (this.amount < 1) {
                reasons.add(IllegalStateException("[GroupRecipe.Matter#validate] 'amount' must be 1 or more."))
            }
            if (this.candidate.isNotEmpty() && this.candidate.all { it.isAir }) {
                reasons.add(IllegalStateException("[GroupRecipe.Matter#validate] GroupMatter#candidate must contain materials what are '!Material#isAir' 1 or more."))
            }
            return ValidationResult.of(reasons)
        }

    }

    override fun requiresInputItemAmountMin(): Int {
        val notGroupedSize: Int = (items.keys - this.groups.map { it.members }.flatten().toSet()).size
        return notGroupedSize + this.groups.sumOf { it.min }
    }

    override fun validate(): ValidationResult {
        if (this.type == CRecipe.Type.SHAPELESS) {
            return ValidationResult.of(listOf(
                UnsupportedOperationException("[GroupRecipe#validate] GroupRecipe is not implemented for `CRecipe.Type.SHAPELESS`.")
            ))
        }

        val reasons: MutableList<Exception> = mutableListOf()
        reasons.addAll(super<CRecipe>.validate().reasons)

        // With groups, Context.validateGroups reports this violation.
        if (this.groups.isEmpty()
            && this.items.entries.minByOrNull { (c, _) -> c.toIndex() }?.value?.candidate?.any { it.isAir } == true) {
            reasons.add(IllegalArgumentException("[GroupRecipe#validate] GroupRecipe must not contain Material.AIR at first coordinate."))
        }

        reasons.addAll(Context.validateGroups(this.groups, this.items).reasons)
        return ValidationResult.of(reasons)
    }
}