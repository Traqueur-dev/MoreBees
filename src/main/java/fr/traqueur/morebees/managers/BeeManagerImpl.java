package fr.traqueur.morebees.managers;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.VanillaGoal;
import fr.traqueur.morebees.api.managers.BeeManager;
import fr.traqueur.morebees.api.models.BeeType;
import fr.traqueur.morebees.api.models.Breed;
import fr.traqueur.morebees.api.models.Mutation;
import fr.traqueur.morebees.api.serialization.Keys;
import fr.traqueur.morebees.api.serialization.datas.BeeTypeDataType;
import fr.traqueur.morebees.api.settings.BreedSettings;
import fr.traqueur.morebees.api.settings.GlobalSettings;
import fr.traqueur.morebees.api.util.MiniMessageHelper;
import fr.traqueur.morebees.goals.BeePollinateGoal;
import fr.traqueur.morebees.goals.BeeTemptGoal;
import fr.traqueur.morebees.hooks.Hooks;
import fr.traqueur.morebees.hooks.modelengine.ModelEngineHook;
import fr.traqueur.morebees.listeners.BeeListener;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.impl.domains.ItemRecipe;
import fr.traqueur.recipes.impl.domains.recipes.RecipeBuilder;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class BeeManagerImpl implements BeeManager {

    public BeeManagerImpl() {

        this.getPlugin().registerListener(new BeeListener(this.getPlugin()));

        Bukkit.getScheduler().runTask(this.getPlugin(), () -> {

            this.registerRecipes();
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
        ItemStack resource = item("product.additional", bee::productItem);

        ItemRecipe honeyToBlock = new RecipeBuilder()
                .setType(RecipeType.CRAFTING_SHAPED)
                .setName(type + "_honeyblock")
                .setResult(honeyBlock)
                .setAmount(1)
                .setPattern(
                        "HH ",
                        "HH ",
                        "   "
                )
                .addIngredient(honey, 'H', true)
                .build();

        ItemRecipe blockToHoney = new RecipeBuilder()
                .setType(RecipeType.CRAFTING_SHAPELESS)
                .setName(type + "_block_to_honey")
                .setResult(honey)
                .setAmount(4)
                .addIngredient(honeyBlock, true)
                .build();

        ItemRecipe honeyToResource = new RecipeBuilder()
                .setType(RecipeType.CRAFTING_SHAPELESS)
                .setName(type + "_honey_to_resource")
                .setResult(resource)
                .setAmount(1)
                .addIngredient(honey, true)
                .build();

        // addRecipe can keep a recipe with an invalid key in its list and then fail for all the next ones.
        honeyToResource.getKey();
        this.getPlugin().getRecipesAPI().addRecipe(honeyToResource);
        this.getPlugin().getRecipesAPI().addRecipe(blockToHoney);
        this.getPlugin().getRecipesAPI().addRecipe(honeyToBlock);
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
        Bee bee = location.getWorld().createEntity(location, Bee.class);

        if(baby)
            bee.setBaby();

        bee.setHasNectar(nectar);

        this.patchBee(bee, beeType);

        return bee.spawnAt(location, reason);
    }

    @Override
    public void patchBee(Bee bee, @NotNull BeeType beeType) {

        PersistentDataContainer data = bee.getPersistentDataContainer();
        BeeType previous = Keys.BEE_TYPE.get(data, BeeTypeDataType.INSTANCE, BeeType.NORMAL);
        Keys.BEE_TYPE.set(data, BeeTypeDataType.INSTANCE, beeType);

        if(!beeType.isUnknown()) {
            boolean normal = beeType.equals(BeeType.NORMAL);
            Optional<ModelEngineHook> hookOptional = Hooks.MODEL_ENGINE.get();
            boolean textured = !normal && hookOptional.map(hook -> hook.overrideModel(bee, beeType)).orElse(false);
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
    public @NotNull BeeType computeChildType(@NotNull BeeType mother, @NotNull BeeType father) {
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
                    return configParents.equals(parentsIds);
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
        return !bee.isAdult() || (bee.canBreed() && !bee.isLoveMode());
    }

    @Override
    public void feed(@NotNull Player player, Bee bee) {
        if(!this.canFeed(bee)) {
            return;
        }
        if(bee.canBreed()) {
            bee.getWorld().spawnParticle(Particle.HEART,
                    bee.getLocation().add(0, 0.1, 0),
                    7, 0.5, 0.5, 0.5, 0);
            bee.setLoveModeTicks(600);
            bee.setBreedCause(player.getUniqueId());
        } else {
            bee.setAge(bee.getAge() - ((int) (bee.getAge() * 0.1)));
        }
    }

    @Override
    public void mutate(Bee bee, Mutation mutation, Location to) {
        // Without a child to give, the bee keeps its nectar and the block stays
        this.getPlugin().getSettings(GlobalSettings.class).getBeeType(mutation.child()).ifPresent(beeType -> {
            bee.setHasNectar(false);
            to.getBlock().setType(Material.AIR);
            to.getWorld().dropItem(to, beeType.egg());
        });
    }

}
