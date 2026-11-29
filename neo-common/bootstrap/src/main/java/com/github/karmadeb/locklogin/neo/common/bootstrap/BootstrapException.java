package com.github.karmadeb.locklogin.neo.common.bootstrap;

import org.jetbrains.annotations.Contract;

import java.util.Objects;

public class BootstrapException extends RuntimeException {

	@Contract("null -> fail")
	public BootstrapException(final String message) {
		super(Objects.requireNonNull(message));
	}

	@Contract("null, _ -> fail; _, null -> fail")
	public BootstrapException(final String message, final Throwable cause) {
		super(Objects.requireNonNull(message), Objects.requireNonNull(cause));
	}

	@Contract("null, _ -> fail; _, null -> fail")
	public BootstrapException suppressing(final Throwable cause, final String message) {
		BootstrapException exception = new BootstrapException(message);
		exception.addSuppressed(Objects.requireNonNull(cause));

		return exception;
	}
}
