package fr.traqueur.morebees.managers;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.VanillaGoal;
import fr.traqueur.morebees.api.events.BeeMutateEvent;
import fr.traqueur.morebees.api.hooks.Hook;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.models.BeeData;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Breed;
import fr.traqueur.morebees.api.models.Mutation;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.BeeTypeDataType;
import fr.traqueur.morebees.api.settings.BreedSettings;
import fr.traqueur.morebees.api.settings.CentrifugeSettings;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.util.MiniMessageHelper;
import fr.traqueur.morebees.goals.BeeMutateGoal;
import fr.traqueur.morebees.goals.BeePollinateGoal;
import fr.traqueur.morebees.goals.BeeTemptGoal;
import fr.traqueur.morebees.hooks.Hooks;
import fr.traqueur.morebees.hooks.models.ModelHook;
import fr.traqueur.morebees.listeners.BeeListener;
import fr.traqueur.morebees.models.BeeDataImpl;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipesAPI;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.entity.*;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

public class BeeManagerImpl implements BeeManager {

    // Hooks that already failed to remove a block
    private final Set<ItemProviderHook> failingHooks = new HashSet<>();
    private final GrowParticles growParticles = new GrowParticles(this.getPlugin());

    public BeeManagerImpl() {

        this.getPlugin().registerListener(new BeeListener(this.getPlugin()));

        Bukkit.getScheduler().runTask(this.getPlugin(), () -> {

            // Otherwise they are registered with the other recipes, once the items are there
            if (Hooks.areItemsLoaded()) {
                this.registerRecipes();
            }
            this.patchBees();
        });
    }

    @Override
    public void registerRecipes() {
        for (BeeType bee : this.getPlugin().getSettings(GlobalSettings.class).bees()) {
            if(bee == BeeType.NORMAL) {
                continue; // Skip the normal bee type
            }
            try {
                this.registerRecipes(bee);
            } catch (RuntimeException e) {
                // A mistake in one bee must not stop the recipes of the others.
                this.getPlugin().getSLF4JLogger().error("Recipes of bee '{}' skipped: {}", bee.type(), e.getMessage());
            }
        }
    }

    private void registerRecipes(BeeType bee) {
        String type = bee.type();
        ItemStack honey = item("product.honey", () -> bee.honey(1, false));
        ItemStack honeyBlock = item("product.honey-block", () -> bee.honey(1, true));

        if (honey.isSimilar(honeyBlock)) {
            // One item would give four of itself
            throw new IllegalArgumentException("product.honey and product.honey-block are the same item");
        }
        boolean sameMaterial = honey.getType() == honeyBlock.getType();
        Ingredient honeyIngredient = this.honeyIngredient(honey, sameMaterial);
        Ingredient honeyBlockIngredient = this.honeyIngredient(honeyBlock, sameMaterial);

        RecipesAPI recipes = this.getPlugin().getRecipesAPI();
        if (this.getPlugin().getSettings(CentrifugeSettings.class).combCrafting()) {
            recipes.shapeless(type + "_honey_to_resource")
                    .ingredient(honeyIngredient)
                    .result(item("product.additional", bee::productItem))
                    .register();
        }
        if (!this.getPlugin().getSettings(GlobalSettings.class).honeyCrafting()) {
            return;
        }
        recipes.shapeless(type + "_block_to_honey")
                .ingredient(honeyBlockIngredient)
                .result(honey)
                .amount(4)
                .register();
        recipes.shaped(type + "_honeyblock")
                .pattern("HH", "HH")
                .ingredient('H', honeyIngredient)
                .result(honeyBlock)
                .register();
    }

    private Ingredient honeyIngredient(ItemStack item, boolean sameMaterial) {
        // Custom items can share their material: only the whole item tells a comb from a block
        return sameMaterial ? Ingredient.exact(item)
                // Compared by bee type: the combs already harvested still work when their name or their lore changes
                : Ingredient.byKey(item, Keys.BEE_TYPE.key());
    }

    private ItemStack item(String field, Supplier<ItemStack> supplier) {
        try {
            return supplier.get();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(field + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<BeeType> getBeeTypeFromEgg(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType().isAir()) {
            return Optional.empty();
        }

        if(itemStack.getType() != Material.BEE_SPAWN_EGG) {
            return Optional.empty();
        }

        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return Optional.empty();
        }

        PersistentDataContainer container = itemMeta.getPersistentDataContainer();
        return Optional.of(Keys.BEE_TYPE.get(container, BeeTypeDataType.INSTANCE, BeeType.NORMAL));
    }

    @Override
    public Optional<BeeType> getBeeTypeFromEntity(LivingEntity entity) {
        if (entity == null || entity.getType() != EntityType.BEE) {
            return Optional.empty();
        }
        PersistentDataContainer data = entity.getPersistentDataContainer();
        return Optional.of(Keys.BEE_TYPE.get(data, BeeTypeDataType.INSTANCE, BeeType.NORMAL));
    }

    @Override
    public boolean spawnBee(Location location, @NotNull BeeType beeType, CreatureSpawnEvent.SpawnReason reason, boolean baby, boolean nectar) {
        return this.spawnBee(location, new BeeDataImpl(beeType, nectar, !baby, null), reason);
    }

    @Override
    public boolean spawnBee(Location location, @NotNull BeeData data, CreatureSpawnEvent.SpawnReason reason) {
        Bee bee = location.getWorld().createEntity(location, Bee.class);

        if(!data.isAdult())
            bee.setBaby();

        bee.setHasNectar(data.hasNectar());
        // Before the patch, which gives the name of the type to a bee without a name
        bee.customName(data.name());

        this.patchBee(bee, data.type());

        return bee.spawnAt(location, reason);
    }

    @Override
    public Optional<Component> getGivenName(@NotNull Bee bee) {
        BeeType beeType = Keys.BEE_TYPE.get(bee.getPersistentDataContainer(), BeeTypeDataType.INSTANCE, BeeType.NORMAL);
        return Optional.ofNullable(bee.customName()).filter(name -> !this.isPluginName(bee, name, beeType));
    }

    @Override
    public void patchBee(Bee bee, @NotNull BeeType beeType) {

        PersistentDataContainer data = bee.getPersistentDataContainer();
        BeeType previous = Keys.BEE_TYPE.get(data, BeeTypeDataType.INSTANCE, BeeType.NORMAL);
        Keys.BEE_TYPE.set(data, BeeTypeDataType.INSTANCE, beeType);

        if(!beeType.isUnknown()) {
            boolean normal = beeType.equals(BeeType.NORMAL);
            Optional<ModelHook> models = Hooks.models();
            boolean textured = !normal && models.map(hook -> hook.overrideModel(bee, beeType)).orElse(false);
            if (!textured) {
                models.ifPresent(hook -> hook.removeModel(bee));
            }
            this.updateVisibility(bee, textured && models.get().needsInvisibleBee());
            // A normal bee and a model have no name from the plugin
            this.updateName(bee, previous, normal || textured ? null : MiniMessageHelper.parse(beeType.displayName()));
        }

        Goal<@NotNull Creature> temptGoal = Bukkit.getMobGoals().getGoal(bee, VanillaGoal.TEMPT);
        if (temptGoal != null) {
            Bukkit.getMobGoals().removeGoal(bee, temptGoal);
        }
        Goal<@NotNull Bee> pollinateGoal = Bukkit.getMobGoals().getGoal(bee, VanillaGoal.BEE_POLLINATE);
        if (pollinateGoal != null) {
            Bukkit.getMobGoals().removeGoal(bee, pollinateGoal);
        }
        this.replaceGoal(bee, 4, new BeePollinateGoal(this.getPlugin(), bee, beeType::isFlower));
        this.replaceGoal(bee, 3, new BeeTemptGoal(this.getPlugin(), bee, 1.25F, beeType::isFood));

        BeeMutateGoal mutateGoal = new BeeMutateGoal(this.getPlugin(), bee, beeType);
        if (this.getPlugin().getSettings(BreedSettings.class).canMutate(beeType)) {
            this.replaceGoal(bee, 2, mutateGoal);
        } else {
            Bukkit.getMobGoals().removeGoal(bee, mutateGoal.getKey());
        }
    }

    // Being invisible is saved with the bee. It is only undone when we did it: a potion or another plugin can hide a bee too.
    private void updateVisibility(Bee bee, boolean hidden) {
        PersistentDataContainer data = bee.getPersistentDataContainer();
        if (hidden) {
            if (!bee.isInvisible() || bee.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
                Keys.BEE_HIDDEN_BY_MODEL.set(data, PersistentDataType.BOOLEAN, true);
            }
            bee.setInvisible(true);
        } else if (Keys.BEE_HIDDEN_BY_MODEL.get(data, PersistentDataType.BOOLEAN).isPresent()) {
            Keys.BEE_HIDDEN_BY_MODEL.remove(data);
            bee.setInvisible(false);
        }
    }

    // Only a bee without a name, or with one the plugin gave, is renamed. A null name removes the one of the plugin.
    private void updateName(Bee bee, BeeType previous, @Nullable Component name) {
        Component current = bee.customName();
        if (current != null && !this.isPluginName(bee, current, previous)) {
            return;
        }

        PersistentDataContainer data = bee.getPersistentDataContainer();
        if (name != null) {
            bee.customName(name);
            bee.setCustomNameVisible(true);
            // Read back from the bee: this is what it will hold after being saved
            Keys.BEE_NAME.set(data, PersistentDataType.STRING, MiniMessageHelper.unparse(bee.customName()));
        } else if (current != null) {
            bee.customName(null);
            bee.setCustomNameVisible(false);
            Keys.BEE_NAME.remove(data);
        }
    }

    private boolean isPluginName(Bee bee, Component current, BeeType previous) {
        String applied = Keys.BEE_NAME.get(bee.getPersistentDataContainer(), PersistentDataType.STRING).orElse(null);
        if (applied == null) {
            // Bees of older versions do not remember it: only the current name of their type is known to be ours
            if (previous.equals(BeeType.NORMAL) || previous.isUnknown()) {
                return false;
            }
            applied = MiniMessageHelper.unparse(MiniMessageHelper.parse(previous.displayName()));
        }
        return applied.equals(MiniMessageHelper.unparse(current));
    }

    @Override
    public void patchBees() {
        for (World world : Bukkit.getWorlds()) {
            for (Bee bee : world.getEntitiesByClass(Bee.class)) {
                this.getBeeTypeFromEntity(bee).ifPresent(beeType -> this.patchBee(bee, beeType));
            }
        }
    }

    // A bee is patched several times (spawn, chunk load, breeding): the goal of the previous patch must not stay.
    private void replaceGoal(Bee bee, int priority, Goal<@NotNull Bee> goal) {
        Bukkit.getMobGoals().removeGoal(bee, goal.getKey());
        Bukkit.getMobGoals().addGoal(bee, priority, goal);
    }

    @Override
    public @NotNull BeeType computeChildType(@NotNull BeeType mother, @NotNull BeeType father, @NotNull Location location) {
        if (mother.isUnknown()) {
            return father.isUnknown() ? BeeType.NORMAL : father;
        }
        if (father.isUnknown()) {
            return mother;
        }

        List<String> parentsIds = new ArrayList<>();
        parentsIds.add(mother.type());
        parentsIds.add(father.type());
        parentsIds.sort(String::compareTo);

        Breed breed = this.getPlugin().getSettings(BreedSettings.class).breeds()
                .stream()
                .filter(breedChecked -> {
                    List<String> configParents = new ArrayList<>(breedChecked.parents());
                    if (configParents.size() != 2) return false;
                    configParents.sort(String::compareTo);
                    return configParents.equals(parentsIds) && breedChecked.conditions().test(location);
                })
                .findFirst()
                .orElse(null);

        if (breed != null && Math.random() < breed.chance()) {
            return this.getPlugin().getSettings(GlobalSettings.class).getBeeType(breed.child())
                    .orElse(Math.random() < 0.5 ? mother : father);
        }

        return Math.random() < 0.5 ? mother : father;
    }

    @Override
    public boolean canFeed(@NotNull Bee bee) {
        return bee.isAdult() ? bee.canBreed() && !bee.isLoveMode() : !bee.getAgeLock();
    }

    @Override
    public void feed(@NotNull Player player, Bee bee) {
        if(!this.canFeed(bee)) {
            return;
        }
        if(bee.isAdult()) {
            bee.setLoveModeTicks(600);
            bee.setBreedCause(player.getUniqueId());
            // The client places the hearts itself, above the bee
            bee.playEffect(EntityEffect.LOVE_HEARTS);
        } else {
            // Like the server: a tenth of the remaining time, in whole seconds
            int seconds = (int) (-bee.getAge() / 20 * 0.1f);
            bee.setAge(bee.getAge() + seconds * 20);
            this.growParticles.show(bee);
        }
    }

    @Override
    public void mutate(Bee bee, Mutation mutation, Location to) {
        // Without a child to give, the bee keeps its nectar and the block stays
        this.getPlugin().getSettings(GlobalSettings.class).getBeeType(mutation.child()).ifPresent(beeType -> {
            if (!this.consumeBlock(bee, mutation, to.getBlock())) {
                return;
            }
            bee.setHasNectar(false);
            to.getWorld().dropItem(to, beeType.egg());
        });
    }

    private boolean consumeBlock(Bee bee, Mutation mutation, Block block) {
        // Its content would be lost
        if (block.getState(false) instanceof InventoryHolder holder && !holder.getInventory().isEmpty()) {
            return false;
        }

        ItemProviderHook provider = Hook.getByClass(ItemProviderHook.class).stream()
                .filter(hook -> hook.getBlockName(block) != null)
                .findFirst()
                .orElse(null);
        Block target = provider == null ? this.droppingHalf(block) : block;
        if (!new BeeMutateEvent(bee, mutation, target).callEvent()
                || !new EntityChangeBlockEvent(bee, target, Material.AIR.createBlockData()).callEvent()) {
            return false;
        }
        if (provider == null) {
            target.setType(Material.AIR);
            return true;
        }
        try {
            return provider.removeBlock(target);
        } catch (RuntimeException | LinkageError e) {
            // The server deletes an entity whose goals throw an error. Bees try again: one log is enough for each hook.
            if (this.failingHooks.add(provider)) {
                this.getPlugin().getSLF4JLogger().error("{} could not remove the block of a mutation, its next errors are not logged", provider.getClass().getSimpleName(), e);
            }
            return false;
        }
    }

    // The server breaks the second half of a door, a bed or a tall flower: the half that drops the item has to go first.
    private Block droppingHalf(Block block) {
        BlockData data = block.getBlockData();
        Block other = block;
        if (data instanceof Bed bed && bed.getPart() == Bed.Part.FOOT) {
            other = block.getRelative(bed.getFacing());
        } else if (data instanceof Bisected half && half.getHalf() == Bisected.Half.TOP
                && !(data instanceof Stairs) && !(data instanceof TrapDoor)) {
            other = block.getRelative(BlockFace.DOWN);
        }
        return other.getType() == block.getType() ? other : block;
    }

}
