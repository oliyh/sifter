package com.sifter.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

// Questions about sculk that more than one part of the Sifter asks:
// "is this block something we mine?" and "is there any of it around here?"
public class SculkBlocks {

	// MoveToBlockGoal (which MineSculkGoal is built on) only looks one
	// block up and down by default. The radar looks exactly as far as the
	// miner can, so "radar says yes" always means "the miner can reach it".
	private static final int VERTICAL_RANGE = 1;

	private SculkBlocks() {
	}

	public static boolean isMinable(BlockState state) {
		return state.is(Blocks.SCULK) || state.is(Blocks.SCULK_VEIN) || state.is(Blocks.SCULK_CATALYST);
	}

	// Checks every block in a flat slab around the centre. About 11,000
	// blocks for a range of 30 - fine once every few seconds, far too slow
	// to do every tick.
	public static boolean isNear(LevelReader level, BlockPos centre, int range) {
		BlockPos corner1 = centre.offset(-range, -VERTICAL_RANGE, -range);
		BlockPos corner2 = centre.offset(range, VERTICAL_RANGE, range);
		for (BlockPos pos : BlockPos.betweenClosed(corner1, corner2)) {
			if (isMinable(level.getBlockState(pos))) {
				return true;
			}
		}
		return false;
	}
}