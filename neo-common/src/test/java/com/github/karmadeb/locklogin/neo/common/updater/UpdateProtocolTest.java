package com.github.karmadeb.locklogin.neo.common.updater;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.milkdrinkers.javasemver.Version;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class UpdateProtocolTest {

	@Test
	void fetchUpdate_mergesDifferentAndDuplicateResponses() throws Exception {
		try (MockUpdateServer server = new MockUpdateServer()) {
			String duplicateHistory = historyJson("1.0.0");
			server.respond("/first", response(200, duplicateHistory, Map.of("Content-Type", "application/json")));
			server.respond("/second", response(200, duplicateHistory, Map.of("Content-Type", "application/json")));
			server.respond("/rich", response(200, historyJson("1.0.0", "2.0.0"),
					Map.of("Content-Type", "application/json")));

			History result = protocol(server, "/first", "/second", "/rich")
					.fetchUpdate().get(5, TimeUnit.SECONDS);

			assertEquals(Version.parseLoose("1.0.0"), result.first().orElseThrow().version());
			assertEquals(Version.parseLoose("2.0.0"), result.latest().orElseThrow().version());
			assertEquals(1, server.requestsFor("/first").size());
			assertEquals(1, server.requestsFor("/second").size());
			assertEquals(1, server.requestsFor("/rich").size());
		}
	}

	@Test
	void fetchUpdate_prefersModernVersionsWhenHistorySizesMatch() throws Exception {
		try (MockUpdateServer server = new MockUpdateServer()) {
			server.respond("/first", response(200, historyJson("1.0.0", "2.0.0"),
					Map.of("Content-Type", "application/json")));
			server.respond("/second", response(200, historyJson("1.0.0", "3.0.0"),
					Map.of("Content-Type", "application/json")));

			History result = protocol(server, "/first", "/second")
					.fetchUpdate().get(5, TimeUnit.SECONDS);

			assertEquals(Version.parseLoose("3.0.0"), result.latest().orElseThrow().version());
		}
	}

	@Test
	void fetchUpdate_mergesVersionsFromAllSources() throws Exception {
		try (MockUpdateServer server = new MockUpdateServer()) {
			server.respond("/first", response(200, historyJson("1.0.0", "1.0.1"),
					Map.of("Content-Type", "application/json")));
			server.respond("/second", response(200, historyJson("1.0.0", "1.0.1", "1.0.2"),
					Map.of("Content-Type", "application/json")));
			server.respond("/third", response(200, historyJson("1.0.3"),
					Map.of("Content-Type", "application/json")));

			History result = protocol(server, "/first", "/second", "/third")
					.fetchUpdate().get(5, TimeUnit.SECONDS);

			assertEquals(1, result.filter("1.0.0").size());
			assertEquals(1, result.filter("1.0.1").size());
			assertEquals(1, result.filter("1.0.2").size());
			assertEquals(1, result.filter("1.0.3").size());
		}
	}

	@Test
	void fetchUpdate_reusesCachedHistoryWhenAllSourcesReturnNotModified() throws Exception {
		try (MockUpdateServer server = new MockUpdateServer()) {
			server.respond("/first", request -> request.ifNoneMatch() == null
					? response(200, historyJson("1.0.0"), Map.of(
							"Content-Type", "application/json", "ETag", "\"first-tag\""))
					: response(304, "", Map.of()));
			server.respond("/second", request -> request.ifNoneMatch() == null
					? response(200, historyJson("1.0.0", "2.0.0"), Map.of(
							"Content-Type", "application/json", "ETag", "\"second-tag\""))
					: response(304, "", Map.of()));

			UpdateProtocol protocol = protocol(server, "/first", "/second");
			History cached = protocol.fetchUpdate().get(5, TimeUnit.SECONDS);
			History reused = protocol.fetchUpdate().get(5, TimeUnit.SECONDS);

			assertEquals(Version.parseLoose("2.0.0"), cached.latest().orElseThrow().version());
			assertSame(cached, reused);
			assertRequestsUseCacheTag(server, "/first", "\"first-tag\"");
			assertRequestsUseCacheTag(server, "/second", "\"second-tag\"");
		}
	}

	@Test
	void fetchUpdate_mergesCachedHistoryWhenOnlySomeSourcesAreNotModified() throws Exception {
		try (MockUpdateServer server = new MockUpdateServer()) {
			server.respond("/cached", request -> request.ifNoneMatch() == null
					? response(200, historyJson("1.0.0"), Map.of(
							"Content-Type", "application/json", "ETag", "\"cached-tag\""))
					: response(304, "", Map.of()));
			server.respond("/updated", request -> request.ifNoneMatch() == null
					? response(200, historyJson("1.0.1"), Map.of(
							"Content-Type", "application/json", "ETag", "\"updated-tag\""))
					: response(200, historyJson("1.0.1", "1.0.2"), Map.of(
							"Content-Type", "application/json", "ETag", "\"updated-tag\"")));

			UpdateProtocol protocol = protocol(server, "/cached", "/updated");
			protocol.fetchUpdate().get(5, TimeUnit.SECONDS);
			History result = protocol.fetchUpdate().get(5, TimeUnit.SECONDS);

			assertEquals(1, result.filter("1.0.0").size());
			assertEquals(1, result.filter("1.0.1").size());
			assertEquals(1, result.filter("1.0.2").size());
		}
	}

	private static UpdateProtocol protocol(final MockUpdateServer server, final String... paths) {
		URI[] uris = new URI[paths.length];
		for (int i = 0; i < paths.length; i++) {
			uris[i] = server.uri(paths[i]);
		}
		return new UpdateProtocol(Version.of(1, 0, 0), HttpClient.newHttpClient(), uris);
	}

	private static void assertRequestsUseCacheTag(final MockUpdateServer server, final String path,
				final String expectedTag) {
		List<RecordedRequest> requests = server.requestsFor(path);
		assertEquals(2, requests.size());
		assertNull(requests.get(0).ifNoneMatch());
		assertEquals(expectedTag, requests.get(1).ifNoneMatch());
	}

	private static MockResponse response(final int status, final String body, final Map<String, String> headers) {
		return new MockResponse(status, body, headers);
	}

	private static String historyJson(final String... versions) {
		JsonArray history = new JsonArray();
		for (String version : versions) {
			JsonObject update = new JsonObject();
			update.addProperty("version", version);
			JsonArray description = new JsonArray();
			description.add("Release " + version);
			update.add("description", description);
			update.addProperty("issued-at", "2025-01-01T00:00:00Z");
			update.addProperty("impact", "soft");
			history.add(update);
		}
		return history.toString();
	}

	private record RecordedRequest(String path, String ifNoneMatch) {}

	private record MockResponse(int status, String body, Map<String, String> headers) {}

	private static final class MockUpdateServer implements AutoCloseable {
		private final HttpServer server;
		private final ExecutorService executor = Executors.newCachedThreadPool();
		private final Map<String, Function<RecordedRequest, MockResponse>> responses = new ConcurrentHashMap<>();
		private final List<RecordedRequest> requests = Collections.synchronizedList(new ArrayList<>());

		private MockUpdateServer() throws IOException {
			this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
			this.server.createContext("/", this::handle);
			this.server.setExecutor(this.executor);
			this.server.start();
		}

		private URI uri(final String path) {
			return URI.create("http://127.0.0.1:" + this.server.getAddress().getPort() + path);
		}

		private void respond(final String path, final MockResponse response) {
			this.respond(path, _ -> response);
		}

		private void respond(final String path, final Function<RecordedRequest, MockResponse> response) {
			this.responses.put(path, response);
		}

		private List<RecordedRequest> requestsFor(final String path) {
			synchronized (this.requests) {
				return this.requests.stream().filter(request -> request.path().equals(path)).toList();
			}
		}

		private void handle(final HttpExchange exchange) throws IOException {
			RecordedRequest request = new RecordedRequest(exchange.getRequestURI().getPath(),
					exchange.getRequestHeaders().getFirst("If-None-Match"));
			this.requests.add(request);
			MockResponse response = this.responses.getOrDefault(request.path(), ignored -> response(404, "", Map.of()))
					.apply(request);
			for (Map.Entry<String, String> header : response.headers().entrySet()) {
				exchange.getResponseHeaders().set(header.getKey(), header.getValue());
			}

			byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
			if (response.status() == 304 || body.length == 0) {
				exchange.sendResponseHeaders(response.status(), -1);
			} else {
				exchange.sendResponseHeaders(response.status(), body.length);
				try (OutputStream output = exchange.getResponseBody()) {
					output.write(body);
				}
			}
			exchange.close();
		}

		@Override
		public void close() {
			this.server.stop(0);
			this.executor.shutdownNow();
		}
	}
}