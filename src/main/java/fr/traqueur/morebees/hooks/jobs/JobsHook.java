package fr.traqueur.morebees.hooks.jobs;

import com.gamingmesh.jobs.Jobs;
import com.gamingmesh.jobs.actions.BlockCollectInfo;
import com.gamingmesh.jobs.container.ActionInfo;
import com.gamingmesh.jobs.container.ActionType;
import com.gamingmesh.jobs.container.JobsPlayer;
import fr.traqueur.morebees.api.BeePlugin;
import fr.traqueur.morebees.api.hooks.Hook;
import fr.traqueur.morebees.api.models.BeeType;
import net.Zrips.CMILib.Items.CMIMaterial;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public class JobsHook implements Hook {
    @Override
    public void onEnable(BeePlugin plugin) {
        plugin.getSLF4JLogger().info("Jobs hook enabled successfully!");
    }

    /**
     * Counts one Jobs action per collected comb: {@code <type>_honeycomb} when a job of the player pays
     * for it, else {@code HONEYCOMB}. Jobs refuses some custom names, so these bees are paid as vanilla ones.
     */
    public void collectHoneycomb(Player player, Block beehive, BeeType type, int amount) {
        JobsPlayer jobsPlayer = Jobs.getPlayerManager().getJobsPlayer(player);
        if (jobsPlayer == null) {
            return;
        }
        ActionInfo action = new MoreBeesActionInfo(type);
        if (!this.isPaid(jobsPlayer, action)) {
            action = new BlockCollectInfo(CMIMaterial.HONEYCOMB, ActionType.COLLECT);
        }
        for (int i = 0; i < amount; i++) {
            Jobs.action(jobsPlayer, action, beehive);
        }
    }

    private boolean isPaid(JobsPlayer jobsPlayer, ActionInfo action) {
        return jobsPlayer.getJobProgression().stream()
                .anyMatch(progression -> progression.getJob().getJobInfo(action, progression.getLevel()) != null);
    }

}
