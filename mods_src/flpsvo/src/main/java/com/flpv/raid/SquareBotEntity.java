package com.flpv.raid;

import com.flpv.FLPV;
import com.flpv.convoy.ConvoySide;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.knock.FLPVKnockState;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SquareBotEntity extends ConvoyBotEntity {
   private static final EntityDataAccessor<Boolean> CORPSE = SynchedEntityData.defineId(SquareBotEntity.class, EntityDataSerializers.BOOLEAN);
   private boolean rewarded;
   private boolean paid;
   private String square = "";
   private long deathAt;
   private boolean registered;
   private boolean goalsCleared;
   private Entity ragdoll;
   private SquareBots.Squad squad;

   public SquareBotEntity(EntityType<? extends SquareBotEntity> var1, Level var2) {
      super(var1, var2);
   }

   public static Builder createRaiderAttributes() {
      return ConvoyBotEntity.createAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.FOLLOW_RANGE, 60.0);
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(CORPSE, false);
   }

   public void setup(String var1, boolean var2, double var3, double var5, double var7) {
      SquareBots.Config var9 = SquareBots.config();
      this.init(ConvoySide.USA, null, (float)Math.max(1.0, var9.health), false);
      this.square = var1 == null ? "" : var1;
      this.rewarded = var2;
      this.setCustomName(Component.literal("§8[Мародёр]"));
      this.setCustomNameVisible(false);
      this.setOut(true);
      double var10 = Math.max(6.0, var9.leashRadius);
      this.hold(var3, var5, var7, var10);
      this.restrictTo(BlockPos.containing(var3, var5, var7), (int)var10);
      AttributeInstance var12 = this.getAttribute(Attributes.FOLLOW_RANGE);
      if (var12 != null) {
         var12.setBaseValue(Math.max(8.0, var9.detectRadius));
      }
   }

   @Override
   public boolean isRaider() {
      return true;
   }

   public boolean isCorpse() {
      return (Boolean)this.entityData.get(CORPSE);
   }

   public boolean isRewarded() {
      return this.rewarded;
   }

   public boolean isPaid() {
      return this.paid;
   }

   void setRagdoll(Entity var1) {
      this.ragdoll = var1;
   }

   public Entity ragdoll() {
      return this.ragdoll;
   }

   void markPaid() {
      this.paid = true;
   }

   public String square() {
      return this.square;
   }

   public long deathAt() {
      return this.deathAt;
   }

   UUID lastPlayerAttacker() {
      return this.lastHurtByPlayer != null && this.lastHurtByPlayerTime > 0 ? this.lastHurtByPlayer.getUUID() : null;
   }

   @Override
   public boolean isEnemy(LivingEntity var1) {
      if (var1 instanceof ServerPlayer var2 && var2.isAlive() && !var2.isCreative() && !var2.isSpectator() && !this.isCorpse()) {
         try {
            return !FLPVKnockState.isKnocked(var2.getUUID());
         } catch (Throwable var4) {
            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   public double shootRange() {
      return Math.max(8.0, SquareBots.config().shootRange);
   }

   @Override
   public float aimSpread(float var1) {
      SquareBots.Config var2 = SquareBots.config();
      return (float)Math.min(var2.spreadMax, var2.spreadBase + Math.max(0.0, var1 - 5.0) * var2.spreadPerBlock);
   }

   @Override
   public int reactionTicks() {
      SquareBots.Config var1 = SquareBots.config();
      return this.between(var1.reactionMinTicks, var1.reactionMaxTicks);
   }

   @Override
   public int burstShots() {
      SquareBots.Config var1 = SquareBots.config();
      return Math.max(1, this.between(var1.burstMin, var1.burstMax));
   }

   @Override
   public int burstPause() {
      SquareBots.Config var1 = SquareBots.config();
      return this.between(var1.pauseMinTicks, var1.pauseMaxTicks);
   }

   private int between(int var1, int var2) {
      int var3 = Math.max(0, Math.min(var1, var2));
      int var4 = Math.max(0, Math.max(var1, var2));
      return var3 + this.getRandom().nextInt(var4 - var3 + 1);
   }

   @Override
   public void equipGun() {
      if (!this.isCorpse()) {
         List var1 = SquareBots.config().guns;
         if (var1 != null && !var1.isEmpty()) {
            int var2 = this.getRandom().nextInt(var1.size());

            for (int var3 = 0; var3 < var1.size(); var3++) {
               ResourceLocation var4 = ResourceLocation.tryParse((String)var1.get((var2 + var3) % var1.size()));
               if (var4 != null && !TimelessAPI.getCommonGunIndex(var4).isEmpty()) {
                  int var5 = TimelessAPI.getCommonGunIndex(var4).map(var0 -> var0.getGunData().getAmmoAmount()).filter(var0 -> var0 > 0).orElse(30);
                  ItemStack var6 = GunItemBuilder.create().setId(var4).setCount(1).setAmmoCount(var5).setFireMode(FireMode.AUTO).forceBuild();
                  IGun var7 = IGun.getIGunOrNull(var6);
                  if (var7 != null) {
                     var7.setMaxDummyAmmoAmount(var6, Integer.MAX_VALUE);
                     var7.setDummyAmmoAmount(var6, 9999);
                     this.setItemInHand(InteractionHand.MAIN_HAND, var6);
                     this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
                     return;
                  }
               }
            }
         }

         super.equipGun();
      }
   }

   @Override
   protected void registerGoals() {
      this.goalSelector.addGoal(1, new FloatGoal(this));
      this.footGoals();
      this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isEnemy));
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (!this.registered) {
            this.registered = true;
            SquareBots.track(this);
         }

         if (this.isCorpse()) {
            if (!this.goalsCleared) {
               this.clearGoals();
            }

            if ((this.tickCount + this.getId()) % 20 == 0) {
               this.checkCorpse();
            }
         } else {
            if ((this.tickCount + this.getId()) % 20 == 0) {
               this.dormancy();
            }

            if (this.squad != null && (this.tickCount + this.getId()) % 40 == 0) {
               SquareBots.roam(this.squad);
            }
         }
      }
   }

   void join(SquareBots.Squad var1) {
      this.squad = var1;
   }

   @Override
   public boolean roams() {
      return this.squad != null && SquareBots.config().roamMeters > 0.0;
   }

   private void dormancy() {
      LivingEntity var1 = this.getTarget();
      double var2 = Math.max(16.0, SquareBots.config().detectRadius) * 1.5;
      if (var1 != null && (!this.isEnemy(var1) || var1.level() != this.level() || this.distanceToSqr(var1) > var2 * var2)) {
         this.setTarget(null);
      }

      double var4 = Math.max(16.0, SquareBots.config().dormantRange);
      boolean var6 = this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), var4, EntitySelector.NO_SPECTATORS) == null;
      if (var6 != this.isNoAi()) {
         if (!var6 || this.onGround()) {
            this.setNoAi(var6);
         }
      }
   }

   public boolean checkCorpse() {
      if (this.isCorpse() && !this.isRemoved()) {
         long var1 = (long)(Math.max(0.05, SquareBots.config().corpseMinutes) * 60000.0);
         if (SquareBots.now() - this.deathAt < var1) {
            return false;
         } else {
            this.discard();
            return true;
         }
      } else {
         return false;
      }
   }

   void expireNow() {
      this.deathAt = -2305843009213693952L;
   }

   private void clearGoals() {
      this.goalsCleared = true;
      this.goalSelector.removeAllGoals(var0 -> true);
      this.targetSelector.removeAllGoals(var0 -> true);
      this.getNavigation().stop();
   }

   @Override
   public boolean hurt(DamageSource var1, float var2) {
      if (this.isCorpse()) {
         if (!this.level().isClientSide && var1.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.discard();
         }

         return false;
      } else {
         return var1.getEntity() instanceof SquareBotEntity ? false : super.hurt(var1, var2);
      }
   }

   @Override
   public void die(DamageSource var1) {
      if (this.level().isClientSide) {
         super.die(var1);
      } else if (!this.isCorpse() && !this.isRemoved()) {
         this.fell(var1);

         try {
            SquareBots.onDeath(this, var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("SquareBots: reward/loot of a raider failed: {}", var3.toString());
         }

         this.becomeCorpse();
         if (this.ragdoll != null) {
            SquareBots.swapForRagdoll(this, this.ragdoll);
         }
      }
   }

   void becomeCorpse() {
      this.entityData.set(CORPSE, true);
      this.deathAt = SquareBots.now();
      this.setHealth(this.getMaxHealth());
      this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
      this.setTarget(null);
      this.setAggressive(false);
      this.getNavigation().stop();
      this.clearHold();
      this.clearRestriction();
      this.clearFire();
      this.setNoAi(false);
      this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y), 0.0);
      this.setCustomName(Component.literal("§7Тело мародёра"));
      SquareBots.noteCorpse(this);
   }

   public void setTarget(LivingEntity var1) {
      if (var1 == null || !this.isCorpse()) {
         super.setTarget(var1);
      }
   }

   protected boolean isImmobile() {
      return this.isCorpse() || super.isImmobile();
   }

   public boolean isPickable() {
      return !this.isCorpse() && super.isPickable();
   }

   @Override
   public boolean isPushable() {
      return !this.isCorpse() && super.isPushable();
   }

   protected void pushEntities() {
      if (!this.isCorpse()) {
         super.pushEntities();
      }
   }

   public boolean isAttackable() {
      return !this.isCorpse() && super.isAttackable();
   }

   public boolean canBeSeenAsEnemy() {
      return !this.isCorpse() && super.canBeSeenAsEnemy();
   }

   public boolean shouldBeSaved() {
      return this.isCorpse() && super.shouldBeSaved();
   }

   public boolean startRiding(Entity var1, boolean var2) {
      return false;
   }

   @Override
   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putBoolean("RaidCorpse", this.isCorpse());
      var1.putLong("RaidDeathAt", this.deathAt);
      var1.putString("RaidSquare", this.square);
      var1.putBoolean("RaidRewarded", this.rewarded);
      var1.putBoolean("RaidPaid", this.paid);
   }

   @Override
   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      this.entityData.set(CORPSE, var1.getBoolean("RaidCorpse"));
      this.deathAt = var1.getLong("RaidDeathAt");
      this.square = var1.getString("RaidSquare");
      this.rewarded = var1.getBoolean("RaidRewarded");
      this.paid = var1.getBoolean("RaidPaid");
   }
}
