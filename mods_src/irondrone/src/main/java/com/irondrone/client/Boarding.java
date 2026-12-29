package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.DerivatsiyaEntity;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.TechnicalEntity;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

public final class Boarding {
    public static final KeyMapping KEY = new KeyMapping("key.irondrone.board", Type.KEYSYM, 70, "key.categories.irondrone");
    private static final double NEAR = 2.0;
    private static final double REACH = 6.0;
    private static final double DECK = 5.0;
    private static final long GLIDE_MS = 500L;
    private static boolean spent;
    private static boolean shiftUp;
    @Nullable
    private static Vec3 lastCamera;
    @Nullable
    private static Vec3 glideFrom;
    @Nullable
    private static Entity lastVehicle;
    private static long glideStart;

    private Boarding() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(KEY));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME, IronDrone.id("boarding_hint"), Boarding::hint));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (spent) {
                while (KEY.consumeClick()) {
                }

                swallowSwap(mc);
                spent = RadialMenu.held();
            }

            while (KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null && RadialMenu.offered(mc)) {
                    swallowSwap(mc);
                    if (RadialMenu.held() || !readable()) {
                        RadialMenu.open(mc);
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> {
            Entity me = event.getEntity();
            Entity in = me.getVehicle();
            boolean watching = Minecraft.getInstance().getCameraEntity() != me;
            if (in == null || watching) {
                shiftUp = false;
            } else if (!event.getInput().shiftKeyDown) {
                shiftUp = true;
            }

            boolean aloft = in instanceof Su24mEntity jet && jet.flying() && !jet.doomed() && !jet.isWreck() && !KEY.isUnbound();
            if (!watching && (aloft || !shiftUp && (in instanceof GroundVehicle || in instanceof Su24mEntity))) {
                event.getInput().shiftKeyDown = false;
            }
        });
    }

    static boolean readable() {
        return KEY.getKey().getType() != Type.SCANCODE;
    }

    static void spend() {
        spent = true;
    }

    private static void swallowSwap(Minecraft mc) {
        if (mc.options.keySwapOffhand.same(KEY)) {
            while (mc.options.keySwapOffhand.consumeClick()) {
            }
        }
    }

    static boolean boards(Entity vehicle) {
        return vehicle instanceof Su24mEntity
            || vehicle instanceof GepardEntity
            || vehicle instanceof Strela10Entity
            || vehicle instanceof DerivatsiyaEntity
            || vehicle instanceof SkynexEntity
            || vehicle instanceof HowitzerEntity
            || vehicle instanceof TechnicalEntity;
    }

    @Nullable
    static GroundVehicle near(Player player) {
        GroundVehicle looked = looked(player);
        if (looked != null) {
            return looked;
        } else {
            AABB reach = player.getBoundingBox().inflate(2.0);
            GroundVehicle best = null;
            double nearest = Double.MAX_VALUE;

            for (GroundVehicle v : player.level().getEntitiesOfClass(GroundVehicle.class, player.getBoundingBox().inflate(10.0))) {
                if (!v.isWreck()) {
                    boolean touching = v.getBoundingBox().intersects(reach);

                    for (PartEntity<?> part : v.getParts()) {
                        touching |= part.getBoundingBox().intersects(reach);
                    }

                    double d = player.distanceToSqr(v);
                    if (touching && d < nearest) {
                        nearest = d;
                        best = v;
                    }
                }
            }

            return best;
        }
    }

    @Nullable
    static Su24mEntity nearJet(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(6.0));
        AABB reach = player.getBoundingBox().inflate(2.0);
        Su24mEntity best = null;
        double nearest = Double.MAX_VALUE;

        for (Su24mEntity jet : player.level().getEntitiesOfClass(Su24mEntity.class, player.getBoundingBox().inflate(46.0))) {
            if (!jet.isWreck() && !jet.doomed()) {
                double at = hit(jet.getBoundingBox(), eye, end);
                boolean touching = jet.getBoundingBox().intersects(reach);

                for (PartEntity<?> part : jet.getParts()) {
                    at = Math.min(at, hit(part.getBoundingBox(), eye, end));
                    touching |= part.getBoundingBox().intersects(reach);
                }

                Vec3 seat = jet.toWorld(jet.airframe().hips()[0]);
                double sx = seat.x - player.getX();
                double sz = seat.z - player.getZ();
                touching |= sx * sx + sz * sz < 25.0 && Math.abs(seat.y - player.getY()) < 8.0;
                double score = at < Double.MAX_VALUE ? at : (touching ? 36.0 + player.distanceToSqr(jet) : Double.MAX_VALUE);
                if (score < nearest) {
                    nearest = score;
                    best = jet;
                }
            }
        }

        return best;
    }

    @Nullable
    static String jetSeat(Su24mEntity jet) {
        long aboard = jet.getPassengers().stream().filter(e -> e instanceof Player).count();
        return aboard == 0L ? "pilot" : (aboard == 1L && jet.airframe().seats() > 1 ? "navigator" : null);
    }

    private static void hint(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player me = mc.player;
        if (me != null && !mc.options.hideGui && mc.screen == null && !me.isPassenger()) {
            if (RadialMenu.offered(mc)) {
                RadialMenu.prompt(g, keyName(KEY).getString(), tr("menu").getString(), g.guiHeight() - 86, true);
            }
        }
    }

    @Nullable
    private static GroundVehicle looked(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(6.0));
        GroundVehicle best = null;
        double nearest = Double.MAX_VALUE;

        for (GroundVehicle v : player.level().getEntitiesOfClass(GroundVehicle.class, player.getBoundingBox().inflate(14.0))) {
            if (!v.isWreck()) {
                double at = hit(v.getBoundingBox(), eye, end);

                for (PartEntity<?> part : v.getParts()) {
                    at = Math.min(at, hit(part.getBoundingBox(), eye, end));
                }

                if (at < nearest) {
                    nearest = at;
                    best = v;
                }
            }
        }

        return best;
    }

    private static double hit(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) ? 0.0 : box.clip(from, to).map(p -> p.distanceToSqr(from)).orElse(Double.MAX_VALUE);
    }

    private static Component tr(String key) {
        return Component.translatable("hint.irondrone.board." + key);
    }

    static Component keyName(KeyMapping key) {
        String name = key.getKey().getName();
        String letter = name.startsWith("key.keyboard.") ? name.substring("key.keyboard.".length()) : "";
        return (Component)(letter.length() == 1 ? Component.literal(letter.toUpperCase(Locale.ROOT)) : key.getTranslatedKeyMessage());
    }

    public static Vec3 camera(Vec3 placed) {
        Player me = Minecraft.getInstance().player;
        Entity vehicle = me == null ? null : me.getVehicle();
        if (vehicle != lastVehicle) {
            if (lastCamera != null && (vehicle != null && boards(vehicle) || lastVehicle != null && boards(lastVehicle))) {
                glideFrom = lastCamera;
                glideStart = Util.getMillis();
            }

            if (vehicle instanceof GroundVehicle || vehicle instanceof Su24mEntity) {
                Minecraft.getInstance().gui.setOverlayMessage(Component.empty(), false);
            }

            lastVehicle = vehicle;
        }

        Vec3 at = placed;
        if (glideFrom != null) {
            float t = (float)(Util.getMillis() - glideStart) / 500.0F;
            if (t >= 1.0F) {
                glideFrom = null;
            } else {
                at = glideFrom.lerp(placed, t * t * (3.0F - 2.0F * t));
            }
        }

        lastCamera = at;
        return at;
    }
}
