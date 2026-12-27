package com.github.karmadeb.locklogin.neo.common.bootstrap.dependency;

import com.github.karmadeb.locklogin.neo.common.bootstrap.relocation.Relocation;
import com.google.common.collect.ImmutableList;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Version;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

public record Dependency(String name, String mavenRepoPath, String version, byte[] checksum, List<Relocation> relocations) {

	private static final HttpClient HTTP_CLIENT = HttpClient
			.newBuilder()
			.version(Version.HTTP_2)
			.build();

	public static final Dependency DRIVER_POSTGRESQL = new Dependency(
			"POSTGRESQL",
			"org.postgresql",
			"postgresql",
			"42.7.5"
	);

	public static final Dependency DRIVER_MARIADB = new Dependency(
			"MARIADB",
			"org.mariadb.jdbc",
			"mariadb-java-client",
			"4.0.0"
	);

	public static final Dependency DRIVER_MYSQL = new Dependency(
			"MYSQL",
			"com.mysql",
			"mysql-connector-j",
			"26.10.0"
	);

	public static final Dependency DRIVER_SQLITE = new Dependency(
			"SQLITE",
			"org.xerial",
			"sqlite-jdbc",
			"3.55.0.0"
	);

	public static final Dependency BOUNCY_CASTLE_PROVIDER = new Dependency(
			"BOUNCY_CASTLE_PROVIDER",
			"org{}bouncycastle",
			"bcprov-jdk18on",
			"1.87",
			Relocation.of("bouncycastle", "org{}bouncycastle")
	);

	public static final Dependency BOUNCY_CASTLE_TLS = new Dependency(
			"BOUNCY_CASTLE_TLS",
			"org{}bouncycastle",
			"bctls-jdk18on",
			"1.87",
			Relocation.of("bouncycastle", "org{}bouncycastle")
	);

	public static final Dependency ASM = new Dependency(
			"ASM",
			"org.ow2.asm",
			"asm",
			"9.8"
	);

	public static final Dependency ASM_COMMONS = new Dependency(
			"ASM_COMMONS",
			"org.ow2.asm",
			"asm-commons",
			"9.8"
	);

	public static final Dependency JAR_RELOCATOR = new Dependency(
			"JAR_RELOCATOR",
			"me.lucko",
			"jar-relocator",
			"1.7"
	);

	public static final Dependency JOOQ = new Dependency(
			"JOOQ",
			"org{}jooq",
			"jooq",
			"3.21.10",
			Relocation.of("jooq", "org{}jooq"),
			Relocation.of("r2dbc.spi", "io{}r2dbc{}spi"),
			Relocation.of("reactive.streams", "org{}reactivestreams")
	);

	public static final Dependency R2DBC = new Dependency(
			"R2DBC",
			"io{}r2dbc",
			"r2dbc-spi",
			"1.0.0.RELEASE",
			Relocation.of("r2dbc.spi", "io{}r2dbc{}spi")
	);

	public static final Dependency REACTIVE_STREAMS = new Dependency(
			"REACTIVE_STREAMS",
			"org{}reactivestreams",
			"reactive-streams",
			"1.0.4",
			Relocation.of("reactive.streams", "org{}reactivestreams")
	);

	public static final Dependency SLF4J_SIMPLE = new Dependency(
			"SLF4J_SIMPLE",
            "org{}slf4j",
			"slf4j-simple",
			"1.7.36"
	);

	public static final Dependency SLF4J_API = new Dependency(
			"SLF4J_API",
			"org{}slf4j",
			"slf4j-api",
			"1.7.36"
	);

	public static final Dependency APACHE_COMMONS_VALIDATOR = new Dependency(
			"APACHE_COMMONS_VALIDATOR",
			"commons-validator",
			"commons-validator",
			"1.11.0",
			Relocation.of("commons.validator", "org{}apache{}commons{}validator")
	);

	public static final Dependency HIKARI = new Dependency(
			"HIKARI",
            "com{}zaxxer",
			"HikariCP",
			"6.3.0",
			Relocation.of("hikari", "com{}zaxxer{}hikari")
    );

	public static final Dependency LIQUIBASE = new Dependency(
			"LIQUIBASE",
			"org{}liqui[]base",
			"liqui[]base-core",
			"5.0.4",
			Relocation.of("liqui[]base", "liqui[]base"),
			Relocation.of("pico[]cli", "pico[]cli"),
			Relocation.of("commons.io", "org{}apache{}commons{}io"),
			Relocation.of("commons.lang3", "org{}apache{}commons{}lang3"),
			Relocation.of("commons.collections4", "org{}apache{}commons{}collections4")
	);

	public static final Dependency PICOCLI = new Dependency(
			"PICO[]CLI",
			"info{}pico[]cli",
			"pico[]cli",
			"4.7.6",
			Relocation.of("pico[]cli", "pico[]cli"),
			Relocation.of("commons.io", "org{}apache{}commons{}io"),
			Relocation.of("commons.lang3", "org{}apache{}commons{}lang3"),
			Relocation.of("commons.collections4", "org{}apache{}commons{}collections4")
	);

	public static final Dependency APACHE_COMMONS_IO = new Dependency(
			"APACHE_COMMONS_IO",
			"commons-io",
			"commons-io",
			"2.22.0",
			Relocation.of("commons.io", "org{}apache{}commons{}io")
	);

	public static final Dependency APACHE_COMMONS_LANG3 = new Dependency(
			"APACHE_COMMONS_LANG3",
			"org{}apache{}commons",
			"commons-lang3",
			"3.22.0",
			Relocation.of("commons.lang3", "org{}apache{}commons{}lang3")
	);

	public static final Dependency APACHE_COMMONS_COLLECTION4 = new Dependency(
			"APACHE_COMMONS_COLLECTIONS_4",
			"org{}apache{}commons",
			"commons-collections4",
			"4.6.0",
			Relocation.of("commons.collections4", "org{}apache{}commons{}collections4")
	);

	public static final Dependency ADVENTURE_API = new Dependency(
			"ADVENTURE_API",
			"me.lucko",
			"adventure-api",
			"4.21.0",
			Relocation.of("kyori", "net{}kyori"),
			Relocation.of("kyori.jspecify", "org{}jspecify"),
			Relocation.of("kyori.google", "com{}google{}auto")
	);

	public static final Dependency ADVENTURE_PLATFORM_API = new Dependency(
			"ADVENTURE_PLATFORM_API",
			"net{}kyori",
			"adventure-platform-api",
			"4.4.0",
			Relocation.of("kyori", "net{}kyori")
	);

	public static final Dependency ADVENTURE_PLATFORM_FACET = new Dependency(
			"ADVENTURE_PLATFORM_FACET",
			"net{}kyori",
			"adventure-platform-facet",
			"4.4.0",
			Relocation.of("kyori", "net{}kyori")
	);

	public static final Dependency ADVENTURE_PLATFORM_BUKKIT = new Dependency(
			"ADVENTURE_PLATFORM_BUKKIT",
			"net{}kyori",
			"adventure-platform-bukkit",
			"4.4.0",
			Relocation.of("kyori", "net{}kyori")
	);

	public static final Dependency ADVENTURE_PLATFORM_BUNGEE = new Dependency(
			"ADVENTURE_PLATFORM_BUNGEE",
			"net{}kyori",
			"adventure-platform-bungeecord",
			"4.4.1",
			Relocation.of("kyori", "net{}kyori")
	);

	private static final List<Dependency> dependencies = List.of(
			DRIVER_POSTGRESQL,
			DRIVER_MARIADB,
			DRIVER_MYSQL,
			DRIVER_SQLITE,
			BOUNCY_CASTLE_PROVIDER,
			BOUNCY_CASTLE_TLS,
			ASM,
			ASM_COMMONS,
			JAR_RELOCATOR,
			JOOQ,
			R2DBC,
			SLF4J_API,
			SLF4J_SIMPLE,
			HIKARI,
			LIQUIBASE,
			PICOCLI,
			APACHE_COMMONS_VALIDATOR,
			APACHE_COMMONS_IO,
			APACHE_COMMONS_LANG3,
			APACHE_COMMONS_COLLECTION4,
			REACTIVE_STREAMS,
			ADVENTURE_API,
			ADVENTURE_PLATFORM_API,
			ADVENTURE_PLATFORM_FACET,
			ADVENTURE_PLATFORM_BUKKIT,
			ADVENTURE_PLATFORM_BUNGEE
	);

	private static final String MAVEN_FORMAT = "%s/%s/%s/%s-%s.jar";

	public Dependency(String name, String group, String artifact, String version, final Relocation... relocations) {
		String parsedGroup = group.replace("{}", ".")
				.replace("[]", "");
		String parsedArtifact = artifact.replace("{}", ".")
				.replace("[]", "");

		String source = String.format(MAVEN_FORMAT,
				rewriteEscaping(parsedGroup).replace(".", "/"),
				rewriteEscaping(parsedArtifact),
				version,
				rewriteEscaping(parsedArtifact),
				version
		);

		this(name.replace("{}", ".")
				.replace("[]", ""), source, version, downloadChecksum(source), ImmutableList.copyOf(relocations));
	}

	public int ordinal() {
		return dependencies.indexOf(this);
	}

	public String getName() {
		return this.name.toLowerCase().replace("_", " ");
	}

	public String fileName(String classifier) {
		String name = name().toLowerCase(Locale.ROOT).replace('_', '-');
		String extra = classifier == null || classifier.isEmpty()
				? ""
				: "-" + classifier;

		return name + "-" + this.version + extra + ".jar";
	}

	public byte[] checksum() {
		return this.checksum.clone();
	}

	public boolean checksumMatches(byte[] hash) {
		return Arrays.equals(this.checksum, hash);
	}

	public List<Relocation> getRelocations() {
		return this.relocations;
	}

	public static MessageDigest createDigest() {
		try {
			return MessageDigest.getInstance("SHA-1");
		} catch (NoSuchAlgorithmException e) {
			throw new RuntimeException(e);
		}
	}

	private static String rewriteEscaping(String s) {
		return s.replace("{}", ".");
	}

	public static Dependency[] values() {
		return dependencies.toArray(new Dependency[0]);
	}

	public static Dependency valueOf(final String name) {
		return dependencies.stream().filter(d -> d.name.equalsIgnoreCase(name))
				.findAny().orElseThrow();
	}

	private static byte[] downloadChecksum(String mavenRepo) {
		RuntimeException group = new RuntimeException("Failed to download checksum");

		for (Repository repository : Repository.values()) {
			URI checksumURI = URI.create(repository.url() + mavenRepo + ".sha1");

			HttpRequest request = HttpRequest.newBuilder(checksumURI)
					.header("User-Agent", "LockLoginNeo/1.0").build();
			try {
				HttpResponse<String> response = HTTP_CLIENT.send(request, BodyHandlers.ofString(StandardCharsets.UTF_8));
				String raw = response.body().strip().trim();

				if (response.statusCode() >= 200 && response.statusCode() <= 299) {
					return HexFormat.of().parseHex(raw);
				}

				throw new RuntimeException("Failed to fetch " + checksumURI + ". " + response.statusCode() + ": " + raw);
			} catch (IOException | InterruptedException ex) {
				group.addSuppressed(ex);
			}
		}

		throw group;
	}
}
