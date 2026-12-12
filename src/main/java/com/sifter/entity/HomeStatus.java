package com.sifter.entity;

// An enum is a type with a short, fixed list of allowed values - and
// nothing else. A Sifter's home can be in exactly one of these three
// situations, which is easier to get right than a pile of true/false flags
// (a boolean can't say "has no home" and "had one but left" differently).
public enum HomeStatus {
	// Hasn't built a home yet (or has just settled somewhere new).
	NO_HOME,
	// Built a home and still lives in it.
	LIVED_IN,
	// Built a home, ran out of sculk nearby and left it behind.
	ABANDONED
}
