package fr.traqueur.morebees.hooks.jobs;

import com.gamingmesh.jobs.Jobs;
import com.gamingmesh.jobs.actions.BlockCollectInfo;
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
        	plugin.getLogger().info("Hooking into Jobs plugin...");
        	plugin.getLogger().info("Successfully hooked into Jobs plugin!");
    }

    public void collectHoneycomb(Player player, Block beehive, BeeType type, int amount) {
        JobsPlayer jobsPlayer = Jobs.getPlayerManager().getJobsPlayer(player);
        for (int i = 0; i < amount; i++) {
            Jobs.action(jobsPlayer, new MoreBeesActionInfo(type), beehive);
            Jobs.action(jobsPlayer, new BlockCollectInfo(CMIMaterial.HONEYCOMB, ActionType.COLLECT), beehive);
        }
    }

}
