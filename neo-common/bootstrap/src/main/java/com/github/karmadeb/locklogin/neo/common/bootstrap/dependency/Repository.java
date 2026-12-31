package com.github.karmadeb.locklogin.neo.common.bootstrap.dependency;

import com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.exception.DownloadException;
import com.google.common.io.ByteStreams;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;

public enum Repository {
	TAGLESS {
		private static final String REPO_URL = "https://nexus.tagless.dev/repository/public/";

		@Override
		public String url() {
			return REPO_URL;
		}

		@Override
		protected InputStream openStream(Dependency dependency) throws IOException {
			URL dependencyUrl = URI.create(REPO_URL + dependency.mavenRepoPath()).toURL();
			return dependencyUrl.openStream();
		}
	},
	TAGLESS_MIRROR {
		private static final String REPO_URL = "https://nexus.tagless.dev/repository/maven-central/";

		@Override
		public String url() {
			return REPO_URL;
		}

		@Override
		protected InputStream openStream(Dependency dependency) throws IOException {
			URL dependencyUrl = URI.create(REPO_URL + dependency.mavenRepoPath()).toURL();
			return dependencyUrl.openStream();
		}
	},
	LUCKO_MIRROR {
		private static final String REPO_URL = "https://libraries.luckperms.net/";

		@Override
		public String url() {
			return REPO_URL;
		}

		@Override
		protected InputStream openStream(Dependency dependency) throws IOException {
			URL dependencyUrl = URI.create(REPO_URL + dependency.mavenRepoPath()).toURL();
			return dependencyUrl.openStream();
		}
	},
	MAVEN_CENTRAL {
		private static final String REPO_URL = "https://repo1.maven.org/maven2/";

		@Override
		public String url() {
			return REPO_URL;
		}

		@Override
		protected InputStream openStream(Dependency dependency) throws IOException {
			URL dependencyUrl = URI.create(REPO_URL + dependency.mavenRepoPath()).toURL();
			return dependencyUrl.openStream();
		}
	};

	public static final Collection<Repository> REMOTE_MAVEN_REPOSITORIES = List.of(TAGLESS, TAGLESS_MIRROR,
			LUCKO_MIRROR, MAVEN_CENTRAL);

	protected abstract InputStream openStream(final Dependency dependency) throws IOException;

	public abstract String url();

	public byte[] downloadRaw(final Dependency dependency) throws DownloadException {
		try {
			try (InputStream in = openStream(dependency)) {
				if (in == null) {
					throw new DownloadException("Repository " + this.name() + " returned null stream for dependency " + dependency);
				}

				byte[] bytes = ByteStreams.toByteArray(in);
				if (bytes.length == 0) {
					throw new DownloadException("Empty stream");
				}

				return bytes;
			}
		} catch (Exception e) {
			throw new DownloadException(e);
		}
	}

	public byte[] download(final Dependency dependency) throws DownloadException {
		byte[] bytes = downloadRaw(dependency);
		byte[] hash = Dependency.createDigest().digest(bytes);

		if (!dependency.checksumMatches(hash)) {
			throw new DownloadException("Downloaded file had an invalid hash. " +
					"Expected: " + HexFormat.of().formatHex(dependency.checksum()) + " " +
					"Actual: " + HexFormat.of().formatHex(hash));
		}

		return bytes;
	}

	public void download(final Dependency dependency, final Path file) throws DownloadException {
		try {
			Files.write(file, download(dependency));
		} catch (IOException e) {
			throw new DownloadException(e);
		}
	}
}