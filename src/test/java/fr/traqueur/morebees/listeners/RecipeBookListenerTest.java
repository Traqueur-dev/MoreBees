package fr.traqueur.morebees.listeners;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipeType;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecipeBookListenerTest {

    private static final ItemStack EMPTY = new Item("");

    private final List<CustomRecipe> recipes = new ArrayList<>();
    private final Set<NamespacedKey> known = new HashSet<>();
    private final Player player = this.player();
    private final RecipeBookListener listener = new RecipeBookListener(
            this.proxy(Server.class, Map.of("getOnlinePlayers", args -> List.of(this.player))), () -> this.recipes);

    private ItemStack[] inventory = {};
    private int checks;

    @BeforeEach
    void addRecipes() throws ReflectiveOperationException {
        this.addRecipe("diamond_block", "diamond comb");
        this.addRecipe("gold_block", "gold comb");
        this.addRecipe("box", "planks", "comb");
    }

    @Test
    void anItemUnlocksOnlyItsRecipes() {
        this.change(EMPTY, new Item("diamond comb"));
        assertEquals(Set.of("diamond_block"), this.known());
    }

    @Test
    void oneIngredientIsEnough() {
        this.change(EMPTY, new Item("comb"));
        assertEquals(Set.of("box"), this.known());
    }

    @Test
    void aChangeOfAmountOrAnEmptySlotChecksNothing() {
        this.change(new Item("comb"), new Item("comb"));
        this.change(new Item("comb"), EMPTY);
        assertEquals(0, this.checks);
    }

    @Test
    void aKnownRecipeIsNotCheckedAgain() {
        this.recipes.stream().map(CustomRecipe::key).forEach(this.known::add);
        this.change(EMPTY, new Item("comb"));
        assertEquals(0, this.checks);
    }

    @Test
    void theItemsAlreadyThereCountWhenThePlayerJoins() {
        this.inventory = new ItemStack[]{null, EMPTY, new Item("gold comb"), new Item("planks")};
        this.listener.onJoin(new PlayerJoinEvent(this.player, (net.kyori.adventure.text.Component) null));
        assertEquals(Set.of("gold_block", "box"), this.known());
    }

    @Test
    void aNewRecipeIsUnlockedForTheOnlinePlayersWhoHaveAnIngredient() throws ReflectiveOperationException {
        this.inventory = new ItemStack[]{new Item("emerald")};
        this.addRecipe("new", "emerald");
        this.listener.unlockForOnlinePlayers();
        assertEquals(Set.of("new"), this.known());
    }

    private void change(ItemStack before, ItemStack after) {
        this.listener.onSlotChange(new PlayerInventorySlotChangeEvent(this.player, 0, before, after));
    }

    private Set<String> known() {
        return this.known.stream().map(NamespacedKey::getKey).collect(Collectors.toSet());
    }

    // RecipesAPI only creates a recipe with a server
    private void addRecipe(String name, String... items) throws ReflectiveOperationException {
        Constructor<CustomRecipe> constructor = CustomRecipe.class.getDeclaredConstructor(NamespacedKey.class, RecipeType.class,
                int.class, List.class, List.class, Map.class, Function.class, Recipe.class, boolean.class);
        constructor.setAccessible(true);
        List<Ingredient> ingredients = Arrays.stream(items).<Ingredient>map(NamedIngredient::new).toList();
        this.recipes.add(constructor.newInstance(new NamespacedKey("morebees", name), RecipeType.SHAPELESS, 0, ingredients,
                List.of(), Map.of(), null, null, false));
    }

    private Player player() {
        PlayerInventory items = this.proxy(PlayerInventory.class, Map.of("getContents", args -> this.inventory));
        // Asked by the event
        InventoryView view = this.proxy(InventoryView.class, Map.of("convertSlot", args -> args[0]));
        return this.proxy(Player.class, Map.of(
                "getOpenInventory", args -> view,
                "getInventory", args -> items,
                "hasDiscoveredRecipe", args -> this.known.contains((NamespacedKey) args[0]),
                "discoverRecipes", args -> {
                    Collection<?> keys = (Collection<?>) args[0];
                    keys.forEach(key -> this.known.add((NamespacedKey) key));
                    return keys.size();
                }));
    }

    private <T> T proxy(Class<T> type, Map<String, Function<Object[], Object>> methods) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            Function<Object[], Object> answer = methods.get(method.getName());
            if (answer == null) {
                throw new UnsupportedOperationException(method.getName());
            }
            return answer.apply(args);
        }));
    }

    private final class NamedIngredient implements Ingredient {

        private final String name;

        private NamedIngredient(String name) {
            this.name = name;
        }

        @Override
        public boolean matches(@NotNull ItemStack item) {
            RecipeBookListenerTest.this.checks++;
            return ((Item) item).name.equals(this.name);
        }

        @Override
        public @NotNull RecipeChoice choice() {
            throw new UnsupportedOperationException();
        }
    }

    private static final class Item extends ItemStack {

        private final String name;

        private Item(String name) {
            this.name = name;
        }

        @Override
        public boolean isEmpty() {
            return this.name.isEmpty();
        }

        @Override
        public boolean isSimilar(ItemStack other) {
            return other instanceof Item item && item.name.equals(this.name);
        }
    }
}
