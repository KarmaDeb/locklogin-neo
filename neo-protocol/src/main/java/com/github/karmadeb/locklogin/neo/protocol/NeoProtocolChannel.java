package com.github.karmadeb.locklogin.neo.protocol;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.common.protocol.NeoMessage;
import com.github.karmadeb.locklogin.neo.common.protocol.NeoVersion;
import com.github.karmadeb.locklogin.neo.common.protocol.handshake.NeoHello;
import io.github.milkdrinkers.javasemver.Version;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

public final class NeoProtocolChannel {

	private static final LockLogin<?> api = LockLogin.get();

	private final NeoVersion current;
	private final HttpClient client;
	private final ScheduledExecutorService executor;
	private final URI remoteAddr;
	private final AtomicReference<WebSocket> activeSocket = new AtomicReference<>();

	@Contract("null, _, _, _ -> fail; _, null, _, _ -> fail; _, _, null, _ -> fail; _, _, _, null -> fail")
	public NeoProtocolChannel(final HttpClient client,
							  final Version current,
							  final ScheduledExecutorService executor,
							  final URI remoteAddr) {
		Objects.requireNonNull(current);
		this.current = NeoVersion
				.newBuilder()
				.setMajor(current.getMajor())
				.setMinor(current.getMinor())
				.setPatch(current.getPatch())
				.setPrerelease(current.getPreRelease())
				.setMeta(current.getBuildMetadata()).build();

		this.client = Objects.requireNonNull(client);
		this.executor = Objects.requireNonNull(executor);
		this.remoteAddr = Objects.requireNonNull(remoteAddr);
	}

	public CompletableFuture<Void> connectWithBackoff(final long delaySeconds) {
		return this.client.newWebSocketBuilder()
				.connectTimeout(Duration.ofSeconds(10))
				.buildAsync(this.remoteAddr, new ProtobufListener())
				.thenAccept(ws -> {
					api.platform().logger().debug("Successfully connected to LockLogin protocol socket, now start handshake");
					activeSocket.set(ws);
					sendHandshake(ws);
				}).exceptionally(err -> {
					api.platform().logger().error("Error while connecting to LockLogin protocol socket", err);
					scheduleReconnect(delaySeconds);
					return null;
				});
	}

	private void sendHandshake(final WebSocket ws) {
		NeoHello hello = NeoHello.newBuilder()
				.setCurrent(this.current)
				.build();

		ws.sendBinary(ByteBuffer.wrap(hello.toByteArray()), true)
				.exceptionally(err -> {
					api.platform().logger().error("Error while sending LockLogin protocol socket message", err);
					return null;
				});
	}

	public void close() {
		WebSocket ws = activeSocket.getAndSet(null);
		if (ws != null) {
			ws.sendClose(WebSocket.NORMAL_CLOSURE, "Normal closure").join();
		}
	}

	private void scheduleReconnect(long currentDelaySeconds) {
		long nextDelay = Math.min(currentDelaySeconds * 2, 30);
		api.platform().logger().debug("Connection lost to LockLogin protocol socket, retrying connection in " +
				currentDelaySeconds + " second(s)");

		this.executor.schedule(() -> connectWithBackoff(nextDelay), currentDelaySeconds, TimeUnit.SECONDS);
	}

	private class ProtobufListener implements WebSocket.Listener {

		private final ByteArrayOutputStream frameBuffer = new ByteArrayOutputStream();

		@Override
		public void onOpen(final @NotNull WebSocket webSocket) {
			api.platform().logger().info("Connected to LockLogin protocol socket");
		}

		@Override
		public CompletionStage<?> onBinary(final @NotNull WebSocket webSocket,
										   final @NotNull ByteBuffer data,
										   final boolean last) {
			byte[] chunk = new byte[data.remaining()];
			data.get(chunk);
			try {
				frameBuffer.write(chunk);
			} catch (IOException ex) {
				api.platform().logger().error("Error while accumulating socket message bytes", ex);
			}

			if (last) {
				byte[] fullMessage = frameBuffer.toByteArray();
				frameBuffer.reset();
				try {
					NeoMessage message = NeoMessage.parseFrom(fullMessage);
					switch (message.getPayloadCase()) {
						case BACKUP -> {
							// TODO: Deal with backups
							throw new UnsupportedOperationException("Not implemented");
						}
						case HISTORY -> {
							// TODO: Deal with version history
							throw new UnsupportedOperationException("Not implemented");
						}
						default -> {
							// TODO: Deal with this, whatever this is
							throw new UnsupportedOperationException("Not implemented");
						}
					}
				} catch (Exception ex) {
					api.platform().logger().error("Error while processing LockLogin protocol socket message", ex);
				}
			}

			webSocket.request(1);
			return null;
		}

		@Override
		public CompletionStage<?> onClose(final @NotNull WebSocket webSocket, final int statusCode, final @NotNull String reason) {
			api.platform().logger().warn("LockLogin protocol socket disconnected (" + statusCode + "): " + reason);

			activeSocket.compareAndSet(webSocket, null);
			scheduleReconnect(1);
			return null;
		}

		@Override
		public void onError(final @NotNull WebSocket webSocket, final @NotNull Throwable error) {
			api.platform().logger().error("Uncaught exception in LockLogin protocol socket", error);

			activeSocket.compareAndSet(webSocket, null);
			scheduleReconnect(1);
		}
	}
}
