package com.github.karmadeb.locklogin.neo.common.updater;

import io.github.milkdrinkers.javasemver.Version;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.NavigableSet;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoryTest {

	@Test
	void compareRichness_prefersHistoryWithMoreVersions() {
		History moreVersions = history("1.0.0", "2.0.0");
		History newerVersion = history("3.0.0");

		assertTrue(moreVersions.compareRichness(newerVersion) > 0);
	}

	@Test
	void compareRichness_prefersMoreModernVersionsWhenHistorySizesMatch() {
		History olderVersions = history("1.0.0", "2.0.0");
		History newerVersions = history("1.0.0", "3.0.0");

		assertTrue(newerVersions.compareRichness(olderVersions) > 0);
	}

	@Test
	void merge_includesUniqueVersionsFromEveryHistory() {
		History merged = History.merge(Version.of(1, 0, 0), List.of(
				history("1.0.0", "1.0.1"),
				history("1.0.0", "1.0.1", "1.0.2"),
				history("1.0.3")
		));

		assertEquals(1, merged.filter("1.0.0").size());
		assertEquals(1, merged.filter("1.0.1").size());
		assertEquals(1, merged.filter("1.0.2").size());
		assertEquals(1, merged.filter("1.0.3").size());
	}

	private static History history(final String... versions) {
		NavigableSet<Update> updates = new TreeSet<>();
		for (String version : versions) {
			updates.add(new Update(Version.parseLoose(version), new String[0], ZonedDateTime.now(), Update.Impact.SOFT));
		}

		return new History(Version.of(1, 0, 0), updates);
	}
}