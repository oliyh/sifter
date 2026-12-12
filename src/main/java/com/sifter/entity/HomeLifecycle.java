package com.sifter.entity;

// The rules for how a home's status changes, as a pure function: current
// status plus what's going on around the Sifter in, new status out. No
// world, no entity - which means we can test every rule with a table of
// examples.
public class HomeLifecycle {

	private HomeLifecycle() {
	}

	public static HomeStatus next(HomeStatus current, boolean sculkNearby, boolean atHome) {
		return switch (current) {
			// Nothing to leave behind yet. (Building a home is what moves a
			// Sifter out of NO_HOME - see BuildHomeGoal.)
			case NO_HOME -> HomeStatus.NO_HOME;
			// No sculk left? Once the Sifter has made it home, give up on it.
			case LIVED_IN -> (!sculkNearby && atHome) ? HomeStatus.ABANDONED : HomeStatus.LIVED_IN;
			// Found sculk again: ready to settle and build somewhere new.
			case ABANDONED -> sculkNearby ? HomeStatus.NO_HOME : HomeStatus.ABANDONED;
		};
	}
}