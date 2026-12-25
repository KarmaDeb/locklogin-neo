package com.github.karmadeb.locklogin.neo.api.protocol.updater;

import com.github.karmadeb.locklogin.neo.api.protocol.updater.release.Release;
import io.github.milkdrinkers.javasemver.Range;
import io.github.milkdrinkers.javasemver.Version;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * The version log allows to keep track of all the history
 * of versions released for LockLogin.
 */
public final class VersionLog {

	private final Release current;
	private final NavigableSet<Release> history = new TreeSet<>();

	/**
	 * Creates a new version log
	 * @param current the current version
	 * @param history the version history
	 */
	@Contract("null, _ -> fail; _, null -> fail")
	public VersionLog(final Version current, final NavigableSet<Release> history) {
		this.current = history.stream().filter(v -> v.version().equals(current)).findAny()
				.orElse(null);
		this.history.addAll(Objects.requireNonNull(history));
	}

	/**
	 * Get if the current version is also the
	 * latest available
	 * @return if the plugin is updated
	 */
	public boolean updated() {
		if (this.current == null) {
			return false;
		}

		return this.latest()
				.map(l -> l.equals(this.current))
				.orElse(false);
	}

	/**
	 * Get the current release
	 * @return the current release
	 */
	@NotNull
	public Optional<Release> current() {
		return Optional.ofNullable(this.current);
	}

	/**
	 * Get the latest available release
	 * @return the latest release
	 */
	@NotNull
	public Optional<Release> latest() {
		if (this.history.isEmpty()) {
			return Optional.empty();
		}

		return Optional.of(this.history.getLast());
	}

	/**
	 * Get the first available release
	 * @return the first release
	 */
	@NotNull
	public Optional<Release> first() {
		if (this.history.isEmpty()) {
			return Optional.empty();
		}

		return Optional.of(this.history.getFirst());
	}

	/**
	 * Get all the releases since (exclusive) the specified version
	 * @param version the version (exclusive) to start from
	 * @return the release history
	 */
	@Contract("null -> fail")
	public @NotNull @Unmodifiable NavigableSet<Release> since(final Release version) {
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
	public Optional<Release> next(final Release since, final Predicate<Release> filter) {
		Objects.requireNonNull(since);
		if (filter == null) {
			NavigableSet<Release> set = this.since(since);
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
	public Optional<Release> next(final Predicate<Release> filter) {
		Release since = this.current().or(this::first).orElse(null);
		if (since == null) {
			return Optional.empty();
		}

		return this.next(since, filter);
	}

	/**
	 * Get the next release which impact matches the one
	 * provided
	 * @param impact the impact
	 * @return the next release with the same impact
	 */
	@NotNull
	public Optional<Release> next(final Release.Impact impact) {
		return this.next(u -> u.impact().equals(impact));
	}

	/**
	 * Filter all the versions using the specified qualifier.
	 * I.E: {@code >=1.0.0 <=5.0.0 # versions in range 1.0.0 <-> 5.0.0}
	 * @param qualifier the version qualifier
	 * @return the versions which match the filter
	 */
	@Contract("null -> fail")
	public @NotNull @Unmodifiable NavigableSet<Release> filter(final String qualifier) {
		Objects.requireNonNull(qualifier);

		return this.history
				.stream()
				.filter(v -> v.version().satisfies(qualifier))
				.collect(Collectors.collectingAndThen(
						Collectors.toCollection(TreeSet::new),
						Collections::unmodifiableNavigableSet
				));
	}

	/**
	 * Filter all the versions which matches the specified range
	 * @param range the range
	 * @return the filtered versions
	 */
	@Contract("null -> fail")
	public @NotNull @Unmodifiable NavigableSet<Release> filter(final Range range) {
		Objects.requireNonNull(range);

		return this.history
				.stream()
				.filter(v -> v.version().satisfies(range))
				.collect(Collectors.collectingAndThen(
						Collectors.toCollection(TreeSet::new),
						Collections::unmodifiableNavigableSet
				));
	}
}
