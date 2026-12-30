package online.aruka.custom_crafter.demo

import io.github.sakaki_aruka.customcrafter.CustomCrafterAPI
import io.github.sakaki_aruka.customcrafter.recipe.CRecipe
import io.github.sakaki_aruka.customcrafter.util.ValidationResult
import online.aruka.custom_crafter.demo.listener.CraftFailureListener
import online.aruka.custom_crafter.demo.listener.CreateCustomItemListener
import online.aruka.custom_crafter.demo.listener.CustomCrafterAPIPropertiesChangeListener
import online.aruka.custom_crafter.demo.listener.CustomItemRegisteredListener
import online.aruka.custom_crafter.demo.recipe.shaped.OverLimitEnchantedBook
import online.aruka.custom_crafter.demo.recipe.shapeless.DyeMixin
import online.aruka.custom_crafter.demo.register.ShapedRecipeProvider
import online.aruka.custom_crafter.demo.register.ShapelessRecipeProvider
import online.aruka.custom_crafter.demo.ui.CraftUI
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin

class Demo : JavaPlugin() {

    companion object {
        lateinit var plugin: JavaPlugin
    }

    override fun onEnable() {
        // Plugin startup logic
        plugin = this

        this.logger.info("Custom Crafter API found: ${CustomCrafterAPI.API_VERSION}")

        // register listeners to Bukkit api
        Bukkit.getPluginManager().registerEvents(CustomItemRegisteredListener, this)
        Bukkit.getPluginManager().registerEvents(CustomCrafterAPIPropertiesChangeListener, this)
        Bukkit.getPluginManager().registerEvents(CreateCustomItemListener(), this)
        Bukkit.getPluginManager().registerEvents(CraftFailureListener(), this)

        // register shaped recipes
        register(listOf(
            ShapedRecipeProvider.enchantedGoldenApple(),
            ShapedRecipeProvider.wateredBottles(),
            ShapedRecipeProvider.moreWateredBottles(),
            ShapedRecipeProvider.infinityIronBlockCore(),
            ShapedRecipeProvider.infinityIronBlock(),
            OverLimitEnchantedBook.onlyEfficiency()
        ))

        // register shapeless recipes
        register(listOf(
            ShapelessRecipeProvider.glowBerry(),
            ShapelessRecipeProvider.infinityIronBlockExtract(),
            ShapelessRecipeProvider.extractPotion(),
            DyeMixin.mixWithoutBlack()
        ))

        warnIfInvalid(CustomCrafterAPI.setCraftUIDesigner(CraftUI()))
    }

    private fun register(recipes: List<CRecipe>) {
        warnIfInvalid(CustomCrafterAPI.registerRecipe(recipes, this))
    }

    private fun warnIfInvalid(result: ValidationResult) {
        if (!result.isValid) {
            result.reasons.forEach { reason -> this.logger.warning(reason.message) }
        }
    }

    override fun onDisable() {
        // Plugin shutdown logic
    }
}
