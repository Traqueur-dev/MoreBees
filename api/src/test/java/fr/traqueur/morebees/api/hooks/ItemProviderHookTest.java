package fr.traqueur.morebees.api.hooks;

import fr.traqueur.morebees.api.BeePlugin;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemProviderHookTest {

    @Test
    void aHookThatOnlyNamesBlocksReplacesThemWithAir() {
        List<Object> types = new ArrayList<>();
        Block block = (Block) Proxy.newProxyInstance(Block.class.getClassLoader(), new Class<?>[]{Block.class},
                (proxy, method, args) -> {
                    assertEquals("setType", method.getName());
                    types.add(args[0]);
                    return null;
                });

        assertTrue(new NamingHook().removeBlock(block));
        assertEquals(List.of(Material.AIR), types);
    }

    private static class NamingHook implements ItemProviderHook {
        @Override
        public String getItemName(ItemStack item) {
            return null;
        }

        @Override
        public String getBlockName(Block block) {
            return "plugin:flower";
        }

        @Override
        public ItemStack getItemFromId(String id) {
            return null;
        }

        @Override
        public void onEnable(BeePlugin plugin) {
        }
    }
}
