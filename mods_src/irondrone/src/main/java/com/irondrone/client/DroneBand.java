package com.irondrone.client;

import com.irondrone.entity.GuidedMunition;
import com.irondrone.mission.ClientTracks;
import com.irondrone.network.TrackPayload;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class DroneBand {
    private DroneBand() {
    }

    static void draw(GuiGraphics g, Minecraft mc, Font font, GuidedMunition drone, Camera camera, float pt, List<SeatKeys.Row> keys) {
        int w = g.guiWidth();
        int left = 14;
        int right = w - 14;
        BandSight.band(g);
        int ly = BandSight.rows(g);
        Vec3 eye = camera.getPosition();
        Vec3 motion = drone.getDeltaMovement();
        int ground = drone.level().getHeight(Types.MOTION_BLOCKING, drone.getBlockX(), drone.getBlockZ());
        long kmh = Math.round(motion.length() * 20.0 * 3.6);
        long height = Math.round(Math.max(0.0, drone.getY() - ground));
        long climb = Math.round(motion.y * 20.0);
        float view = camera.getYRot();
        float heading = Mth.positiveModulo(view + 180.0F, 360.0F);
        Component spd = Component.translatable("hud.irondrone.jet.band_speed");
        Component alt = Component.translatable("hud.irondrone.jet.band_height");
        Component hdg = Component.translatable("hud.irondrone.jet.band_heading");
        Component perHour = Component.translatable("hud.irondrone.jet.kmh");
        Component metres = Component.translatable("hud.irondrone.jet.m");
        int vx = left + Math.max(font.width(spd), Math.max(font.width(alt), font.width(hdg))) + 5;
        BandSight.leftCard(
            g,
            vx
                - left
                + Math.max(
                    font.width(BandSight.bold("0000")) + 3 + Math.round(font.width(perHour) * 0.75F),
                    font.width(BandSight.bold("0000")) + 3 + Math.round(font.width(metres.getString() + "  +000") * 0.75F)
                )
        );
        CornerSight.text(g, font, spd, left, ly, -6381922, 0.0F);
        int sw = CornerSight.text(g, font, BandSight.bold(Long.toString(kmh)), vx, ly, -1, 0.0F);
        MinimalSight.small(g, font, perHour, vx + sw + 3, ly + 1.5F, -6381922, 1.0F);
        CornerSight.text(g, font, alt, left, ly + 11, -6381922, 0.0F);
        int hw = CornerSight.text(g, font, BandSight.bold(Long.toString(height)), vx, ly + 11, -1, 0.0F);
        MinimalSight.small(
            g, font, metres.copy().append(String.format(Locale.ROOT, "  %+d", climb)), vx + hw + 3, ly + 12.5F, climb < -15L ? -1 : -6381922, 1.0F
        );
        CornerSight.text(g, font, hdg, left, ly + 22, -6381922, 0.0F);
        CornerSight.text(g, font, BandSight.bold(String.format(Locale.ROOT, "%03d°", Math.round(heading) % 360)), vx, ly + 22, -1, 0.0F);
        TrackPayload.Track sent = ClientTracks.tracks().stream().filter(t -> t.id() == FarDrones.serverId(drone)).findFirst().orElse(null);
        Vec3 at = null;
        double dist = 0.0;
        if (sent != null) {
            int floor = mc.level.getHeight(Types.MOTION_BLOCKING, Mth.floor(sent.targetX()), Mth.floor(sent.targetZ()));
            at = new Vec3(sent.targetX(), floor, sent.targetZ());
            dist = at.distanceTo(eye);
        }

        boolean km = dist >= 1000.0;
        boolean folded = keys.size() == 1;
        Component label = Component.translatable("hud.irondrone.drone.target");
        Component unit = Component.translatable(km ? "hud.irondrone.drone.km" : "hud.irondrone.jet.m");
        Component figure = BandSight.bold(km ? String.format(Locale.ROOT, "%.1f", dist / 1000.0) : Long.toString(Math.round(dist)));
        int unitWide = Math.round(font.width(unit) * 0.75F);
        BandSight.rightCard(
            g, Math.max(at == null ? 0 : font.width(label) + 6 + font.width(figure) + 3 + unitWide, folded ? Mth.ceil(SeatKeys.lineWidth(font, keys)) : 0)
        );
        BandSight.compass(g, mc, pt, view);
        if (at != null) {
            int base = BandSight.tapeBase(g);
            int half = BandSight.tapeHalf();
            float mid = w / 2 + 0.5F;
            float k = (float)half / BandSight.tapeSpan();
            float yaw = (float)(Mth.atan2(-(at.x - eye.x), at.z - eye.z) * 180.0F / (float)Math.PI);
            float rel = Mth.wrapDegrees(yaw - view);
            Component far = distance(dist);
            float fw = font.width(far) * 0.75F;
            if (Math.abs(rel) <= BandSight.tapeSpan()) {
                float x = mid + rel * k;
                float r = 3.0F;
                int rows = Math.round(r * 1.6F);
                int[] tri = new int[rows * 4];

                for (int j = 0; j < rows; j++) {
                    int tw = Math.max(1, Math.round(2.0F * r * (1.0F - (float)j / rows)));
                    tri[j * 4] = Math.round(x - tw / 2.0F);
                    tri[j * 4 + 1] = base + 3 + j;
                    tri[j * 4 + 2] = tw;
                    tri[j * 4 + 3] = 1;
                }

                CornerSight.pixels(g, -1, tri);
                MinimalSight.small(g, font, far, Mth.clamp(x - fw / 2.0F, mid - half - 10.0F, mid + half + 10.0F - fw), base + 11, -1, 1.0F);
            } else {
                int dir = rel > 0.0F ? 1 : -1;
                int x = Math.round(mid + dir * (half + 6));
                int[] arrow = new int[16];

                for (int i = 0; i < 4; i++) {
                    arrow[i * 4] = x + dir * i;
                    arrow[i * 4 + 1] = base - (3 - i);
                    arrow[i * 4 + 2] = 1;
                    arrow[i * 4 + 3] = 2 * (3 - i) + 1;
                }

                CornerSight.pixels(g, -1, arrow);
                MinimalSight.small(g, font, far, dir > 0 ? mid + half + 10.0F - fw : mid - half - 10.0F, base + 8, -6381922, 1.0F);
            }

            int y = folded ? ly + 5 : ly + 11;
            MinimalSight.small(g, font, unit, right - unitWide, y + 1.5F, -6381922, 1.0F);
            int x = right - unitWide - 3;
            x -= CornerSight.text(g, font, figure, x, y, -1, 1.0F) + 6;
            CornerSight.text(g, font, label, x, y, -6381922, 1.0F);
        }

        if (keys.size() > 1) {
            SeatKeys.line(g, font, keys, w / 2.0F, BandSight.top(g) - 13, 0.5F);
        } else {
            SeatKeys.line(g, font, keys, right, at != null ? ly + 19 : ly + 12, 1.0F);
        }
    }

    private static Component distance(double metres) {
        return metres >= 1000.0
            ? Component.literal(String.format(Locale.ROOT, "%.1f ", metres / 1000.0)).append(Component.translatable("hud.irondrone.drone.km"))
            : Component.literal(Math.round(metres) + " ").append(Component.translatable("hud.irondrone.jet.m"));
    }
}
