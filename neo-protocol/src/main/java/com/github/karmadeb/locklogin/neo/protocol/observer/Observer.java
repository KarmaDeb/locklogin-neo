package com.github.karmadeb.locklogin.neo.protocol.observer;

import com.github.karmadeb.locklogin.neo.protocol.NeoProtocolChannel;

/**
 * Represents the observed protocol
 */
public interface Observer {

	void onUpdateReceived(final NeoProtocolChannel channel);
}
