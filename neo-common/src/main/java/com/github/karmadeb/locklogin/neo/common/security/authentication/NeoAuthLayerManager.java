package com.github.karmadeb.locklogin.neo.common.security.authentication;

import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayer;
import com.github.karmadeb.locklogin.neo.api.security.authentication.AuthLayerManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock.ReadLock;
import java.util.concurrent.locks.ReentrantReadWriteLock.WriteLock;

@SuppressWarnings("unused")
public class NeoAuthLayerManager implements AuthLayerManager {

	private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
	private final Map<NamespacedIdentity, AuthLayer<?>> layers = new LinkedHashMap<>();

	/**
	 * Register a new auth layer. This method returns
	 * false if another auth layer is already registered under
	 * the same {@link AuthLayer#id()}
	 *
	 * @param layer the layer to register
	 */
	@Override
	public boolean register(final @NotNull AuthLayer<?> layer) {
		synchronized (this.lock) {
			ReadLock read = this.lock.readLock();

			try {
				read.lock();
				NamespacedIdentity id = Objects.requireNonNull(layer).id();
				if (this.layers.containsKey(id)) {
					return false;
				}

				this.layers.put(id, layer);
				return true;
			} finally {
				read.unlock();
				this.lock.notifyAll();
			}
		}
	}

	/**
	 * Get an auth layer. This method will return an empty
	 * optional only if the layer has not been globally registered.
	 * Manually registering a layer in a session does not
	 * automatically register it in the global manager
	 *
	 * @param id the layer id
	 * @return the auth layer
	 */
	@Override
	public Optional<AuthLayer<?>> get(final @NotNull NamespacedIdentity id) {
		synchronized (this.lock) {
			WriteLock write = this.lock.writeLock();
			try {
				write.lock();
				return Optional.ofNullable(this.layers.get(id));
			} finally {
				write.unlock();
				this.lock.notifyAll();
			}
		}
	}

	/**
	 * Get all the auth layers registered
	 *
	 * @return the layers
	 */
	@Override
	public @NotNull @Unmodifiable Collection<AuthLayer<?>> collect() {
		synchronized (this.lock) {
			WriteLock write = this.lock.writeLock();
			try {
				write.lock();
				return Collections.unmodifiableCollection(this.layers.values());
			} finally {
				write.unlock();
				this.lock.notifyAll();
			}
		}
	}
}
