package com.sifter.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

// The opposite of BuildHomeGoal: takes the bed and the sapling away but
// leaves the crafting table, furnace and (empty) flower pot standing, so
// you can tell a Sifter used to live here. Like the goal, it touches the
// live world, so we check it by playing.
public class AbandonedHome {

	private AbandonedHome() {
	}

	public static void strip(Level level, BlockPos anchor) {
		for (BlockPos offset : HomeLayout.bedOffsets()) {
			level.setBlock(anchor.offset(offset), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
		}
		level.setBlockAndUpdate(anchor.offset(HomeLayout.POTTED_SAPLING), Blocks.FLOWER_POT.defaultBlockState());
	}
}