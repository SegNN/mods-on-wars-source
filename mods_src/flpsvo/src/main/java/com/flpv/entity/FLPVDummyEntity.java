package com.flpv.entity;

import com.flpv.FLPV;
import com.flpv.economy.FLPVFactoryManager;
import com.flpv.economy.FLPVMineManager;
import com.flpv.economy.FLPVWarehouse;
import com.flpv.exam.FLPVExams;
import com.flpv.gunsmith.FLPVGunsmith;
import com.flpv.haul.FLPVTrucker;
import com.flpv.housing.FLPVHousing;
import com.flpv.lumber.FLPVLumber;
import com.flpv.org.FLPVOrgs;
import com.flpv.pbr.FLPVPbr;
import com.flpv.perebiv.FLPVPerebiv;
import com.flpv.server.FLPVHelperNpc;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVRental;
import com.flpv.server.interaction.FLPVDummyManager;
import com.flpv.server.interaction.FLPVRecruiterSessions;
import com.flpv.supplier.FLPVNeutralTrader;
import com.flpv.weed.FLPVWeedDealer;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public class FLPVDummyEntity extends LivingEntity implements IEntityAdditionalSpawnData {
   private static final EntityDataAccessor<String> SKIN_NAME = SynchedEntityData.defineId(FLPVDummyEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> NPC_ROLE = SynchedEntityData.defineId(FLPVDummyEntity.class, EntityDataSerializers.INT);
   public static final int ROLE_BOT = 0;
   public static final int ROLE_RECRUITER = 1;
   public static final int ROLE_FACTORY = 2;
   public static final int ROLE_MINE = 3;
   public static final int ROLE_WAREHOUSE = 4;
   public static final int ROLE_HELPER = 5;
   public static final int ROLE_PLANT = 6;
   public static final int ROLE_TRUCKER = 7;
   public static final int ROLE_PEREBIV = 8;
   public static final int ROLE_WEED_DEALER = 9;
   public static final int ROLE_GUNSMITH = 10;
   public static final int ROLE_LICENSER = 11;
   public static final int ROLE_HOUSING = 12;
   public static final int ROLE_PBR = 13;
   public static final int ROLE_LUMBER = 14;
   public static final int ROLE_RENT = 15;
   public static final int ROLE_TRADER = 16;
   private static final EntityDataAccessor<Integer> NPC_UNIT = SynchedEntityData.defineId(FLPVDummyEntity.class, EntityDataSerializers.INT);
   private boolean zoneSet = false;
   private double zoneX;
   private double zoneY;
   private double zoneZ;
   private static final EntityDataAccessor<Integer> FACTION_ID = SynchedEntityData.defineId(FLPVDummyEntity.class, EntityDataSerializers.INT);
   private String pmcOrg = "";
   private static final double NOTICE_RANGE = 6.0;
   private static final int REACTION_TICKS = 10;
   private static final int GIVE_UP_TICKS = 40;
   private static final float HEAD_SPEED = 9.0F;
   private static final float HEAD_PITCH_SPEED = 4.0F;
   private static final float BODY_SPEED = 3.2F;
   private static final float HEAD_LIMIT = 75.0F;
   private static final float BODY_FOLLOW_AT = 42.0F;
   private static final float BODY_DONE_AT = 10.0F;
   private float headGoalYaw;
   private float headGoalPitch;
   private float bodyGoalYaw;
   private boolean bodyTurning;
   private boolean lookInitialized;
   private int attentionTicks;
   private int absentTicks = 1000;
   private int lookTimer;
   private Player noticed;
   private boolean legacyTerminal;
   private static final double HOME_JUMP = 3.0;
   private double homeX;
   private double homeY;
   private double homeZ;
   private boolean homeSet;
   private final SimpleContainer searchContainer = new SimpleContainer(27);
   private boolean searchSeeded = false;
   private int walletDollars = 0;
   private int walletMaterials = 0;
   private final NonNullList<ItemStack> armorItems = NonNullList.withSize(4, ItemStack.EMPTY);
   private final NonNullList<ItemStack> handItems = NonNullList.withSize(2, ItemStack.EMPTY);

   public FLPVDummyEntity(EntityType<? extends LivingEntity> var1, Level var2) {
      super(var1, var2);
      this.setInvulnerable(true);
      this.setNoGravity(false);
      this.setCustomNameVisible(true);
   }

   public static Builder createAttributes() {
      return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 100.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SKIN_NAME, "Test_Player");
      this.entityData.define(NPC_ROLE, 0);
      this.entityData.define(FACTION_ID, 0);
      this.entityData.define(NPC_UNIT, 0);
   }

   public int getUnitId() {
      return (Integer)this.entityData.get(NPC_UNIT);
   }

   public void setUnitId(int var1) {
      this.entityData.set(NPC_UNIT, Math.max(0, var1));
   }

   public String getSkinName() {
      return (String)this.entityData.get(SKIN_NAME);
   }

   public void setSkinName(String var1) {
      this.entityData.set(SKIN_NAME, var1 != null ? var1 : "Test_Player");
   }

   public boolean isRecruiter() {
      return this.npcRole() == 1;
   }

   public void setRecruiter(boolean var1) {
      this.setNpcRole(var1 ? 1 : 0);
   }

   public int npcRole() {
      return (Integer)this.entityData.get(NPC_ROLE);
   }

   public void setNpcRole(int var1) {
      this.entityData.set(NPC_ROLE, var1);
   }

   public boolean isFactory() {
      return this.npcRole() == 2;
   }

   public boolean isMine() {
      return this.npcRole() == 3;
   }

   public boolean isWarehouse() {
      return this.npcRole() == 4;
   }

   public boolean isHelper() {
      return this.npcRole() == 5;
   }

   public boolean isPlant() {
      return this.npcRole() == 6;
   }

   public boolean isTrucker() {
      return this.npcRole() == 7;
   }

   public boolean isPerebiv() {
      return this.npcRole() == 8;
   }

   public boolean isWeedDealer() {
      return this.npcRole() == 9;
   }

   public boolean isGunsmith() {
      return this.npcRole() == 10;
   }

   public boolean isLicenser() {
      return this.npcRole() == 11;
   }

   public boolean isPbr() {
      return this.npcRole() == 13;
   }

   public boolean isTrader() {
      return this.npcRole() == 16;
   }

   public boolean isRent() {
      return this.npcRole() == 15;
   }

   public boolean isLumber() {
      return this.npcRole() == 14;
   }

   public boolean isHousing() {
      return this.npcRole() == 12;
   }

   public boolean isServiceNpc() {
      return this.npcRole() != 0;
   }

   public boolean hasDeliveryZone() {
      return this.zoneSet;
   }

   public Vec3 deliveryZone() {
      return this.zoneSet ? new Vec3(this.zoneX, this.zoneY, this.zoneZ) : this.position();
   }

   public void setDeliveryZone(double var1, double var3, double var5) {
      this.zoneSet = true;
      this.zoneX = var1;
      this.zoneY = var3;
      this.zoneZ = var5;
   }

   public String pmcOrg() {
      return this.pmcOrg;
   }

   public void setPmcOrg(String var1) {
      this.pmcOrg = var1 == null ? "" : var1;
   }

   public boolean pmcAllows(ServerPlayer var1) {
      if (!this.pmcOrg.isEmpty() && var1 != null && !var1.hasPermissions(2)) {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var1.getUUID());
         if (var2 == null) {
            return false;
         } else if (var2.id.equals(this.pmcOrg)) {
            return true;
         } else if (var2.isPmc() && FLPVOrgs.isGreeceName(var2.name) && FLPVOrgs.byId(this.pmcOrg) == null) {
            this.pmcOrg = var2.id;
            return true;
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   public int getFactionId() {
      return (Integer)this.entityData.get(FACTION_ID);
   }

   public void setFactionId(int var1) {
      this.entityData.set(FACTION_ID, var1);
   }

   public boolean isInvulnerable() {
      return true;
   }

   public boolean isInvulnerableTo(DamageSource var1) {
      return true;
   }

   public boolean hurt(DamageSource var1, float var2) {
      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   public boolean skipAttackInteraction(Entity var1) {
      return true;
   }

   public void moveTo(double var1, double var3, double var5, float var7, float var8) {
      super.moveTo(var1, var3, var5, var7, var8);
      if (!this.level().isClientSide && this.isServiceNpc()) {
         boolean var9 = this.homeSet && (Math.abs(this.homeX - var1) > 0.01 || Math.abs(this.homeY - var3) > 0.01 || Math.abs(this.homeZ - var5) > 0.01);
         this.homeX = var1;
         this.homeY = var3;
         this.homeZ = var5;
         this.homeSet = true;
         if (var9) {
            FLPV.LOGGER.info("[NPC] «{}» перенесён: новое место {} {} {}", new Object[]{this.getSkinName(), (int)var1, (int)var3, (int)var5});
         }
      }
   }

   private void holdHome() {
      if (!this.homeSet) {
         this.homeX = this.getX();
         this.homeY = this.getY();
         this.homeZ = this.getZ();
         this.homeSet = true;
      } else {
         double var1 = this.getX() - this.homeX;
         double var3 = this.getY() - this.homeY;
         double var5 = this.getZ() - this.homeZ;
         double var7 = var1 * var1 + var3 * var3 + var5 * var5;
         if (var7 > 1.0E-4) {
            this.setPos(this.homeX, this.homeY, this.homeZ);
         }

         if (this.getDeltaMovement().lengthSqr() > 0.0) {
            this.setDeltaMovement(Vec3.ZERO);
         }
      }
   }

   public boolean isPushedByFluid() {
      return !this.isServiceNpc() && super.isPushedByFluid();
   }

   public boolean ignoreExplosion() {
      return this.isServiceNpc() || super.ignoreExplosion();
   }

   public void knockback(double var1, double var3, double var5) {
      if (!this.isServiceNpc()) {
         super.knockback(var1, var3, var5);
      }
   }

   public void push(double var1, double var3, double var5) {
      if (!this.isServiceNpc()) {
         super.push(var1, var3, var5);
      }
   }

   public void travel(Vec3 var1) {
      if (!this.homeSet || this.level().isClientSide || !this.isServiceNpc()) {
         super.travel(var1);
      }
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide && this.isServiceNpc()) {
         this.holdHome();
      }

      if (!this.level().isClientSide && this.tickCount % 200 == 17) {
         FLPVPoi.remember(this);
      }

      if (this.legacyTerminal && !this.level().isClientSide) {
         FLPV.LOGGER
            .info(
               "[Завод] Терминал завода «{}» [{} {} {}] убран из мира: терминалов больше нет (завод — это зона, /factoryzone).",
               new Object[]{this.getSkinName(), (int)this.getX(), (int)this.getY(), (int)this.getZ()}
            );
         this.discard();
      } else {
         if (!this.level().isClientSide && this.isServiceNpc()) {
            this.updateLook();
            if (this.isHelper() && this.pmcOrg.isEmpty() && this.tickCount % 40 == 7) {
               FLPVDummyManager.adaptSide(this);
            }
         }
      }
   }

   private void updateLook() {
      float var1 = this.getYRot();
      if (!this.lookInitialized) {
         this.lookInitialized = true;
         this.headGoalYaw = var1;
         this.headGoalPitch = 0.0F;
         this.bodyGoalYaw = var1;
         this.lookTimer = 20 + this.random.nextInt(60);
      }

      if ((this.tickCount + this.getId()) % 4 == 0) {
         Player var2 = this.level().getNearestPlayer(this, 6.0);
         this.noticed = var2 != null && var2.isAlive() && !var2.isSpectator() && this.hasLineOfSight(var2) ? var2 : null;
      }

      Player var9 = this.noticed != null && this.noticed.isAlive() && !this.noticed.isRemoved() && !this.noticed.isSpectator() ? this.noticed : null;
      if (var9 != null) {
         this.absentTicks = 0;
         this.attentionTicks++;
         if (this.attentionTicks == 10 || this.attentionTicks > 10 && --this.lookTimer <= 0) {
            this.aimAt(var9, var1);
            this.lookTimer = 70 + this.random.nextInt(70);
         }
      } else {
         this.attentionTicks = 0;
         this.absentTicks++;
         if (this.absentTicks == 40) {
            this.headGoalYaw = var1;
            this.headGoalPitch = 0.0F;
            this.lookTimer = 50 + this.random.nextInt(60);
         } else if (this.absentTicks > 40 && --this.lookTimer <= 0) {
            this.idleGlance(var1);
         }
      }

      float var3 = this.getYHeadRot();
      float var4 = Mth.wrapDegrees(this.headGoalYaw - var1);
      float var5 = var1 + Mth.clamp(var4, -75.0F, 75.0F);
      var3 = Mth.approachDegrees(var3, var5, 9.0F);
      float var6 = Mth.wrapDegrees(var3 - var1);
      if (var6 > 75.0F) {
         var3 = var1 + 75.0F;
      }

      if (var6 < -75.0F) {
         var3 = var1 - 75.0F;
      }

      float var7 = Math.abs(Mth.wrapDegrees(var3 - var1));
      if (!this.bodyTurning && var7 >= 42.0F) {
         this.bodyTurning = true;
      }

      if (this.bodyTurning) {
         float var8 = Math.abs(Mth.wrapDegrees(this.bodyGoalYaw - var1)) > 1.0F ? this.bodyGoalYaw : var3;
         var1 = Mth.approachDegrees(var1, var8, 3.2F);
         if (Math.abs(Mth.wrapDegrees(var3 - var1)) <= 10.0F || Math.abs(Mth.wrapDegrees(var8 - var1)) < 0.5F) {
            this.bodyTurning = false;
         }
      }

      float var11 = Mth.approach(this.getXRot(), this.headGoalPitch, 4.0F);
      this.setYRot(var1);
      this.setYBodyRot(var1);
      this.setYHeadRot(var3);
      this.setXRot(var11);
   }

   private void aimAt(Player var1, float var2) {
      double var3 = var1.getX() - this.getX();
      double var5 = var1.getZ() - this.getZ();
      double var7 = var1.getEyeY() - this.getEyeY();
      float var9 = (float)(Mth.atan2(var5, var3) * (180.0 / Math.PI)) - 90.0F;
      float var10 = (float)(-(Mth.atan2(var7, Math.sqrt(var3 * var3 + var5 * var5)) * (180.0 / Math.PI)));
      this.headGoalYaw = var9;
      this.headGoalPitch = Mth.clamp(var10, -25.0F, 25.0F);
      this.bodyGoalYaw = var9;
   }

   private void idleGlance(float var1) {
      int var2 = this.random.nextInt(100);
      float var3 = this.random.nextBoolean() ? 1.0F : -1.0F;
      if (var2 < 30) {
         this.headGoalYaw = var1;
         this.headGoalPitch = 0.0F;
      } else if (var2 < 78) {
         this.headGoalYaw = var1 + var3 * (14.0F + this.random.nextInt(28));
         this.headGoalPitch = -8.0F + this.random.nextInt(15);
      } else {
         float var4 = var3 * (55.0F + this.random.nextInt(60));
         this.headGoalYaw = var1 + var4;
         this.bodyGoalYaw = var1 + var4;
         this.headGoalPitch = -4.0F + this.random.nextInt(9);
      }

      this.lookTimer = 50 + this.random.nextInt(110);
   }

   public InteractionResult interact(Player var1, InteractionHand var2) {
      if (var2 != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         if (var1 instanceof ServerPlayer var3) {
            if (this.isServiceNpc()) {
               if (var3.distanceToSqr(this) <= 36.0) {
                  if (!this.pmcAllows(var3)) {
                     FLPVOrgs.Org var4 = FLPVOrgs.byId(this.pmcOrg);
                     var3.sendSystemMessage(Component.literal("§c[ЧВК] Это NPC ЧВК «" + (var4 == null ? "?" : var4.name) + "»: им пользуются только её бойцы."));
                     return InteractionResult.SUCCESS;
                  }

                  switch (this.npcRole()) {
                     case 1:
                        FLPVRecruiterSessions.begin(var3, this);
                     case 2:
                     default:
                        break;
                     case 3:
                        FLPVMineManager.open(var3, this);
                        break;
                     case 4:
                        FLPVWarehouse.open(var3, this);
                        break;
                     case 5:
                        FLPVHelperNpc.open(var3, this);
                        break;
                     case 6:
                        FLPVFactoryManager.open(var3, this);
                        break;
                     case 7:
                        FLPVTrucker.open(var3, this);
                        break;
                     case 8:
                        FLPVPerebiv.open(var3, this);
                        break;
                     case 9:
                        FLPVWeedDealer.open(var3, this);
                        break;
                     case 10:
                        FLPVGunsmith.open(var3, this);
                        break;
                     case 11:
                        FLPVExams.open(var3, this);
                        break;
                     case 12:
                        FLPVHousing.open(var3, this);
                        break;
                     case 13:
                        FLPVPbr.open(var3, this);
                        break;
                     case 14:
                        FLPVLumber.npcMenu(var3, this);
                        break;
                     case 15:
                        FLPVRental.open(var3, this);
                        break;
                     case 16:
                        FLPVNeutralTrader.open(var3, this);
                  }
               }
            } else {
               var3.sendSystemMessage(Component.literal("§6[FLPV] Бот §e" + this.getSkinName() + " §7(Хитбокс: ✓, Модель: ✓)"));
            }
         }

         return InteractionResult.SUCCESS;
      }
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putString("SkinName", this.getSkinName());
      var1.putInt("NpcRole", this.npcRole());
      var1.putBoolean("IsRecruiter", this.isRecruiter());
      if (this.zoneSet) {
         var1.putDouble("ZoneX", this.zoneX);
         var1.putDouble("ZoneY", this.zoneY);
         var1.putDouble("ZoneZ", this.zoneZ);
      }

      var1.putInt("FactionId", this.getFactionId());
      var1.putInt("NpcUnit", this.getUnitId());
      if (!this.pmcOrg.isEmpty()) {
         var1.putString("PmcOrg", this.pmcOrg);
      }

      var1.put("SearchInv", this.searchContainer.createTag());
      var1.putBoolean("SearchSeeded", this.searchSeeded);
      var1.putInt("WalletDollars", this.walletDollars);
      var1.putInt("WalletMaterials", this.walletMaterials);
      if (this.homeSet) {
         var1.putDouble("HomeX", this.homeX);
         var1.putDouble("HomeY", this.homeY);
         var1.putDouble("HomeZ", this.homeZ);
      }
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      if (var1.contains("SkinName")) {
         this.setSkinName(var1.getString("SkinName"));
      }

      if (var1.contains("NpcRole")) {
         this.setNpcRole(var1.getInt("NpcRole"));
      } else if (var1.contains("IsRecruiter")) {
         this.setRecruiter(var1.getBoolean("IsRecruiter"));
      }

      if (this.npcRole() == 2) {
         this.legacyTerminal = true;
      }

      if (var1.contains("ZoneX")) {
         this.setDeliveryZone(var1.getDouble("ZoneX"), var1.getDouble("ZoneY"), var1.getDouble("ZoneZ"));
      }

      if (var1.contains("FactionId")) {
         this.setFactionId(var1.getInt("FactionId"));
      }

      if (var1.contains("NpcUnit")) {
         this.setUnitId(var1.getInt("NpcUnit"));
      }

      this.pmcOrg = var1.contains("PmcOrg") ? var1.getString("PmcOrg") : "";
      if (var1.contains("SearchInv", 9)) {
         this.searchContainer.fromTag(var1.getList("SearchInv", 10));
      }

      this.searchSeeded = var1.getBoolean("SearchSeeded");
      this.walletDollars = Math.max(0, var1.getInt("WalletDollars"));
      this.walletMaterials = Math.max(0, var1.getInt("WalletMaterials"));
      if (var1.contains("HomeX")) {
         this.homeX = var1.getDouble("HomeX");
         this.homeY = var1.getDouble("HomeY");
         this.homeZ = var1.getDouble("HomeZ");
         this.homeSet = true;
      }
   }

   public SimpleContainer getSearchContainer() {
      return this.searchContainer;
   }

   public void addWallet(int var1, int var2) {
      this.walletDollars = (int)Math.min(2147483647L, (long)this.walletDollars + Math.max(0, var1));
      this.walletMaterials = (int)Math.min(2147483647L, (long)this.walletMaterials + Math.max(0, var2));
   }

   public int walletDollars() {
      return this.walletDollars;
   }

   public int walletMaterials() {
      return this.walletMaterials;
   }

   public void clearWallet() {
      this.walletDollars = 0;
      this.walletMaterials = 0;
   }

   public void seedTestLoot() {
      if (!this.searchSeeded && !this.isServiceNpc()) {
         this.searchSeeded = true;
         this.searchContainer.setItem(0, new ItemStack(Items.BREAD, 8));
         this.searchContainer.setItem(1, new ItemStack(Items.IRON_INGOT, 5));
         this.searchContainer.setItem(2, new ItemStack(Items.GOLD_INGOT, 2));
         this.searchContainer.setItem(3, new ItemStack(Items.COMPASS, 1));
         this.searchContainer.setItem(4, new ItemStack(Items.COOKED_BEEF, 4));
      }
   }

   public Iterable<ItemStack> getArmorSlots() {
      return this.armorItems;
   }

   public Iterable<ItemStack> getHandSlots() {
      return this.handItems;
   }

   public ItemStack getItemBySlot(EquipmentSlot var1) {
      return switch (var1.getType()) {
         case HAND -> (ItemStack)this.handItems.get(var1.getIndex());
         case ARMOR -> (ItemStack)this.armorItems.get(var1.getIndex());
         default -> throw new IncompatibleClassChangeError();
      };
   }

   public void setItemSlot(EquipmentSlot var1, ItemStack var2) {
      this.verifyEquippedItem(var2);
      switch (var1.getType()) {
         case HAND:
            this.handItems.set(var1.getIndex(), var2);
            break;
         case ARMOR:
            this.armorItems.set(var1.getIndex(), var2);
      }
   }

   public HumanoidArm getMainArm() {
      return HumanoidArm.RIGHT;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void writeSpawnData(FriendlyByteBuf var1) {
      var1.writeUtf(this.getSkinName() != null ? this.getSkinName() : "Test_Player");
      var1.writeInt(this.npcRole());
      var1.writeInt(this.getFactionId());
   }

   public void readSpawnData(FriendlyByteBuf var1) {
      this.setSkinName(var1.readUtf());
      this.setNpcRole(var1.readInt());
      this.setFactionId(var1.readInt());
   }

   public boolean isPushable() {
      return false;
   }

   protected void doPush(Entity var1) {
   }
}
