package com.gmail.nossr50.runnables.skills;

import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.scheduler.BukkitRunnable;

public class HerbalismBlockUpdaterTask extends BukkitRunnable {
    private final BlockState blockState;

    public HerbalismBlockUpdaterTask(BlockState blockState) {
        this.blockState = blockState;
    }

    @Override
    public void run() {
        // The break and replant happen on separate ticks. Never load a chunk
        // or overwrite water, a replacement block or another player's crop.
        if (blockState.getWorld().isChunkLoaded(blockState.getX() >> 4, blockState.getZ() >> 4)
                && blockState.getBlock().getType() == Material.AIR) {
            blockState.update(true);
        }
    }
}
