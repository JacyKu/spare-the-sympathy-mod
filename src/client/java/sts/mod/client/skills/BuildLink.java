package sts.mod.client.skills;

import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import sts.mod.api.BuildSkills;
import sts.mod.api.StsApiClient;

/**
 * Resolves the skill portion of a build for the in-game skill picker.
 * Accepts a bare build ID or an STS site build link (/b/<id> or
 * /b/v<version>/<id>). Raw builder tokens are intentionally not accepted here;
 * they can still be imported on the STS website.
 */
public final class BuildLink {
	private static final Pattern SHORT_LINK_PATH = Pattern.compile("^/b(?:/v\\d+)?/([A-Za-z0-9_-]+)/?$");
	private static final Pattern RAW_ID = Pattern.compile("^[A-Za-z0-9_-]{4,64}$");
	private static final Set<String> KNOWN_STS_HOSTS = Set.of(
		"sts.deepa.cat",
		"www.sts.deepa.cat",
		"dev.deepa.cat"
	);

	private BuildLink() {
	}

	public static BuildSkills load(String input) throws IOException {
		return StsApiClient.fetchBuildSkills(parseBuildId(input));
	}

	static String parseBuildId(String input) throws IOException {
		String text = input == null ? "" : input.trim();
		if (text.isEmpty()) throw new IOException("Paste a build ID or STS build link first.");
		if (text.contains("v1_") || text.contains("cl=")) {
			throw new IOException(
				"Build tokens are not accepted here. Paste a build ID or an STS build link instead."
			);
		}
		if (RAW_ID.matcher(text).matches()) {
			return text;
		}

		URI uri;
		try {
			uri = new URI(text);
		} catch (Exception e) {
			throw invalidInput();
		}
		String scheme = uri.getScheme();
		String host = uri.getHost();
		if (
			scheme == null
				|| host == null
				|| !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
		) {
			throw invalidInput();
		}
		if (!isAllowedHost(host)) {
			throw invalidInput();
		}
		String path = uri.getPath();
		if (path == null) {
			throw invalidInput();
		}
		Matcher matcher = SHORT_LINK_PATH.matcher(path);
		if (!matcher.matches()) {
			throw invalidInput();
		}
		return matcher.group(1);
	}

	private static boolean isAllowedHost(String host) {
		String normalized = host.toLowerCase(Locale.ROOT);
		if (
			KNOWN_STS_HOSTS.contains(normalized)
				|| normalized.equals("localhost")
				|| normalized.equals("127.0.0.1")
		) {
			return true;
		}
		try {
			URI site = new URI(StsApiClient.siteUrl());
			String siteHost = site.getHost();
			return siteHost != null && siteHost.equalsIgnoreCase(normalized);
		} catch (Exception ignored) {
			return false;
		}
	}

	private static IOException invalidInput() {
		return new IOException(
			"Not a build ID or STS build link. Paste a build ID or an https://sts.deepa.cat/b/<id> link."
		);
	}
}
