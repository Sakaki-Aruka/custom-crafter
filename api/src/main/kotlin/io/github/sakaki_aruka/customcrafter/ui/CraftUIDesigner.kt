package io.github.sakaki_aruka.customcrafter.ui

import io.github.sakaki_aruka.customcrafter.util.ValidationResult
import io.github.sakaki_aruka.customcrafter.recipe.CoordinateComponent
import io.github.sakaki_aruka.customcrafter.util.Converter.toComponent
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import java.util.UUID

/**
 * UI builder for CraftUI
 *
 * Default UI implementation is in CraftUI. (companion object)
 * @since 5.0.16
 */
interface CraftUIDesigner {
    /**
     * UI title
     * @param[context] Execution context
     * @return[Component] Component of UI title (net.kyori.adventure)
     * @since 5.0.16
     */
    fun title(context: Context): Component {
        return "Custom Crafter".toComponent()
    }

    /**
     * Make button slot coordinate and make button item (icon)
     * @param[context] Execution context
     * @return[Pair] Pair of coordinate and item
     * @since 5.0.16
     */
    fun makeButton(context: Context): Pair<CoordinateComponent, ItemStack> {
        return Pair(
            CoordinateComponent.fromIndex(DEFAULT_MAKE_BUTTON),
            ItemStack.of(Material.ANVIL).apply {
                itemMeta = itemMeta.apply {
                    customName("Making items".toComponent())
                }
            }
        )
    }

    /**
     * Blank slots coordinates and those item(icon)s
     * @param[context] Execution context
     * @return[Map] Relation of coordinate and item
     * @since 5.0.16
     */
    fun blankSlots(context: Context): Map<CoordinateComponent, ItemStack> {
        val blank = ItemStack.of(Material.BLACK_STAINED_GLASS_PANE).apply {
            itemMeta = itemMeta.apply {
                displayName(Component.empty())

                // An additional datum to prevent accidental menu operation
                persistentDataContainer.set(
                    NamespacedKey("custom_crafter", UUID.randomUUID().toString()),
                    PersistentDataType.STRING,
                    UUID.randomUUID().toString()
                )
            }
        }

        return (0..<54)
            .filter { it % 9 >= 6 }
            .minus(DEFAULT_MAKE_BUTTON)
            .associate { CoordinateComponent.fromIndex(it) to blank }
    }


    companion object {
        const val DEFAULT_MAKE_BUTTON = 35

        val DEFAULT: CraftUIDesigner = object : CraftUIDesigner {}

        /**
         * Bake a designer with specified context.
         *
         * ```kotlin
         * // Kotlin
         * val baked = designer.bake(context)
         * ```
         * ```java
         * // Java
         * Baked baked = CraftUIDesigner.bake(designer, context);
         * ```
         * @param[context] Context for baking
         * @return[Baked] Baked designer
         * @since 5.0.16
         */
        @JvmStatic
        fun CraftUIDesigner.bake(context: Context): Baked {
            return Baked(
                title = this.title(context),
                makeButton = this.makeButton(context),
                blankSlots = this.blankSlots(context)
            )
        }

        /**
         * Bake with [Context.NULL_CONTEXT]
         *
         * ```kotlin
         * // Kotlin
         * val baked = designer.bakeWithNullContext()
         * ```
         * ```java
         * // Java
         * Baked baked = CraftUIDesigner.bakeWithNullContext(designer);
         * ```
         * @return[Baked] Baked designer
         * @since 5.2.0
         */
        @JvmStatic
        fun CraftUIDesigner.bakeWithNullContext(): Baked {
            return this.bake(Context.NULL_CONTEXT)
        }
    }

    /**
     * Context for [CraftUIDesigner].
     * @param[player] UI opener or null
     * @since 5.0.16
     */
    data class Context (val player: Player? = null) {
        companion object {
            @JvmField
            val NULL_CONTEXT = Context()
        }
    }

    /**
     * BakedDesigner: An immutable CraftUIDesigner with a set (baked) value.
     *
     * ```kotlin
     * val designer: CraftUIDesigner = ~~~
     * val context: CraftUIDesigner.Context = ~~~
     * val baked: BakedDesigner = CraftUIDesigner.bake(designer, context)
     * ```
     *
     * @param[title] Title of UI
     * @param[makeButton] Make button coordinate and icon (item)
     * @param[blankSlots] Unclickable slot coordinates and icons
     * @see[CraftUIDesigner.bake]
     * @since 5.0.16
     */
    class Baked(
        val title: Component,
        val makeButton: Pair<CoordinateComponent, ItemStack>,
        val blankSlots: Map<CoordinateComponent, ItemStack>
    ) {
        /**
         * Applies designer to a provided ui (inventory).
         *
         * @param[ui] UI
         * @since 5.0.16
         */
        fun apply(ui: Inventory) {
            this.makeButton.let { (c, item) -> ui.setItem(c.toIndex(), item) }
            this.blankSlots.forEach { (c, item) -> ui.setItem(c.toIndex(), item) }
        }

        /**
         * Returns craft slots (6x6)
         *
         * @return[List] Craft slot coordinates list
         * @since 5.0.16
         */
        fun craftSlots(): List<CoordinateComponent> {
            return (0..<54).map { CoordinateComponent.fromIndex(it) }
                .minus(blankSlots.keys)
                .minus(makeButton.first)
        }

        /**
         * Validates this baked designer.
         *
         * CraftSlots must be a 6x6 square, and [blankSlots] must not contain any 'Material#isAir' icons.
         *
         * @return[ValidationResult] Every violation found, or [ValidationResult.Valid]
         * @since 5.5.0
         */
        fun validate(): ValidationResult {
            val reasons: MutableList<Exception> = mutableListOf()
            val craftSlots: List<CoordinateComponent> = craftSlots()
            val leftTop: Int = craftSlots.minOfOrNull { it.toIndex() } ?: 0

            if (craftSlots.size != 36
                || !CoordinateComponent.squareFill(6).containsAll(craftSlots.map { CoordinateComponent.fromIndex(it.toIndex() - leftTop) })) {
                reasons.add(IllegalStateException(
                    """

                        CraftSlots must be 36 size and 6x6 square.
                        Current Slot Size: ${craftSlots.size}
                        Current Coordinates: ('_': Blank, Result or MakeButton Slots, '#': Craft Slots)
                    """.trimIndent()
                            + System.lineSeparator()
                            + CoordinateComponent.getComponentsShapeString(
                        (0..<54).map { CoordinateComponent.fromIndex(it) }
                            .minus(craftSlots.toSet()))
                ))
            }

            if (blankSlots.values.any { it.type.isAir }) {
                reasons.add(IllegalStateException("'blankSlots' must not contain any 'Material#isAir' icons."))
            }

            return ValidationResult.of(reasons)
        }
    }
}