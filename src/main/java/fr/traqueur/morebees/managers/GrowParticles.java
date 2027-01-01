package fr.traqueur.morebees.managers;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Bee;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The green particles around a baby that was fed, as the server shows them: one every 4 ticks, for 2 seconds.
 * The API has no way to ask the server for them.
 */
class GrowParticles {

    private static final int AMOUNT = 10;
    private static final long PERIOD = 4L;

    private final Plugin plugin;
    private final Random random = new Random();
    private final Set<UUID> growing = new HashSet<>();

    GrowParticles(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Starts the particles of a bee. Nothing is added when they are already there.
     */
    void show(Bee bee) {
        if (!this.growing.add(bee.getUniqueId())) {
            return;
        }
        new BukkitRunnable() {
            private int left = AMOUNT;

            @Override
            public void run() {
                if (bee.isValid()) {
                    GrowParticles.this.spawn(bee);
                    this.left--;
                }
                if (this.left == 0 || !bee.isValid()) {
                    GrowParticles.this.growing.remove(bee.getUniqueId());
                    this.cancel();
                }
            }
        }.runTaskTimer(this.plugin, 1L, PERIOD);
    }

    private void spawn(Bee bee) {
        double width = bee.getWidth();
        Location location = bee.getLocation().add(
                this.random.nextDouble(-width, width),
                0.5 + this.random.nextDouble(bee.getHeight()),
                this.random.nextDouble(-width, width));
        // Not forced: the distance and the settings of the player count, as for the other animals
        bee.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, location, 1, 0, 0, 0, 0, null, false);
    }
}
