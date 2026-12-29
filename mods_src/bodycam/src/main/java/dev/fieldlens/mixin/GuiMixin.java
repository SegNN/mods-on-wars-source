package dev.fieldlens.mixin;

import dev.fieldlens.FieldLens;
import dev.fieldlens.LensGeometry;
import dev.fieldlens.LensRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Gui.class})
public abstract class GuiMixin {
    @Unique
    private boolean bodycam$pushed;

    @Inject(
        method = {"renderCrosshair"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bodycam$aim(GuiGraphics g, CallbackInfo ci) {
        this.bodycam$pushed = false;
        if (FieldLens.active() && !FieldLens.settings().showCrosshair) {
            ci.cancel();
        } else if (FieldLens.active()) {
            Vec3 p = FieldLens.project(FieldLens.RIG.aimPoint);
            double x = p.x;
            double y = p.y;
            if (Double.isFinite(x) && Double.isFinite(y)) {
                if (LensRenderer.canRender() && !LensRenderer.unavailable) {
                    Minecraft mc = Minecraft.getInstance();
                    LensGeometry.Point xy = LensGeometry.displayRecorded(
                        x,
                        y,
                        FieldLens.profile().distortion * FieldLens.settings().optics,
                        (double)mc.getWindow().getWidth() / mc.getWindow().getHeight(),
                        FieldLens.RIG.pose,
                        FieldLens.settings().optics
                    );
                    x = xy.x();
                    y = xy.y();
                }

                g.pose().pushPose();
                g.pose().translate(x * g.guiWidth() * 0.5, -y * g.guiHeight() * 0.5, 0.0);
                this.bodycam$pushed = true;
            }
        }
    }

    @Inject(
        method = {"renderCrosshair"},
        at = {@At("RETURN")}
    )
    private void bodycam$aimEnd(GuiGraphics g, CallbackInfo ci) {
        if (this.bodycam$pushed) {
            g.pose().popPose();
            this.bodycam$pushed = false;
        }
    }
}
