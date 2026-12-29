package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.item.JetStoreItem;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class Su25Entity extends Su24mEntity {
    private static final Su24mEntity.PartBox[] BOXES = new Su24mEntity.PartBox[]{
        new Su24mEntity.PartBox(new Vec3(-7.062, 1.938, -2.625), 0.375F, 0.375F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.062, 1.938, -1.875), 0.375F, 0.625F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.062, 1.938, -0.938), 0.375F, 0.625F, 0.625F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.688, 1.938, -2.688), 0.375F, 0.375F, 0.375F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.25, 2.0, -1.875), 1.25F, 0.5F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.25, 2.0, -0.938), 1.25F, 0.5F, 0.625F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 2.0, -1.812), 1.25F, 0.75F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 2.0, -0.75), 1.25F, 0.75F, 1.0F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 2.0, -1.812), 1.25F, 0.75F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 2.0, -0.625), 1.25F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.25, 2.188, 0.062), 0.25F, 0.375F, 0.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 2.062, -1.812), 1.25F, 0.875F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 2.062, -0.625), 1.25F, 0.875F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 2.125, 0.25), 1.25F, 0.75F, 0.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.312, -1.812), 1.25F, 0.375F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.125, -0.625), 1.25F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.125, 0.5), 1.25F, 0.75F, 1.0F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-0.5, 2.312, -1.812), 0.25F, 0.375F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-0.5, 2.312, -0.625), 0.25F, 0.375F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-0.438, 2.375, 0.562), 0.375F, 0.5F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.125, 2.688, -6.5), 0.5F, 0.375F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(-2.125, 2.688, -5.875), 0.5F, 0.375F, 0.75F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.625, -6.5), 1.25F, 0.25F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.625, -5.625), 1.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.0, 1.688, -3.875), 0.75F, 0.875F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(-1.0, 1.688, -3.125), 0.75F, 1.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.0, 1.75, -1.875), 0.75F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.0, 1.75, -0.625), 0.75F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.0, 1.75, 0.625), 0.75F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.0, 1.75, 1.688), 0.75F, 1.5F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.875, -7.688), 0.25F, 0.25F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.375, -6.875), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.562, -5.625), 1.25F, 3.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.125, -4.375), 1.25F, 3.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.062, -3.125), 1.25F, 2.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.938, -1.875), 1.25F, 1.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.875, -0.625), 1.25F, 2.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.0, 0.625), 1.25F, 2.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.75, 1.875), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.875, 3.125), 1.25F, 2.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.875, 4.375), 1.25F, 2.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.5, 5.625), 1.25F, 1.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.375, 6.875), 0.75F, 0.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.5, 7.625), 0.75F, 0.25F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.625, -6.5), 1.25F, 0.25F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.625, -5.625), 1.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.0, 1.688, -3.875), 0.75F, 0.875F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(1.0, 1.688, -3.125), 0.75F, 1.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.0, 1.75, -1.875), 0.75F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.0, 1.75, -0.625), 0.75F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.0, 1.75, 0.625), 0.75F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.0, 1.75, 1.688), 0.75F, 1.5F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(2.125, 2.688, -6.5), 0.5F, 0.375F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(2.125, 2.688, -5.875), 0.5F, 0.375F, 0.75F),
        new Su24mEntity.PartBox(new Vec3(0.5, 2.312, -1.812), 0.25F, 0.375F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(0.5, 2.312, -0.625), 0.25F, 0.375F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(0.438, 2.375, 0.562), 0.375F, 0.5F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.312, -1.812), 1.25F, 0.375F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.125, -0.625), 1.25F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.125, 0.5), 1.25F, 0.75F, 1.0F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 2.062, -1.812), 1.25F, 0.875F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 2.062, -0.625), 1.25F, 0.875F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 2.125, 0.25), 1.25F, 0.75F, 0.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 2.0, -1.812), 1.25F, 0.75F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 2.0, -0.625), 1.25F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.25, 2.188, 0.062), 0.25F, 0.375F, 0.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 2.0, -1.812), 1.25F, 0.75F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 2.0, -0.75), 1.25F, 0.75F, 1.0F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.688, 1.938, -2.688), 0.375F, 0.375F, 0.375F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.25, 2.0, -1.875), 1.25F, 0.5F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.25, 2.0, -0.938), 1.25F, 0.5F, 0.625F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.062, 1.938, -2.625), 0.375F, 0.375F, 0.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.062, 1.938, -1.875), 0.375F, 0.625F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.062, 1.938, -0.938), 0.375F, 0.625F, 0.625F, true, 1)
    };
    public static final Su24mEntity.Airframe FRAME = new Su24mEntity.Airframe(
        "su25",
        1.875,
        3.9375,
        0.90625,
        1.671875,
        new Vec3[]{new Vec3(0.0, 2.4125, 3.375)},
        new Vec3[]{new Vec3(0.0, 1.5, 3.375)},
        new Vec3[]{
            new Vec3(1.959375, 1.784375, -0.5), new Vec3(-1.959375, 1.784375, -0.5), new Vec3(2.7375, 1.7375, -0.775), new Vec3(-2.7375, 1.7375, -0.775)
        },
        2.5,
        2.5,
        1.0F,
        1.2,
        1.4,
        2.1,
        0.75,
        3.5625,
        72.0F,
        7.0F,
        2.8F,
        3.8F,
        110.0F,
        5.0F,
        false,
        false,
        true,
        new String[]{"elevator_l", "elevator_r"},
        BOXES
    );
    private static final Stores.Spec STORES = new Stores.Spec(0, List.of());
    public static final int HARDPOINTS = 8;
    public static final int POD = 20;
    private static final Su25Entity.Weapon[] WEAPONS = new Su25Entity.Weapon[]{
        Su25Entity.Weapon.GUN, Su25Entity.Weapon.ROCKETS, Su25Entity.Weapon.BOMBS, Su25Entity.Weapon.MISSILES
    };
    private static final double[][] FEET = new double[][]{{31.34, 28.55, 8.0}, {43.82, 27.79, 12.43}, {56.3, 27.03, 16.85}, {68.84, 27.26, 19.95}};
    private static final Su25Entity.Gun GSH30 = new Su25Entity.Gun(new Vec3(-0.46875, 1.09375, 5.4375), 250, 1, 58.0, 800.0, 0.3F, 22.0F, 14.0F);
    private static final float ROCKET_SPREAD = 0.7F;
    public static final double AIM9_RANGE = 500.0;
    public static final double AIM120_RANGE = 1000.0;
    private static final double AIM9_VIEW = Math.cos(Math.toRadians(20.0));
    private static final double AIM120_VIEW = Math.cos(Math.toRadians(30.0));
    public static final double KH_MIN = 60.0;
    public static final double KH_MAX = 700.0;
    private static final double KH_VIEW = 0.5;
    private static final int ROCKET_GAP = 2;
    private static final int BOMB_GAP = 6;
    private static final byte EVENT_SHOT = 91;
    private static final byte EVENT_TRACER = 92;
    private static final Ballistics.Fuse FUSE = new Ballistics.Fuse(0.0, (munition, at) -> {}, false);
    private static final EntityDataAccessor<Integer> DATA_STORES = SynchedEntityData.defineId(Su25Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_PODS = SynchedEntityData.defineId(Su25Entity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_ROUNDS = SynchedEntityData.defineId(Su25Entity.class, EntityDataSerializers.INT);
    public boolean triggerKey;
    public int weapon;
    private boolean trigger;
    private Su25Entity.Weapon selected = Su25Entity.Weapon.GUN;
    private int rest;
    private boolean lastLeft;
    private final float[] hoist = new float[8];
    private final float[] hoistO = new float[8];
    private final Su25Entity.Store[] shown = new Su25Entity.Store[]{
        Su25Entity.Store.NONE,
        Su25Entity.Store.NONE,
        Su25Entity.Store.NONE,
        Su25Entity.Store.NONE,
        Su25Entity.Store.NONE,
        Su25Entity.Store.NONE,
        Su25Entity.Store.NONE,
        Su25Entity.Store.NONE
    };
    private static final int HOIST_TICKS = 22;
    private static final float HOIST_LOCK = 0.82F;
    private static final float HOIST_DROP = 11.0F;

    public Su25Entity(EntityType<? extends Su25Entity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STORES, 0);
        builder.define(DATA_PODS, 0L);
        builder.define(DATA_ROUNDS, this.gun().rounds());
    }

    public Su25Entity.Weapon[] weapons() {
        return WEAPONS;
    }

    public Su25Entity.Weapon picked() {
        Su25Entity.Weapon[] all = this.weapons();
        return all[(this.weapon & 3) % all.length];
    }

    public int slot(Su25Entity.Weapon weapon) {
        Su25Entity.Weapon[] all = this.weapons();

        for (int i = 0; i < all.length; i++) {
            if (all[i] == weapon) {
                return i;
            }
        }

        return 0;
    }

    public Su25Entity.Gun gun() {
        return GSH30;
    }

    protected double[][] feet() {
        return FEET;
    }

    protected boolean accepts(Su25Entity.Store store) {
        return store == Su25Entity.Store.B8 || store == Su25Entity.Store.FAB250 || store == Su25Entity.Store.KH25;
    }

    protected int free(Su25Entity.Store store) {
        for (int i = 0; i < 8; i++) {
            if (this.store(i) == Su25Entity.Store.NONE) {
                return i;
            }
        }

        return -1;
    }

    public Su25Entity.Store store(int i) {
        return Su25Entity.Store.ALL[(this.entityData.get(DATA_STORES) >>> i * 4 & 15) % Su25Entity.Store.ALL.length];
    }

    protected int stations() {
        return this.feet().length * 2;
    }

    @Override
    protected void onWingLost(int side) {
        for (int i = 0; i < 8; i++) {
            if ((i % 2 == 0 ? 1 : -1) == side) {
                this.setStore(i, Su25Entity.Store.NONE);
            }
        }
    }

    private void setStore(int i, Su25Entity.Store store) {
        this.entityData.set(DATA_STORES, (Integer)this.entityData.get(DATA_STORES) & ~(15 << i * 4) | store.ordinal() << i * 4);
        if (store != Su25Entity.Store.B8) {
            this.setRockets(i, 0);
        }
    }

    public int rockets(int i) {
        return (int)((Long)this.entityData.get(DATA_PODS) >> i * 5 & 31L);
    }

    private void setRockets(int i, int n) {
        this.entityData.set(DATA_PODS, (Long)this.entityData.get(DATA_PODS) & ~(31L << i * 5) | (long)Math.max(0, Math.min(20, n)) << i * 5);
    }

    public int rounds() {
        return (Integer)this.entityData.get(DATA_ROUNDS);
    }

    public int count(Su25Entity.Store store) {
        int n = 0;

        for (int i = 0; i < 8; i++) {
            if (this.store(i) == store) {
                n++;
            }
        }

        return n;
    }

    public int ammo(Su25Entity.Weapon weapon) {
        if (weapon == Su25Entity.Weapon.GUN) {
            return this.rounds();
        } else if (weapon == Su25Entity.Weapon.ROCKETS) {
            int n = 0;

            for (int i = 0; i < 8; i++) {
                n += this.store(i) == Su25Entity.Store.B8 ? this.rockets(i) : 0;
            }

            return n;
        } else {
            return this.count(weapon.store);
        }
    }

    protected Vec3 under(int i, double down, double ahead) {
        double[] f = this.feet()[i / 2];
        return new Vec3((i % 2 == 0 ? f[0] : -f[0]) / 16.0, (f[1] - down) / 16.0, (ahead - f[2]) / 16.0);
    }

    private ItemStack stack(int i) {
        Su25Entity.Store s = this.store(i);
        if (s != Su25Entity.Store.NONE && (s != Su25Entity.Store.B8 || this.rockets(i) != 0)) {
            ItemStack stack = new ItemStack(s.item());
            if (s == Su25Entity.Store.B8) {
                stack.setDamageValue(20 - this.rockets(i));
            }

            return stack;
        } else {
            return ItemStack.EMPTY;
        }
    }

    public final boolean hangs(Su25Entity.Store store) {
        return store != Su25Entity.Store.NONE && this.accepts(store);
    }

    public final int pylons() {
        return this.stations();
    }

    public void hang(Player player, ItemStack held) {
        Su25Entity.Store kind = Su25Entity.Store.of(held);
        if (this.hangs(kind) && this.serviced(player)) {
            int free = this.free(kind);
            if (free < 0) {
                player.displayClientMessage(Component.translatable("message.irondrone.carry.full"), true);
            } else {
                this.setStore(free, kind);
                if (kind == Su25Entity.Store.B8) {
                    this.setRockets(free, 20 - held.getDamageValue());
                }

                held.consume(1, player);
                this.hung(player);
            }
        }
    }

    public void takeOff(Player player, Su25Entity.Store kind) {
        if (kind != Su25Entity.Store.NONE && this.count(kind) != 0 && this.serviced(player)) {
            for (int i = 7; i >= 0; i--) {
                if (this.store(i) == kind) {
                    ItemStack back = this.stack(i);
                    this.setStore(i, Su25Entity.Store.NONE);
                    if (!back.isEmpty() && !player.getAbilities().instabuild) {
                        player.getInventory().placeItemBackInInventory(back);
                    }
                    break;
                }
            }

            this.hung(player);
        }
    }

    private boolean serviced(Player player) {
        if (this.isWreck() || this.doomed()) {
            return false;
        } else if (this.flying()) {
            player.displayClientMessage(Component.translatable("message.irondrone.jet.stores_ground").withStyle(ChatFormatting.YELLOW), true);
            return false;
        } else {
            return true;
        }
    }

    private void hung(Player player) {
        player.displayClientMessage(
            Component.translatable("message.irondrone.carry.hung", new Object[]{8 - this.count(Su25Entity.Store.NONE), this.stations()}), true
        );
    }

    @Override
    public void packUp() {
        if (!this.flying()) {
            for (int i = 0; i < 8; i++) {
                ItemStack back = this.stack(i);
                if (!back.isEmpty()) {
                    this.spawnAtLocation(back);
                }
            }

            this.entityData.set(DATA_STORES, 0);
            this.entityData.set(DATA_PODS, 0L);
            super.packUp();
        }
    }

    public void trigger(Player player, boolean held, int weapon) {
        boolean theirs = player == this.pilot() && !this.isWreck() && !this.doomed();
        this.trigger = theirs && held;
        if (theirs) {
            this.selected = this.weapons()[(weapon & 3) % this.weapons().length];
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.hoistTick();
        } else if (!this.isRemoved()) {
            this.weaponTick();
        }
    }

    private void hoistTick() {
        boolean settled = this.tickCount > 5;
        boolean inUse = this.flying() || this.pilot() != null;

        for (int i = 0; i < 8; i++) {
            Su25Entity.Store now = this.store(i);
            this.hoistO[i] = this.hoist[i];
            if (!settled) {
                this.shown[i] = now;
                this.hoist[i] = this.hoistO[i] = now == Su25Entity.Store.NONE ? 0.0F : 1.0F;
            } else if (now != Su25Entity.Store.NONE) {
                if (this.shown[i] != now) {
                    this.shown[i] = now;
                    this.hoist[i] = this.hoistO[i] = 0.0F;
                }

                if (this.hoist[i] < 1.0F) {
                    this.hoist[i] = Math.min(1.0F, this.hoist[i] + 0.045454547F);
                    if (this.hoist[i] >= 0.82F && this.hoistO[i] < 0.82F) {
                        Vec3 at = this.toWorld(this.under(i, 0.0, 0.0));
                        this.level().playLocalSound(at.x, at.y, at.z, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.NEUTRAL, 0.6F, 1.5F, false);
                    }
                }
            } else if (this.shown[i] != Su25Entity.Store.NONE) {
                this.hoist[i] = inUse ? 0.0F : this.hoist[i] - 0.07272727F;
                if (this.hoist[i] <= 0.0F) {
                    this.shown[i] = Su25Entity.Store.NONE;
                    this.hoist[i] = this.hoistO[i] = 0.0F;
                }
            }
        }
    }

    public Su25Entity.Store shown(int i) {
        return this.shown[i];
    }

    public float[] hoistPose(int i, float partialTick) {
        float h = Mth.lerp(partialTick, this.hoistO[i], this.hoist[i]);
        if (h >= 1.0F) {
            return new float[]{0.0F, 0.0F};
        } else {
            float drop;
            if (h < 0.82F) {
                float u = 1.0F - h / 0.82F;
                drop = 11.0F * u * u * u;
            } else {
                drop = 0.7F * Mth.sin((float) Math.PI * (h - 0.82F) / 0.18F);
            }

            float sway = (1.0F - h) * (1.0F - h) * 5.0F * Mth.sin(h * 9.0F + i);
            return new float[]{drop, sway};
        }
    }

    private void weaponTick() {
        if (this.rest > 0) {
            this.rest--;
        }

        if (this.isWreck()) {
            this.trigger = false;
            if ((Integer)this.entityData.get(DATA_STORES) != 0) {
                this.entityData.set(DATA_STORES, 0);
                this.entityData.set(DATA_PODS, 0L);
            }
        } else {
            if (!this.flying() && this.rounds() < this.gun().rounds() && this.motion().lengthSqr() < 0.0025) {
                this.entityData.set(DATA_ROUNDS, this.gun().rounds());
            }

            Player pilot = this.pilot();
            if (pilot == null || this.doomed() || !this.flying() || this.pilotSilent()) {
                this.trigger = false;
            } else if (this.trigger) {
                ServerLevel server = (ServerLevel)this.level();
                Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
                Vec3 moving = this.motion().lengthSqr() > 1.0E-4 ? this.motion() : fwd.scale(this.speed);
                switch (this.selected) {
                    case GUN:
                        Su25Entity.Gun gun = this.gun();

                        for (int n = 0; n < gun.perTick() && this.rounds() > 0; n++) {
                            int left = this.rounds();
                            this.entityData.set(DATA_ROUNDS, left - 1);
                            Vec3 from = this.toWorld(gun.muzzle());
                            boolean tracer = left % 3 == 0;
                            Ballistics.fire(
                                server,
                                this,
                                from,
                                this.scattered(fwd, gun.spread()),
                                gun.speed(),
                                gun.range(),
                                this::gunHits,
                                (e, at) -> {
                                    GuidedMunition munition = e instanceof MunitionPart p
                                        ? (GuidedMunition)p.getParent()
                                        : (e instanceof GuidedMunition m ? m : null);
                                    if (munition != null) {
                                        if (this.random.nextFloat() < 0.5F * munition.hitOdds()) {
                                            munition.intercept(this);
                                        } else {
                                            this.level().broadcastEntityEvent(munition, (byte)85);
                                        }
                                    } else {
                                        e.hurt(
                                            this.level().damageSources().mobProjectile(this, pilot), e instanceof LivingEntity ? gun.living() : gun.vehicle()
                                        );
                                    }
                                },
                                FUSE
                            );
                            if (n == 0) {
                                this.level().broadcastEntityEvent(this, (byte)(tracer ? 92 : 91));
                                DistantSoundPayload.shot(this, from, fwd, tracer, (byte)2);
                            }
                        }
                        break;
                    case ROCKETS:
                        int pod = this.rest > 0 ? -1 : this.nextPod();
                        if (pod >= 0) {
                            this.setRockets(pod, this.rockets(pod) - 1);
                            this.lastLeft = pod % 2 == 1;
                            this.rest = 2;
                            JetOrdnanceEntity.launch(
                                server,
                                JetOrdnanceEntity.Kind.S8,
                                this,
                                pilot.getUUID(),
                                this.toWorld(this.under(pod, 4.0, 23.0)),
                                moving.add(this.scattered(fwd, 0.7F).scale(1.2)),
                                null
                            );
                        }
                        break;
                    case BOMBS:
                    case MK82:
                        int pylon = this.rest > 0 ? -1 : this.next(this.selected.store);
                        if (pylon >= 0) {
                            this.setStore(pylon, Su25Entity.Store.NONE);
                            this.rest = 6;
                            JetOrdnanceEntity.launch(
                                server,
                                this.selected == Su25Entity.Weapon.MK82 ? JetOrdnanceEntity.Kind.MK82 : JetOrdnanceEntity.Kind.FAB250,
                                this,
                                pilot.getUUID(),
                                this.toWorld(this.under(pylon, 6.5, 0.0)),
                                moving.add(0.0, -0.05, 0.0),
                                null
                            );
                        }
                    case MISSILES:
                    case AIM9:
                    case AIM120:
                }
            }
        }
    }

    private Vec3 scattered(Vec3 dir, float degrees) {
        double s = Math.toRadians(degrees);
        return dir.add(this.random.nextGaussian() * s, this.random.nextGaussian() * s, this.random.nextGaussian() * s).normalize();
    }

    private int nextPod() {
        int any = -1;

        for (int i = 0; i < 8; i++) {
            if (this.store(i) == Su25Entity.Store.B8 && this.rockets(i) > 0) {
                if (i % 2 == 1 != this.lastLeft) {
                    return i;
                }

                any = any < 0 ? i : any;
            }
        }

        return any;
    }

    private int next(Su25Entity.Store store) {
        for (int i = 0; i < 8; i++) {
            if (this.store(i) == store) {
                return i;
            }
        }

        return -1;
    }

    private boolean gunHits(Entity e) {
        return e != this && !this.hasPassenger(e) && e.isPickable() && !(e instanceof JetPart part && part.getParent() == this)
            ? !(e instanceof Projectile) && !(e instanceof ItemEntity) && !(e instanceof HangingEntity) && !(e instanceof JetOrdnanceEntity)
            : false;
    }

    @Override
    public boolean launch(Player player, Vec3 target) {
        if (player != this.pilot() || this.isWreck() || this.doomed()) {
            return false;
        } else if (this.selected.air()) {
            return this.launchAir(player, this.selected);
        } else {
            int pylon = this.next(Su25Entity.Store.KH25);
            if (pylon < 0) {
                player.displayClientMessage(Component.translatable("message.irondrone.jet.empty").withStyle(ChatFormatting.YELLOW), true);
                return false;
            } else if (!this.flying()) {
                player.displayClientMessage(Component.translatable("message.irondrone.jet.on_ground").withStyle(ChatFormatting.YELLOW), true);
                return false;
            } else {
                Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
                Vec3 to = target.subtract(this.position());
                double distance = to.length();
                if (distance < 60.0) {
                    player.displayClientMessage(
                        Component.translatable("message.irondrone.jet.too_close", new Object[]{60}).withStyle(ChatFormatting.YELLOW), true
                    );
                    return false;
                } else if (!(distance > 700.0) && !(to.scale(1.0 / distance).dot(fwd) < 0.5)) {
                    this.setStore(pylon, Su25Entity.Store.NONE);
                    JetOrdnanceEntity.launch(
                        (ServerLevel)this.level(),
                        JetOrdnanceEntity.Kind.KH25,
                        this,
                        player.getUUID(),
                        this.toWorld(this.under(pylon, 9.0, 0.0)),
                        this.motion().lengthSqr() > 1.0E-4 ? this.motion() : fwd.scale(this.speed),
                        target
                    );
                    player.displayClientMessage(
                        Component.translatable("message.irondrone.jet.launched", new Object[]{Math.round(distance)}).withStyle(ChatFormatting.GREEN), true
                    );
                    return true;
                } else {
                    player.displayClientMessage(
                        Component.translatable("message.irondrone.jet.out_of_view", new Object[]{700}).withStyle(ChatFormatting.YELLOW), true
                    );
                    return false;
                }
            }
        }
    }

    @Nullable
    public static Entity airTarget(Su24mEntity jet, Su25Entity.Weapon weapon, Vec3 look, Iterable<? extends Entity> around) {
        double range = weapon.radar() ? 1000.0 : 500.0;
        double best = weapon.radar() ? AIM120_VIEW : AIM9_VIEW;
        Vec3 from = jet.position().add(0.0, jet.airframe().centerY(), 0.0);
        Entity found = null;

        for (Entity e : around) {
            boolean flies = e instanceof GuidedMunition m
                ? m.isFlying() && !m.isRemoved()
                : e instanceof Su24mEntity other && other != jet && other.targetable();
            if (flies) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(from);
                double far = to.length();
                if (!(far < 20.0) && !(far > range)) {
                    double cos = to.dot(look) / far;
                    if (cos > best) {
                        best = cos;
                        found = e;
                    }
                }
            }
        }

        return found;
    }

    private List<Entity> aloft() {
        List<Entity> all = new ArrayList<>(GuidedMunition.airborne(this.level()));

        for (Su24mEntity jet : List.copyOf(LOADED)) {
            if (jet.level() == this.level()) {
                all.add(jet);
            }
        }

        return all;
    }

    private boolean launchAir(Player player, Su25Entity.Weapon weapon) {
        int pylon = -1;

        for (int i = 7; i >= 0 && pylon < 0; i--) {
            pylon = this.store(i) == weapon.store ? i : -1;
        }

        if (pylon < 0) {
            player.displayClientMessage(Component.translatable("message.irondrone.jet.empty").withStyle(ChatFormatting.YELLOW), true);
            return false;
        } else if (!this.flying()) {
            player.displayClientMessage(Component.translatable("message.irondrone.jet.on_ground").withStyle(ChatFormatting.YELLOW), true);
            return false;
        } else {
            ServerLevel server = (ServerLevel)this.level();
            Entity target = airTarget(this, weapon, player.getLookAngle(), this.aloft());
            if (target == null) {
                player.displayClientMessage(Component.translatable("message.irondrone.jet.no_air_target").withStyle(ChatFormatting.YELLOW), true);
                return false;
            } else {
                ManpadsMissileEntity missile = (ManpadsMissileEntity)((EntityType)(switch (weapon) {
                    case AIM120 -> ModEntities.AIM120_MISSILE;
                    default -> ModEntities.AIM9_MISSILE;
                    case R73 -> ModEntities.R73_MISSILE;
                    case R27 -> ModEntities.R27_MISSILE;
                }).get()).create(server);
                if (missile == null) {
                    return false;
                } else {
                    this.setStore(pylon, Su25Entity.Store.NONE);
                    Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
                    Vec3 from = this.toWorld(this.under(pylon, 3.0, 14.0));
                    missile.setShooter(player);
                    missile.fireFrom(from, fwd, target, this.motion().length() + 0.6);
                    server.addFreshEntity(missile);
                    server.playSound(null, from.x, from.y, from.z, (SoundEvent)ModSounds.STRELA_LAUNCH.get(), SoundSource.PLAYERS, 2.5F, 1.1F);
                    player.displayClientMessage(
                        Component.translatable("message.irondrone.jet.launched", new Object[]{Math.round(target.distanceTo(this))})
                            .withStyle(ChatFormatting.GREEN),
                        true
                    );
                    return true;
                }
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id != 91 && id != 92) {
            super.handleEntityEvent(id);
        } else {
            ClientHooks.cannonShot(this, this.toWorld(this.gun().muzzle()), Vec3.directionFromRotation(this.getXRot(), this.getYRot()), id == 92);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Stores4", (Integer)this.entityData.get(DATA_STORES));
        tag.putLong("Pods", (Long)this.entityData.get(DATA_PODS));
        tag.putInt("Rounds", this.rounds());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Stores4")) {
            this.entityData.set(DATA_STORES, tag.getInt("Stores4"));
        } else {
            boolean three = tag.contains("Stores3");
            int old = tag.getInt(three ? "Stores3" : "Stores");
            int now = 0;

            for (int i = 0; i < 8; i++) {
                now |= (three ? old >> i * 3 & 7 : old >> i * 2 & 3) << i * 4;
            }

            this.entityData.set(DATA_STORES, now);
        }

        this.entityData.set(DATA_PODS, tag.getLong("Pods"));
        this.entityData.set(DATA_ROUNDS, tag.contains("Rounds") ? tag.getInt("Rounds") : this.gun().rounds());
    }

    @Override
    public Su24mEntity.Airframe airframe() {
        return FRAME;
    }

    @Override
    protected Item item() {
        return (Item)ModItems.SU25.get();
    }

    @Override
    public Stores.Spec stores() {
        return STORES;
    }

    public record Gun(Vec3 muzzle, int rounds, int perTick, double speed, double range, float spread, float vehicle, float living) {
    }

    public static enum Store {
        NONE(""),
        B8("b8"),
        FAB250("fab"),
        KH25("kh"),
        AIM9("aim9"),
        AIM120("aim120"),
        MK82("mk82"),
        R73("r73"),
        R27("r27");

        public static final Su25Entity.Store[] ALL = values();
        public final String bone;

        private Store(String bone) {
            this.bone = bone;
        }

        @Nullable
        public Item item() {
            return switch (this) {
                case NONE -> null;
                case B8 -> (JetStoreItem)ModItems.B8M1.get();
                case FAB250 -> (JetStoreItem)ModItems.FAB250.get();
                case KH25 -> (JetStoreItem)ModItems.KH25ML.get();
                case AIM9 -> (JetStoreItem)ModItems.AIM9.get();
                case AIM120 -> (JetStoreItem)ModItems.AIM120.get();
                case MK82 -> (JetStoreItem)ModItems.MK82.get();
                case R73 -> (JetStoreItem)ModItems.R73.get();
                case R27 -> (JetStoreItem)ModItems.R27.get();
            };
        }

        public static Su25Entity.Store of(ItemStack stack) {
            for (Su25Entity.Store s : ALL) {
                if (s != NONE && stack.is(s.item())) {
                    return s;
                }
            }

            return NONE;
        }
    }

    public static enum Weapon {
        GUN(Su25Entity.Store.NONE),
        ROCKETS(Su25Entity.Store.B8),
        BOMBS(Su25Entity.Store.FAB250),
        MISSILES(Su25Entity.Store.KH25),
        AIM9(Su25Entity.Store.AIM9),
        AIM120(Su25Entity.Store.AIM120),
        MK82(Su25Entity.Store.MK82),
        R73(Su25Entity.Store.R73),
        R27(Su25Entity.Store.R27);

        public static final Su25Entity.Weapon[] ALL = values();
        public final Su25Entity.Store store;

        private Weapon(Su25Entity.Store store) {
            this.store = store;
        }

        public boolean air() {
            return this == AIM9 || this == AIM120 || this == R73 || this == R27;
        }

        public boolean radar() {
            return this == AIM120 || this == R27;
        }

        public boolean guided() {
            return this == MISSILES || this.air();
        }

        public boolean bomb() {
            return this == BOMBS || this == MK82;
        }
    }
}
