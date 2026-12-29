package com.irondrone.item;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.Ballistics;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.entity.ManpadsMissileEntity;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.P1SunEntity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.network.LauncherAimPayload;
import com.irondrone.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.StartTracking;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ManpadsItem extends Item implements GeoItem {
    public static final int LOCK_TICKS = 40;
    public static final int GRACE_TICKS = 6;
    private static final double MIN_RANGE = 10.0;
    private static final int COOLDOWN = 30;
    private static final Map<UUID, ManpadsItem.Seeker> AIMING = new HashMap<>();
    public final ManpadsItem.Kind kind;
    @Nullable
    private final Supplier<EntityType<ManpadsMissileEntity>> missile;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ManpadsItem(ManpadsItem.Kind kind, @Nullable Supplier<EntityType<ManpadsMissileEntity>> missile, Properties properties) {
        super(properties);
        this.kind = kind;
        this.missile = missile;
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Nullable
    public static ManpadsItem held(Player player) {
        return player.getMainHandItem().getItem() instanceof ManpadsItem item ? item : null;
    }

    public static boolean busy(Player player) {
        Entity on = player.getVehicle();
        return on instanceof Su24mEntity
            || on instanceof GroundVehicle v && v.driver() == player
            || on instanceof AirDefence site && site.operator() == player
            || on instanceof HowitzerEntity gun && gun.commander() == player;
    }

    public static void aim(Player player, boolean on) {
        ManpadsItem item = held(player);
        if (on && item != null && !busy(player) && !player.getCooldowns().isOnCooldown(item)) {
            if (AIMING.putIfAbsent(player.getUUID(), ManpadsItem.Seeker.NONE) == null && player.level() instanceof ServerLevel server) {
                item.triggerAnim(player, GeoItem.getOrAssignId(player.getMainHandItem(), server), "main", "ready");
                tell(player, (byte)1);
            }
        } else {
            lower(player);
        }
    }

    private static void lower(Player player) {
        if (AIMING.remove(player.getUUID()) != null) {
            ManpadsItem item = held(player);
            if (item != null && item.kind == ManpadsItem.Kind.YOLKA && player.level() instanceof ServerLevel server) {
                item.triggerAnim(player, GeoItem.getOrAssignId(player.getMainHandItem(), server), "main", "stop");
            }

            tell(player, (byte)0);
        }
    }

    private static void tell(Player player, byte state) {
        PacketDistributor.sendToPlayersTrackingEntity(player, new LauncherAimPayload(player.getId(), state), new CustomPacketPayload[0]);
    }

    public static void onStartTracking(StartTracking event) {
        if (event.getTarget() instanceof Player seen && event.getEntity() instanceof ServerPlayer by) {
            PacketDistributor.sendToPlayer(
                by, new LauncherAimPayload(seen.getId(), (byte)(AIMING.containsKey(seen.getUUID()) ? 1 : 0)), new CustomPacketPayload[0]
            );
        }
    }

    public static void onLogout(PlayerLoggedOutEvent event) {
        AIMING.remove(event.getEntity().getUUID());
    }

    public static void clear() {
        AIMING.clear();
    }

    public static void aimTick(Player player) {
        ManpadsItem.Seeker seeker = AIMING.get(player.getUUID());
        if (seeker != null) {
            ManpadsItem item = held(player);
            if (item != null && player.isAlive() && !busy(player)) {
                AIMING.put(player.getUUID(), seeker.next(seek(player.level(), player, item.kind, targets(player.level()))));
            } else {
                lower(player);
            }
        }
    }

    private static List<Entity> targets(Level level) {
        List<Entity> all = new ArrayList<>(GuidedMunition.airborne(level));

        for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
            if (jet.level() == level && jet.targetable()) {
                all.add(jet);
            }
        }

        return all;
    }

    @Nullable
    public static ManpadsItem.Seeker seeker(Player player) {
        return AIMING.get(player.getUUID());
    }

    public static boolean fire(Player player) {
        ManpadsItem item = held(player);
        ManpadsItem.Seeker seeker = AIMING.get(player.getUUID());
        if (item != null && seeker != null && player.level() instanceof ServerLevel server && !player.getCooldowns().isOnCooldown(item)) {
            Entity target = null;
            if (seeker.target() >= 0 && seeker.ticks() >= 35) {
                for (Entity m : targets(server)) {
                    if (m.getId() == seeker.target()) {
                        target = m;
                    }
                }
            }

            if (target == null) {
                player.displayClientMessage(Component.translatable("message.irondrone.manpads.no_lock").withStyle(ChatFormatting.GRAY), true);
                return false;
            } else {
                ItemStack stack = player.getMainHandItem();
                Vec3 look = player.getLookAngle();
                Vec3 from = player.getEyePosition().add(look.scale(1.2)).add(0.0, -0.1, 0.0);
                if (!item.launch(server, player, target, from, look)) {
                    return false;
                } else {
                    item.triggerAnim(player, GeoItem.getOrAssignId(stack, server), "main", "fire");
                    player.getCooldowns().addCooldown(item, 30);
                    AIMING.remove(player.getUUID());
                    tell(player, (byte)2);
                    stack.consume(1, player);
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    protected boolean launch(ServerLevel server, Player player, Entity target, Vec3 from, Vec3 look) {
        ManpadsMissileEntity m = this.missile == null ? null : (ManpadsMissileEntity)this.missile.get().create(server);
        if (m == null) {
            return false;
        } else {
            m.fire(from, look, target);
            m.setShooter(player);
            server.addFreshEntity(m);
            m.kickedOut();
            server.playSound(null, from.x, from.y, from.z, (SoundEvent)ModSounds.STRELA_LAUNCH.get(), SoundSource.PLAYERS, 1.4F, 1.25F);
            return true;
        }
    }

    private static boolean seekable(ManpadsItem.Kind kind, Entity m) {
        return kind != ManpadsItem.Kind.YOLKA
            || m instanceof GuidedMunition g && MunitionTypes.of(g).group() != MunitionTypes.Group.MISSILE && !(g instanceof P1SunEntity);
    }

    @Nullable
    public static Entity seek(Level level, Player player, ManpadsItem.Kind kind, Iterable<? extends Entity> candidates) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double best = Math.cos(kind.cone * (float) (Math.PI / 180.0));
        Entity seen = null;

        for (Entity m : candidates) {
            if (seekable(kind, m) && !(m instanceof GuidedMunition g ? !g.isFlying() : m instanceof Su24mEntity jet && !jet.targetable())) {
                Vec3 at = m instanceof Su24mEntity j ? j.heat() : m.getBoundingBox().getCenter();
                Vec3 to = at.subtract(eye);
                double range = to.length();
                if (!(range < 10.0) && !(range > kind.range)) {
                    double cos = to.dot(look) / range;
                    if (cos > best && Ballistics.seesLoaded(level, eye, at, player)) {
                        best = cos;
                        seen = m;
                    }
                }
            }
        }

        return seen;
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String line : Component.translatable("tooltip.irondrone." + this.kind.model).getString().split("\n")) {
            tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(
            new AnimationController(this, "main", 2, state -> PlayState.STOP)
                .triggerableAnim(
                    "ready",
                    this.kind == ManpadsItem.Kind.YOLKA
                        ? RawAnimation.begin().thenLoop("animation." + this.kind.model + "." + this.kind.ready)
                        : RawAnimation.begin().thenPlayAndHold("animation." + this.kind.model + "." + this.kind.ready)
                )
                .triggerableAnim("stop", RawAnimation.begin().thenPlay("animation." + this.kind.model + ".idle"))
                .triggerableAnim(
                    "fire", RawAnimation.begin().thenPlay("animation." + this.kind.model + ".fire").thenPlay("animation." + this.kind.model + ".reload")
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
        );
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public static enum Kind {
        IGLA("igla", ManpadsMissileEntity.Kind.IGLA, 700.0, 4.0F, "covers_open", new Vec3(-1.5, 10.4, 11.0), 0.0F),
        STINGER("stinger", ManpadsMissileEntity.Kind.STINGER, 700.0, 4.0F, "antenna_out", new Vec3(-2.0, 9.4, 9.0), 0.0F),
        YOLKA("yolka", null, 600.0, 4.0F, "spin", new Vec3(0.0, 13.0, 19.0), 0.0F);

        public final String model;
        public final ManpadsMissileEntity.Kind missile;
        public final double range;
        public final float cone;
        public final String ready;
        public final Vec3 sight;
        public final float tilt;

        private Kind(String model, ManpadsMissileEntity.Kind missile, double range, float cone, String ready, Vec3 sight, float tilt) {
            this.model = model;
            this.missile = missile;
            this.range = range;
            this.cone = cone;
            this.ready = ready;
            this.sight = sight;
            this.tilt = tilt;
        }
    }

    public record Seeker(int target, int ticks, int lost) {
        public static final ManpadsItem.Seeker NONE = new ManpadsItem.Seeker(-1, 0, 0);

        public boolean locked() {
            return this.target >= 0 && this.ticks >= 40;
        }

        public ManpadsItem.Seeker next(@Nullable Entity seen) {
            if (seen != null && seen.getId() == this.target) {
                return new ManpadsItem.Seeker(this.target, this.ticks + 1, 0);
            } else if (this.target >= 0 && this.lost < 6) {
                return new ManpadsItem.Seeker(this.target, this.ticks, this.lost + 1);
            } else {
                return seen == null ? NONE : new ManpadsItem.Seeker(seen.getId(), 1, 0);
            }
        }
    }
}
