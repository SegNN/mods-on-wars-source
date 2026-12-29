package ru.liko.tacz_mechanics.mixin;

import com.mojang.blaze3d.platform.Window;
import com.tacz.guns.client.event.RenderCrosshairEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.client.freeaim.FreeAimHandler;

@Mixin(
    value = {RenderCrosshairEvent.class},
    remap = false
)
public class FreeAimCrosshairMixin {
    private static final ThreadLocal<Boolean> pushedPose = ThreadLocal.withInitial(() -> false);

    @Inject(
        method = {"renderCrosshair"},
        at = {@At("HEAD")}
    )
    private static void onRenderCrosshairStart(GuiGraphics graphics, Window window, CallbackInfo ci) {
        pushedPose.set(false);
        if (Config.FreeAim.enabled && !Config.FreeAim.disableCrosshairMovement) {
            FreeAimHandler handler = FreeAimHandler.getInstance();
            float partialTicks = Minecraft.getInstance().getFrameTime();
            float offsetX = handler.getCrosshairX(partialTicks);
            float offsetY = handler.getCrosshairY(partialTicks);
            if (!(Math.abs(offsetX) < 0.01F) || !(Math.abs(offsetY) < 0.01F)) {
                graphics.pose().pushPose();
                graphics.pose().translate(offsetX, offsetY, 0.0F);
                pushedPose.set(true);
            }
        }
    }

    @Inject(
        method = {"renderCrosshair"},
        at = {@At("RETURN")}
    )
    private static void onRenderCrosshairEnd(GuiGraphics graphics, Window window, CallbackInfo ci) {
        if (pushedPose.get()) {
            graphics.pose().popPose();
            pushedPose.set(false);
        }
    }
}
