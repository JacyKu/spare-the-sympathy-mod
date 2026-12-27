package sts.mod.client.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.network.chat.Component;
import sts.mod.client.dump.DumpRunner;

import java.nio.file.Path;

public final class DumpCommand {
	private DumpCommand() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register(DumpCommand::registerCommand);
	}

	private static void registerCommand(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext ignored) {
		dispatcher.register(
			ClientCommandManager.literal("sts")
				.then(ClientCommandManager.literal("dump")
					.executes(context -> runDump(context.getSource(), null, false))
					.then(ClientCommandManager.literal("upload")
						.executes(context -> runDump(context.getSource(), null, true))
						.then(ClientCommandManager.argument("dir", StringArgumentType.greedyString())
							.executes(context -> runDump(context.getSource(), StringArgumentType.getString(context, "dir"), true))))
					.then(ClientCommandManager.argument("dir", StringArgumentType.greedyString())
						.executes(context -> runDump(context.getSource(), StringArgumentType.getString(context, "dir"), false))))
				.then(ClientCommandManager.literal("upload_textures")
					.executes(context -> runUploadTextures(context.getSource(), null))
					.then(ClientCommandManager.argument("dir", StringArgumentType.greedyString())
						.executes(context -> runUploadTextures(context.getSource(), StringArgumentType.getString(context, "dir")))))
		);
	}

	private static Path resolveDir(String dirArgument) {
		return dirArgument == null || dirArgument.isBlank() ? DumpRunner.defaultOutputDir() : Path.of(dirArgument);
	}

	private static int runDump(FabricClientCommandSource source, String dirArgument, boolean uploadAfter) {
		Path outputDir = resolveDir(dirArgument);
		if (!uploadAfter) {
			source.sendFeedback(Component.literal("Starting Monumenta icon dump into " + outputDir));
			DumpRunner.start(source.getClient(), outputDir, source::sendFeedback);
			return 1;
		}
		TextureDumpUploader.verifyAccess(() -> {
			source.sendFeedback(Component.literal(
				"Texture upload access verified. Starting Monumenta icon dump into " + outputDir + " (will upload when done)"
			));
			DumpRunner.start(source.getClient(), outputDir, source::sendFeedback, () -> TextureDumpUploader.upload(outputDir));
		});
		return 1;
	}

	private static int runUploadTextures(FabricClientCommandSource source, String dirArgument) {
		TextureDumpUploader.upload(resolveDir(dirArgument));
		return 1;
	}
}
