package com.github.karmadeb.locklogin.neo.common.updater;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;
import java.util.stream.Collectors;

public final class History {

	private final NavigableSet<Update> history = new TreeSet<>();

	@Contract("null -> fail")
	public History(final NavigableSet<Update> history) {
		this.history.addAll(Objects.requireNonNull(history));
	}

	@NotNull
	public Optional<Update> getLatest() {
		if (this.history.isEmpty()) {
			return Optional.empty();
		}

		return Optional.of(this.history.getLast());
	}

	@NotNull
	public Optional<Update> getFirst() {
		if (this.history.isEmpty()) {
			return Optional.empty();
		}

		return Optional.of(this.history.getFirst());
	}

	int compareRichness(final History other) {
		Objects.requireNonNull(other);

		int sizeComparison = Integer.compare(this.history.size(), other.history.size());
		if (sizeComparison != 0) {
			return sizeComparison;
		}

		Iterator<Update> thisVersions = this.history.descendingIterator();
		Iterator<Update> otherVersions = other.history.descendingIterator();
		while (thisVersions.hasNext()) {
			int versionComparison = thisVersions.next().compareTo(otherVersions.next());
			if (versionComparison != 0) {
				return versionComparison;
			}
		}

		return 0;
	}

	static History merge(final Collection<History> histories) {
		Objects.requireNonNull(histories);

		NavigableSet<Update> merged = new TreeSet<>();
		for (History history : histories) {
			merged.addAll(Objects.requireNonNull(history).history);
		}
		return new History(merged);
	}

	@Contract("null -> fail")
	public @NotNull @Unmodifiable NavigableSet<Update> filter(final String qualifier) {
		Objects.requireNonNull(qualifier);

		return this.history
				.stream()
				.filter(v -> v.version().satisfies(qualifier))
				.collect(Collectors.collectingAndThen(
						Collectors.toCollection(TreeSet::new),
						Collections::unmodifiableNavigableSet
				));
	}
}
