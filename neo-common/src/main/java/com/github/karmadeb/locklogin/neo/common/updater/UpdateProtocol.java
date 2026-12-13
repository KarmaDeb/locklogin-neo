package com.github.karmadeb.locklogin.neo.common.updater;

import com.google.gson.*;
import io.github.milkdrinkers.javasemver.Version;
import org.bouncycastle.jsse.provider.BouncyCastleJsseProvider;

import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ref.SoftReference;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.Provider;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * LockLogin update protocol, issues as much as HTTP requests
 * required to know if the plugin needs an update. Valid responses are
 * merged to build the complete update history.
 */
@SuppressWarnings("SynchronizationOnLocalVariableOrMethodParameter")
public final class UpdateProtocol {

	private static final Gson JSON = new GsonBuilder().create();
	private static final Executor EXECUTOR = Executors.newWorkStealingPool();

	private final Version current;
	private final HttpClient client;

	private final Set<URI> updateUris = new LinkedHashSet<>();
	private final Map<URI, CacheControl> cacheControl = new ConcurrentHashMap<>();
	private SoftReference<History> cache = new SoftReference<>(null);

	public UpdateProtocol(final Version current, final URI... uris) throws Exception {
		this(current, createHttpClient(), uris);
	}

	UpdateProtocol(final Version current, final HttpClient client, final URI... uris) {
		this.current = current;
		this.client = Objects.requireNonNull(client);
		this.updateUris.addAll(Set.of(uris));
	}

	private static HttpClient createHttpClient() throws Exception {
		Provider bouncyJsse = new BouncyCastleJsseProvider();
		SSLContext context = SSLContext.getInstance("TLS", bouncyJsse);

		// TODO: For our own services, use mTLS by properly initializing. For now
		// we will just use BouncyCastle's TLS provider for authenticating server
		// certificates under a http(S)ecure connection
		context.init(null, null, null);

		return HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_2)
				.cookieHandler(null)
				.followRedirects(Redirect.NEVER)
				.proxy(null)
				.connectTimeout(Duration.ofSeconds(10))
				.sslContext(context)
				.executor(EXECUTOR)
				.build();
	}

	public CompletableFuture<History> fetchUpdate() {
		if (this.updateUris.isEmpty()) {
			History cached = this.cache.get();
			if (cached != null) {
				return CompletableFuture.completedFuture(cached);
			}

			return CompletableFuture.failedFuture(
					new Exception("No update URIs configured and cache is empty")
			);
		}

		CompletableFuture<History> result = new CompletableFuture<>();
		List<History> histories = Collections.synchronizedList(new ArrayList<>());
		List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

		int totalUris = this.updateUris.size();
		AtomicInteger completedCount = new AtomicInteger(0);
		AtomicInteger notModifiedCount = new AtomicInteger(0);

		for (URI uri : this.updateUris) {
			HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(uri)
					.GET()
					.header("User-Agent", "LockLogin/UP 1.0.0")
					.header("Cache-Control", "no-cache");

			CacheControl control = this.cacheControl.get(uri);
			if (control != null) {
				requestBuilder.header(control.name, control.value);
			}

			CompletableFuture<HttpResponse<InputStream>> requestFuture =
					client.sendAsync(requestBuilder.build(), BodyHandlers.ofInputStream());

			requestFuture.whenComplete((response, throwable) -> {
				if (throwable != null) {
					if (!(throwable instanceof java.util.concurrent.CancellationException)) {
						errors.add(new Exception("Error fetching update from " + uri, throwable));
					}

					onRequestFinished(totalUris, completedCount, notModifiedCount, histories, errors, result);
					return;
				}

				int code = response.statusCode();
				if (code >= 200 && code < 300) {
					try (InputStream body = response.body()) {
						History parsed = parseUpdate(response, body);
						CacheControl nextControl = extractCacheControl(response);
						if (nextControl != null) {
							this.cacheControl.put(uri, nextControl);
						} else {
							this.cacheControl.remove(uri);
						}
						histories.add(parsed);
					} catch (Exception ex) {
						errors.add(new Exception("Failed to process 2XX response from " + uri + " (HTTP " + code + ")", ex));
					}
					onRequestFinished(totalUris, completedCount, notModifiedCount, histories, errors, result);
					return;
				}

				closeQuietly(response);

				if (code == 304) {
					notModifiedCount.incrementAndGet();
					History cached = this.cache.get();
					if (cached != null) {
						histories.add(cached);
					}
				} else {
					errors.add(new Exception("Unexpected HTTP status " + code + " from " + uri));
				}

				onRequestFinished(totalUris, completedCount, notModifiedCount, histories, errors, result);
			});
		}

		return result;
	}

	private void onRequestFinished(final int totalUris, final AtomicInteger completedCount,
								   final AtomicInteger notModifiedCount, final List<History> histories,
								   final List<Throwable> errors, final CompletableFuture<History> result) {

		if (completedCount.incrementAndGet() < totalUris) {
			return;
		}

		if (notModifiedCount.get() == totalUris) {
			History cached = this.cache.get();
			if (cached != null) {
				result.complete(cached);
				return;
			}
		}

		History merged;
		synchronized (histories) {
			merged = histories.isEmpty() ? null : History.merge(this.current, histories);
		}
		if (merged != null) {
			this.cache = new SoftReference<>(merged);
			result.complete(merged);
			return;
		}

		if (notModifiedCount.get() == totalUris) {
			History cached = this.cache.get();
			if (cached != null) {
				result.complete(cached);
				return;
			}

			errors.add(new Exception("All URIs returned 304 Not Modified, but local cache is empty"));
		}

		Exception grouped = new Exception("Failed to fetch update from all configured URIs");
		synchronized (errors) {
			for (Throwable err : errors) {
				grouped.addSuppressed(err);
			}
		}

		result.completeExceptionally(grouped);
	}

	private void closeQuietly(final HttpResponse<InputStream> response) {
		if (response != null) {
			InputStream stream = response.body();
			if (stream != null) {
				try {
					stream.close();
				} catch (IOException _) {}
			}
		}
	}

	private History parseUpdate(final HttpResponse<InputStream> response, final InputStream body) throws Exception {
		String contentType = response.headers().firstValue("Content-Type").orElse("text/raw");
		if (!contentType.contains("application/json")) {
			throw new Exception("Bad response from server, expected application/json but got: " + contentType);
		}

		try (InputStreamReader reader = new InputStreamReader(body, StandardCharsets.UTF_8)) {
			JsonElement element = JSON.fromJson(reader, JsonElement.class);
			if (!element.isJsonArray()) {
				throw new Exception("Bad response from server, expected a JsonArray but got " + element.getClass().getSimpleName());
			}

			JsonArray history = element.getAsJsonArray();
			NavigableSet<Update> versionHistory = new TreeSet<>();

			for (JsonElement entry : history) {
				if (!entry.isJsonObject()) {
					continue;
				}

				JsonObject entryObject = entry.getAsJsonObject();
				if (!entryObject.has("version") || !entryObject.has("description") ||
						!entryObject.has("issued-at") || !entryObject.has("impact")) {
					continue;
				}

				JsonElement versionElement = entryObject.get("version");
				JsonElement descriptionElement = entryObject.get("description");
				JsonElement issuedAtElement = entryObject.get("issued-at");
				JsonElement impactElement = entryObject.get("impact");

				if (!versionElement.isJsonPrimitive() || !descriptionElement.isJsonArray() ||
						!issuedAtElement.isJsonPrimitive() || !impactElement.isJsonPrimitive()) {
					continue;
				}

				JsonPrimitive rawVersion = versionElement.getAsJsonPrimitive();
				JsonArray rawDescription = descriptionElement.getAsJsonArray();
				JsonPrimitive rawIssuedAt = issuedAtElement.getAsJsonPrimitive();
				JsonPrimitive rawImpact = impactElement.getAsJsonPrimitive();

				if (!rawVersion.isString() || !rawIssuedAt.isString() || !rawImpact.isString()) {
					continue;
				}

				Version version = Version.parseLoose(rawVersion.getAsString());
				String[] description = rawDescription.asList()
						.stream()
						.filter(JsonElement::isJsonPrimitive)
						.map(JsonPrimitive.class::cast)
						.filter(JsonPrimitive::isString)
						.map(JsonPrimitive::getAsString)
						.toArray(String[]::new);
				ZonedDateTime issuedAt = ZonedDateTime.parse(rawIssuedAt.getAsString());
				Update.Impact impact = Update.Impact.valueOf(rawImpact.getAsString().toUpperCase());

				versionHistory.add(new Update(version, description, issuedAt, impact));
			}

			return new History(this.current, versionHistory);
		}
	}

	private CacheControl extractCacheControl(final HttpResponse<?> response) {
		return response.headers()
				.firstValue("ETag")
				.filter(etag -> !etag.isBlank())
				.map(etag -> new CacheControl("If-None-Match", etag))
				.or(() -> response.headers()
						.firstValue("Last-Modified")
						.filter(lastModified -> !lastModified.isBlank())
						.map(lastModified -> new CacheControl("If-Modified-Since", lastModified)))
				.orElse(null);
	}

	record CacheControl(String name, String value) {}
}