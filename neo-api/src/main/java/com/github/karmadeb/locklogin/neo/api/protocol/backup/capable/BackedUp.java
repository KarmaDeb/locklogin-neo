package com.github.karmadeb.locklogin.neo.api.protocol.backup.capable;

import io.github.milkdrinkers.javasemver.Version;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.jetbrains.annotations.NotNull;

import java.io.Serializable;

/**
 * A backed up object is a representative object
 * which is stored as backup data
 * @apiNote This API is currently not implemented and will most likely
 * not be implemented in a long run
 */
@Experimental
public interface BackedUp extends Serializable {

	/**
	 * Get the backed up version
	 * @return the version of the data
	 */
	@NotNull
	Version version();
}
