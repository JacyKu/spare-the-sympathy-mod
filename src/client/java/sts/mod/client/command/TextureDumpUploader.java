package sts.mod.client.command;

import net.minecraft.client.Minecraft;
import sts.mod.api.StsApiClient;
import sts.mod.client.armoury.ArmouryTracker;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Uploads the files written by {@code /sts dump} to the STS site. The site
 * checks that the linked account is a moderator and that the request carries
 * this install's device token.
 */
public final class TextureDumpUploader {
	private static final long MAX_FILE_BYTES = 24L * 1024L * 1024L;
	private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "sts-texture-upload");
		thread.setDaemon(true);
		return thread;
	});

	private TextureDumpUploader() {
	}

	/**
	 * Verifies the player's link/device token/moderator role asynchronously,
	 * then runs {@code onVerified} on the client thread. Used before dumping so
	 * unauthorized users are rejected immediately.
	 */
	public static void verifyAccess(Runnable onVerified) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getUser() == null || mc.getUser().getProfileId() == null) {
			ArmouryTracker.showMessage("Texture upload rejected: no Minecraft profile is available.");
			return;
		}
		String uuid = mc.getUser().getProfileId().toString();
		EXECUTOR.execute(() -> {
			String failure = null;
			try {
				StsApiClient.checkTextureUpload(uuid);
			} catch (IOException e) {
				failure = uploadErrorMessage(e);
			} catch (RuntimeException e) {
				failure = "Texture upload check failed: " + e;
			}
			if (failure != null) {
				final String feedback = failure;
				mc.execute(() -> ArmouryTracker.showMessage(feedback));
				return;
			}
			mc.execute(onVerified);
		});
	}

	public static void upload(Path dumpDir) {
		verifyAccess(() -> uploadVerified(dumpDir));
	}

	private static void uploadVerified(Path dumpDir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getUser() == null || mc.getUser().getProfileId() == null) {
			ArmouryTracker.showMessage("Texture upload rejected: no Minecraft profile is available.");
			return;
		}
		String uuid = mc.getUser().getProfileId().toString();
		Path resolved = dumpDir.toAbsolutePath();
		ArmouryTracker.showMessage("Uploading item textures from " + resolved + "...");
		EXECUTOR.execute(() -> {
			String message;
			try {
				byte[] manifest = readDumpFile(resolved, "itemsheet-manifest.json");
				byte[] sheet = readDumpFile(resolved, "itemsheet.png");
				byte[] animSheet = readDumpFile(resolved, "itemsheet-anim.png");
				byte[] zip = buildZip(manifest, sheet, animSheet);
				StsApiClient.TextureUploadResult result = StsApiClient.uploadTextureDump(uuid, zip);
				message = "Uploaded item textures to STS (version " + result.version() + ", " + result.entries()
					+ " entries, " + result.tokens() + " tokens, " + result.gifs() + " animated GIFs).";
			} catch (DumpFileException e) {
				message = e.getMessage();
			} catch (IOException e) {
				message = uploadErrorMessage(e);
			} catch (RuntimeException e) {
				message = "Texture upload failed: " + e;
			}
			final String feedback = message;
			mc.execute(() -> ArmouryTracker.showMessage(feedback));
		});
	}

	private static String uploadErrorMessage(IOException e) {
		String error = e.getMessage() == null ? "" : e.getMessage();
		if (error.contains("not linked")) {
			return "Texture upload rejected: this Minecraft account is not linked to a Discord account. Run /sts link and confirm the link in the browser, then try again.";
		}
		if (error.contains("invalid device token")) {
			return "Texture upload rejected: this installation is not verified for the linked account. Run /sts link and confirm the link in the browser again, then try again.";
		}
		if (error.contains("moderator only")) {
			return "Texture upload rejected: your linked Discord account is not an STS moderator. Only STS moderators can upload item textures.";
		}
		if (error.contains("banned") || error.contains("suspended") || error.contains("sanction")) {
			return "Texture upload rejected: your Discord account is banned or suspended from uploading to STS.";
		}
		if (error.contains("payload too large") || error.contains("413")) {
			return "Texture upload failed: the texture dump is too large to upload.";
		}
		return "Texture upload failed: " + error;
	}

	private static byte[] readDumpFile(Path dir, String name) throws IOException, DumpFileException {
		Path file = dir.resolve(name);
		if (!Files.isRegularFile(file)) {
			throw new DumpFileException("Texture dump is incomplete (" + name + " missing in " + dir + "). Run /sts dump first.");
		}
		long size = Files.size(file);
		if (size > MAX_FILE_BYTES) {
			throw new DumpFileException("Texture dump file " + name + " is too large.");
		}
		return Files.readAllBytes(file);
	}

	private static byte[] buildZip(byte[] manifest, byte[] sheet, byte[] animSheet) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(out)) {
			putEntry(zip, "itemsheet-manifest.json", manifest);
			putEntry(zip, "itemsheet.png", sheet);
			putEntry(zip, "itemsheet-anim.png", animSheet);
		}
		return out.toByteArray();
	}

	private static void putEntry(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
		zip.putNextEntry(new ZipEntry(name));
		zip.write(bytes);
		zip.closeEntry();
	}

	private static final class DumpFileException extends Exception {
		DumpFileException(String message) {
			super(message);
		}
	}
}
