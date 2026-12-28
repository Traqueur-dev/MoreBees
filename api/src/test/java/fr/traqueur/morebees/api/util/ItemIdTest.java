package fr.traqueur.morebees.api.util;

import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.Logger;
import fr.traqueur.morebees.api.hooks.Hook;
import fr.traqueur.morebees.api.hooks.ItemProviderHook;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemIdTest {

    @Test
    void anUnknownItemIdIsNamedInTheError() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Util.getItemFromId("plugin:missing_item"));

        assertTrue(error.getMessage().contains("'plugin:missing_item'"), error.getMessage());
    }

    @Test
    void anIncompatibleHookIsRemovedInsteadOfFailing() {
        Logger.init(NOPLogger.NOP_LOGGER, false);
        ItemProviderHook hook = new IncompatibleHook();
        Hook.HOOKS.add(hook);

        assertThrows(IllegalArgumentException.class, () -> Util.getItemFromId("plugin:item"));
        assertFalse(Hook.HOOKS.contains(hook));
    }

    private static class IncompatibleHook implements ItemProviderHook {
        @Override
        public String getItemName(ItemStack item) {
            return null;
        }

        @Override
        public String getBlockName(Block block) {
            return null;
        }

        @Override
        public ItemStack getItemFromId(String id) {
            throw new NoSuchMethodError("removed method");
        }

        @Override
        public void onEnable(BeePlugin plugin) {
        }
    }
}
