package com.gmail.nossr50.runnables;

import java.util.List;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.util.BlockUtils;

public class PistonTrackerTask extends BukkitRunnable {
    private List<Block> blocks;
    private BlockFace direction;
    private Block futureEmptyBlock;

    public PistonTrackerTask(List<Block> blocks, BlockFace direction, Block futureEmptyBlock) {
        this.blocks = blocks;
        this.direction = direction;
        this.futureEmptyBlock = futureEmptyBlock;
    }

    @Override
    public void run() {
        // Check to see if futureEmptyBlock is empty - if it isn't; the blocks didn't move
        if (!BlockUtils.isPistonPiece(futureEmptyBlock.getState())) {
            return;
        }

        if (MCMMO.getPlaceStore().isTrue(futureEmptyBlock)) {
            MCMMO.getPlaceStore().setFalse(futureEmptyBlock);
        }

        for (Block b : blocks) {
            Block nextBlock = b.getRelative(direction);

            if (nextBlock.hasMetadata(MCMMO.blockMetadataKey)) {
                MCMMO.getPlaceStore().setTrue(nextBlock);
                nextBlock.removeMetadata(MCMMO.blockMetadataKey, MCMMO.p);
            }
            else if (MCMMO.getPlaceStore().isTrue(nextBlock)) {
                // Block doesn't have metadatakey but isTrue - set it to false
                MCMMO.getPlaceStore().setFalse(nextBlock);
            }
        }
    }
}
