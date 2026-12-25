package com.github.karmadeb.locklogin.neo.protocol;

import com.github.karmadeb.locklogin.neo.api.LockLogin;
import com.github.karmadeb.locklogin.neo.api.protocol.updater.VersionLog;
import com.github.karmadeb.locklogin.neo.api.protocol.updater.release.Change;
import com.github.karmadeb.locklogin.neo.api.protocol.updater.release.Change.Reference;
import com.github.karmadeb.locklogin.neo.api.protocol.updater.release.Release;
import com.google.gson.*;
import io.github.milkdrinkers.javasemver.Version;
import org.bouncycastle.jsse.provider.BouncyCastleJsseProvider;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.Provider;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The LockLogin Neo protocol client allows to stream binary
 * data fast and without much overhead between the LockLogin
 * official services and the plugin instance. This is the preferred
 * method for fetching updates, as it allows direct notification
 * of new updates without a scheduled timer. However, it's not
 * the only protocol LockLogin uses for updating, as when the
 * protocol client fails to connect, it fallbacks to HTTP poll
 * requests with a timed task each X amount of time.
 * LockLogin neo protocol is also essential (and the only method)
 * for LockLogin cloud backups (WIP, requires subscription) to work properly.
 */
public final class NeoProtocolClient {

	private static final Gson JSON = new GsonBuilder().create();
	private static final Executor EXECUTOR = Executors.newFixedThreadPool(1);
	private static final ScheduledExecutorService HTTP_EXECUTOR = Executors.newSingleThreadScheduledExecutor();

	private final HttpClient client;
	private final Version current;
	private final URI remoteAddr;

	private final Object dualCheckedLocking = new Object();
	private final AtomicReference<NeoProtocolChannel> channel = new AtomicReference<>();

	private VersionLog lastFetchedLog;
	private String lastETag = "";

	/**
	 * Creates a new locklogin neo protocol client
	 * @param current the current version
	 * @param remoteAddr the remote socket address
	 */
	@Contract("null, _ -> fail; _, null -> fail")
	public NeoProtocolClient(final Version current, final URI remoteAddr) {
		this.client = NeoProtocolClient.createHttpClient();
		this.current = Objects.requireNonNull(current);
		this.remoteAddr = Objects.requireNonNull(remoteAddr);

		this.lastFetchedLog = new VersionLog(this.current, Collections.emptyNavigableSet());
	}

	/**
	 * Get the client remote address
	 * @return the remote address
	 */
	@NotNull
	public URI remoteAddress() {
		return this.remoteAddr;
	}

	/**
	 * Fetch the updates from the remote server. Please note this
	 * will not use the active channel, instead it makes a poll HTTP
	 * request to fetch the updated version log. It is not recommended
	 * to use this method unless the channel is for some reason not
	 * available
	 * @return the latest version log
	 */
	@NotNull
	public CompletableFuture<VersionLog> updates() {
		URI pollUri = this.remoteAddr.resolve("updater");
		HttpRequest request = HttpRequest.newBuilder(pollUri).GET()
				.header("User-Agent", String.format("LockLogin/%s", this.current))
				.header("If-None-Match", lastETag)
				.build();

		return this.client.sendAsync(request, BodyHandlers.ofInputStream()).thenApply(response -> {
			if (response.statusCode() == 304) {
				return this.lastFetchedLog;
			}

			if (response.statusCode() < 200 || response.statusCode() > 299) {
				throw new RuntimeException(String.format("Failed to poll version log at %s: Error code %d",
						response.uri(), response.statusCode()));
			}

			try (InputStream stream = response.body()) {
				this.lastFetchedLog = this.parseUpdate(stream);
				this.lastETag = response.headers()
						.firstValue("ETag")
						.orElse("");
			} catch (Exception ex) {
				throw new CompletionException(ex);
			}

			return this.lastFetchedLog;
		});
	}

	/**
	 * Creates a connection (or fetches the existing one) to the
	 * remote socket
	 * @return the socket channel
	 */
	@NotNull
    public NeoProtocolChannel channel() {
		NeoProtocolChannel active = this.channel.getAcquire();
		if (active != null) {
			return active;
		}

		synchronized (dualCheckedLocking) {
			active = new NeoProtocolChannel(this.client, this.current, HTTP_EXECUTOR, remoteAddr);
			this.channel.setRelease(active);

			return active;
		}
	}

	private VersionLog parseUpdate(final InputStream body) throws Exception {
		try (InputStreamReader reader = new InputStreamReader(body, StandardCharsets.UTF_8)) {
			JsonElement element = JSON.fromJson(reader, JsonElement.class);
			if (!element.isJsonArray()) {
				throw new Exception("Bad response from server, expected a JsonArray but got " + element.getClass().getSimpleName());
			}

			JsonArray history = element.getAsJsonArray();
			Map<Version, Release> versionHistory = new HashMap<>();

			for (JsonElement entry : history) {
				this.deserialize(versionHistory, entry).ifPresent(release ->
						versionHistory.put(release.version(), release));
			}

			return new VersionLog(this.current, new TreeSet<>(versionHistory.values()));
		}
	}

	private Optional<Release> deserialize(final Map<Version, Release> processed, final JsonElement element) {
		if (!element.isJsonObject()) {
			return Optional.empty();
		}

		JsonObject entryObject = element.getAsJsonObject();
		if (!entryObject.has("version") || !entryObject.has("description") ||
				!entryObject.has("issued-at") || !entryObject.has("impact")) {
			return Optional.empty();
		}

		JsonElement versionElement = entryObject.get("version");
		JsonElement descriptionElement = entryObject.get("description");
		JsonElement issuedAtElement = entryObject.get("issued-at");
		JsonElement impactElement = entryObject.get("impact");

		if (!versionElement.isJsonPrimitive() || !descriptionElement.isJsonArray() ||
				!issuedAtElement.isJsonPrimitive() || !impactElement.isJsonPrimitive()) {
			return Optional.empty();
		}

		JsonPrimitive rawVersion = versionElement.getAsJsonPrimitive();
		JsonArray rawDescription = descriptionElement.getAsJsonArray();
		JsonPrimitive rawIssuedAt = issuedAtElement.getAsJsonPrimitive();
		JsonPrimitive rawImpact = impactElement.getAsJsonPrimitive();

		if (!rawVersion.isString() || !rawIssuedAt.isString() || !rawImpact.isString()) {
			return Optional.empty();
		}

		Version version = Version.parseLoose(rawVersion.getAsString());
		List<Change> changes = this.processChanges(processed, rawDescription);
		ZonedDateTime issuedAt = ZonedDateTime.parse(rawIssuedAt.getAsString());
		Release.Impact impact = Release.Impact.valueOf(rawImpact.getAsString().toUpperCase());

		return Optional.of(new Release(version, changes, issuedAt, impact));
	}

	private List<Change> processChanges(final Map<Version, Release> processed, final JsonArray changeList) {
		List<Change> changes = new ArrayList<>();

		for (JsonElement element : changeList.asList()) {
			if (!element.isJsonObject()) {
				continue;
			}

			JsonObject object = element.getAsJsonObject();
			if (!object.has("id") || !object.has("type") || !object.has("change")) {
				continue;
			}

			JsonElement idElement = object.get("id");
			JsonElement typeElement = object.get("type");
			JsonElement changeElement = object.get("change");
			JsonElement refElement = object.get("references");

			if (!idElement.isJsonPrimitive() || !typeElement.isJsonPrimitive() || !changeElement.isJsonPrimitive()) {
				continue;
			}

			JsonPrimitive rawId = idElement.getAsJsonPrimitive();
			JsonPrimitive rawType = typeElement.getAsJsonPrimitive();
			JsonPrimitive rawChange = changeElement.getAsJsonPrimitive();
			JsonObject references = refElement == null || !refElement.isJsonObject() ? null :
					refElement.getAsJsonObject();

			if (!rawId.isString() || !rawType.isString() || !rawChange.isString()) {
				continue;
			}

			String id = rawId.getAsString();
			Change.Type type = Change.Type.valueOf(rawType.getAsString().toUpperCase());
			String raw = rawChange.getAsString();
			Reference reference = this.processReference(processed, references);

			changes.add(new Change(id, type, raw, reference));
		}

		return changes;
	}

	private Reference processReference(final Map<Version, Release> processed, final JsonObject object) {
		if (object == null) {
			return null;
		}

		if (!object.has("version") || !object.has("id")) {
			return null;
		}

		JsonElement versionElement = object.get("version");
		JsonElement idElement = object.get("id");

		if (!versionElement.isJsonPrimitive() || !idElement.isJsonPrimitive()) {
			return null;
		}

		JsonPrimitive rawVersion = versionElement.getAsJsonPrimitive();
		JsonPrimitive rawId = idElement.getAsJsonPrimitive();

		if (!rawVersion.isString() || !rawId.isString()) {
			return null;
		}

		Version version = Version.parseLoose(rawVersion.getAsString());
		String id = rawId.getAsString();

		Release match = processed.get(version);
		if (match == null) {
			return null;
		}

		return match.changelog()
				.stream()
				.filter(change -> change.id().equals(id))
				.findAny()
				.map(change -> new Reference(match, change))
				.orElse(null);
	}

	private static HttpClient createHttpClient() {
		try {
			Provider bouncyJsse = new BouncyCastleJsseProvider();
			SSLContext context = SSLContext.getInstance("TLS", bouncyJsse);

			LockLogin<?> api = LockLogin.get();
			Path workDir = api.platform().directory().resolve("licensed");

			if (!Files.exists(workDir)) {
				Files.createDirectories(workDir);
			}

			char[] pwd = new char[0];
			Path clientStore = workDir.resolve("client.p12");
			if (!Files.exists(clientStore)) {
				try (InputStream stream = NeoProtocolClient.class.getResourceAsStream("/anonymous.p12")) {
					if (stream == null) {
						throw new IllegalStateException("Failed to install LockLogin");
					}

					Files.copy(stream, clientStore);
				}
			}

			KeyStore store = KeyStore.getInstance("PKCS12");
			try (InputStream ksStream = Files.newInputStream(clientStore)) {
				store.load(ksStream, pwd);
			}

			KeyManagerFactory kmf = KeyManagerFactory.getInstance("PKIX", bouncyJsse);
			kmf.init(store, pwd);

			TrustManagerFactory tmf = TrustManagerFactory.getInstance("PKIX", bouncyJsse);
			tmf.init((KeyStore) null);

			context.init(kmf.getKeyManagers(), tmf.getTrustManagers(), new SecureRandom());

			return HttpClient.newBuilder()
					.version(HttpClient.Version.HTTP_2)
					.cookieHandler(null)
					.followRedirects(Redirect.NEVER)
					.proxy(null)
					.connectTimeout(Duration.ofSeconds(10))
					.sslContext(context)
					.executor(HTTP_EXECUTOR)
					.build();
		} catch (Exception ex) {
			throw new RuntimeException(ex);
		}
	}
}
