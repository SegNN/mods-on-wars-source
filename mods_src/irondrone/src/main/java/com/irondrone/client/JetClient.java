package com.irondrone.client;


import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import com.irondrone.client.map.MapIcons;
import com.irondrone.entity.F16Entity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.JetOrdnanceEntity;
import com.irondrone.entity.Mig29Entity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Su25Entity;
import com.irondrone.network.F16RadarPayload;
import com.irondrone.network.JetControlPayload;
import com.irondrone.network.JetFirePayload;
import com.irondrone.network.JetsPayload;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class JetClient {
    private static final float CHASE = 26.0F;
    private static final float CHASE_NEAREST = 12.0F;
    private static final float CHASE_FURTHEST = 60.0F;
    private static float chaseDistance = 26.0F;
    private static final double CHASE_RISE = 2.5;
    @Nullable
    private static Su24mEntity flown;
    @Nullable
    private static CameraType before;
    private static boolean gearKeyDown;
    public static final int TARGETS = 8;
    private static final BlockPos[] targets = new BlockPos[8];
    private static List<JetsPayload.Jet> mapJets = List.of();
    private static long mapReceived;
    private static final long STALE_MILLIS = 2500L;
    public static final KeyMapping CHAFF = new KeyMapping("key.irondrone.chaff", Type.KEYSYM, 82, "key.categories.irondrone");
    public static final KeyMapping WEAPON = new KeyMapping("key.irondrone.jet_weapon", Type.KEYSYM, 90, "key.categories.irondrone");
    @Nullable
    private static Vec3 guidedSpot;
    @Nullable
    private static Entity airTarget;
    private static List<F16RadarPayload.Blip> blips = List.of();
    private static long blipsAt;
    private static int incoming;
    private static final List<StrelaMissileEntity> threats = new ArrayList<>();
    private static long beepAt;
    private static final double CLOSE_TONE = 300.0;
    @Nullable
    private static ResourceKey<Level> dimension;
    private static final float SCOPE_HALF = 60.0F;
    private static final String THROTTLE = "jet.throttle";
    private static final String SWITCH = "jet.switch";
    private static final String DECOYS = "jet.decoys";
    private static final String HINTS = "jet.hints";
    private static float lastThrottle = -1.0F;
    private static int lastDecoys = -1;
    @Nullable
    private static Su25Entity.Weapon lastPicked;
    @Nullable
    private static Su25Entity.Weapon pickedBefore;
    @Nullable
    private static String[] lastWarning;
    private static List<JetClient.Hint> hints = List.of();
    private static List<JetClient.Hint> hintsBefore = List.of();
    private static String hintsId = "";

    private JetClient() {
    }

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            Su24mEntity jet = piloted();
            if (jet != null) {
                event.setCanceled(true);
                event.setSwingHand(false);
                if (jet instanceof Su25Entity armed) {
                    if (event.isAttack() && armed.picked() == Su25Entity.Weapon.MISSILES) {
                        fireGuided(armed);
                    } else if (event.isAttack() && armed.picked().air()) {
                        fireAir(armed);
                    }
                } else if (event.isAttack()) {
                    fire(jet);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (aboard() != null && (event.getName().equals(VanillaGuiLayers.CROSSHAIR) || BandSight.hides(event.getName()))) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post event) -> hud(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(true)));
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) -> {
            if (aboard() != null && Minecraft.getInstance().screen == null && !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                chaseDistance = Mth.clamp(chaseDistance - (float)event.getScrollDeltaY() * 3.0F, 12.0F, 60.0F);
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderHandEvent event) -> {
            if (aboard() != null) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((CalculateDetachedCameraDistanceEvent event) -> {
            if (event.getCamera().getEntity().getVehicle() instanceof Su24mEntity) {
                event.setDistance(Math.max(event.getDistance(), 26.0F));
            }
        });
    }

    public static void accept(JetsPayload payload) {
        mapJets = payload.jets();
        mapReceived = System.currentTimeMillis();
    }

    public static List<JetsPayload.Jet> mapJets() {
        return System.currentTimeMillis() - mapReceived < 2500L ? mapJets : List.of();
    }

    public static void drawOnMap(GuiGraphics g, float partialTick, float size, BiFunction<Double, Double, float[]> toScreen, JetClient.TagDrawer tag) {
        Minecraft mc = Minecraft.getInstance();

        for (JetsPayload.Jet j : mapJets()) {
            Entity live = mc.level == null ? null : mc.level.getEntity(j.id());
            double x = live != null ? Mth.lerp(partialTick, live.xo, live.getX()) : j.x();
            double z = live != null ? Mth.lerp(partialTick, live.zo, live.getZ()) : j.z();
            float yaw = live != null ? live.getViewYRot(partialTick) : j.yaw();
            float[] s = toScreen.apply(x, z);
            int colour = j.flying() ? -1 : -5855578;

            MapIcons.Icon[] top = switch (j.kind()) {
                case 1 -> new MapIcons.Icon[]{MapIcons.Icon.SU25_TOP, MapIcons.Icon.SU25_TOP_GLOW};
                case 2 -> new MapIcons.Icon[]{MapIcons.Icon.TU95MS_TOP, MapIcons.Icon.TU95MS_TOP_GLOW};
                case 3 -> new MapIcons.Icon[]{MapIcons.Icon.MIG29_TOP, MapIcons.Icon.MIG29_TOP_GLOW};
                case 4 -> new MapIcons.Icon[]{MapIcons.Icon.F16_TOP, MapIcons.Icon.F16_TOP_GLOW};
                default -> new MapIcons.Icon[]{MapIcons.Icon.SU24M_TOP, MapIcons.Icon.SU24M_TOP_GLOW};
            };
            float sz = size * (j.kind() == 2 ? 1.7F : (j.kind() == 1 ? 0.9F : (j.kind() == 3 ? 1.1F : 1.0F)));
            MapIcons.draw(g, top[1], s[0], s[1], sz, yaw + 180.0F, MapIcons.alpha(colour, j.flying() ? 0.9F : 0.5F));
            MapIcons.draw(g, top[0], s[0], s[1], sz, yaw + 180.0F, -1);
            Component info = j.flying()
                ? Component.translatable("gui.irondrone.map.jet.flying", new Object[]{Math.round(j.height()), Math.round(j.speed() * 72.0F)})
                : Component.translatable("gui.irondrone.map.jet.ground");
            Component kind = (Component)(live != null
                ? live.getType().getDescription()
                : Component.translatable(
                    j.kind() == 2
                        ? "entity.irondrone.tu95ms"
                        : (
                            j.kind() == 3
                                ? "entity.irondrone.mig29"
                                : (j.kind() == 4 ? "entity.irondrone.f16" : (j.kind() == 1 ? "entity.irondrone.su25" : "entity.irondrone.su24m"))
                        )
                ));
            Component name = (Component)(j.missiles() > 0 ? Component.translatable("gui.irondrone.map.jet.name_armed", new Object[]{kind, j.missiles()}) : kind);
            tag.draw(s, size / 2.0F, name, info, colour);
        }
    }

    public static Vec3 chase(Vec3 placed, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Su24mEntity jet = aboard();
        if (jet != null && mc.player != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            Vec3 nose = Vec3.directionFromRotation(Mth.lerp(partialTick, jet.xRotO, jet.getXRot()), Mth.rotLerp(partialTick, jet.yRotO, jet.getYRot()));
            Vec3 middle = jet.getPosition(partialTick).add(0.0, jet.airframe().centerY(), 0.0).add(nose.scale(-2.0));
            Vec3 look = mc.player.getViewVector(partialTick);
            Vec3 at = middle.subtract(look.scale(chaseDistance * jet.chaseScale())).add(0.0, 2.5, 0.0);
            BlockPos column = BlockPos.containing(at);
            if (mc.level != null && mc.level.hasChunkAt(column)) {
                double ground = mc.level.getHeight(Types.MOTION_BLOCKING, column.getX(), column.getZ()) + 1.5;
                if (at.y < ground) {
                    at = new Vec3(at.x, ground, at.z);
                }
            }

            return at;
        } else {
            return placed;
        }
    }

    public static void accept(F16RadarPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        blips = payload.blips();
        blipsAt = mc.level == null ? 0L : mc.level.getGameTime();
    }

    private static int incoming(Minecraft mc, Su24mEntity jet) {
        threats.clear();

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof StrelaMissileEntity m && m.isAlive() && m.targetId() == jet.getId()) {
                threats.add(m);
            }
        }

        return threats.isEmpty() ? 0 : (threats.get(0).heatSeeking() ? 1 : 2);
    }

    private static double nearestThreat(Su24mEntity jet) {
        double nearest = Double.MAX_VALUE;

        for (StrelaMissileEntity m : threats) {
            nearest = Math.min(nearest, m.position().distanceTo(jet.position()));
        }

        return nearest;
    }

    private static int beepGap(Su24mEntity jet) {
        double nearest = nearestThreat(jet);
        if (jet instanceof F16Entity) {
            return nearest < 300.0 ? 17 : 24;
        } else {
            return Mth.clamp((int)(nearest / 120.0), 2, 9);
        }
    }

    private static void threatArrows(VertexConsumer vc, Matrix4f m, float s, Su24mEntity jet, float viewYaw, int w, int h, int cx, int cy, List<float[]> labels) {
        float r = Math.min(w, h) * 0.3F;
        float blink = Anim.pulse(3.0F, 0.5F);

        for (StrelaMissileEntity missile : threats) {
            Vec3 rel = missile.position().subtract(jet.position());
            float to = (float)(Mth.atan2(-rel.x, rel.z) * 180.0F / (float)Math.PI);
            float d = Mth.wrapDegrees(to - viewYaw) * (float) (Math.PI / 180.0);
            float ux = Mth.sin(d);
            float uy = -Mth.cos(d);
            float x = cx + ux * r;
            float y = cy + uy * r;
            arrow(vc, m, s, x, y, ux, uy, Ui.alpha(-1, blink));
            labels.add(new float[]{x - ux * 10.0F, y - uy * 10.0F - 3.0F, (float)rel.length()});
        }
    }

    @Nullable
    static Su24mEntity aboard() {
        Player player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof Su24mEntity jet && !jet.isWreck() ? jet : null;
    }

    @Nullable
    static Su24mEntity piloted() {
        Su24mEntity jet = aboard();
        return jet != null && jet.pilot() == Minecraft.getInstance().player ? jet : null;
    }

    static void clear() {
        if (before != null) {
            Minecraft.getInstance().options.setCameraType(before);
            before = null;
        }

        flown = null;
        dimension = null;
        guidedSpot = null;
        airTarget = null;
        incoming = 0;
        threats.clear();
        blips = List.of();
        mapJets = List.of();
        clearTargets();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            if (mc.level.dimension() != dimension) {
                dimension = mc.level.dimension();
                clearTargets();
                guidedSpot = null;
                airTarget = null;
            }

            Su24mEntity jet = aboard();
            if (jet != flown) {
                if (jet != null && flown == null) {
                    before = mc.options.getCameraType();
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                } else if (jet == null && before != null) {
                    mc.options.setCameraType(before);
                    before = null;
                }

                flown = jet;
            }

            incoming = jet == null ? 0 : incoming(mc, jet);
            if (incoming > 0 && mc.level.getGameTime() - beepAt >= beepGap(jet)) {
                beepAt = mc.level.getGameTime();
                if (jet instanceof F16Entity) {
                    JetVoice.tone(mc, nearestThreat(jet) < 300.0 ? "close_tone" : "launch_tone");
                } else {
                    mc.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), 0.8F, incoming == 1 ? 1.9F : 1.3F);
                }
            }

            Su24mEntity piloted = piloted();
            boolean gearKey = SkynexPc.KEY.isDown();
            if (piloted != null && mc.screen == null) {
                if (gearKey && !gearKeyDown) {
                    if (!piloted.gearCommand) {
                        piloted.gearCommand = true;
                    } else if (piloted.airborne) {
                        piloted.gearCommand = false;
                    } else {
                        mc.player.displayClientMessage(Component.translatable("message.irondrone.jet.gear_ground"), true);
                    }
                }

                if (piloted instanceof Su25Entity armed) {
                    Su25Entity.Weapon[] all = armed.weapons();

                    while (WEAPON.consumeClick()) {
                        for (int k = 1; k <= all.length; k++) {
                            int next = (armed.weapon + k) % all.length;
                            if (all[next] == Su25Entity.Weapon.GUN || armed.ammo(all[next]) > 0) {
                                armed.weapon = next;
                                break;
                            }
                        }
                    }

                    Su25Entity.Weapon now = armed.picked();
                    armed.triggerKey = !now.guided() && mc.options.keyAttack.isDown();
                    guidedSpot = now == Su25Entity.Weapon.MISSILES && armed.flying() ? sighted(mc) : null;
                    airTarget = now.air() && armed.flying() ? Su25Entity.airTarget(armed, now, mc.player.getViewVector(1.0F), aloft(mc)) : null;
                }
            } else if (piloted instanceof Su25Entity armed) {
                armed.triggerKey = false;
            }

            if (piloted != null && !mc.isPaused()) {
                PacketDistributor.sendToServer(JetControlPayload.of(piloted), new CustomPacketPayload[0]);
            }

            gearKeyDown = gearKey;
            JetVoice.tick(mc, jet);
        } else {
            clear();
        }
    }

    public static void jetTick(Su24mEntity jet) {
        JetSound.keepPlaying(jet);
        if (!jet.isWreck()) {
            CockpitState.tick(jet);
            Su24mEntity.Airframe af = jet.airframe();
            double back = af.exhaustBack();
            double lift = af.exhaustUp();
            if (jet.doomed()) {
                SmokeTrails.feed(jet, SmokeTrails.Style.WRECK, 0, lift, back * 0.6, -af.exhaustSide(), 2.6, 1.0, 1.4);
            } else if (jet.afterburner() && jet.engineRunning()) {
                for (int i = 0; i < 2; i++) {
                    SmokeTrails.feed(jet, SmokeTrails.Style.JET, i, lift, back, i == 0 ? -af.exhaustSide() : af.exhaustSide(), 1.6, 1.0, 0.0);
                }
            }
        }
    }

    private static void fire(Su24mEntity jet) {
        Player player = Minecraft.getInstance().player;
        if (player != null && jet.missiles() != 0 && jet.flying()) {
            BlockPos t = targets[0];
            if (t == null) {
                player.displayClientMessage(
                    Component.translatable("message.irondrone.jet.no_target", new Object[]{SeatKeys.row(Boarding.KEY, Component.empty()).key()}), true
                );
            } else if (Math.hypot(t.getX() + 0.5 - jet.getX(), t.getZ() + 0.5 - jet.getZ()) < 400.0) {
                player.displayClientMessage(Component.translatable("message.irondrone.jet.too_close", new Object[]{400}), true);
            } else {
                PacketDistributor.sendToServer(new JetFirePayload(jet.getId(), t.getX() + 0.5, Double.NaN, t.getZ() + 0.5), new CustomPacketPayload[0]);
                System.arraycopy(targets, 1, targets, 0, 7);
                targets[7] = null;
            }
        }
    }

    private static List<Entity> aloft(Minecraft mc) {
        List<Entity> all = new ArrayList<>(FarDrones.aloft());

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof GuidedMunition || e instanceof Su24mEntity) {
                all.add(e);
            }
        }

        return all;
    }

    @Nullable
    private static Vec3 sighted(Minecraft mc) {
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        Vec3 to = eye.add(mc.player.getViewVector(1.0F).scale(760.0));
        HitResult hit = mc.level.clip(new ClipContext(eye, to, Block.COLLIDER, Fluid.ANY, mc.player));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? hit.getLocation() : null;
    }

    private static void fireGuided(Su25Entity jet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && jet.flying() && jet.ammo(Su25Entity.Weapon.MISSILES) != 0) {
            Vec3 spot = sighted(mc);
            if (spot == null) {
                mc.player.displayClientMessage(Component.translatable("message.irondrone.jet.no_spot"), true);
            } else {
                PacketDistributor.sendToServer(new JetFirePayload(jet.getId(), spot.x, spot.y, spot.z), new CustomPacketPayload[0]);
            }
        }
    }

    private static void fireAir(Su25Entity jet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && jet.flying() && jet.ammo(jet.picked()) != 0) {
            PacketDistributor.sendToServer(new JetFirePayload(jet.getId(), jet.getX(), jet.getY(), jet.getZ()), new CustomPacketPayload[0]);
        }
    }

    static boolean launchReady(Su24mEntity jet) {
        if (!jet.flying()) {
            return false;
        } else if (jet instanceof Su25Entity armed) {
            Su25Entity.Weapon wp = armed.picked();
            if (armed.ammo(wp) == 0) {
                return false;
            } else if (wp == Su25Entity.Weapon.MISSILES) {
                double far = guidedSpot == null ? -1.0 : guidedSpot.distanceTo(jet.position());
                return far >= 60.0 && far <= 700.0;
            } else {
                return wp.air() && airTarget != null && airTarget.isAlive();
            }
        } else {
            BlockPos next = targets[0];
            return jet.missiles() > 0 && next != null && Math.hypot(next.getX() + 0.5 - jet.getX(), next.getZ() + 0.5 - jet.getZ()) >= 400.0;
        }
    }

    @Nullable
    public static BlockPos target(int i) {
        return targets[i];
    }

    public static void setTarget(int i, @Nullable BlockPos pos) {
        targets[i] = pos == null ? null : pos.immutable();
    }

    public static void clearTargets() {
        Arrays.fill(targets, null);
    }

    private static void hud(GuiGraphics g, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Su24mEntity jet = aboard();
        if (jet != null && !mc.options.hideGui && mc.player != null && mc.level != null) {
            Font font = mc.font;
            boolean pilot = jet.pilot() == mc.player;
            int w = g.guiWidth();
            int h = g.guiHeight();
            int cx = w / 2;
            int cy = h / 2;
            double speed = jet.seenSpeed * 20.0 * 3.6;
            double height = jet.heightOverGround();
            double climb = (jet.getY() - jet.yo) * 20.0;
            float throttle = jet.throttleShown();
            float fov = ((Integer)mc.options.fov().get()).intValue();
            float perDegree = h / 2.0F / (fov / 2.0F);
            float viewYaw = mc.player.getViewYRot(partialTick);
            float viewPitch = mc.player.getViewXRot(partialTick);
            float focal = h / 2.0F / (float)Math.tan(Math.toRadians(fov / 2.0F));
            float[] nose = onScreen(
                Vec3.directionFromRotation(Mth.lerp(partialTick, jet.xRotO, jet.getXRot()), Mth.rotLerp(partialTick, jet.yRotO, jet.getYRot())),
                viewYaw,
                viewPitch,
                focal,
                cx,
                cy
            );
            Vec3 path = jet.flightPath();
            float[] onPath = jet.flying() && path.lengthSqr() > 1.0E-4 ? onScreen(path.normalize(), viewYaw, viewPitch, focal, cx, cy) : null;
            BlockPos next = targets[0];
            long range = next == null ? 0L : Math.round(Math.hypot(next.getX() + 0.5 - jet.getX(), next.getZ() + 0.5 - jet.getZ()));
            boolean tooNear = next != null && range < 400.0;
            float[] target = pilot && jet.missiles() > 0 && next != null ? targetAt(mc, jet, next, perDegree, cx, cy, partialTick) : null;
            int targetColour = tooNear ? -1 : -1;
            Su25Entity armed = pilot && jet instanceof Su25Entity a && jet.flying() ? a : null;
            Entity locked = armed != null && armed.picked().air() && airTarget != null && airTarget.isAlive() ? airTarget : null;
            boolean radar = armed instanceof F16Entity || armed instanceof Mig29Entity;
            float[] lockedAt = null;
            float s = GuiGeometry.begin(g);
            VertexConsumer vc = GuiGeometry.buffer(g);
            Matrix4f m = g.pose().last().pose();
            if (pilot) {
                for (int pass = 0; pass < 2; pass++) {
                    GuiGeometry.ring(vc, m, cx * s, cy * s, 5.5F * s, (pass == 0 ? 1.25F : 0.45F) * s, pass == 0 ? GuiGeometry.rgb(0, 90) : -1);
                }
            }

            if (nose != null) {
                waterline(vc, m, s, nose[0], nose[1]);
            }

            if (onPath != null) {
                pathMarker(vc, m, s, onPath[0], onPath[1]);
            }

            if (target != null) {
                gate(vc, m, s, target[0], target[1], targetColour);
            }

            if (armed != null) {
                Su25Entity.Weapon wp = armed.picked();
                Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
                Vec3 noseDir = Vec3.directionFromRotation(jet.getXRot(), jet.getYRot());
                float[] mark = null;
                if (wp == Su25Entity.Weapon.ROCKETS && path.lengthSqr() > 1.0E-4) {
                    mark = onScreen(path.add(noseDir.scale(1.2)).normalize(), viewYaw, viewPitch, focal, cx, cy);
                } else if (wp.bomb() && path.lengthSqr() > 1.0E-4) {
                    Vec3 fall = JetOrdnanceEntity.fall(mc.level, jet.position().add(0.0, 1.5, 0.0), path.add(0.0, -0.05, 0.0));
                    mark = fall == null ? null : onScreen(fall.subtract(eye).normalize(), viewYaw, viewPitch, focal, cx, cy);
                } else if (wp == Su25Entity.Weapon.GUN) {
                    mark = nose;
                } else if (locked != null) {
                    Vec3 seen = locked.getPosition(partialTick).add(0.0, locked.getBbHeight() / 2.0F, 0.0).subtract(eye);
                    lockedAt = seen.lengthSqr() < 1.0E-4 ? null : onScreen(seen.normalize(), viewYaw, viewPitch, focal, cx, cy);
                    if (lockedAt != null) {
                        gate(vc, m, s, lockedAt[0], lockedAt[1], -1);
                    }
                }

                if (mark != null) {
                    int colour = armed.ammo(wp) > 0 ? -1 : -10921639;

                    for (int pass = 0; pass < 2; pass++) {
                        GuiGeometry.ring(vc, m, mark[0] * s, mark[1] * s, 3.5F * s, (pass == 0 ? 1.3F : 0.5F) * s, pass == 0 ? GuiGeometry.rgb(0, 110) : colour);
                    }

                    GuiGeometry.line(vc, m, (mark[0] - 0.6F) * s, mark[1] * s, (mark[0] + 0.6F) * s, mark[1] * s, 1.2F * s, colour, colour);
                }
            }

            List<float[]> threatLabels = new ArrayList<>();
            threatArrows(vc, m, s, jet, viewYaw, w, h, cx, cy, threatLabels);
            GuiGeometry.end(g);
            if (radar) {
                blipDots(g, mc, mc.gameRenderer.getMainCamera().getPosition(), viewYaw, viewPitch, focal, cx, cy, w, h, partialTick, locked);
            }

            if (target != null) {
                g.drawString(font, "1", Math.round(target[0]) + 9, Math.round(target[1]) - 4, targetColour, true);
            }

            if (lockedAt != null) {
                small(
                    g,
                    font,
                    Component.translatable("hud.irondrone.jet.blip", new Object[]{Math.round(locked.distanceTo(jet))}),
                    lockedAt[0] + 10.0F,
                    lockedAt[1] - 3.0F,
                    -1,
                    0.0F
                );
            }

            for (float[] l : threatLabels) {
                small(g, font, Component.translatable("hud.irondrone.jet.threat", new Object[]{Math.round(l[2])}), l[0], l[1], -1, 0.5F);
            }

            float heading = Mth.positiveModulo(Mth.rotLerp(partialTick, jet.yRotO, jet.getYRot()) + 180.0F, 360.0F);
            boolean slow = jet.flying() && (jet.seenSpeed < jet.airframe().vStall() || pilot && jet.stalled);
            boolean low = jet.flying() && height < 40.0 && climb < -8.0;
            Su25Entity stores = pilot && jet instanceof Su25Entity ax ? ax : null;
            if (stores != null) {
                int wy = cy + 26;
                Su25Entity.Weapon picked = stores.picked();
                if (picked != lastPicked) {
                    if (lastPicked != null) {
                        pickedBefore = lastPicked;
                        Anim.mark("jet.switch");
                    }

                    lastPicked = picked;
                }

                Su25Entity.Weapon[] all = stores.weapons();
                float age = Anim.since("jet.switch");
                float open = lastPicked == null || pickedBefore == null
                    ? 0.0F
                    : (age < 0.18F ? Anim.out(age / 0.18F) : (age < 1.5F ? 1.0F : Math.max(0.0F, 1.0F - Anim.out((age - 1.5F) / 0.35F))));
                if (open > 0.01F) {
                    float[] widths = new float[all.length];
                    float[] centres = new float[all.length];
                    float total = 12 * (all.length - 1);

                    for (int i = 0; i < all.length; i++) {
                        widths[i] = font.width(storeName(stores, all[i])) * 0.75F;
                        total += widths[i];
                    }

                    float x = cx + 0.5F - total / 2.0F;
                    int sel = 0;
                    int from = -1;

                    for (int i = 0; i < all.length; i++) {
                        centres[i] = x + widths[i] / 2.0F;
                        x += widths[i] + 12.0F;
                        sel = all[i] == picked ? i : sel;
                        from = all[i] == pickedBefore ? i : from;
                    }

                    for (int i = 0; i < all.length; i++) {
                        small(
                            g,
                            font,
                            storeName(stores, all[i]),
                            centres[i],
                            wy + (1.0F - open) * 3.0F,
                            i == sel ? -1 : (stores.ammo(all[i]) > 0 ? -6381922 : -10921639),
                            0.5F,
                            open * (i == sel ? 1.0F : 0.9F)
                        );
                    }

                    float p = Anim.out(age / 0.25F);
                    float ux = from < 0 ? centres[sel] : Mth.lerp(p, centres[from], centres[sel]);
                    float uw = from < 0 ? widths[sel] : Mth.lerp(p, widths[from], widths[sel]);
                    float u = GuiGeometry.begin(g);
                    VertexConsumer under = GuiGeometry.buffer(g);
                    Matrix4f um = g.pose().last().pose();

                    for (int pass = 0; pass < 2; pass++) {
                        GuiGeometry.stroke(under, um, u, pass == 0, ux - uw / 2.0F, wy + 7.5F, ux + uw / 2.0F, wy + 7.5F, 0.5F, Ui.alpha(-1, open));
                    }

                    GuiGeometry.end(g);
                }
            }

            String[] warning = jet.doomed()
                ? Picto.FIRE
                : (incoming == 1 ? Picto.MISSILE : (incoming == 2 ? Picto.RADAR_MISSILE : (low ? Picto.PULL_UP : (slow ? Picto.STALL : null))));
            if (warning != null) {
                lastWarning = warning;
            }

            float warned = Anim.toward("jet.warning", warning != null ? 1.0F : 0.0F, 12.0F);
            boolean rotate = warning == null && pilot && !jet.flying() && jet.speed >= jet.airframe().vRotate() && mc.player.getXRot() > -4.0F;
            if (warned > 0.02F && lastWarning != null) {
                boolean urgent = lastWarning == Picto.FIRE || lastWarning == Picto.MISSILE || lastWarning == Picto.RADAR_MISSILE;
                int top = Math.round(cy - 45 - (1.0F - warned) * 6.0F);
                Picto.draw(g, lastWarning, cx - Picto.width(lastWarning) / 2, top, Ui.alpha(-1, warned * (urgent ? Anim.pulse(1.8F, 0.45F) : 1.0F)));
            } else if (rotate) {
                int axx = Ui.alpha(-1, Anim.pulse(1.5F, 0.55F));
                int rx = cx - (Picto.width(Picto.MOUSE_0) + 3 + Picto.width(Picto.UP)) / 2;
                Picto.draw(g, Picto.MOUSE_0, rx, cy - 45, axx);
                Picto.draw(g, Picto.UP, rx + Picto.width(Picto.MOUSE_0) + 3, cy - 44, axx);
            }

            float warm = Anim.pulse(2.5F, 0.35F);
            if (lastThrottle >= 0.0F && Math.abs(throttle - lastThrottle) > 0.004F) {
                Anim.mark("jet.throttle");
            }

            lastThrottle = throttle;
            boolean touched = Anim.since("jet.throttle") < 1.1F;
            float moving = Anim.toward("jet.thrust.label", touched ? 1.0F : 0.0F, touched ? 20.0F : 6.0F);
            float gas = Anim.toward("jet.thrust.value", throttle, 28.0F);
            float kmhA = Mth.clamp(1.0F - moving * 2.0F, 0.0F, 1.0F);
            float gasA = Mth.clamp(moving * 2.0F - 1.0F, 0.0F, 1.0F);
            int white = -328966;
            int grey = -5526613;
            SightPlate.start();
            SightPlate.words(Component.translatable("hud.irondrone.jet.band_speed").getString(), grey, false);
            SightPlate.gap(4.0F);
            SightPlate.slot(Long.toString(Math.round(speed)), "0000", slow ? TabletSkin.alpha(white, warm) : white, true, 1.0F);
            SightPlate.gap(4.0F);
            String perHour = Component.translatable("hud.irondrone.jet.kmh").getString();
            String thrustNow = Component.translatable(
                    jet.afterburner() ? "hud.irondrone.jet.thrust_ab" : "hud.irondrone.jet.thrust", new Object[]{Math.round(gas * 100.0F)}
                )
                .getString();
            String loadNow = jet.stalled ? "О± " + Math.round(jet.attack) + "В°" : String.format(Locale.ROOT, "%.1fG", jet.load);
            float loadA = pilot ? Anim.toward("jet.load", !jet.flying() || !jet.stalled && !(jet.load >= 1.9F) ? 0.0F : 1.0F) * kmhA : 0.0F;
            int loadInk = !jet.stalled && !(jet.load > 5.5) ? grey : white;
            int loadAt = SightPlate.wide(perHour, false) + 6;
            int unitWide = Math.max(
                pilot ? loadAt + SightPlate.wide("-0.0G", false) : SightPlate.wide(perHour, false),
                Math.max(
                    SightPlate.wide(Component.translatable("hud.irondrone.jet.thrust", new Object[]{100}).getString(), false),
                    SightPlate.wide(Component.translatable("hud.irondrone.jet.thrust_ab", new Object[]{100}).getString(), false)
                )
            );
            SightPlate.piece(unitWide, (pg, pieceX, pieceY) -> {
                TabletSkin.text(pg, perHour, pieceX, pieceY + 2.0F * (1.0F - kmhA), 13.0F, TabletSkin.alpha(grey, kmhA), 0.0F, 900.0F, false);
                TabletSkin.text(pg, loadNow, pieceX + loadAt, pieceY + 2.0F * (1.0F - kmhA), 13.0F, TabletSkin.alpha(loadInk, loadA), 0.0F, 900.0F, false);
                TabletSkin.text(pg, thrustNow, pieceX, pieceY + 2.0F * (1.0F - gasA), 13.0F, TabletSkin.alpha(white, gasA), 0.0F, 900.0F, false);
            });
            SightPlate.gap(10.0F);
            SightPlate.words(Component.translatable("hud.irondrone.jet.band_height").getString(), grey, false);
            SightPlate.gap(4.0F);
            SightPlate.slot(Long.toString(Math.round(height)), "0000", low ? TabletSkin.alpha(white, warm) : white, true, 1.0F);
            SightPlate.gap(4.0F);
            SightPlate.words(Component.translatable("hud.irondrone.jet.m").getString(), grey, false);
            SightPlate.gap(4.0F);
            SightPlate.slot(String.format(Locale.ROOT, "%+d", Math.round(climb)), "+000", climb < -15.0 ? white : grey, false, 0.0F);
            SightPlate.gap(10.0F);
            SightPlate.words(Component.translatable("hud.irondrone.jet.band_heading").getString(), grey, false);
            SightPlate.gap(4.0F);
            SightPlate.slot(String.format(Locale.ROOT, "%03dВ°", Math.round(heading) % 360), "000В°", white, true, 0.0F);
            if (stores != null) {
                Su25Entity.Weapon storeNow = stores.picked();
                int storeLeft = stores.ammo(storeNow);
                SightPlate.split();
                if (storeNow == Su25Entity.Weapon.GUN) {
                    SightPlate.picture("ammo", storeLeft > 0);
                } else {
                    SightPlate.rocket(storeLeft > 0);
                }

                SightPlate.words(storeName(stores, storeNow).getString(), -2171170, false);
                SightPlate.gap(5.0F);
                SightPlate.slot(Integer.toString(storeLeft), "00", storeLeft > 0 ? white : -9671572, true, 0.0F);
            } else if (pilot) {
                int pylons = Math.max(1, jet.stores() == null ? 1 : jet.stores().pylons());
                int hung = jet.missiles();
                SightPlate.split();
                SightPlate.rocket(hung > 0);
                SightPlate.count(hung, pylons);
                if (pylons <= 12) {
                    SightPlate.gap(8.0F);
                    SightPlate.pips(pylons, hung, -1.0F);
                }
            }

            if (pilot) {
                SightPlate.split();
                SightPlate.words(Component.translatable("hud.irondrone.jet.band_flares").getString(), grey, false);
                SightPlate.gap(4.0F);
                SightPlate.slot(Integer.toString(jet.flares()), "00", jet.flares() > 0 ? white : -9671572, true, 0.0F);
                SightPlate.gap(10.0F);
                SightPlate.words(Component.translatable("hud.irondrone.jet.band_chaff").getString(), grey, false);
                SightPlate.gap(4.0F);
                SightPlate.slot(Integer.toString(jet.chaff()), "00", jet.chaff() > 0 ? white : -9671572, true, 0.0F);
            }

            Component status = null;
            int statusColour = -1;
            if (stores != null && stores.picked() == Su25Entity.Weapon.MISSILES && jet.flying()) {
                double far = guidedSpot == null ? -1.0 : guidedSpot.distanceTo(jet.position());
                status = far < 0.0
                    ? Component.translatable("hud.irondrone.su25.no_spot")
                    : Component.translatable("hud.irondrone.jet.target", new Object[]{Math.round(far)});
                statusColour = far >= 60.0 && far <= 700.0 ? -1 : -1;
            } else if (stores == null && pilot) {
                status = jet.missiles() == 0
                    ? Component.translatable("hud.irondrone.jet.no_weapon")
                    : (
                        next == null
                            ? Component.translatable("hud.irondrone.jet.no_target")
                            : Component.translatable("hud.irondrone.jet.target_planned", new Object[]{1, range})
                    );
                statusColour = jet.missiles() != 0 && next != null ? targetColour : -6381922;
            }

            Component tapeWords = status;
            int tapeInk = statusColour;
            SightPlate.above(radar || tapeWords != null, (tg, tapeMid, tapeBase) -> {
                if (radar) {
                    tapeBlips(tg, font, mc, jet, viewYaw, locked, partialTick, tapeMid, tapeBase);
                }

                if (tapeWords != null) {
                    CornerSight.text(tg, font, tapeWords, tapeMid, tapeBase + 10, tapeInk, 0.5F);
                }
            });
            SightPlate.draw(g, mc, partialTick);
            keys(g, font, jet, pilot, height, climb);
        }
    }

    @Nullable
    private static float[] onScreen(Vec3 dir, float viewYaw, float viewPitch, float focal, int cx, int cy) {
        Vec3 ahead = Vec3.directionFromRotation(viewPitch, viewYaw);
        float yaw = viewYaw * (float) (Math.PI / 180.0);
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        Vec3 up = right.cross(ahead);
        double depth = dir.dot(ahead);
        return depth < 0.2 ? null : new float[]{cx + (float)(dir.dot(right) / depth) * focal, cy - (float)(dir.dot(up) / depth) * focal};
    }

    private static void blipDots(
        GuiGraphics g,
        Minecraft mc,
        Vec3 eye,
        float viewYaw,
        float viewPitch,
        float focal,
        int cx,
        int cy,
        int w,
        int h,
        float partialTick,
        @Nullable Entity locked
    ) {
        if (blipsFresh(mc)) {
            long age = mc.level.getGameTime() - blipsAt;
            int colour = Ui.alpha(-1, 0.9F);

            for (F16RadarPayload.Blip b : blips) {
                if (locked == null || b.id() != FarDrones.serverId(locked)) {
                    Vec3 seen = blipAt(mc, b, age, partialTick).subtract(eye);
                    float[] on = seen.lengthSqr() < 1.0E-4 ? null : onScreen(seen.normalize(), viewYaw, viewPitch, focal, cx, cy);
                    if (on != null
                        && !(on[0] < 12.0F)
                        && !(on[0] > w - 12)
                        && !(on[1] < 12.0F)
                        && !(on[1] > h - 12)
                        && (!(on[1] > SightPlate.top() - 4) || !(on[0] > SightPlate.left() - 4) || !(on[0] < SightPlate.right() + 4))) {
                        int x = Math.round(on[0]);
                        int y = Math.round(on[1]);
                        if (b.jet()) {
                            CornerSight.pixels(g, colour, x - 2, y - 2, 5, 1, x - 2, y + 2, 5, 1, x - 2, y - 1, 1, 3, x + 2, y - 1, 1, 3);
                        } else {
                            CornerSight.pixels(g, colour, x - 1, y - 1, 3, 3);
                        }
                    }
                }
            }
        }
    }

    private static void tapeBlips(
        GuiGraphics g, Font font, Minecraft mc, Su24mEntity jet, float viewYaw, @Nullable Entity locked, float partialTick, float mid, int base
    ) {
        if (blipsFresh(mc)) {
            long age = mc.level.getGameTime() - blipsAt;
            Vec3 own = jet.getPosition(partialTick);
            int half = 100;
            float k = half / 50.0F;
            int[] off = new int[2];

            for (F16RadarPayload.Blip b : blips) {
                Vec3 at = blipAt(mc, b, age, partialTick);
                float yaw = (float)(Mth.atan2(-(at.x - own.x), at.z - own.z) * 180.0F / (float)Math.PI);
                float rel = Mth.wrapDegrees(yaw - viewYaw);
                if (Math.abs(rel) > 50.0F) {
                    off[rel > 0.0F ? 1 : 0]++;
                } else {
                    boolean main = locked != null && b.id() == FarDrones.serverId(locked);
                    float x = mid + rel * k;
                    float r = main ? 3.0F : 2.4F;
                    int rows = Math.round(r * 1.6F);
                    int[] tri = new int[rows * 4];

                    for (int j = 0; j < rows; j++) {
                        int tw = Math.max(1, Math.round(2.0F * r * (1.0F - (float)j / rows)));
                        tri[j * 4] = Math.round(x - tw / 2.0F);
                        tri[j * 4 + 1] = base + 3 + j;
                        tri[j * 4 + 2] = tw;
                        tri[j * 4 + 3] = 1;
                    }

                    CornerSight.pixels(g, main ? -1 : Ui.alpha(-1, 0.8F), tri);
                    if (main) {
                        Component d = Component.literal(Long.toString(Math.round(at.distanceTo(own))));
                        int dw = font.width(d);
                        CornerSight.text(g, font, d, x, base + 10, -1, 0.5F);
                        g.fill(Math.round(x - dw / 2.0F), base + 19, Math.round(x - dw / 2.0F) + dw, base + 20, Ui.alpha(-1, 0.85F));
                    }
                }
            }

            for (int side = 0; side < 2; side++) {
                if (off[side] > 0) {
                    int dir = side == 1 ? 1 : -1;
                    int x = Math.round(mid + dir * (half + 6));
                    int[] arrow = new int[16];

                    for (int i = 0; i < 4; i++) {
                        arrow[i * 4] = x + dir * i;
                        arrow[i * 4 + 1] = base - (3 - i);
                        arrow[i * 4 + 2] = 1;
                        arrow[i * 4 + 3] = 2 * (3 - i) + 1;
                    }

                    CornerSight.pixels(g, -1, arrow);
                    CornerSight.text(g, font, Component.literal(Integer.toString(off[side])), x + dir, base + 6, -6381922, 0.5F);
                }
            }
        }
    }

    private static boolean blipsFresh(Minecraft mc) {
        return !blips.isEmpty() && mc.level.getGameTime() - blipsAt <= 12L;
    }

    static List<float[]> scope(Su24mEntity jet, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (jet == aboard() && blipsFresh(mc)) {
            List<float[]> out = new ArrayList<>();
            long age = mc.level.getGameTime() - blipsAt;
            float yaw = Mth.rotLerp(partialTick, jet.yRotO, jet.getYRot());

            for (F16RadarPayload.Blip b : blips) {
                Vec3 to = blipAt(mc, b, age, partialTick).subtract(jet.position());
                float off = Mth.wrapDegrees((float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI) - yaw);
                if (Math.abs(off) <= 60.0F) {
                    out.add(new float[]{off / 60.0F, (float)(to.length() / 1200.0), airTarget != null && b.id() == FarDrones.serverId(airTarget) ? 1.0F : 0.0F});
                }
            }

            return out;
        } else {
            return List.of();
        }
    }

    static List<float[]> coming(Su24mEntity jet) {
        if (jet == aboard() && !threats.isEmpty()) {
            List<float[]> out = new ArrayList<>();

            for (StrelaMissileEntity missile : threats) {
                Vec3 to = missile.position().subtract(jet.position());
                out.add(new float[]{Mth.wrapDegrees((float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI) - jet.getYRot()), (float)(to.length() / 800.0)});
            }

            return out;
        } else {
            return List.of();
        }
    }

    private static Vec3 blipAt(Minecraft mc, F16RadarPayload.Blip b, long age, float partialTick) {
        Entity e = mc.level.getEntity(b.id());
        return e != null && e.isAlive()
            ? e.getPosition(partialTick).add(0.0, e.getBbHeight() / 2.0F, 0.0)
            : new Vec3(b.x(), b.y(), b.z()).add(new Vec3(b.vx(), b.vy(), b.vz()).scale((float)age + partialTick));
    }

    private static float bearing(Vec3 dir, float viewYaw, float viewPitch) {
        Vec3 ahead = Vec3.directionFromRotation(viewPitch, viewYaw);
        float yaw = viewYaw * (float) (Math.PI / 180.0);
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        Vec3 up = right.cross(ahead);
        double x = dir.dot(right);
        double y = -dir.dot(up);
        return x * x + y * y < 1.0E-8 ? (float) (Math.PI / 2) : (float)Math.atan2(y, x);
    }

    private static void arrow(VertexConsumer vc, Matrix4f m, float s, float x, float y, float ux, float uy, int colour) {
        float tx = x + ux * 5.0F;
        float ty = y + uy * 5.0F;
        float bx = x - ux * 2.5F;
        float by = y - uy * 2.5F;
        float nx = -uy * 4.0F;
        float ny = ux * 4.0F;

        for (int pass = 0; pass < 2; pass++) {
            GuiGeometry.triangle(vc, m, s, pass == 0, tx, ty, bx + nx, by + ny, bx - nx, by - ny, colour);
        }
    }

    private static Component storeName(Su25Entity jet, Su25Entity.Weapon w) {
        String id = w == Su25Entity.Weapon.GUN && jet instanceof F16Entity ? "gun_f16" : w.name().toLowerCase(Locale.ROOT);
        return Component.translatable("hud.irondrone.jet.store." + id);
    }

    private static void small(GuiGraphics g, Font font, Component words, float x, float y, int colour, float anchor) {
        MinimalSight.small(g, font, words, x - font.width(words) * 0.75F * anchor, y, colour, 1.0F);
    }

    private static void small(GuiGraphics g, Font font, Component words, float x, float y, int colour, float anchor, float alpha) {
        if (!(alpha < 0.04F)) {
            MinimalSight.small(g, font, words, x - font.width(words) * 0.75F * anchor, y, Ui.alpha(colour, alpha), alpha);
        }
    }

    private static void waterline(VertexConsumer vc, Matrix4f m, float s, float x, float y) {
        float[] p = new float[]{-7.0F, 0.0F, -4.0F, 0.0F, -2.0F, 2.5F, 0.0F, 0.0F, 2.0F, 2.5F, 4.0F, 0.0F, 7.0F, 0.0F};

        for (int pass = 0; pass < 2; pass++) {
            int c = pass == 0 ? GuiGeometry.rgb(0, 90) : -1;

            for (int i = 0; i + 3 < p.length; i += 2) {
                GuiGeometry.line(vc, m, (x + p[i]) * s, (y + p[i + 1]) * s, (x + p[i + 2]) * s, (y + p[i + 3]) * s, (pass == 0 ? 1.25F : 0.45F) * s, c, c);
            }
        }
    }

    private static void pathMarker(VertexConsumer vc, Matrix4f m, float s, float x, float y) {
        for (int pass = 0; pass < 2; pass++) {
            int c = pass == 0 ? GuiGeometry.rgb(0, 90) : -1;
            float w = (pass == 0 ? 1.25F : 0.45F) * s;
            GuiGeometry.ring(vc, m, x * s, y * s, 3.2F * s, w, c);
            GuiGeometry.line(vc, m, (x - 3.2F) * s, y * s, (x - 8.5F) * s, y * s, w, c, c);
            GuiGeometry.line(vc, m, (x + 3.2F) * s, y * s, (x + 8.5F) * s, y * s, w, c, c);
            GuiGeometry.line(vc, m, x * s, (y - 3.2F) * s, x * s, (y - 6.5F) * s, w, c, c);
        }
    }

    private static void gate(VertexConsumer vc, Matrix4f m, float s, float x, float y, int colour) {
        for (int pass = 0; pass < 2; pass++) {
            int c = pass == 0 ? GuiGeometry.rgb(0, 110) : colour;
            float w = (pass == 0 ? 1.4F : 0.55F) * s;
            float over = pass == 0 ? 0.4F : 0.0F;

            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    float gx = x + sx * 6;
                    float gy = y + sy * 6;
                    GuiGeometry.line(vc, m, (gx + sx * over) * s, gy * s, (gx - sx * (2.6F + over)) * s, gy * s, w, c, c);
                    GuiGeometry.line(vc, m, gx * s, (gy + sy * over) * s, gx * s, (gy - sy * (2.6F + over)) * s, w, c, c);
                }
            }
        }
    }

    private static void keys(GuiGraphics g, Font font, Su24mEntity jet, boolean pilot, double height, double climb) {
        Minecraft mc = Minecraft.getInstance();
        if (SeatKeys.unfolded()) {
            List<SeatKeys.Row> rows = allKeys(mc, jet, pilot);
            rows.add(SeatKeys.row(SeatKeys.HINTS, key("hints_hide")));
            SeatKeys.over(g, rows, null, 1.0F, 0.0F);
        } else {
            List<JetClient.Hint> now = situation(mc, jet, pilot, height, climb);
            StringBuilder id = new StringBuilder();

            for (JetClient.Hint x : now) {
                id.append(x.key()).append(' ').append(x.what().getString()).append('|');
            }

            if (!id.toString().equals(hintsId)) {
                hintsBefore = hints;
                hints = now;
                hintsId = id.toString();
                Anim.mark("jet.hints");
            }

            float p = Anim.out(Anim.since("jet.hints") / 0.25F);
            if (p < 1.0F) {
                keyLine(g, hintsBefore, 1.0F - p, 3.0F * p);
            }

            keyLine(g, hints, p, -3.0F * (1.0F - p));
        }
    }

    private static void keyLine(GuiGraphics g, List<JetClient.Hint> list, float alpha, float lift) {
        if (!(alpha < 0.04F)) {
            List<SeatKeys.Row> rows = new ArrayList<>();
            int[] inks = new int[list.size() + 1];

            for (JetClient.Hint x : list) {
                inks[rows.size()] = x.colour() == -6381922 ? -5526613 : -328966;
                rows.add(new SeatKeys.Row(x.key(), x.what()));
            }

            inks[rows.size()] = -7434610;
            rows.add(SeatKeys.row(SeatKeys.HINTS, key("hints_all")));
            SeatKeys.over(g, rows, inks, alpha, lift);
        }
    }

    private static List<JetClient.Hint> situation(Minecraft mc, Su24mEntity jet, boolean pilot, double height, double climb) {
        List<JetClient.Hint> out = new ArrayList<>();
        if (jet.doomed()) {
            out.add(hint(mc.options.keyShift, key(jet.flying() ? "jet_jump" : "exit"), -1));
            return out;
        } else if (!pilot) {
            if (!jet.flying()) {
                out.add(hint(Boarding.KEY, key("menu"), -6381922));
            }

            return out;
        } else if (incoming > 0) {
            out.add(hint(mc.options.keyJump, key("jet_decoys"), -1));
            return out;
        } else {
            Su24mEntity.Airframe af = jet.airframe();
            if (!jet.flying()) {
                if (jet.speed >= af.vRotate() && mc.player.getXRot() > -4.0F) {
                    out.add(new JetClient.Hint(key("mouse").getString(), key("jet_liftoff"), -1));
                } else if (jet.speed < 0.05 && jet.throttleShown() < 0.02F) {
                    out.add(hint(mc.options.keyUp, key("jet_throttle"), -6381922));
                    out.add(hint(mc.options.keyDown, key("jet_reverse"), -6381922));
                    out.add(hint(Boarding.KEY, key("menu"), -6381922));
                } else {
                    out.add(
                        new JetClient.Hint(
                            Boarding.keyName(mc.options.keyUp).getString() + "/" + Boarding.keyName(mc.options.keyDown).getString(),
                            key("jet_throttle"),
                            -6381922
                        )
                    );
                    out.add(hint(mc.options.keyJump, key("jet_brakes"), -6381922));
                }

                return out;
            } else if (jet.gearDown() && height > 12.0) {
                out.add(hint(SkynexPc.KEY, key("jet_gear_up"), -6381922));
                return out;
            } else if (!jet.gearDown() && height < 40.0 && climb < 0.0 && jet.seenSpeed < af.vLand() * 1.5) {
                out.add(hint(SkynexPc.KEY, key("jet_gear_down"), -6381922));
                return out;
            } else if (jet instanceof Su25Entity armed) {
                Su25Entity.Weapon wp = armed.picked();
                if (armed.ammo(wp) == 0) {
                    for (Su25Entity.Weapon other : armed.weapons()) {
                        if (other != wp && armed.ammo(other) > 0) {
                            out.add(hint(WEAPON, key("jet_weapon"), -6381922));
                            break;
                        }
                    }

                    return out;
                } else {
                    double far = guidedSpot == null ? -1.0 : guidedSpot.distanceTo(jet.position());
                    boolean ready = wp == Su25Entity.Weapon.MISSILES
                        ? far >= 60.0 && far <= 700.0
                        : (wp.air() ? airTarget != null && airTarget.isAlive() : Anim.since("jet.switch") < 4.0F);
                    if (ready) {
                        out.add(hint(mc.options.keyAttack, key(wp.guided() ? "jet_launch" : (wp.bomb() ? "jet_drop" : "jet_fire")), -6381922));
                        out.add(hint(WEAPON, key("jet_weapon"), -6381922));
                    }

                    return out;
                }
            } else {
                BlockPos next = targets[0];
                if (jet.missiles() > 0 && next == null) {
                    out.add(hint(Boarding.KEY, key("jet_map"), -6381922));
                } else if (jet.missiles() > 0 && Math.hypot(next.getX() + 0.5 - jet.getX(), next.getZ() + 0.5 - jet.getZ()) >= 400.0) {
                    out.add(hint(mc.options.keyAttack, key("jet_launch"), -6381922));
                }

                return out;
            }
        }
    }

    private static List<SeatKeys.Row> allKeys(Minecraft mc, Su24mEntity jet, boolean pilot) {
        List<SeatKeys.Row> rows = new ArrayList<>();
        if (pilot) {
            rows.add(new SeatKeys.Row(key("mouse").getString(), key("jet_aim")));
            rows.add(
                new SeatKeys.Row(Boarding.keyName(mc.options.keyUp).getString() + "/" + Boarding.keyName(mc.options.keyDown).getString(), key("jet_throttle"))
            );
            if (jet.flying()) {
                rows.add(
                    new SeatKeys.Row(
                        Boarding.keyName(mc.options.keyLeft).getString() + "/" + Boarding.keyName(mc.options.keyRight).getString(), key("jet_roll")
                    )
                );
                rows.add(SeatKeys.row(SkynexPc.KEY, key(jet.gearDown() ? "jet_gear_up" : "jet_gear_down")));
                rows.add(
                    SeatKeys.row(mc.options.keyJump, Component.translatable("hud.irondrone.keys.jet_flares_chaff", new Object[]{jet.flares(), jet.chaff()}))
                );
                rows.add(SeatKeys.row(CHAFF, Component.translatable("hud.irondrone.keys.jet_chaff", new Object[]{jet.chaff()})));
                if (jet instanceof Su25Entity a) {
                    Su25Entity.Weapon w = a.picked();
                    rows.add(SeatKeys.row(WEAPON, key("jet_weapon")));
                    rows.add(SeatKeys.row(mc.options.keyAttack, key(w.guided() ? "jet_launch" : (w.bomb() ? "jet_drop" : "jet_fire"))));
                } else if (jet.missiles() > 0 && targets[0] != null) {
                    rows.add(SeatKeys.row(mc.options.keyAttack, key("jet_launch")));
                }
            } else {
                rows.add(SeatKeys.row(mc.options.keyJump, key("jet_brakes")));
            }
        }

        if (!mc.options.getCameraType().isFirstPerson()) {
            rows.add(new SeatKeys.Row(key("wheel_key").getString(), key("jet_camera")));
        }

        rows.add(SeatKeys.row(Boarding.KEY, key("menu")));
        if (!jet.flying() || jet.doomed()) {
            rows.add(SeatKeys.row(mc.options.keyShift, key(jet.flying() ? "jet_jump" : "exit")));
        }

        return rows;
    }

    private static JetClient.Hint hint(KeyMapping key, Component what, int colour) {
        return new JetClient.Hint(SeatKeys.row(key, what).key(), what, colour);
    }

    @Nullable
    private static float[] targetAt(Minecraft mc, Su24mEntity jet, BlockPos t, float perDegree, int cx, int cy, float partialTick) {
        double ground = mc.level.hasChunkAt(t) ? mc.level.getHeight(Types.MOTION_BLOCKING, t.getX(), t.getZ()) : jet.getY() - jet.heightOverGround();
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        Vec3 to = new Vec3(t.getX() + 0.5, ground, t.getZ() + 0.5).subtract(eye).normalize();
        float dy = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-to.x, to.z)) - mc.player.getViewYRot(partialTick));
        float dp = (float)(-Math.toDegrees(Math.asin(Mth.clamp(to.y, -1.0, 1.0)))) - mc.player.getViewXRot(partialTick);
        return !(Math.abs(dy) > 80.0F) && !(Math.abs(dp) > 80.0F) ? new float[]{cx + dy * perDegree, cy + dp * perDegree} : null;
    }

    private static Component key(String name) {
        return Component.translatable("hud.irondrone.keys." + name);
    }

    static boolean crew(Entity e) {
        return e.getVehicle() instanceof Su24mEntity;
    }

    private record Hint(String key, Component what, int colour) {
    }

    @FunctionalInterface
    public interface TagDrawer {
        void draw(float[] var1, float var2, Component var3, Component var4, int var5);
    }
}
