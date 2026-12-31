package sts.mod.client.armoury;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Renders the transient feedback toast (e.g. "Build saved ...") while the
 * Mechanical Armory screen is open. The armoury action buttons are real
 * screen widgets (see ArmouryButtons + ArmouryScreenMixin), so this overlay
 * only handles the ephemeral status message.
 */
public final class ArmouryOverlay {
	private static final int BG = 0xE61B1B1B;
	private static final long FEEDBACK_DURATION_MS = 7000;
	private static String lastFeedback;
	private static long lastFeedbackAt;
	private static int cachedFeedbackWidth;

	private ArmouryOverlay() {
	}

	/**
	 * Called from ContainerScreenMixin at the RETURN of the container render.
	 * <p>
	 * GuiGraphics buffers quads and flushes them per render type, in the order
	 * each type was first used - the overlay's fills/text reuse render types
	 * the screen already started, so they would flush BEFORE the item buffers
	 * and end up under the items. The fix is to flush the screen's content
	 * first, then draw, then flush again while the depth test is disabled.
	 */
	public static void render(GuiGraphics graphics, double mouseX, double mouseY) {
		if (!ArmouryTracker.isArmouryOpen()) {
			return;
		}
		String feedback = ArmouryTracker.feedback();
		if (feedback == null || feedback.isEmpty()) {
			lastFeedback = null;
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		if (!feedback.equals(lastFeedback)) {
			lastFeedback = feedback;
			lastFeedbackAt = now;
			cachedFeedbackWidth = mc.font.width(feedback);
		} else if (now - lastFeedbackAt >= FEEDBACK_DURATION_MS) {
			return;
		}
		graphics.flush();
		com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
		try {
			Window window = mc.getWindow();
			int width = window.getGuiScaledWidth();
			int height = window.getGuiScaledHeight();
			int fx = Math.max(4, width - cachedFeedbackWidth - 16);
			graphics.fill(fx - 4, height - 30, width - 4, height - 12, BG);
			graphics.drawString(mc.font, feedback, fx, height - 26, 0xFFFFFFFF);
		} finally {
			graphics.flush();
			com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
		}
	}
}
