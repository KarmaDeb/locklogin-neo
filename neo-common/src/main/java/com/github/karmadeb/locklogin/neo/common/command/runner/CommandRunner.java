package com.github.karmadeb.locklogin.neo.common.command.runner;

import com.github.karmadeb.locklogin.neo.common.command.sender.AgnosticCommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;

/**
 * The command runner is a simple interface which allows to
 * execute certain operations for a player
 */
public interface CommandRunner {

	/**
	 * Get the command label
	 * @return the label
	 */
	@NotNull
	String label();

	/**
	 * Execute the command
	 * @param sender the entity who issued the
	 *               command first
	 * @param args the command arguments
	 * @throws Exception if there's any problem during execution
	 */
	void apply(final @NotNull AgnosticCommandSender sender, final @NotNull @Unmodifiable List<String> args) throws Exception;

	/**
	 * When this is false, if the command is issued
	 * by anyone who is not a player, it will fail
	 * with a generic message indicating that the command
	 * must be run by players
	 * @return if the command is for players only
	 */
	default boolean playerOnly() {
		return false;
	}
}
