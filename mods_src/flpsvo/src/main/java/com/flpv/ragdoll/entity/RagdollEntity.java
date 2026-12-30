package com.flpv.ragdoll.entity;

import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.convoy.bot.BotLook;
import com.flpv.network.FLPVNetwork;
import com.flpv.ragdoll.api.BoneHit;
import com.flpv.ragdoll.api.BoneHittable;
import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.api.HumanoidSkeleton;
import com.flpv.ragdoll.api.RagdollPose;
import com.flpv.ragdoll.core.PhysicsWorld;
import com.flpv.ragdoll.net.FLPVRagdollPosePacket;
import com.flpv.ragdoll.server.RagdollSurroundings;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class RagdollEntity extends LivingEntity implements BoneHittable {
   public static final int MAX_CURIO_ITEMS = 16;
   private static final EntityDataAccessor<Optional<UUID>> OWNER_ID = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.OPTIONAL_UUID);
   private static final EntityDataAccessor<String> OWNER_NAME = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<ItemStack> MAIN_HAND_ITEM = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<ItemStack> OFF_HAND_ITEM = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<ItemStack> FEET_ITEM = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<ItemStack> LEGS_ITEM = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<ItemStack> CHEST_ITEM = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<ItemStack> HEAD_ITEM = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<Boolean> DATA_IS_CORPSE = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<ItemStack>[] CURIO_ITEMS = createCurioData();
   private final RagdollPose pose = new RagdollPose(6);
   private long[] boneHandles = new long[0];
   private PhysicsWorld physics;
   private long shellId;
   private int despawnTicks = 3600;
   private final SimpleContainer corpseInventory = new SimpleContainer(54);
   private BotLook bot;
   private float[] last;
   private float[] sent;
   private int still;
   private int silent;
   private boolean laid;
   private static final boolean LET_GO = !"false".equals(System.getProperty("flpv.ragdollDespawn"));

   private static EntityDataAccessor<ItemStack>[] createCurioData() {
      EntityDataAccessor[] var0 = new EntityDataAccessor[16];

      for (int var1 = 0; var1 < var0.length; var1++) {
         var0[var1] = SynchedEntityData.defineId(RagdollEntity.class, EntityDataSerializers.ITEM_STACK);
      }

      return var0;
   }

   public RagdollEntity(EntityType<? extends RagdollEntity> var1, Level var2) {
      super(var1, var2);
      this.noPhysics = true;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(OWNER_ID, Optional.empty());
      this.entityData.define(OWNER_NAME, "");
      this.entityData.define(MAIN_HAND_ITEM, ItemStack.EMPTY);
      this.entityData.define(OFF_HAND_ITEM, ItemStack.EMPTY);
      this.entityData.define(FEET_ITEM, ItemStack.EMPTY);
      this.entityData.define(LEGS_ITEM, ItemStack.EMPTY);
      this.entityData.define(CHEST_ITEM, ItemStack.EMPTY);
      this.entityData.define(HEAD_ITEM, ItemStack.EMPTY);
      this.entityData.define(DATA_IS_CORPSE, false);

      for (EntityDataAccessor var4 : CURIO_ITEMS) {
         this.entityData.define(var4, ItemStack.EMPTY);
      }
   }

   public static Builder createAttributes() {
      return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 1024.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   public void setOwnerProfile(GameProfile var1) {
      if (var1 != null) {
         this.bot = BotLook.of(var1);
         this.entityData.set(OWNER_ID, Optional.ofNullable(var1.getId()));
         this.entityData.set(OWNER_NAME, var1.getName() == null ? "" : var1.getName());
      }
   }

   public GameProfile ownerProfile() {
      Optional<UUID> var1 = (Optional<UUID>)this.entityData.get(OWNER_ID);
      return var1.<GameProfile>map(var1x -> new GameProfile(var1x, (String)this.entityData.get(OWNER_NAME))).orElse(null);
   }

   public String getOwnerName() {
      return (String)this.entityData.get(OWNER_NAME);
   }

   public void setCurioItems(List<ItemStack> var1) {
      for (int var2 = 0; var2 < CURIO_ITEMS.length; var2++) {
         ItemStack var3 = var1 != null && var2 < var1.size() ? (ItemStack)var1.get(var2) : ItemStack.EMPTY;
         this.entityData.set(CURIO_ITEMS[var2], var3 == null ? ItemStack.EMPTY : var3.copy());
      }
   }

   public List<ItemStack> curioItems() {
      ArrayList var1 = new ArrayList(CURIO_ITEMS.length);

      for (EntityDataAccessor var5 : CURIO_ITEMS) {
         ItemStack var6 = (ItemStack)this.entityData.get(var5);
         if (!var6.isEmpty()) {
            var1.add(var6);
         }
      }

      return var1;
   }

   public SimpleContainer getCorpseInventory() {
      return this.corpseInventory;
   }

   public boolean isCorpse() {
      return (Boolean)this.entityData.get(DATA_IS_CORPSE);
   }

   public void markAsCorpse() {
      this.entityData.set(DATA_IS_CORPSE, true);
      this.despawnTicks = 12000;
   }

   public void setCorpse(boolean var1) {
      if (var1) {
         this.markAsCorpse();
      } else {
         this.entityData.set(DATA_IS_CORPSE, false);
      }
   }

   public boolean isKnockedLiving() {
      return this.isVehicle() && this.getFirstPassenger() instanceof Player;
   }

   public void populateCorpseInventory(Player var1) {
      this.markAsCorpse();
      int var2 = 0;

      for (int var3 = 0; var3 < var1.getInventory().getContainerSize() && var2 < 54; var3++) {
         ItemStack var4 = var1.getInventory().getItem(var3);
         if (!var4.isEmpty()) {
            this.corpseInventory.setItem(var2++, var4.copy());
         }
      }

      for (ItemStack var6 : this.curioItems()) {
         if (!var6.isEmpty() && var2 < 54) {
            this.corpseInventory.setItem(var2++, var6.copy());
         }
      }
   }

   public void openLootMenu(ServerPlayer var1) {
      if (var1 != null && !this.level().isClientSide) {
         if (!(var1.distanceToSqr(this) > 64.0)) {
            String var2 = this.bot != null ? this.bot.kind().title : (this.getOwnerName().isEmpty() ? "Боец" : this.getOwnerName());
            NetworkHooks.openScreen(
               var1,
               new SimpleMenuProvider((var1x, var2x, var3) -> new ReforgerInventoryMenu(var1x, var2x, this), Component.literal("Труп: " + var2)),
               var2x -> {
                  var2x.writeInt(this.getId());
                  var2x.writeInt(this.corpseInventory.getContainerSize());
                  var2x.writeUtf(var2);
               }
            );
         }
      }
   }

   public RagdollPose pose() {
      return this.pose;
   }

   public long shellId() {
      return this.shellId;
   }

   public long[] boneHandles() {
      return this.boneHandles;
   }

   public PhysicsWorld physicsWorld() {
      return this.physics;
   }

   public void bindPhysics(PhysicsWorld var1, long[] var2, long var3) {
      this.physics = var1;
      this.boneHandles = var2;
      this.shellId = var3;
      this.pose.setOrigin(var1.origin());
      this.physics.readPoses(var2, this.pose);
   }

   public void setDespawnTicks(int var1) {
      this.despawnTicks = var1;
   }

   public int getDespawnTicks() {
      return this.despawnTicks;
   }

   public void acceptClientPose(Vec3 var1, float[] var2) {
      this.pose.setOrigin(var1);
      this.pose.setNetworkBones(var2);
      this.applyPoseToEntity();
   }

   public void applyPoseToEntity() {
      AABB var1 = this.pose.bounds();
      Vec3 var2 = var1.getCenter();
      this.setPos(var2.x, var1.minY, var2.z);
      this.setBoundingBox(var1.inflate(0.2));
   }

   public void launch(Vec3 var1, Vec3 var2) {
      if (this.physics != null && this.boneHandles.length > BonePart.TORSO.index()) {
         this.physics.queueImpulse(this.boneHandles[BonePart.TORSO.index()], var1, this.pose.bonePos(BonePart.TORSO));
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.physics != null && this.boneHandles.length > 0) {
            RagdollSurroundings.tick(this);
            if (this.physics != null) {
               this.physics.readPoses(this.boneHandles, this.pose);
            }
         }

         if (this.physics != null && this.boneHandles.length > 0 || this.laid) {
            this.applyPoseToEntity();
            float[] var1 = this.pose.networkBones();
            this.still = moved(this.last, var1, 0.002F) ? 0 : this.still + 1;
            this.last = var1;
            if (++this.silent >= 20 || moved(this.sent, var1, 0.004F)) {
               this.silent = 0;
               this.sent = var1;
               FLPVRagdollPosePacket var2 = new FLPVRagdollPosePacket(this.getId(), this.pose.origin(), var1);
               FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), var2);
               if (this.getFirstPassenger() instanceof ServerPlayer var3) {
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), var2);
               }
            }
         }

         if (!this.isKnockedLiving()) {
            if (this.isCorpse() && this.bot == null && this.corpseInventory.isEmpty() && this.despawnTicks > 1200) {
               this.despawnTicks = 1200;
            }

            if (this.despawnTicks > 0) {
               this.despawnTicks--;
               if (this.despawnTicks <= 0) {
                  this.discard();
                  return;
               }
            }
         }
      }
   }

   public boolean isBot() {
      return this.bot != null;
   }

   public void lieAt(Vec3 var1, boolean var2) {
      PhysicsWorld var3 = this.physics;
      if (var3 != null) {
         float var4 = 0.0F;

         for (int var5 = 0; var5 < 4; var5++) {
            var4 = (float)((Math.PI / 2) * var5);
            if (this.free(var1.add(Math.sin(var4) * 0.8, 0.3, Math.cos(var4) * 0.8))
               && this.free(var1.add(-Math.sin(var4) * 0.8, 0.3, -Math.cos(var4) * 0.8))) {
               break;
            }
         }

         Quaternionf var12 = new Quaternionf().rotateY(var4).rotateX((float) (Math.PI / 2));
         Vec3 var6 = var1.add(-Math.sin(var4) * 0.85, 0.16, -Math.cos(var4) * 0.85);
         var3.despawn(this.boneHandles, this.shellId);
         this.laid = var2;
         if (!var2) {
            this.bindPhysics(var3, var3.spawnHumanoid(var6, var12, Vec3.ZERO), this.shellId);
         } else {
            this.physics = null;
            this.boneHandles = new long[0];
            float[] var7 = this.pose.raw();
            float[] var8 = HumanoidSkeleton.bones();
            Vec3 var9 = var6.subtract(this.pose.origin());

            for (int var10 = 0; var10 < this.pose.boneCount(); var10++) {
               Vector3f var11 = var12.transform(new Vector3f(var8[var10 * 11], var8[var10 * 11 + 1], var8[var10 * 11 + 2]));
               var7[var10 * 10] = var11.x + (float)var9.x;
               var7[var10 * 10 + 1] = var11.y + (float)var9.y;
               var7[var10 * 10 + 2] = var11.z + (float)var9.z;
               var7[var10 * 10 + 3] = var12.x;
               var7[var10 * 10 + 4] = var12.y;
               var7[var10 * 10 + 5] = var12.z;
               var7[var10 * 10 + 6] = var12.w;
            }
         }
      }
   }

   private boolean free(Vec3 var1) {
      BlockPos var2 = BlockPos.containing(var1);
      return !this.level().getBlockState(var2).isCollisionShapeFullBlock(this.level(), var2);
   }

   protected Component getTypeName() {
      GameProfile var1 = this.ownerProfile();
      BotLook var2 = var1 == null ? null : BotLook.of(var1);
      return Component.literal(var2 != null ? var2.kind().title : (this.getOwnerName().isEmpty() ? "Боец" : this.getOwnerName()));
   }

   public int still() {
      return this.still;
   }

   private static boolean moved(float[] var0, float[] var1, float var2) {
      if (var0 != null && var0.length == var1.length) {
         for (int var3 = 0; var3 < var1.length; var3++) {
            if (Math.abs(var0[var3] - var1[var3]) > var2) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public void startSeenByPlayer(ServerPlayer var1) {
      super.startSeenByPlayer(var1);
      if (this.sent != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new FLPVRagdollPosePacket(this.getId(), this.pose.origin(), this.sent));
      }
   }

   public boolean shouldBeSaved() {
      return this.bot == null && super.shouldBeSaved();
   }

   public void remove(RemovalReason var1) {
      super.remove(var1);
      PhysicsWorld var2 = this.physics;
      long[] var3 = this.boneHandles;
      this.physics = null;
      this.boneHandles = new long[0];
      if (var2 != null && var3.length > 0 && !this.level().isClientSide && LET_GO) {
         var2.despawn(var3, this.shellId);
      }
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isAttackable() {
      return true;
   }

   public InteractionResult interactAt(Player var1, Vec3 var2, InteractionHand var3) {
      if (var3 == InteractionHand.MAIN_HAND) {
         if (!this.level().isClientSide && var1 instanceof ServerPlayer var4 && this.isCorpse()) {
            this.openLootMenu(var4);
            return InteractionResult.sidedSuccess(false);
         } else {
            return InteractionResult.sidedSuccess(this.level().isClientSide);
         }
      } else {
         return super.interactAt(var1, var2, var3);
      }
   }

   public InteractionResult interact(Player var1, InteractionHand var2) {
      if (var2 == InteractionHand.MAIN_HAND) {
         if (!this.level().isClientSide && var1 instanceof ServerPlayer var3 && this.isCorpse()) {
            this.openLootMenu(var3);
            return InteractionResult.sidedSuccess(false);
         } else {
            return InteractionResult.sidedSuccess(this.level().isClientSide);
         }
      } else {
         return super.interact(var1, var2);
      }
   }

   @Override
   public void setPendingBone(BonePart var1) {
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (var1.getEntity() instanceof Player var3 && var3.isCreative()) {
         this.discard();
         return true;
      } else {
         return this.isVehicle() && this.getFirstPassenger() instanceof ServerPlayer var5 ? var5.hurt(var1, var2) : super.hurt(var1, var2);
      }
   }

   public void positionRider(Entity var1, MoveFunction var2) {
      if (var1 instanceof LivingEntity var3) {
         Vec3 var4 = this.pose.bonePos(BonePart.HEAD);
         double var5 = var3.getEyeHeight();
         var2.accept(var1, var4.x, var4.y - var5, var4.z);
      } else {
         super.positionRider(var1, var2);
      }
   }

   public Iterable<ItemStack> getArmorSlots() {
      return List.of(
         (ItemStack)this.entityData.get(FEET_ITEM),
         (ItemStack)this.entityData.get(LEGS_ITEM),
         (ItemStack)this.entityData.get(CHEST_ITEM),
         (ItemStack)this.entityData.get(HEAD_ITEM)
      );
   }

   public ItemStack getItemBySlot(EquipmentSlot var1) {
      return switch (var1) {
         case MAINHAND -> ItemStack.EMPTY;
         case OFFHAND -> ItemStack.EMPTY;
         case FEET -> (ItemStack)this.entityData.get(FEET_ITEM);
         case LEGS -> (ItemStack)this.entityData.get(LEGS_ITEM);
         case CHEST -> (ItemStack)this.entityData.get(CHEST_ITEM);
         case HEAD -> (ItemStack)this.entityData.get(HEAD_ITEM);
         default -> ItemStack.EMPTY;
      };
   }

   public void setItemSlot(EquipmentSlot var1, ItemStack var2) {
      ItemStack var3 = var2.copy();
      switch (var1) {
         case MAINHAND:
            this.entityData.set(MAIN_HAND_ITEM, var3);
            break;
         case OFFHAND:
            this.entityData.set(OFF_HAND_ITEM, var3);
            break;
         case FEET:
            this.entityData.set(FEET_ITEM, var3);
            break;
         case LEGS:
            this.entityData.set(LEGS_ITEM, var3);
            break;
         case CHEST:
            this.entityData.set(CHEST_ITEM, var3);
            break;
         case HEAD:
            this.entityData.set(HEAD_ITEM, var3);
      }
   }

   public HumanoidArm getMainArm() {
      return HumanoidArm.RIGHT;
   }

   @Override
   public BoneHit raycastBones(Vec3 var1, Vec3 var2) {
      return null;
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putInt("DespawnTicks", this.despawnTicks);
      var1.putBoolean("IsCorpse", this.isCorpse());
      ListTag var2 = new ListTag();

      for (int var3 = 0; var3 < this.corpseInventory.getContainerSize(); var3++) {
         ItemStack var4 = this.corpseInventory.getItem(var3);
         if (!var4.isEmpty()) {
            CompoundTag var5 = new CompoundTag();
            var5.putByte("Slot", (byte)var3);
            var4.save(var5);
            var2.add(var5);
         }
      }

      var1.put("CorpseItems", var2);
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      if (var1.contains("DespawnTicks")) {
         this.despawnTicks = var1.getInt("DespawnTicks");
      }

      if (var1.contains("IsCorpse")) {
         this.entityData.set(DATA_IS_CORPSE, var1.getBoolean("IsCorpse"));
      }

      if (var1.contains("CorpseItems", 9)) {
         ListTag var2 = var1.getList("CorpseItems", 10);

         for (int var3 = 0; var3 < var2.size(); var3++) {
            CompoundTag var4 = var2.getCompound(var3);
            int var5 = var4.getByte("Slot") & 255;
            if (var5 < this.corpseInventory.getContainerSize()) {
               this.corpseInventory.setItem(var5, ItemStack.of(var4));
            }
         }
      }
   }
}
