package com.github.karmadeb.locklogin.neo.common;

import com.github.karmadeb.locklogin.neo.api.configuration.ConfigReader;
import com.github.karmadeb.locklogin.neo.api.configuration.ConfigWriter;
import com.github.karmadeb.locklogin.neo.api.configuration.part.ConfigPart;
import com.github.karmadeb.locklogin.neo.api.configuration.part.ConfigPath;
import com.github.karmadeb.locklogin.neo.api.configuration.registry.ConfigFile;
import com.github.karmadeb.locklogin.neo.api.configuration.schema.SchemaWriter;
import com.github.karmadeb.locklogin.neo.api.i18n.Localization;
import com.github.karmadeb.locklogin.neo.api.i18n.bundle.LocaleBundle;
import com.github.karmadeb.locklogin.neo.api.i18n.registry.LocaleDir;
import com.github.karmadeb.locklogin.neo.common.config.registry.ConfigurationRegistry;
import com.github.karmadeb.locklogin.neo.common.i18n.LocalizationRegistry;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class YamlFileGenerationTest {

	private final Path workDir = Path.of("src", "test", "workdir").toAbsolutePath();

	@Test
	void configurationRegistry_generatesReadableEssentialsConfigurations() throws IOException {
		ConfigurationRegistry registry = new ConfigurationRegistry();
		ConfigFile pluginConfig = ConfigFile.absolute(workDir.resolve("config.yml"));
		ConfigFile cryptoConfig = ConfigFile.absolute(workDir.resolve("crypto.yml"));

		registry.append(pluginConfig, configPart(ConfigPath.of("authentication"), YamlFileGenerationTest::writeAuthenticationSchema));
		registry.append(pluginConfig, configPart(ConfigPath.of("persistence"), YamlFileGenerationTest::writePersistenceSchema));
		registry.append(cryptoConfig, configPart(ConfigPath.of("hash", "argon"), YamlFileGenerationTest::writeArgonSchema));
		registry.append(cryptoConfig, configPart(ConfigPath.of("hash", "bcrypt"), writer ->
				writer.schema().with("cost", "Bcrypt parameter cost")
						.intNumber(value -> value.required(12))
						.build()));
		registry.append(cryptoConfig, configPart(ConfigPath.of("hash", "scrypt"), writer ->
				writer.schema().with("cost", "SCrypt parameter cost")
						.intNumber(value -> value.required(1 << 17))
						.with("block", "SCrypt block size")
						.intNumber(value -> value.required(8))
						.with("parallelism", "SCrypt parallelism")
						.intNumber(value -> value.required(1))
						.build()));

		registry.configure().join();
		registry.configure().join();

		Yaml yaml = createYaml();
		Map<?, ?> pluginDocument = loadMapping(yaml, pluginConfig.path());
		assertTrue(Files.readString(pluginConfig.path()).contains("# - sqlite"));
		Map<?, ?> authentication = map(pluginDocument.get("authentication"));
		assertEquals("argon", authentication.get("algorithm"));
		Map<?, ?> registration = map(authentication.get("registration"));
		assertEquals(120, registration.get("timeout"));
		assertEquals(true, registration.get("confirm"));
		assertEquals(60, authentication.get("login"));

		Map<?, ?> persistence = map(pluginDocument.get("persistence"));
		assertEquals("sqlite", persistence.get("dialect"));
		Map<?, ?> pooling = map(persistence.get("pooling"));
		Map<?, ?> poolSize = map(pooling.get("size"));
		assertEquals(4, poolSize.get("minimum"));
		assertEquals(10, poolSize.get("maximum"));
		Map<?, ?> poolHealth = map(pooling.get("health"));
		assertEquals(30000, poolHealth.get("connection"));
		assertEquals(450000, poolHealth.get("keep-alive"));

		Map<?, ?> cryptoDocument = loadMapping(yaml, cryptoConfig.path());
		Map<?, ?> hash = map(cryptoDocument.get("hash"));
		Map<?, ?> argon = map(hash.get("argon"));
		assertEquals("argon2id", argon.get("parameter"));
		assertEquals(13, argon.get("version"));
		assertEquals(2, argon.get("iterations"));
		assertEquals(16, argon.get("memory"));
		assertEquals(1, argon.get("parallelism"));
		assertEquals(12, map(hash.get("bcrypt")).get("cost"));
		Map<?, ?> scrypt = map(hash.get("scrypt"));
		assertEquals(1 << 17, scrypt.get("cost"));
		assertEquals(8, scrypt.get("block"));
		assertEquals(1, scrypt.get("parallelism"));
	}

	@Test
	void configurationWriter_writesDottedKeysAsNestedYaml() throws IOException {
		ConfigFile config = ConfigFile.absolute(workDir.resolve("dotted.yml"));
		ConfigurationRegistry registry = new ConfigurationRegistry();
		registry.append(config, configPart(ConfigPath.empty(), writer ->
				writer.writeString("authentication.login.message", "Ready")));

		registry.configure().join();
		registry.configure().join();

		Map<?, ?> document = loadMapping(createYaml(), config.path());
		Map<?, ?> authentication = map(document.get("authentication"));
		Map<?, ?> login = map(authentication.get("login"));
		assertEquals("Ready", login.get("message"));
	}

	@Test
	void configurationRegistry_regeneratesMalformedYaml() throws IOException {
		Files.createDirectories(workDir);
		Path configPath = workDir.resolve("malformed-config.yml");
		Files.writeString(configPath, "broken: [\n".repeat(100));
		ConfigFile config = ConfigFile.absolute(configPath);
		ConfigurationRegistry registry = new ConfigurationRegistry();
		registry.append(config, configPart(ConfigPath.empty(), writer -> writer.writeString("recovered", "yes")));

		registry.configure().join();

		assertEquals("yes", loadMapping(createYaml(), configPath).get("recovered"));
	}

	@Test
	void localizationRegistry_generatesReadableYamlForEachLocale() throws IOException {
		Path localizationPath = workDir.resolve("messages");
		Files.createDirectories(localizationPath);
		LocaleDir dir = LocaleDir.absolute(localizationPath);
		LocalizationRegistry registry = new LocalizationRegistry();
		registry.append(dir, new Localization() {
			@Override
			public void init(final @NotNull LocaleBundle bundle) {
				bundle.writer(Locale.ENGLISH).write("authentication.login.success", "Welcome, {user}!");
				bundle.writer(Locale.ENGLISH).write("authentication.login.errors", List.of("Invalid password", "Account locked"));
				bundle.writer(Locale.FRENCH).write("authentication.login.success", "Bienvenue, {user} !");
			}
		});

		registry.translate().join();
		registry.translate().join();

		Yaml yaml = createYaml();
		Map<?, ?> english = loadMapping(yaml, localizationPath.resolve("localization.en.yml"));
		Map<?, ?> french = loadMapping(yaml, localizationPath.resolve("localization.fr.yml"));
		Map<?, ?> englishAuthentication = map(english.get("authentication"));
		Map<?, ?> englishLogin = map(englishAuthentication.get("login"));
		assertEquals("Welcome, {user}!", englishLogin.get("success"));
		assertEquals(List.of("Invalid password", "Account locked"), englishLogin.get("errors"));

		Map<?, ?> frenchLogin = map(map(french.get("authentication")).get("login"));
		assertEquals("Bienvenue, {user} !", frenchLogin.get("success"));
		assertEquals(List.of("Invalid password", "Account locked"), frenchLogin.get("errors"));
	}

	@Test
	void localizationRegistry_regeneratesMalformedYaml() throws IOException {
		Path localizationPath = workDir.resolve("malformed-messages");
		Files.createDirectories(localizationPath);
		Path englishPath = localizationPath.resolve("localization.en.yml");
		Files.writeString(englishPath, "broken: [\n".repeat(100));
		LocaleDir dir = LocaleDir.absolute(localizationPath);
		LocalizationRegistry registry = new LocalizationRegistry();
		registry.append(dir, new Localization() {
			@Override
			public void init(final @NotNull LocaleBundle bundle) {
				bundle.writer(Locale.ENGLISH).write("recovered", "yes");
			}
		});

		registry.translate().join();

		assertEquals("yes", loadMapping(createYaml(), englishPath).get("recovered"));
	}

	private static ConfigPart configPart(final ConfigPath path, final Consumer<ConfigWriter> schema) {
		return new ConfigPart() {
			@Override
			public @NotNull ConfigPath path() {
				return path;
			}

			@Override
			public void init(final @NotNull ConfigReader reader, final @NotNull ConfigWriter writer) {
				schema.accept(writer);
			}
		};
	}

	private static void writeAuthenticationSchema(final ConfigWriter writer) {
		writer.schema().with("algorithm", "The password hashing algorithm")
				.string(value -> value.required("argon"))
				.with("registration", "Registration process configuration")
				.section((generator, value) -> {
					SchemaWriter schema = generator.get()
							.with("timeout", "Registration timeout in seconds")
							.intNumber(config -> config.required(120))
							.with("confirm", "Require password confirmation")
							.bool(config -> config.required(true));
					value.required(schema);
				})
				.with("login", "Login timeout in seconds")
				.intNumber(value -> value.required(60))
				.build();
	}

	private static void writePersistenceSchema(final ConfigWriter writer) {
		writer.schema().with("dialect", """
			The database driver to use. Currently only supported drivers are:
			- sqlite
			- mariadb
			- mysql
			- postgres
			Although many others might be supported by the use of extensions
			""")
				.string(value -> value.required("sqlite"))
				.with("host", "The database host")
				.string(value -> value.required("127.0.0.1"))
				.with("port", "The database port")
				.intNumber(value -> value.required(3306))
				.with("user", "The database username")
				.string(value -> value.required(""))
				.with("password", "The database password")
				.string(value -> value.required(""))
				.with("database", "The database name")
				.string(value -> value.required("locklogin"))
				.with("pooling", "The database pooling configuration")
				.section((poolingGenerator, poolingValue) -> {
					SchemaWriter pooling = poolingGenerator.get()
							.with("size", "Pool size")
							.section((sizeGenerator, sizeValue) -> {
								SchemaWriter size = sizeGenerator.get()
										.with("minimum", "Minimum pool size")
										.intNumber(value -> value.required(4))
										.with("maximum", "Maximum pool size")
										.intNumber(value -> value.required(10));
								sizeValue.required(size);
							})
							.with("health", "Pool connection health")
							.section((healthGenerator, healthValue) -> {
								SchemaWriter health = healthGenerator.get()
										.with("connection", "Connection timeout")
										.longNumber(value -> value.required(30000L))
										.with("idle", "Idle timeout")
										.longNumber(value -> value.required(600000L))
										.with("lifetime", "Maximum connection lifetime")
										.longNumber(value -> value.required(1800000L))
										.with("keep-alive", "Keep-alive interval")
										.longNumber(value -> value.required(450000L))
										.with("validation", "Validation timeout")
										.longNumber(value -> value.required(5000L));
								healthValue.required(health);
							});
					poolingValue.required(pooling);
				})
				.build();
	}

	private static void writeArgonSchema(final ConfigWriter writer) {
		writer.schema().with("parameter", "Argon2 parameter spec")
				.string(value -> value.required("argon2id"))
				.with("version", "Argon2 version")
				.intNumber(value -> value.required(13))
				.with("iterations", "Argon2 iteration count")
				.intNumber(value -> value.required(2))
				.with("memory", "Argon2 memory cost")
				.intNumber(value -> value.required(16))
				.with("parallelism", "Argon2 parallelism")
				.intNumber(value -> value.required(1))
				.build();
	}

	private static Map<?, ?> loadMapping(final Yaml yaml, final Path file) throws IOException {
		assertTrue(Files.exists(file), "Generated YAML file does not exist: " + file);
		Object value = yaml.load(Files.readString(file));
		return map(value);
	}

	private static Yaml createYaml() {
		LoaderOptions options = new LoaderOptions();
		options.setAllowDuplicateKeys(false);
		return new Yaml(options);
	}

	private static Map<?, ?> map(final Object value) {
		assertInstanceOf(Map.class, value);
		return (Map<?, ?>) value;
	}
}