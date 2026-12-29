package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.SamVehicle;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.network.StrelaCommandPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class StrelaSight {
    private StrelaSight() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("strela_sight"), StrelaSight::render));
        NeoForge.EVENT_BUS
            .addListener(
                (RenderGuiLayerEvent.Pre event) -> {
                    if (seat() != null
                        && (
                            event.getName().equals(VanillaGuiLayers.CROSSHAIR)
                                || event.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE)
                                || BandSight.hides(event.getName())
                        )) {
                        event.setCanceled(true);
                    }
                }
            );
        NeoForge.EVENT_BUS.addListener((RenderHandEvent event) -> {
            if (seat() != null) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            Strela10Entity strela = seat();
            if (strela != null && event.isAttack()) {
                event.setCanceled(true);
                event.setSwingHand(false);
                PacketDistributor.sendToServer(new StrelaCommandPayload(strela.getId(), (byte)3, (byte)1), new CustomPacketPayload[0]);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tone());
    }

    @Nullable
    private static Strela10Entity seat() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof Strela10Entity s && !s.isWreck() && s.operator() == player ? s : null;
    }

    private static void tone() {
        Strela10Entity strela = seat();
        if (strela != null && strela.engagedTarget() != null) {
            int age = strela.tickCount;
            boolean locked = strela.locked();
            if (locked ? age % 2 == 0 : age % 5 == 0) {
                Minecraft.getInstance()
                    .getSoundManager()
                    .play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), locked ? 1.9F : 1.2F, 0.25F));
            }
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Strela10Entity strela = seat();
        if (strela != null && !mc.options.hideGui) {
            Font font = mc.font;
            float pt = delta.getGameTimeDeltaPartialTick(true);
            int cx = g.guiWidth() / 2;
            int cy = g.guiHeight() / 2;
            Camera camera = mc.gameRenderer.getMainCamera();
            Entity target = strela.engagedTarget();
            boolean locked = target != null && strela.locked();
            int lockColor = locked ? -1 : -1;
            float lock = target == null ? 0.0F : (locked ? 1.0F : strela.lockProgress());
            if (target != null) {
                Vec3 at = target.getPosition(pt).add(0.0, target instanceof Su24mEntity jet ? jet.middle().y - jet.getY() : target.getBbHeight() / 2.0F, 0.0);
                int[] p = project(camera, g, at.subtract(camera.getPosition()));
                if (p != null) {
                    int half = 6 + Math.round(10.0F * (1.0F - lock));
                    CornerSight.corners(g, p[0], p[1], half, 3, lockColor);
                    if (locked) {
                        CornerSight.pixels(g, lockColor, p[0] - 1, p[1] - 1, 3, 3);
                    }

                    CornerSight.text(
                        g, font, CornerSight.km(at.distanceTo(camera.getPosition())), p[0] + half + 5, p[1] - 3, locked ? lockColor : -6381922, 0.0F
                    );
                }
            }

            BandSight.cross(
                g,
                cx,
                cy,
                project(camera, g, Minecraft.getInstance().player == null ? strela.launchDirection() : strela.sightDirection(Minecraft.getInstance().player))
            );
            SamVehicle sam = strela instanceof SamVehicle v ? v : null;
            boolean up = sam != null && sam.stage() == SamVehicle.Stage.UP;
            SightPlate.start();
            SightPlate.angles(MinimalSight.bearing(strela.getYRot() + strela.turretYaw()), strela.launcherPitch());
            if (sam != null) {
                SightPlate.radar(up, target != null);
                SightPlate.tape(sam, up, Mth.rotLerp(pt, sam.yRotO, sam.getYRot()) + sam.radarShown(pt));
            }

            SightPlate.load(strela);
            SightPlate.draw(g, mc, pt);
        }
    }

    static void arc(GuiGraphics g, int cx, int cy, int r, float from, float to, int color, boolean gaps) {
        int n = (int)((Math.PI * 2) * r * 1.5);

        for (int i = (int)(n * from); i < (int)(n * to); i++) {
            double t = (double)i / n;
            if (!gaps || !(Math.abs((t * 4.0 + 0.5) % 1.0 - 0.5) < 0.07)) {
                double a = t * 2.0 * Math.PI;
                int x = cx + (int)Math.round(Math.sin(a) * r);
                int y = cy - (int)Math.round(Math.cos(a) * r);
                g.fill(x, y, x + 1, y + 1, color);
            }
        }
    }

    static void box(GuiGraphics g, int x, int y, int size, int color) {
        g.fill(x, y, x + size, y + 1, color);
        g.fill(x, y + size - 1, x + size, y + size, color);
        g.fill(x, y, x + 1, y + size, color);
        g.fill(x + size - 1, y, x + size, y + size, color);
    }

    static void diamond(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int i = 0; i <= r; i++) {
            int j = r - i;

            for (int[] p : new int[][]{{cx + i, cy + j}, {cx - i, cy + j}, {cx + i, cy - j}, {cx - i, cy - j}}) {
                g.fill(p[0], p[1], p[0] + 1, p[1] + 1, color);
            }
        }
    }

    static void corners(GuiGraphics g, int cx, int cy, int r, int arm, int color) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = cx + sx * r;
                int y = cy + sy * r;
                g.fill(Math.min(x, x - sx * arm), y, Math.max(x, x - sx * arm) + 1, y + 1, color);
                g.fill(x, Math.min(y, y - sy * arm), x + 1, Math.max(y, y - sy * arm) + 1, color);
            }
        }
    }

    @Nullable
    static int[] project(Camera camera, GuiGraphics g, Vec3 relative) {
        Vec3 local = relative.yRot(camera.getYRot() * (float) (Math.PI / 180.0)).xRot(camera.getXRot() * (float) (Math.PI / 180.0));
        if (local.z < 0.05) {
            return null;
        } else {
            double fov = M2Scope.fov();
            double focal = g.guiHeight()
                / 2.0
                / Math.tan(Math.toRadians(fov > 0.0 ? fov : ((Integer)Minecraft.getInstance().options.fov().get()).intValue()) / 2.0);
            return new int[]{(int)Math.round(g.guiWidth() / 2.0 - local.x / local.z * focal), (int)Math.round(g.guiHeight() / 2.0 - local.y / local.z * focal)};
        }
    }
}
