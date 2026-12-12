package com.sifter.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HomeLifecycleTest {

	@Test
	void aSifterWithNoHomeStaysThatWayWhateverHappens() {
		assertEquals(HomeStatus.NO_HOME, HomeLifecycle.next(HomeStatus.NO_HOME, true, true));
		assertEquals(HomeStatus.NO_HOME, HomeLifecycle.next(HomeStatus.NO_HOME, false, false));
	}

	@Test
	void aHomeIsKeptWhileThereIsSculkNearby() {
		assertEquals(HomeStatus.LIVED_IN, HomeLifecycle.next(HomeStatus.LIVED_IN, true, true));
		assertEquals(HomeStatus.LIVED_IN, HomeLifecycle.next(HomeStatus.LIVED_IN, true, false));
	}

	@Test
	void aHomeIsKeptUntilTheSifterActuallyGetsThere() {
		assertEquals(HomeStatus.LIVED_IN, HomeLifecycle.next(HomeStatus.LIVED_IN, false, false));
	}

	@Test
	void noSculkAndAtHomeMeansAbandoned() {
		assertEquals(HomeStatus.ABANDONED, HomeLifecycle.next(HomeStatus.LIVED_IN, false, true));
	}

	@Test
	void anAbandonedHomeStaysAbandonedWhileThereIsStillNoSculk() {
		assertEquals(HomeStatus.ABANDONED, HomeLifecycle.next(HomeStatus.ABANDONED, false, false));
		assertEquals(HomeStatus.ABANDONED, HomeLifecycle.next(HomeStatus.ABANDONED, false, true));
	}

	@Test
	void findingSculkAfterAbandoningMeansTimeToSettleAgain() {
		assertEquals(HomeStatus.NO_HOME, HomeLifecycle.next(HomeStatus.ABANDONED, true, false));
    }
}