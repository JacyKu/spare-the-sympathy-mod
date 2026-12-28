package sts.mod.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Minimal HTTP client for the STS site API. Linking works with just the
 * Minecraft UUID plus a pending-link code confirmed in the browser; from then
 * on every upload also presents this device's {@link ModIdentity} token, so a
 * public UUID alone can never write to a linked account.
 */
public final class StsApiClient {
	private static final String USER_AGENT = "sparethesympathy/1.0.0";
	private static final int CONNECT_TIMEOUT_MS = 10_000;
	// Generous: `next dev` compiles routes on demand, so the first request to
	// a fresh dev server can take a while.
	private static final int READ_TIMEOUT_MS = 30_000;
	private static final int TEXTURE_UPLOAD_READ_TIMEOUT_MS = 180_000;

	private StsApiClient() {
	}

	public static String siteUrl() {
		return StsConfig.siteUrl();
	}

	public static String get(String path) throws IOException {
		return request("GET", path, null);
	}

	public static String post(String path, JsonElement body) throws IOException {
		return request("POST", path, body == null ? null : body.toString());
	}

	private static String request(String method, String path, String jsonBody) throws IOException {
		HttpURLConnection connection = (HttpURLConnection) new URL(siteUrl() + path).openConnection();
		connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
		connection.setReadTimeout(READ_TIMEOUT_MS);
		connection.setRequestMethod(method);
		// Never follow redirects: the device token travels in the request body
		// and a 3xx must not be able to forward it to another host.
		connection.setInstanceFollowRedirects(false);
		connection.setRequestProperty("User-Agent", USER_AGENT);
		connection.setRequestProperty("Accept", "application/json");
		if (jsonBody != null) {
			connection.setRequestProperty("Content-Type", "application/json");
			connection.setDoOutput(true);
			try (OutputStream out = connection.getOutputStream()) {
				out.write(jsonBody.getBytes(StandardCharsets.UTF_8));
			}
		}
		int status = connection.getResponseCode();
		InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
		String response = stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		connection.disconnect();
		if (status < 200 || status >= 300) {
			throw new IOException("HTTP " + status + " from " + method + " " + path + (response.isEmpty() ? "" : ": " + response));
		}
		return response;
	}

	/** Result of asking for a pending link. */
	public record LinkRequest(String url, String code) {
	}

	/** Result of uploading a texture dump. */
	public record TextureUploadResult(int version, int entries, int tokens, int gifs) {
	}

	/**
	 * Checks that this linked account may upload item textures. Called before
	 * dumping so unauthorized users are rejected immediately rather than after
	 * rendering the whole sheet. Throws an IOException with the server's error
	 * body (e.g. "not linked", "invalid device token", "moderator only").
	 */
	public static void checkTextureUpload(String uuid) throws IOException {
		HttpURLConnection connection = (HttpURLConnection) new URL(siteUrl() + "/api/v2/mod/item-textures").openConnection();
		connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
		connection.setReadTimeout(READ_TIMEOUT_MS);
		connection.setRequestMethod("GET");
		connection.setInstanceFollowRedirects(false);
		connection.setRequestProperty("User-Agent", USER_AGENT);
		connection.setRequestProperty("Accept", "application/json");
		connection.setRequestProperty("X-Sts-Uuid", uuid);
		connection.setRequestProperty("X-Sts-Device-Token", ModIdentity.deviceToken());
		int status = connection.getResponseCode();
		InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
		String response = stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		connection.disconnect();
		if (status < 200 || status >= 300) {
			throw new IOException("HTTP " + status + " from GET /api/v2/mod/item-textures" + (response.isEmpty() ? "" : ": " + response));
		}
	}

	/**
	 * Uploads a ZIP containing a texture dump (manifest + both sheet PNGs) to
	 * the moderator-only site endpoint. Authentication uses the per-install
	 * device token in headers so a UUID alone cannot impersonate the uploader.
	 */
	public static TextureUploadResult uploadTextureDump(String uuid, byte[] zipBytes) throws IOException {
		HttpURLConnection connection = (HttpURLConnection) new URL(siteUrl() + "/api/v2/mod/item-textures").openConnection();
		connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
		connection.setReadTimeout(TEXTURE_UPLOAD_READ_TIMEOUT_MS);
		connection.setRequestMethod("POST");
		connection.setInstanceFollowRedirects(false);
		connection.setRequestProperty("User-Agent", USER_AGENT);
		connection.setRequestProperty("Accept", "application/json");
		connection.setRequestProperty("Content-Type", "application/zip");
		connection.setRequestProperty("X-Sts-Uuid", uuid);
		connection.setRequestProperty("X-Sts-Device-Token", ModIdentity.deviceToken());
		connection.setFixedLengthStreamingMode(zipBytes.length);
		connection.setDoOutput(true);
		try (OutputStream out = connection.getOutputStream()) {
			out.write(zipBytes);
		}
		int status = connection.getResponseCode();
		InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
		String response = stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		connection.disconnect();
		if (status < 200 || status >= 300) {
			throw new IOException("HTTP " + status + " from POST /api/v2/mod/item-textures" + (response.isEmpty() ? "" : ": " + response));
		}
		JsonObject json = JsonParser.parseString(response).getAsJsonObject();
		return new TextureUploadResult(
			json.has("version") ? json.get("version").getAsInt() : 0,
			json.has("entries") ? json.get("entries").getAsInt() : 0,
			json.has("tokens") ? json.get("tokens").getAsInt() : 0,
			json.has("gifs") ? json.get("gifs").getAsInt() : 0
		);
	}

	/** Requests a pending-link code for the given Minecraft UUID. */
	public static LinkRequest requestLink(String uuid) throws IOException {
		JsonObject body = new JsonObject();
		body.addProperty("uuid", uuid);
		body.addProperty("deviceToken", ModIdentity.deviceToken());
		JsonObject json = JsonParser.parseString(post("/api/v2/mod/link", body)).getAsJsonObject();
		return new LinkRequest(json.get("url").getAsString(), json.get("code").getAsString());
	}

	/** Whether the UUID is currently linked to a Discord account. */
	public static boolean isLinked(String uuid) throws IOException {
		JsonObject json = JsonParser.parseString(get("/api/v2/mod/link/status?uuid=" + uuid)).getAsJsonObject();
		return json.has("linked") && json.get("linked").getAsBoolean();
	}

	/** Result of saving a build from the mod. */
	public record SaveResult(String url, boolean linked, boolean saved, List<String> createdItems) {
	}

	/**
	 * Saves a build; unlinked UUIDs are stored anonymously. The infusion map
	 * carries the armoury's "Preferred Delve Infusion" preferences (site's
	 * delve infusion state, shown in the builder's infusion dropdowns).
	 */
	public static SaveResult saveBuild(String uuid, String token, String name,
		java.util.Map<String, String> infusions) throws IOException {
		return saveBuild(uuid, token, name, infusions, null);
	}

	/**
	 * Saves a build and, for linked accounts, uploads equipment the site
	 * doesn't know about (`items`) so it can be created as custom items.
	 */
	public static SaveResult saveBuild(String uuid, String token, String name,
		java.util.Map<String, String> infusions, JsonArray items) throws IOException {
		return saveBuild(uuid, token, name, infusions, items, null);
	}

	/**
	 * Saves a build; {@code basicInfusions} is the per-slot normal infusion
	 * map ({@code slot: {name, level}}) stored with the build state.
	 */
	public static SaveResult saveBuild(String uuid, String token, String name,
		java.util.Map<String, String> infusions, JsonArray items, JsonObject basicInfusions) throws IOException {
		JsonObject body = new JsonObject();
		if (uuid != null && !uuid.isEmpty()) {
			body.addProperty("uuid", uuid);
			body.addProperty("deviceToken", ModIdentity.deviceToken());
		}
		body.addProperty("token", token);
		if (name != null && !name.isEmpty()) {
			body.addProperty("name", name);
		}
		if (infusions != null && !infusions.isEmpty()) {
			JsonObject object = new JsonObject();
			infusions.forEach(object::addProperty);
			body.add("infusions", object);
			// The mod cannot tell whether the items carry a Revelation
			// infusion, so it assumes it is on: delve infusions upload at
			// level V.
			body.addProperty("revelation", true);
		}
		if (basicInfusions != null && basicInfusions.size() > 0) {
			body.add("basicInfusions", basicInfusions);
		}
		if (items != null && items.size() > 0) {
			body.add("items", items);
		}
		JsonObject json = JsonParser.parseString(post("/api/v2/mod/builds", body)).getAsJsonObject();
		return new SaveResult(json.get("url").getAsString(), json.get("linked").getAsBoolean(),
			json.get("saved").getAsBoolean(), readStringArray(json, "createdItems"));
	}

	// ---------- item uploads ----------

	/** Result of uploading items from the game. */
	public record UploadResult(List<String> created, List<String> skipped) {
	}

	/**
	 * Uploads in-game items as custom items on the linked account. Throws with
	 * the server's message when the UUID isn't linked ("not linked").
	 */
	public static UploadResult uploadItems(String uuid, JsonArray items) throws IOException {
		JsonObject body = new JsonObject();
		body.addProperty("uuid", uuid);
		body.addProperty("deviceToken", ModIdentity.deviceToken());
		body.add("items", items);
		JsonObject json = JsonParser.parseString(post("/api/v2/mod/custom-items", body)).getAsJsonObject();
		List<String> skipped = new ArrayList<>();
		if (json.has("skipped") && json.get("skipped").isJsonArray()) {
			for (JsonElement element : json.getAsJsonArray("skipped")) {
				if (element.isJsonObject() && element.getAsJsonObject().has("name")) {
					skipped.add(element.getAsJsonObject().get("name").getAsString());
				}
			}
		}
		return new UploadResult(readStringArray(json, "created"), skipped);
	}

	// ---------- runestone codex uploads ----------

	/** A Runestone deck saved into the linked account's My Decks. */
	public record SavedDeck(String id, String name, String url, int cardCount) {
	}

	/** Uploads a deck from the Runestone Codex into My Decks. */
	public static SavedDeck uploadDeck(String uuid, String name, JsonObject deck, boolean standardRules) throws IOException {
		JsonObject body = new JsonObject();
		body.addProperty("uuid", uuid);
		body.addProperty("deviceToken", ModIdentity.deviceToken());
		body.addProperty("name", name);
		body.add("deck", deck);
		body.addProperty("standardRules", standardRules);
		JsonObject json = JsonParser.parseString(post("/api/v2/mod/decks", body)).getAsJsonObject();
		if (!json.has("deck") || !json.get("deck").isJsonObject()) {
			throw new IOException("Server did not return the saved deck");
		}
		JsonObject saved = json.getAsJsonObject("deck");
		String id = saved.has("id") && !saved.get("id").isJsonNull() ? saved.get("id").getAsString() : "";
		String savedName = saved.has("name") && !saved.get("name").isJsonNull() ? saved.get("name").getAsString() : name;
		String url = saved.has("url") && !saved.get("url").isJsonNull() ? saved.get("url").getAsString() : "";
		int cardCount = saved.has("cardCount") && saved.get("cardCount").isJsonPrimitive() ? saved.get("cardCount").getAsInt() : 0;
		return new SavedDeck(id, savedName, url, cardCount);
	}

	/** Replaces the linked account's owned card checklist from Card Storage. */
	public static int uploadOwnedCards(String uuid, List<Integer> cardIds) throws IOException {
		JsonObject body = new JsonObject();
		body.addProperty("uuid", uuid);
		body.addProperty("deviceToken", ModIdentity.deviceToken());
		JsonArray ids = new JsonArray();
		for (int id : cardIds) {
			ids.add(id);
		}
		body.add("cardIds", ids);
		JsonObject json = JsonParser.parseString(post("/api/v2/mod/owned-cards", body)).getAsJsonObject();
		if (json.has("count") && json.get("count").isJsonPrimitive()) {
			return json.get("count").getAsInt();
		}
		return cardIds.size();
	}

	private static List<String> readStringArray(JsonObject json, String key) {
		List<String> values = new ArrayList<>();
		if (json.has(key) && json.get(key).isJsonArray()) {
			for (JsonElement element : json.getAsJsonArray(key)) {
				if (element.isJsonPrimitive()) {
					values.add(element.getAsString());
				}
			}
		}
		return values;
	}

	// ---------- skills data ----------

	/** One ability as advertised by the site's /api/v2/skills. */
	public record Ability(String scoreboardId, String displayName) {
	}

	/** One spec (specialization) with its spec-only abilities. */
	public record Spec(String specName, List<Ability> specSkills) {
	}

	/** One class with its base abilities and specs. */
	public record GameClass(String className, List<Ability> skills, List<Spec> specs) {
	}

	/** Fetches the class/skill catalog the builder uses. */
	public static List<GameClass> fetchSkills() throws IOException {
		JsonObject json = JsonParser.parseString(get("/api/v2/skills")).getAsJsonObject();
		JsonArray classes = json.getAsJsonArray("classes");
		List<GameClass> result = new ArrayList<>();
		for (JsonElement element : classes) {
			JsonObject clazz = element.getAsJsonObject();
			String className = clazz.get("className").getAsString();
			List<Ability> skills = readAbilities(clazz.getAsJsonArray("skills"));
			List<Spec> specs = new ArrayList<>();
			for (JsonElement specElement : clazz.getAsJsonArray("specs")) {
				JsonObject spec = specElement.getAsJsonObject();
				JsonArray specSkills = spec.has("specSkills") ? spec.getAsJsonArray("specSkills") : new JsonArray();
				specs.add(new Spec(spec.get("specName").getAsString(), readAbilities(specSkills)));
			}
			result.add(new GameClass(className, skills, specs));
		}
		return result;
	}

	/**
	 * Public build skills, used by the in-game skill picker:
	 * {@code GET /api/v2/builds/<id>/skills}. Private or unknown builds 404.
	 */
	public static BuildSkills fetchBuildSkills(String id) throws IOException {
		String safeId = URLEncoder.encode(id, StandardCharsets.UTF_8);
		JsonObject json = JsonParser.parseString(get("/api/v2/builds/" + safeId + "/skills")).getAsJsonObject();
		JsonObject payload = json.has("payload") && json.get("payload").isJsonObject()
			? json.getAsJsonObject("payload")
			: new JsonObject();
		String className = payload.has("cl") && !payload.get("cl").isJsonNull()
			? payload.get("cl").getAsString()
			: null;
		String specName = payload.has("sp") && !payload.get("sp").isJsonNull()
			? payload.get("sp").getAsString()
			: null;
		return new BuildSkills(
			className,
			specName,
			readPointMap(payload.getAsJsonObject("sk")),
			readPointMap(payload.getAsJsonObject("ssk")),
			readKeySet(payload.getAsJsonObject("en"))
		);
	}

	private static Map<String, Integer> readPointMap(JsonObject object) {
		Map<String, Integer> points = new LinkedHashMap<>();
		if (object == null) return points;
		for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
			if (!entry.getValue().isJsonPrimitive()) continue;
			int value;
			try {
				value = entry.getValue().getAsInt();
			} catch (RuntimeException e) {
				continue;
			}
			if (value > 0) points.put(entry.getKey(), value);
		}
		return points;
	}

	private static Set<String> readKeySet(JsonObject object) {
		Set<String> keys = new LinkedHashSet<>();
		if (object == null) return keys;
		for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
			if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsBoolean()) {
				keys.add(entry.getKey());
			}
		}
		return keys;
	}

	private static List<Ability> readAbilities(JsonArray array) {
		List<Ability> abilities = new ArrayList<>();
		for (JsonElement element : array) {
			JsonObject ability = element.getAsJsonObject();
			String scoreboardId = ability.has("scoreboardId") ? ability.get("scoreboardId").getAsString() : "";
			if (scoreboardId.isEmpty()) {
				continue;
			}
			String displayName = ability.has("displayName") && !ability.get("displayName").isJsonNull()
				? ability.get("displayName").getAsString()
				: (ability.has("name") && !ability.get("name").isJsonNull() ? ability.get("name").getAsString() : scoreboardId);
			abilities.add(new Ability(scoreboardId, displayName));
		}
		return abilities;
	}
}
