package com.golemaddons.mixin;

import com.golemaddons.dungeon.ChestProfit;
import com.golemaddons.dungeon.ChestRoll;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dungeon reward chests: the Chest Profit panel under the window's slots, and no tooltips through the Chest Roll. */
@Mixin(AbstractContainerScreen.class)
abstract class DungeonChestMixin {
	@Inject(method = "extractContents", at = @At("HEAD"), require = 0)
	private void golemaddons$chestProfit(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (ChestProfit.INSTANCE != null) ChestProfit.INSTANCE.backdrop((AbstractContainerScreen<?>) (Object) this, g, mouseX, mouseY);
	}

	@Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true, require = 0)
	private void golemaddons$hideTooltipWhileRolling(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
		if (ChestRoll.covering((AbstractContainerScreen<?>) (Object) this)) ci.cancel();
	}
}
