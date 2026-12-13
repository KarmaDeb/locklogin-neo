package com.github.karmadeb.locklogin.neo.common.updater;

import com.github.karmadeb.locklogin.neo.common.updater.Update.Impact;
import io.github.milkdrinkers.javasemver.Version;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class History {

	private final Update current;
	private final NavigableSet<Update> history = new TreeSet<>();

	@Contract("null, _ -> fail; _, null -> fail")
	public History(final Version current, final NavigableSet<Update> history) {
		this.current = history.stream().filter(v -> v.version().equals(current)).findAny()
				.orElse(null);
		this.history.addAll(Objects.requireNonNull(history));
	}

	public boolean updated() {
		if (this.current == null) {
			return false;
		}

		return this.latest()
				.map(l -> l.equals(this.current))
				.orElse(false);
	}

	@NotNull
	public Optional<Update> current() {
		return Optional.ofNullable(this.current);
	}

	@NotNull
	public Optional<Update> latest() {
		if (this.history.isEmpty()) {
			return Optional.empty();
		}

		return Optional.of(this.history.getLast());
	}

	@NotNull
	public Optional<Update> first() {
		if (this.history.isEmpty()) {
			return Optional.empty();
		}

		return Optional.of(this.history.getFirst());
	}

	@Contract("null -> fail")
	public @NotNull @Unmodifiable NavigableSet<Update> since(final Update version) {
		Objects.requireNonNull(version);
		return this.history
				.stream()
				.filter(v -> v.version().isGreaterThan(version.version()))
				.collect(Collectors.collectingAndThen(
						Collectors.toCollection(TreeSet::new),
						Collections::unmodifiableNavigableSet
				));
	}

	/**
	 * Get the next update which passes the specified
	 * predicate as a filter
	 * @param since the update to use for star
	 * @param filter the filter to apply
	 * @return the next update, or empty optional
	 * if none or none match
	 */
	@Contract("null, _ -> fail;")
	public Optional<Update> next(final Update since, final Predicate<Update> filter) {
		Objects.requireNonNull(since);
		if (filter == null) {
			NavigableSet<Update> set = this.since(since);
			if (set.isEmpty()) {
				return Optional.empty();
			}

			return Optional.of(set.first());
		}

		return this.since(since)
				.stream()
				.filter(filter)
				.findFirst();
	}

	/**
	 * Get the next update which passes the specified
	 * predicate as a filter
	 * @param filter the filter to apply
	 * @return the next update, or empty optional
	 * if none or none match
	 */
	public Optional<Update> next(final Predicate<Update> filter) {
		Update since = this.current().or(this::first).orElse(null);
		if (since == null) {
			return Optional.empty();
		}

		return this.next(since, filter);
	}

	/**
	 * Get the next critical update since the current
	 * version. If no critical update has been released,
	 * this method returns an empty optional
	 * @return the next critical version
	 */
	@NotNull
	public Optional<Update> nextCritical() {
		return this.next(u -> u.impact().equals(Impact.CRITICAL));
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

	static History merge(final Version current, final Collection<History> histories) {
		Objects.requireNonNull(histories);

		NavigableSet<Update> merged = new TreeSet<>();
		for (History history : histories) {
			merged.addAll(Objects.requireNonNull(history).history);
		}

		return new History(current, merged);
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
