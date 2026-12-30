package io.github.sakaki_aruka.customcrafter.recipe

import io.github.sakaki_aruka.customcrafter.debug.Explainer
import io.github.sakaki_aruka.customcrafter.matter.CMatter
import io.github.sakaki_aruka.customcrafter.result.ResultSupplier
import io.github.sakaki_aruka.customcrafter.util.ValidationResult

/**
 * A default [CRecipe] implementation class.
 *
 * @param[name] A name of this recipe.
 * @param[items] Elements of this recipe.
 * @param[type] A type of this recipe. (Shaped or Shapeless)
 * @param[predicates] Additional conditions evaluated during recipe matching. (default = null)
 * @param[results] A [ResultSupplier] list. (default = null)
 */
open class CRecipeImpl @JvmOverloads constructor(
    override val name: String,
    override val items: Map<CoordinateComponent, CMatter>,
    override val type: CRecipe.Type,
    override val predicates: List<CRecipePredicate>? = null,
    override val results: List<ResultSupplier>? = null,
): CRecipe {
    companion object {
        /**
         * Shapeless recipe build wrapper.
         *
         * This calls the constructor with arguments and [CRecipe.Type.SHAPELESS].
         * @param[name] A name of this recipe.
         * @param[items] Matter list. Order is not significant (shapeless).
         * @param[predicates] Additional conditions evaluated during recipe matching. (default = null)
         * @param[results] A [ResultSupplier] list. (default = null)
         * @return[CRecipeImpl] A shapeless recipe
         * @throws[IllegalArgumentException] Throws if [items] size is out of the range (1 ~ 36).
         * @since 5.0.14
         */
        @JvmStatic
        @JvmOverloads
        fun shapeless(
            name: String,
            items: List<CMatter>,
            predicates: List<CRecipePredicate>? = null,
            results: List<ResultSupplier>? = null,
            explainer: Explainer? = null,
        ): CRecipeImpl? {
            if (items.isEmpty() || items.size > 36) {
                throw IllegalArgumentException("'items' size must be in range of 1 to 36.")
            }
            val map: Map<CoordinateComponent, CMatter> =
                CoordinateComponent.getN(items.size)
                    .zip(items)
                    .associate { (c, m) -> c to m }
            val recipe = CRecipeImpl(
                name = name,
                items = map,
                type = CRecipe.Type.SHAPELESS,
                predicates = predicates,
                results = results,
            )
            val validation: ValidationResult = recipe.validate()
            if (!validation.isValid) {
                validation.reasons.forEach { reason ->
                    explainer?.write(Explainer.Log.warn(reason.message.orEmpty()))
                }
                return null
            }
            return recipe
        }
    }
}