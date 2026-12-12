package com.sifter.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

// When the Sifter has no sculk left nearby, walk back to its home. Just
// the walking - noticing that it has arrived, and abandoning the home, is
// the SifterEntity's job (see updateHomeStatus there).
public class GoHomeGoal extends Goal {

	private final SifterEntity sifter;
	private final double speedModifier;

	public GoHomeGoal(SifterEntity sifter, double speedModifier) {
		this.sifter = sifter;
		this.speedModifier = speedModifier;
		// This goal moves the Sifter, so it can't run at the same time as
		// another goal that also wants to move it.
		this.setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return sifter.getHomeStatus() == HomeStatus.LIVED_IN
			&& !sifter.isSculkNearby()
			&& sifter.getHomePos() != null;
	}

	@Override
	public boolean canContinueToUse() {
		return canUse() && !sifter.isAtHome();
	}

	@Override
	public void start() {
		BlockPos home = sifter.getHomePos();
		sifter.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, speedModifier);
	}
}