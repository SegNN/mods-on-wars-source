package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.Window;
import dev.fieldlens.FieldLens;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.LensGeometry;
import dev.fieldlens.LensRenderer;
import dev.fieldlens.LensGeometry.Point;
import dev.fieldlens.weapon.ExperimentalAim;
import dev.fieldlens.weapon.FollowZonesOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.event.RenderCrosshairEvent"},
    remap = false
)
public class TaczCrosshairMixin {
    @WrapMethod(
        method = {"renderCrosshair"}
    )
    private static void bodycam$crosshair(GuiGraphics gui, Window window, Operation<Void> original) {
        FollowZonesOverlay.draw(gui);
        if (ExperimentalAim.config.showAimDot) {
            shift(gui, window, original);
        }
    }

    @WrapMethod(
        method = {"renderHitMarker"}
    )
    private static void bodycam$hit(GuiGraphics gui, Window window, Operation<Void> original) {
        if (GunCompatibility.precisionView()) {
            original.call(new Object[]{gui, window});
        } else {
            shift(gui, window, original);
        }
    }

    @Unique
    private static void shift(GuiGraphics g, Window window, Operation<Void> original) {
        if (!ExperimentalAim.mountEnabled()) {
            original.call(new Object[]{g, window});
        } else {
            Vec3 p = FieldLens.recordedAim();
            double x = p.x;
            double y = p.y;
            if (Double.isFinite(x + y)) {
                ExperimentalAim.shiftedGunHud++;
                if (LensRenderer.compositeOpticsRendered()) {
                    Point display = LensGeometry.displayComposited(
                        x, y, FieldLens.profile().distortion * FieldLens.settings().optics, (double)window.getWidth() / window.getHeight()
                    );
                    x = display.x();
                    y = display.y();
                }

                g.pose().pushPose();

                try {
                    g.pose().translate(x * g.guiWidth() * 0.5, -y * g.guiHeight() * 0.5, 0.0);
                    original.call(new Object[]{g, window});
                } finally {
                    g.pose().popPose();
                }
            }
        }
    }
}
