package online.aruka.custom_crafter.api

import online.aruka.custom_crafter.api.assertInvalid
import online.aruka.custom_crafter.api.assertValid
import io.github.sakaki_aruka.customcrafter.CustomCrafterAPI
import io.github.sakaki_aruka.customcrafter.matter.CMatter
import io.github.sakaki_aruka.customcrafter.matter.CMatterImpl
import io.github.sakaki_aruka.customcrafter.recipe.CRecipe
import io.github.sakaki_aruka.customcrafter.recipe.CRecipeImpl
import io.github.sakaki_aruka.customcrafter.ui.AllCandidateUIDesigner
import io.github.sakaki_aruka.customcrafter.ui.CraftUIDesigner
import io.github.sakaki_aruka.customcrafter.recipe.CoordinateComponent
import io.github.sakaki_aruka.customcrafter.util.Converter.toComponent
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertThrows
import org.mockbukkit.mockbukkit.MockBukkit
import org.mockbukkit.mockbukkit.ServerMock
import org.mockbukkit.mockbukkit.plugin.PluginMock
import org.mockbukkit.mockbukkit.world.WorldMock
import java.util.UUID
import java.util.function.BiFunction
import kotlin.test.assertEquals
import kotlin.test.assertFalse

internal object CustomCrafterAPITest {

    private lateinit var server: ServerMock
    private lateinit var plugin: PluginMock

    @BeforeEach
    fun setup() {
        server = MockBukkit.mock()
        plugin = MockBukkit.createMockPlugin()
        server.addWorld(WorldMock())
    }

    @AfterEach
    fun tearDown() {
        MockBukkit.unmock()
    }

    @Test
    fun baseBlockSizeTest() {
        assertTrue(!CustomCrafterAPI.setBaseBlockSideSize(-1))
        assertTrue(!CustomCrafterAPI.setBaseBlockSideSize(0))
        assertTrue(CustomCrafterAPI.setBaseBlockSideSize(5))

        CustomCrafterAPI.setBaseBlockSideSize(5)
        assertTrue(CustomCrafterAPI.getBaseBlockSideSize() == 5)

        CustomCrafterAPI.setBaseBlockSideSize(CustomCrafterAPI.DEFAULT_BASE_BLOCK_SIDE)
        assertTrue(CustomCrafterAPI.getBaseBlockSideSize() == 3)
    }

    @Test
    fun baseBlockCheckerTest() {
        assertTrue(CustomCrafterAPI.getBaseBlockChecker() === CustomCrafterAPI.DEFAULT_BASE_BLOCK_CHECKER)

        val world = server.addSimpleWorld("base_block_checker_test")
        val gold = world.getBlockAt(0, 0, 0).apply { type = Material.GOLD_BLOCK }
        val diamond = world.getBlockAt(1, 0, 0).apply { type = Material.DIAMOND_BLOCK }
        val id = UUID.randomUUID()

        assertTrue(CustomCrafterAPI.getBaseBlockChecker().apply(id, setOf(gold)))
        assertFalse(CustomCrafterAPI.getBaseBlockChecker().apply(id, setOf(gold, diamond)))

        val checker: BiFunction<UUID, Set<Block>, Boolean> = BiFunction { _, blocks ->
            blocks.all { b -> b.type == Material.DIAMOND_BLOCK }
        }
        CustomCrafterAPI.setBaseBlockChecker(checker)
        assertTrue(CustomCrafterAPI.getBaseBlockChecker() === checker)
        assertTrue(CustomCrafterAPI.getBaseBlockChecker().apply(id, setOf(diamond)))
        assertFalse(CustomCrafterAPI.getBaseBlockChecker().apply(id, setOf(gold)))

        CustomCrafterAPI.setBaseBlockChecker(CustomCrafterAPI.DEFAULT_BASE_BLOCK_CHECKER)
        assertTrue(CustomCrafterAPI.getBaseBlockChecker() === CustomCrafterAPI.DEFAULT_BASE_BLOCK_CHECKER)
    }

    @Test
    fun craftUIDesignerTest() {
        val anonymous = object: CraftUIDesigner {
            override fun blankSlots(context: CraftUIDesigner.Context): Map<CoordinateComponent, ItemStack> {
                val blank = ItemStack.of(Material.STONE)
                return (0..<54).filter { it % 9 > 5 }
                    .map { CoordinateComponent.fromIndex(it) }
                    .associateWith { blank }
            }

            override fun makeButton(context: CraftUIDesigner.Context): Pair<CoordinateComponent, ItemStack> {
                return CoordinateComponent.fromIndex(35) to ItemStack.of(Material.STONE)
            }

            override fun title(context: CraftUIDesigner.Context): Component {
                return "".toComponent()
            }
        }

        assertValid(CustomCrafterAPI.setCraftUIDesigner(anonymous))

        val nullContext = CraftUIDesigner.Context()
        assertTrue((0..<54).filter { it % 9 > 5 }.map { CoordinateComponent.fromIndex(it) }
            .containsAll(CustomCrafterAPI.getCraftUIDesigner().blankSlots(nullContext).keys)
        )

        assertValid(CustomCrafterAPI.setCraftUIDesigner(CustomCrafterAPI.DEFAULT_CRAFT_UI_DESIGNER))
    }

    @Test
    fun invalidCraftUIDesignerIsNotSet() {
        val noBlankSlots = object : CraftUIDesigner {
            override fun title(context: CraftUIDesigner.Context): Component = "".toComponent()

            override fun makeButton(context: CraftUIDesigner.Context): Pair<CoordinateComponent, ItemStack> {
                return CoordinateComponent.fromIndex(35) to ItemStack.of(Material.STONE)
            }

            override fun blankSlots(context: CraftUIDesigner.Context): Map<CoordinateComponent, ItemStack> {
                return emptyMap()
            }
        }
        val before: CraftUIDesigner = CustomCrafterAPI.getCraftUIDesigner()

        assertInvalid<IllegalStateException>(CustomCrafterAPI.setCraftUIDesigner(noBlankSlots))
        assertTrue(CustomCrafterAPI.getCraftUIDesigner() === before)
    }

    @Test
    fun invalidAllCandidateUIDesignerIsNotSet() {
        val noRecipeSlots = object : AllCandidateUIDesigner {
            override fun recipeSlots(context: AllCandidateUIDesigner.Context): Set<CoordinateComponent> = emptySet()
        }
        val before: AllCandidateUIDesigner = CustomCrafterAPI.getAllCandidateUIDesigner()

        assertInvalid<IllegalStateException>(CustomCrafterAPI.setAllCandidateUIDesigner(noRecipeSlots))
        assertTrue(CustomCrafterAPI.getAllCandidateUIDesigner() === before)
    }

    private fun registerFiftyRecipes() {
        val items: Map<CoordinateComponent, CMatter> = mapOf(
            CoordinateComponent(0, 0) to CMatterImpl.of(Material.STONE)
        )
        val recipes: List<CRecipe> = (0..<50).map { t -> CRecipeImpl(t.toString(), items, CRecipe.Type.SHAPED) }
        assertValid(CustomCrafterAPI.registerRecipe(recipes, plugin))
    }

    @Test
    fun registerRecipeTest() {
        registerFiftyRecipes()
        assertEquals(50, CustomCrafterAPI.getRecipes().size)
        CustomCrafterAPI.unregisterAllRecipes()
    }

    @Test
    fun registerRecipeRegistersNothingWhenAnyRecipeIsInvalid() {
        val items: Map<CoordinateComponent, CMatter> = mapOf(
            CoordinateComponent(0, 0) to CMatterImpl.of(Material.STONE)
        )
        val valid = CRecipeImpl("valid", items, CRecipe.Type.SHAPED)
        val invalid = CRecipeImpl("invalid", emptyMap(), CRecipe.Type.SHAPED)

        assertInvalid<IllegalStateException>(CustomCrafterAPI.registerRecipe(listOf(valid, invalid), plugin))
        assertEquals(0, CustomCrafterAPI.getRecipes().size)
    }

    @Test
    fun registerRecipeRejectsEmptyList() {
        assertInvalid<IllegalArgumentException>(CustomCrafterAPI.registerRecipe(emptyList(), plugin))
    }

    @Test
    fun allowDuplicatedNamedRecipes() {
        val items: Map<CoordinateComponent, CMatter> = mapOf(
            CoordinateComponent(0, 0) to CMatterImpl.of(Material.STONE)
        )
        val same0 = CRecipeImpl("0", items, CRecipe.Type.SHAPED)
        val same1 = CRecipeImpl("0", items, CRecipe.Type.SHAPED)

        val space0 = CRecipeImpl("abc", items, CRecipe.Type.SHAPED)
        val space1 = CRecipeImpl("a b c", items, CRecipe.Type.SHAPED)

        assertValid(CustomCrafterAPI.registerRecipe(listOf(same0, same1), plugin))
        assertValid(CustomCrafterAPI.registerRecipe(listOf(space0, space1), plugin))
        assertEquals(4, CustomCrafterAPI.getRecipes().size)
        assertEquals(2, CustomCrafterAPI.getRegisteredRecipeFromName("0").size)

        // duplicates of already registered names are also accepted
        assertValid(CustomCrafterAPI.registerRecipe(listOf(same0), plugin))
        assertEquals(3, CustomCrafterAPI.getRegisteredRecipeFromName("0").size)
        CustomCrafterAPI.unregisterAllRecipes()
    }

    @Test
    fun unregisterAllRecipesTest() {
        registerFiftyRecipes()
        CustomCrafterAPI.unregisterAllRecipes()
        assertTrue(CustomCrafterAPI.getRecipes().isEmpty())
    }

    @Test
    fun getRegisteredRecipeNamesTest() {
        registerFiftyRecipes()

        assertEquals(50, CustomCrafterAPI.getRegisteredRecipeNames().size)
        assertTrue(CustomCrafterAPI.getRegisteredRecipeNames().containsAll((0..<50).map { it.toString() }.toSet()))

        CustomCrafterAPI.unregisterAllRecipes()
    }

    @Test
    fun getRegisteredRecipeFromNameTest() {
        registerFiftyRecipes()

        assertEquals(1, CustomCrafterAPI.getRegisteredRecipeFromName("0").size)
        assertEquals("0", CustomCrafterAPI.getRegisteredRecipeFromName("0").first().name)

        CustomCrafterAPI.unregisterAllRecipes()
    }

    @Test
    fun unregisterRecipeTest() {
        registerFiftyRecipes()

        CustomCrafterAPI.unregisterRecipe("-")
        assertEquals(50, CustomCrafterAPI.getRecipes().size)

        CustomCrafterAPI.unregisterRecipe("0")
        assertEquals(49, CustomCrafterAPI.getRecipes().size)
        assertFalse(CustomCrafterAPI.getRegisteredRecipeNames().contains("0"))

        CustomCrafterAPI.unregisterAllRecipes()
    }

    @Test
    fun unregisterRecipeRemovesSameNamedRecipesOfEveryPlugin() {
        val items: Map<CoordinateComponent, CMatter> = mapOf(
            CoordinateComponent(0, 0) to CMatterImpl.of(Material.STONE)
        )
        val another: PluginMock = MockBukkit.createMockPlugin("another")
        assertValid(CustomCrafterAPI.registerRecipe(listOf(CRecipeImpl("same", items, CRecipe.Type.SHAPED)), plugin))
        assertValid(CustomCrafterAPI.registerRecipe(listOf(CRecipeImpl("same", items, CRecipe.Type.SHAPED)), another))
        assertEquals(2, CustomCrafterAPI.getRecipes().size)

        CustomCrafterAPI.unregisterRecipe("same")
        assertTrue(CustomCrafterAPI.getRecipes().isEmpty())
    }

    // MockBukkit error
//    @Test
//    fun allCandidateTest() {
//        assertThrows<IllegalArgumentException> {
//            CustomCrafterAPI.setAllCandidateNotDisplayableItem(ItemStackMock(Material.WATER)) { _ -> null }
//        }
//    }
}