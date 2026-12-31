package com.github.karmadeb.locklogin.neo.bukkit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LockLoginLoggerTest {

	@Test
	void replacesTheFirstAvailablePlaceholderForEachArgument() {
		assertEquals("Hello X and Y", LockLoginLogger.processMessage("Hello {} and {}", "X", "Y"));
	}

	@Test
	void treatsDoubledBracesAsEscapedBraces() {
		assertEquals("{}", LockLoginLogger.processMessage("{{}}", "X"));
		assertEquals("{X}", LockLoginLogger.processMessage("{{{}}}", "X"));
		assertEquals("{{}}", LockLoginLogger.processMessage("{{{{}}}}", "X"));
		assertEquals("{} X", LockLoginLogger.processMessage("{{}} {}", "X"));
	}

	@Test
	void backslashParityControlsPlaceholderEscaping() {
		assertEquals("{}", LockLoginLogger.processMessage("\\{}", "X"));
		assertEquals("\\X", LockLoginLogger.processMessage("\\\\{}", "X"));
		assertEquals("\\\\{}", LockLoginLogger.processMessage("\\\\\\{}", "X"));
	}

	@Test
	void escapedPlaceholderDoesNotConsumeArgument() {
		assertEquals("{} X", LockLoginLogger.processMessage("\\{} {}", "X"));
	}
}