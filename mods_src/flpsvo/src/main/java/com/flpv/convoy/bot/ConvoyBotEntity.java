package com.flpv.convoy.bot;

import com.flpv.contracts.FLPVJobUnits;
import com.flpv.convoy.ConvoySide;
import com.flpv.data.FLPVTeam;
import com.flpv.raid.SquareBots;
import com.flpv.raid.SquareRagdoll;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVTeams;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.combat.FLPVVehicleTeamFire;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ConvoyBotEntity extends PathfinderMob {
   private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(ConvoyBotEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(ConvoyBotEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DRIVER = SynchedEntityData.defineId(ConvoyBotEntity.class, EntityDataSerializers.BOOLEAN);
   public static final float DEFAULT_HP = 25.0F;
   public static final double TARGET_RANGE = 40.0;
   public static final boolean PASSENGERS_SHOOT = false;
   private static final String[] GUNS_USA = new String[]{"tacz:m4a1", "tacz:hk_g3", "tacz:ak47"};
   private static final String[] GUNS_ISIL = new String[]{"tacz:ak47", "tacz:m4a1", "tacz:hk_g3"};
   private UUID convoyId;
   private int orphanTimer;
   private boolean gunner;
   private ResourceLocation gunId;
   private UUID vehicleId;
   private int seatIndex = -1;
   private boolean out;
   private boolean boarding;
   private double holdX;
   private double holdY;
   private double holdZ;
   private double holdRadius;
   private boolean holding;
   public float animShotAt = -100.0F;
   public float animAim;
   public float animAge;
   public static final long PROVOKE_MS = 60000L;
   private static final Map<UUID, Long> PROVOKED = new ConcurrentHashMap<>();
   private static final int FIRE_LINE_TICKS = 3;
   private long fireLineAt = -4611686018427387904L;
   private int fireLineTarget = -1;
   private boolean fireLine;
   private static final long LOSE_TICKS = 120L;
   private static final long SUSPECT_TICKS = 300L;
   private double suspectX;
   private double suspectY;
   private double suspectZ;
   private double dangerX;
   private double dangerY;
   private double dangerZ;
   private double seenX;
   private double seenY;
   private double seenZ;
   private double glanceX;
   private double glanceY;
   private double glanceZ;
   private long suspectUntil;
   private long seenAt;
   private long glanceUntil;
   private long deafUntil;
   private long hitAt = -4611686018427387904L;
   private long startledAt = -4611686018427387904L;
   private boolean fresh;
   private boolean hadTarget;
   private boolean kneeling;
   private boolean steady;
   private boolean lootDropped;
   private Entity body;

   public ConvoyBotEntity(EntityType<? extends ConvoyBotEntity> var1, Level var2) {
      super(var1, var2);
      this.setPersistenceRequired();
      this.xpReward = 0;
      this.setCanPickUpLoot(false);
   }

   public static Builder createAttributes() {
      return PathfinderMob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 25.0)
         .add(Attributes.MOVEMENT_SPEED, 0.28)
         .add(Attributes.FOLLOW_RANGE, 44.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SIDE, ConvoySide.USA.ordinal());
      this.entityData.define(VARIANT, 0);
      this.entityData.define(DRIVER, false);
   }

   public void init(ConvoySide var1, UUID var2, float var3, boolean var4) {
      this.entityData.set(SIDE, var1.ordinal());
      this.entityData.set(VARIANT, this.random.nextInt(16777216));
      this.entityData.set(DRIVER, var4);
      this.convoyId = var2;
      float var5 = var3 > 0.0F ? var3 : 25.0F;
      this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(var5);
      this.setHealth(var5);
      this.setCustomName(Component.literal(var1 == ConvoySide.USA ? "§9[НАТО] Боец" : "§c[РФ] Боец"));
      this.setCustomNameVisible(false);
      this.equipGun();
   }

   public ConvoySide side() {
      int var1 = (Integer)this.entityData.get(SIDE);
      ConvoySide[] var2 = ConvoySide.values();
      return var1 >= 0 && var1 < var2.length ? var2[var1] : ConvoySide.USA;
   }

   public int variant() {
      return (Integer)this.entityData.get(VARIANT);
   }

   public boolean isDriver() {
      return (Boolean)this.entityData.get(DRIVER);
   }

   public void setDriver(boolean var1) {
      this.entityData.set(DRIVER, var1);
   }

   public UUID convoyId() {
      return this.convoyId;
   }

   public boolean isGunner() {
      return this.gunner;
   }

   public void setGunner(boolean var1) {
      this.gunner = var1;
   }

   public FLPVTeam enemyTeam() {
      return this.side() == ConvoySide.USA ? FLPVTeam.RED : FLPVTeam.BLUE;
   }

   public boolean isEnemy(LivingEntity var1) {
      return var1 != this && isEnemyOf(this.side(), var1);
   }

   public boolean canAttack(LivingEntity var1) {
      return var1 != null && var1.canBeSeenAsEnemy();
   }

   public static boolean isEnemyOf(ConvoySide var0, LivingEntity var1) {
      if (var1 == null || !var1.isAlive()) {
         return false;
      } else if (var1 instanceof ConvoyBotEntity var5) {
         return !var5.isRaider() && var5.side() != var0;
      } else if (!(var1 instanceof ServerPlayer var2)) {
         return false;
      } else if (!var2.isCreative() && !var2.isSpectator()) {
         FLPVTeam var3 = FLPVTeams.teamOf(var2);
         FLPVTeam var4 = FLPVFriendlyFire.contractSide(var2.getUUID());
         if (var4 != FLPVTeam.NONE) {
            return var4 == (var0 == ConvoySide.USA ? FLPVTeam.RED : FLPVTeam.BLUE);
         } else if (var3 == (var0 == ConvoySide.USA ? FLPVTeam.RED : FLPVTeam.BLUE)) {
            return true;
         } else {
            return var3 != FLPVTeam.NONE ? FLPVTeams.scoreSide(var2) == FLPVTeam.NONE : var3 == FLPVTeam.NONE && provoked(var2);
         }
      } else {
         return false;
      }
   }

   public static void provoke(ServerPlayer var0) {
      if (var0 != null && !var0.isCreative() && !var0.isSpectator() && !var0.hasPermissions(2) && FLPVTeams.teamOf(var0) == FLPVTeam.NONE) {
         long var1 = System.currentTimeMillis();
         if (PROVOKED.size() > 64) {
            PROVOKED.values().removeIf(var2 -> var2 < var1);
         }

         PROVOKED.put(var0.getUUID(), var1 + 60000L);
      }
   }

   public static boolean provoked(ServerPlayer var0) {
      Long var1 = PROVOKED.get(var0.getUUID());
      if (var1 == null) {
         return false;
      } else if (var1 < System.currentTimeMillis()) {
         PROVOKED.remove(var0.getUUID());
         return false;
      } else {
         return true;
      }
   }

   public static void clearProvoked() {
      PROVOKED.clear();
   }

   public void home(UUID var1, int var2) {
      this.vehicleId = var1;
      this.seatIndex = var2;
   }

   public UUID vehicleId() {
      return this.vehicleId;
   }

   public int seatIndex() {
      return this.seatIndex;
   }

   public boolean isOut() {
      return this.out;
   }

   public void setOut(boolean var1) {
      this.out = var1;
   }

   public boolean isBoarding() {
      return this.boarding;
   }

   public void setBoarding(boolean var1) {
      this.boarding = var1;
   }

   public void hold(double var1, double var3, double var5, double var7) {
      this.holdX = var1;
      this.holdY = var3;
      this.holdZ = var5;
      this.holdRadius = var7;
      this.holding = true;
   }

   public void clearHold() {
      this.holding = false;
   }

   public boolean isHolding() {
      return this.holding;
   }

   public double holdRadius() {
      return this.holdRadius;
   }

   public double holdX() {
      return this.holdX;
   }

   public double holdY() {
      return this.holdY;
   }

   public double holdZ() {
      return this.holdZ;
   }

   public double holdDistSq() {
      if (!this.holding) {
         return 0.0;
      } else {
         double var1 = this.getX() - this.holdX;
         double var3 = this.getY() - this.holdY;
         double var5 = this.getZ() - this.holdZ;
         return var1 * var1 + var3 * var3 + var5 * var5;
      }
   }

   public boolean hasFireLine(LivingEntity var1) {
      long var2 = this.level().getGameTime();
      if (var2 - this.fireLineAt >= 3L || this.fireLineTarget != var1.getId()) {
         this.fireLineAt = var2;
         this.fireLineTarget = var1.getId();
         this.fireLine = ConvoyLineOfFire.blocksClear(this.level(), this, this.getEyePosition(), var1.getEyePosition())
            && !ConvoyLineOfFire.vehicleBetween(this.level(), this, var1);
      }

      return this.fireLine;
   }

   public void equipGun() {
      for (String var4 : this.side() == ConvoySide.USA ? GUNS_USA : GUNS_ISIL) {
         ResourceLocation var5 = new ResourceLocation(var4);
         if (!TimelessAPI.getCommonGunIndex(var5).isEmpty()) {
            ItemStack var6 = GunItemBuilder.create().setId(var5).setCount(1).setAmmoCount(magazineOf(var5)).setFireMode(FireMode.AUTO).forceBuild();
            IGun var7 = IGun.getIGunOrNull(var6);
            if (var7 != null) {
               var7.setMaxDummyAmmoAmount(var6, Integer.MAX_VALUE);
               var7.setDummyAmmoAmount(var6, 9999);
               this.setItemInHand(InteractionHand.MAIN_HAND, var6);
               this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
               this.gunId = var5;
               return;
            }
         }
      }
   }

   public ResourceLocation gunId() {
      if (this.gunId != null) {
         return this.gunId;
      } else {
         if (this.getMainHandItem().getItem() instanceof AbstractGunItem) {
            IGun var1 = IGun.getIGunOrNull(this.getMainHandItem());
            if (var1 != null) {
               return var1.getGunId(this.getMainHandItem());
            }
         }

         for (String var4 : this.side() == ConvoySide.USA ? GUNS_USA : GUNS_ISIL) {
            ResourceLocation var5 = new ResourceLocation(var4);
            if (TimelessAPI.getCommonGunIndex(var5).isPresent()) {
               return var5;
            }
         }

         return null;
      }
   }

   public boolean hasGun() {
      return this.getMainHandItem().getItem() instanceof AbstractGunItem;
   }

   private static int magazineOf(ResourceLocation var0) {
      return TimelessAPI.getCommonGunIndex(var0).map(var0x -> var0x.getGunData().getAmmoAmount()).filter(var0x -> var0x > 0).orElse(30);
   }

   public boolean magazineLow() {
      ItemStack var1 = this.getMainHandItem();
      if (!(var1.getItem() instanceof AbstractGunItem)) {
         return false;
      } else {
         IGun var2 = IGun.getIGunOrNull(var1);
         ResourceLocation var3 = this.gunId();
         return var2 != null && var3 != null && var2.getCurrentAmmoCount(var1) * 3 <= magazineOf(var3);
      }
   }

   public boolean isRaider() {
      return false;
   }

   public double shootRange() {
      return 48.0;
   }

   public float aimSpread(float var1) {
      return Math.min(5.0F, 2.0F + Math.max(0.0F, var1 - 5.0F) * 0.14F);
   }

   public int reactionTicks() {
      return 8 + this.getRandom().nextInt(10);
   }

   public int burstShots() {
      return 3 + this.getRandom().nextInt(4);
   }

   public int burstPause() {
      return 12 + this.getRandom().nextInt(19);
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(1, new FloatGoal(this));
      this.footGoals();
      this.targetSelector
         .addGoal(
            1,
            new NearestAttackableTargetGoal<LivingEntity>(
               this, LivingEntity.class, 10, false, false, var1 -> this.isEnemy(var1) && var1.distanceToSqr(this) <= 1600.0
            ) {
               public boolean canUse() {
                  return !ConvoyBotEntity.this.isPassenger() && super.canUse();
               }
            }
         );
   }

   protected final void footGoals() {
      this.goalSelector.addGoal(2, new ConvoyBotGoals.LeashGoal(this));
      this.goalSelector.addGoal(2, new ConvoyBotGoals.ShootGoal(this));
      this.goalSelector.addGoal(3, new BotMoves.CoverGoal(this));
      this.goalSelector.addGoal(4, new ConvoyBotGoals.SpacingGoal(this));
      this.goalSelector.addGoal(5, new ConvoyBotGoals.ApproachGoal(this));
      this.goalSelector.addGoal(6, new BotMoves.SidestepGoal(this));
      this.goalSelector.addGoal(7, new BotMoves.SearchGoal(this));
      this.goalSelector.addGoal(8, new BotMoves.PatrolGoal(this));
      this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
   }

   public void onAddedToWorld() {
      super.onAddedToWorld();
      if (!this.level().isClientSide) {
         BotSense.add(this);
      }
   }

   public void onRemovedFromWorld() {
      super.onRemovedFromWorld();
      if (!this.level().isClientSide) {
         BotSense.remove(this);
      }
   }

   boolean minds() {
      return this.isOut() && !this.isPassenger() && !this.isBoarding() && this.isAlive() && !this.isNoAi() && !this.isImmobile();
   }

   boolean isMate(ConvoyBotEntity var1) {
      return this.isRaider() ? var1.isRaider() : !var1.isRaider() && var1.side() == this.side();
   }

   void hears(LivingEntity var1, double var2, double var4, double var6) {
      long var8 = this.level().getGameTime();
      if (var8 >= this.deafUntil) {
         this.deafUntil = var8 + 10L;
         LivingEntity var10 = this.getTarget();
         if (var10 == null || !var10.isAlive() || var10 != var1 && var8 - this.seenAt >= 20L) {
            if (var1 != null && this.isEnemy(var1)) {
               double var11 = this.isRaider() ? this.getAttributeValue(Attributes.FOLLOW_RANGE) : 48.0;
               if (this.distanceToSqr(var1) <= var11 * var11 && this.hasFireLine(var1)) {
                  this.setTarget(var1);
               } else if (var10 == null) {
                  this.suspect(var2, var4, var6);
               }
            } else {
               if (var10 == null) {
                  this.glance(var2, var4 + 1.5, var6, 30);
               }
            }
         }
      }
   }

   void suspect(double var1, double var3, double var5) {
      this.suspectX = var1;
      this.suspectY = var3;
      this.suspectZ = var5;
      this.suspectUntil = this.level().getGameTime() + 300L;
      this.fresh = true;
   }

   public boolean suspects() {
      return this.level().getGameTime() < this.suspectUntil;
   }

   boolean freshSuspicion() {
      boolean var1 = this.fresh;
      this.fresh = false;
      return var1;
   }

   void forget() {
      this.suspectUntil = 0L;
   }

   double suspectX() {
      return this.suspectX;
   }

   double suspectY() {
      return this.suspectY;
   }

   double suspectZ() {
      return this.suspectZ;
   }

   void danger(Vec3 var1) {
      this.dangerX = var1.x;
      this.dangerY = var1.y;
      this.dangerZ = var1.z;
      this.hitAt = this.level().getGameTime();
   }

   void startled(Vec3 var1) {
      this.danger(var1);
      this.hitAt = -4611686018427387904L;
      this.startledAt = this.level().getGameTime();
   }

   long hitAt() {
      return this.hitAt;
   }

   long startledAt() {
      return this.startledAt;
   }

   Vec3 dangerEye() {
      return new Vec3(this.dangerX, this.dangerY + 1.6, this.dangerZ);
   }

   void glance(double var1, double var3, double var5, int var7) {
      this.glanceX = var1;
      this.glanceY = var3;
      this.glanceZ = var5;
      this.glanceUntil = this.level().getGameTime() + var7;
   }

   void lookFor(double var1, int var3) {
      this.glance(this.getX() + Math.cos(var1) * 10.0, this.getEyeY(), this.getZ() + Math.sin(var1) * 10.0, var3);
   }

   boolean changingMagazine() {
      return this.hasGun() && IGunOperator.fromLivingEntity(this).getSynReloadState().getStateType().isReloading();
   }

   void kneel(boolean var1) {
      this.kneeling = var1;
   }

   void steady(boolean var1) {
      this.steady = var1;
   }

   public boolean roams() {
      return false;
   }

   private void mind() {
      long var1 = this.level().getGameTime();
      LivingEntity var3 = this.getTarget();
      boolean var4 = var3 != null && var3.isAlive();
      if (var4 && (this.tickCount + this.getId()) % 5 == 0) {
         if (this.hasFireLine(var3)) {
            this.seenAt = var1;
            this.seenX = var3.getX();
            this.seenY = var3.getY();
            this.seenZ = var3.getZ();
         } else if (!this.hadTarget) {
            this.seenAt = var1;
         } else if (this.isRaider() && var1 - this.seenAt > 120L) {
            this.setTarget(null);
            var4 = false;
         }
      }

      if (this.hadTarget && !var4 && var3 == null && var1 - this.seenAt < 240L && !this.isBoarding()) {
         this.suspect(this.seenX, this.seenY, this.seenZ);
      }

      if ((this.tickCount + this.getId()) % 5 == 0 || !var4) {
         this.hadTarget = var4;
      }

      if (var1 < this.glanceUntil && !var4) {
         this.getLookControl().setLookAt(this.glanceX, this.glanceY, this.glanceZ);
      }

      boolean var5 = this.getNavigation().isDone() && (this.kneeling || this.steady && this.isAggressive());
      if (var5 != (this.getPose() == Pose.CROUCHING) && (!var5 || this.getPose() == Pose.STANDING)) {
         this.setPose(var5 ? Pose.CROUCHING : Pose.STANDING);
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.tickCount == 1 && !this.hasGun()) {
            this.equipGun();
         }

         if (this.tickCount % 20 == 7 && this.getTarget() == null && this.magazineLow()) {
            IGunOperator var1 = IGunOperator.fromLivingEntity(this);
            if (!var1.getSynReloadState().getStateType().isReloading()) {
               var1.reload();
            }
         }

         if (this.isPassenger()) {
            this.seatedTick();
         } else if (this.minds()) {
            this.mind();
         }

         boolean var2 = !this.isPassenger() && this.getMoveControl().hasWanted() && this.getMoveControl().getSpeedModifier() >= 1.15;
         if (var2 != this.isSprinting()) {
            this.setSprinting(var2);
         }

         if (++this.orphanTimer >= 600) {
            this.orphanTimer = 0;
            if (this.convoyId != null && ConvoyBots.isOrphan(this.convoyId)) {
               this.discard();
            }
         }
      }
   }

   private void seatedTick() {
      Entity var1 = this.getVehicle();
      float var2 = ConvoyBots.headingOf(var1);
      if (!Float.isNaN(var2)) {
         this.setYRot(var2);
         this.setYBodyRot(var2);
      }

      float var3 = this.yBodyRot;
      LivingEntity var4 = this.getTarget();
      float var5 = var3;
      float var6 = 0.0F;
      if (var4 != null && var4.isAlive()) {
         double var7 = var4.getX() - this.getX();
         double var9 = var4.getZ() - this.getZ();
         double var11 = var4.getEyeY() - this.getEyeY();
         float var13 = (float)(Mth.atan2(var9, var7) * (180.0 / Math.PI)) - 90.0F;
         var5 = var3 + Mth.clamp(Mth.wrapDegrees(var13 - var3), -80.0F, 80.0F);
         var6 = Mth.clamp((float)(-(Mth.atan2(var11, Math.sqrt(var7 * var7 + var9 * var9)) * (180.0 / Math.PI))), -35.0F, 35.0F);
      }

      this.setYHeadRot(Mth.approachDegrees(this.getYHeadRot(), var5, 14.0F));
      this.setXRot(Mth.approach(this.getXRot(), var6, 6.0F));
   }

   protected BodyRotationControl createBodyControl() {
      return new BodyRotationControl(this) {
         public void clientTick() {
            if (!ConvoyBotEntity.this.isPassenger()) {
               super.clientTick();
            }
         }
      };
   }

   protected float tickHeadTurn(float var1, float var2) {
      if (this.isPassenger()) {
         this.yBodyRot = this.getYRot();
         return var2;
      } else {
         return super.tickHeadTurn(var1, var2);
      }
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (this.level().isClientSide) {
         return super.hurt(var1, var2);
      } else {
         Entity var3 = var1.getEntity();
         if (var3 instanceof ConvoyBotEntity var4 && var4.side() == this.side()) {
            return false;
         } else if (!this.isPassenger()
            || !var1.is(DamageTypes.IN_WALL)
               && !var1.is(DamageTypes.CRAMMING)
               && !var1.is(DamageTypes.FALL)
               && !var1.is(DamageTypes.FLY_INTO_WALL)) {
            boolean var6 = super.hurt(var1, var2);
            if (var6 && var3 instanceof ServerPlayer var5 && !this.isRaider()) {
               provoke(var5);
            }

            if (var6 && var3 instanceof LivingEntity var7 && this.isEnemy(var7)) {
               if (this.minds()) {
                  BotSense.hit(this, var7);
               } else if (this.getTarget() == null) {
                  this.setTarget(var7);
               }
            }

            return var6;
         } else {
            return false;
         }
      }
   }

   protected void dropAllDeathLoot(DamageSource var1) {
      if (!this.lootDropped && !this.level().isClientSide) {
         this.lootDropped = true;
         Vec3 var2 = this.isPassenger() ? BotMoves.besideHull(this, this.getRootVehicle()) : this.position();
         this.body = var2 == null ? null : SquareRagdoll.spawn(this, var2, var1, ConvoyLoot.stacksFor(this));
         if (this.body == null) {
            ConvoyLoot.drop(this);
         }
      }
   }

   public void die(DamageSource var1) {
      boolean var2 = !this.dead && !this.level().isClientSide;
      super.die(var1);
      if (var2) {
         UUID var3 = FLPVVehicleTeamFire.attackerId(var1);
         ServerPlayer var4 = var3 != null && this.getServer() != null ? this.getServer().getPlayerList().getPlayer(var3) : null;
         if (var4 != null && !var4.isCreative() && FLPVTeams.teamOf(var4) == this.enemyTeam()) {
            FLPVPromotion.onEnemyKill(var4);
            FLPVJobUnits.task(var4, FLPVJobUnits.Job.BOT, 1);
         }

         if (this.body != null) {
            SquareBots.swapForRagdoll(this, this.body);
         }

         this.fell(var1);
      }
   }

   protected final void fell(DamageSource var1) {
      BotSense.fell(this, var1.getEntity());
   }

   public int getExperienceReward() {
      return 0;
   }

   public boolean removeWhenFarAway(double var1) {
      return false;
   }

   public boolean canBeLeashed(Player var1) {
      return false;
   }

   public boolean isPushable() {
      return !this.isPassenger() && super.isPushable();
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putString("ConvoySide", this.side().id());
      var1.putInt("ConvoyVariant", this.variant());
      var1.putBoolean("ConvoyDriver", this.isDriver());
      if (this.convoyId != null) {
         var1.putUUID("ConvoyId", this.convoyId);
      }
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      ConvoySide var2 = ConvoySide.byId(var1.getString("ConvoySide"));
      if (var2 != null) {
         this.entityData.set(SIDE, var2.ordinal());
      }

      this.entityData.set(VARIANT, Math.max(0, var1.getInt("ConvoyVariant")));
      this.entityData.set(DRIVER, var1.getBoolean("ConvoyDriver"));
      this.convoyId = var1.hasUUID("ConvoyId") ? var1.getUUID("ConvoyId") : null;
   }
}
