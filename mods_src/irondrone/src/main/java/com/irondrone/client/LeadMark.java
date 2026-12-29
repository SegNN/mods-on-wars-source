package com.irondrone.client;

import com.irondrone.entity.Ballistics;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class LeadMark {
    private static final int ON_MARK = 5;
    static boolean shown = true;

    private LeadMark() {
    }

    @Nullable
    static int[] ring(GuiGraphics g, Camera camera, Entity target, float partialTick, Vec3 gun, double speed, Vec3 gunDir, double reach, boolean main) {
        if (!shown) {
            return null;
        } else {
            LeadMark.Lead lead = lead(g, camera, target, partialTick, gun, speed);
            if (lead == null) {
                return null;
            } else {
                int[] p = lead.at();
                boolean far = lead.aim().distanceTo(gun) > reach;
                boolean on = false;
                if (main && !far) {
                    int[] pipper = StrelaSight.project(camera, g, gunDir);
                    on = pipper != null && Math.abs(pipper[0] - p[0]) <= 5 && Math.abs(pipper[1] - p[1]) <= 5;
                }

                int colour = far ? -10921639 : (main ? -1 : 1946157055);
                if (main && lead.target() != null) {
                    CornerSight.dotted(g, lead.target(), p, colour, 9, 6);
                }

                CornerSight.ring(g, p[0], p[1], colour, on);
                return p;
            }
        }
    }

    @Nullable
    private static LeadMark.Lead lead(GuiGraphics g, Camera camera, Entity target, float partialTick, Vec3 gun, double speed) {
        Vec3 now = target.getPosition(partialTick).add(0.0, target.getBbHeight() / 2.0F, 0.0);
        Vec3 velocity = target.position().subtract(target.xo, target.yo, target.zo);
        double ticks = Ballistics.interceptTicks(gun, now, velocity, speed);
        if (ticks <= 0.0) {
            return null;
        } else {
            Vec3 aim = now.add(velocity.scale(ticks));
            Vec3 eye = camera.getPosition();
            int[] p = StrelaSight.project(camera, g, aim.subtract(eye));
            return p == null ? null : new LeadMark.Lead(aim, ticks, p, StrelaSight.project(camera, g, now.subtract(eye)));
        }
    }

    private record Lead(Vec3 aim, double ticks, int[] at, @Nullable int[] target) {
    }
}
