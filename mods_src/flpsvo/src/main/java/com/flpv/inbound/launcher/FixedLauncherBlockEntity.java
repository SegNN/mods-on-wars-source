package com.flpv.inbound.launcher;

import com.flpv.inbound.entity.LaunchQueue;
import com.flpv.inbound.entity.Launcher;
import com.flpv.inbound.entity.LauncherMount;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.registry.ModBlockEntities;
import com.flpv.inbound.strike.Munitions;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.Magazine;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

public class FixedLauncherBlockEntity extends BlockEntity implements Launcher {
   public static final int SLOTS = 9;
   @Nullable
   private UUID owner;
   private final Magazine stock = new Magazine(9, 1, FixedLauncherBlockEntity::munition, this::setChanged);
   private final LazyOptional<IItemHandler> itemHandler = LazyOptional.of(this.stock::loader);
   @Nullable
   private Mission mission;
   @Nullable
   private WeaponType rack;
   private float yaw;
   private long deployedAt = -4611686018427387904L;
   private final LaunchQueue queue = new LaunchQueue();
   @Nullable
   private Component last;

   public FixedLauncherBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)ModBlockEntities.FIXED_LAUNCHER.get(), var1, var2);
   }

   public <T> LazyOptional<T> getCapability(Capability<T> var1, @Nullable Direction var2) {
      return var1 == ForgeCapabilities.ITEM_HANDLER ? this.itemHandler.cast() : super.getCapability(var1, var2);
   }

   public void invalidateCaps() {
      super.invalidateCaps();
      this.itemHandler.invalidate();
   }

   public static boolean munition(ItemStack var0) {
      for (WeaponType var4 : WeaponType.values()) {
         if (Mission.accepts(var4) && var0.is(var4.spec().munition().item().get())) {
            return true;
         }
      }

      return false;
   }

   @Nullable
   public UUID owner() {
      return this.owner;
   }

   public void setOwner(@Nullable UUID var1) {
      this.owner = var1;
      this.setChanged();
   }

   @Nullable
   public Mission mission() {
      return this.mission;
   }

   public void setMission(@Nullable Mission var1) {
      this.mission = var1;
      WeaponType var2 = var1 != null && Mission.accepts(var1.weapon()) ? var1.weapon() : null;
      long var3 = this.level != null ? this.level.getGameTime() : 0L;
      if (var2 != this.rack) {
         this.rack = var2;
         this.deployedAt = var3;
      }

      if (var1 != null && this.rack != null) {
         this.turnTo(this.yawTo(var1.heading()), var3);
      }

      this.sync();
   }

   public float yawTo(Vec3 var1) {
      return FlightController.anglesTo(this.position(), var1)[0];
   }

   public Munitions.Store store() {
      return new Munitions.Store() {
         @Override
         public IItemHandlerModifiable items() {
            return FixedLauncherBlockEntity.this.stock;
         }

         @Override
         public void put(ItemStack var1) {
            ItemStack var2 = FixedLauncherBlockEntity.this.stock.stow(var1);
            if (!var2.isEmpty() && FixedLauncherBlockEntity.this.level != null) {
               Block.popResource(FixedLauncherBlockEntity.this.level, FixedLauncherBlockEntity.this.worldPosition.above(), var2);
            }
         }
      };
   }

   public ItemStack load(ItemStack var1) {
      return this.stock.load(var1);
   }

   public int stockCount() {
      return this.stock.count();
   }

   public int comparator() {
      return this.stock.comparator();
   }

   void dropContents(Level var1, BlockPos var2) {
      this.stock.dropAll(var1, var2);
   }

   @Nullable
   public Component fire(ServerLevel var1) {
      Component var2 = LauncherOrders.fire(var1, this);
      this.report((Component)(var2 != null ? var2 : Component.translatable("inbound.fixed_launcher.fired")));
      if (var2 != null) {
         var1.levelEvent(1001, this.worldPosition, 0);
      }

      return var2;
   }

   public void report(Component var1) {
      this.last = var1;
   }

   @Nullable
   public Component lastReport() {
      return this.last;
   }

   public Component status() {
      MutableComponent var1 = this.mission == null
         ? Component.translatable("inbound.fixed_launcher.no_mission", new Object[]{this.stockCount()})
         : Component.translatable(
            "inbound.fixed_launcher.status",
            new Object[]{
               this.mission.weapon().displayName(),
               this.mission.count(),
               Math.round(this.mission.point().x),
               Math.round(this.mission.point().z),
               this.mission.spread(),
               Munitions.held(this.stock, this.mission.weapon().spec().munition().item().get(), this.mission.weapon().spec().munition().rounds())
            }
         );
      return this.last == null ? var1 : Component.translatable("inbound.fixed_launcher.status.last", new Object[]{var1, this.last});
   }

   @Override
   public WeaponType weapon() {
      return this.rack != null ? this.rack : WeaponType.DRONE;
   }

   public boolean hasRack() {
      return this.rack != null;
   }

   public Vec3 position() {
      return Vec3.atBottomCenterOf(this.worldPosition);
   }

   @Override
   public float yaw() {
      return this.yaw;
   }

   public void setYaw(float var1) {
      this.yaw = var1;
      this.setChanged();
   }

   @Override
   public LauncherMount mount() {
      return LauncherMount.PAD;
   }

   @Override
   public long deployedAt() {
      return this.deployedAt;
   }

   @Override
   public LaunchQueue queue() {
      return this.queue;
   }

   @Override
   public void turnTo(float var1, long var2) {
      if (this.turnedYaw(var1, var2) != this.yaw) {
         this.yaw = var1;
         this.deployedAt = var2;
         this.sync();
      }
   }

   private void sync() {
      this.setChanged();
      if (this.level != null && !this.level.isClientSide) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   public void saveAdditional(CompoundTag var1) {
      super.saveAdditional(var1);
      if (this.owner != null) {
         var1.putUUID("owner", this.owner);
      }

      var1.put("stock", this.stock.serializeNBT());
      if (this.mission != null) {
         Mission.CODEC.encodeStart(NbtOps.INSTANCE, this.mission).result().ifPresent(var1x -> var1.put("mission", var1x));
      }

      this.saveShown(var1);
   }

   private void saveShown(CompoundTag var1) {
      if (this.rack != null) {
         var1.putString("rack", this.rack.getSerializedName());
      }

      var1.putFloat("yaw", this.yaw);
      var1.putLong("deployed_at", this.deployedAt);
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      if (var1.hasUUID("owner")) {
         this.owner = var1.getUUID("owner");
      }

      if (var1.contains("stock")) {
         this.stock.deserializeNBT(var1.getCompound("stock"));
      }

      if (var1.contains("mission")) {
         this.mission = (Mission)Mission.CODEC.parse(NbtOps.INSTANCE, var1.get("mission")).result().orElse(null);
      }

      this.rack = var1.contains("rack") ? (WeaponType)WeaponType.CODEC.parse(NbtOps.INSTANCE, var1.get("rack")).result().orElse(null) : null;
      this.yaw = var1.getFloat("yaw");
      this.deployedAt = var1.contains("deployed_at") ? var1.getLong("deployed_at") : -4611686018427387904L;
   }

   public CompoundTag getUpdateTag() {
      CompoundTag var1 = new CompoundTag();
      this.saveShown(var1);
      return var1;
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
