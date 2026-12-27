package sts.mod.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sts.mod.client.armoury.ArmouryButtons;
import sts.mod.client.armoury.ArmouryOverlay;
import sts.mod.client.skills.SkillPickerOverlay;
import sts.mod.client.view.ViewedPlayersButtons;

/**
 * Container screens override {@code mouseDragged} for slot/item dragging and
 * always consume the event (they never forward it to the focused widget), so
 * the mod's button widgets can never see a drag. This mixin intercepts the
 * drag at the screen level: when Ctrl is held and the cursor is over one of
 * the armoury, viewed-player or skill-picker controls, that control is moved
 * instead and the container's own slot-drag logic is skipped.
 */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
	/**
	 * Container screens draw their slot contents and item tooltips in
	 * {@code AbstractContainerScreen.render}. Injecting at its RETURN puts the
	 * armoury fallback toast and the slot-highlight overlay on top of the
	 * slots/items. (ContainerScreen subclasses do not override render, so the
	 * old injection on ContainerScreen never ran for generic container GUIs.)
	 */
	@Inject(method = "render", at = @At("RETURN"))
	private void sparethesympathy$renderOverlays(GuiGraphics graphics, int mouseX, int mouseY, float tickDelta, CallbackInfo ci) {
		ArmouryOverlay.render(graphics, mouseX, mouseY);
		SkillPickerOverlay.render(graphics, mouseX, mouseY);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void sparethesympathy$skillPickerKeyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		if (SkillPickerOverlay.handleKeyPressed(keyCode, scanCode, modifiers)) {
			cir.setReturnValue(true);
			cir.cancel();
		}
	}

	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
	private void sparethesympathy$dragArmouryButtons(double mouseX, double mouseY, int button, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
		if (ArmouryButtons.dragIfOverButton(mouseX, mouseY, button)
			|| ViewedPlayersButtons.dragIfOverButton(mouseX, mouseY, button)
			|| SkillPickerOverlay.dragIfOver(mouseX, mouseY, button)) {
			cir.setReturnValue(true);
			cir.cancel();
		}
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"))
	private void sparethesympathy$endArmouryButtonDrag(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
		ArmouryButtons.endDrag();
		ViewedPlayersButtons.endDrag();
		SkillPickerOverlay.endDrag();
	}
}