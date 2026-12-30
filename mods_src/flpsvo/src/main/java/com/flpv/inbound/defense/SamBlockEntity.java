package com.flpv.inbound.defense;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.registry.ModBlockEntities;
import com.flpv.inbound.registry.ModItems;
import com.flpv.inbound.target.Sides;
import com.flpv.inbound.target.Sightings;
import com.flpv.inbound.util.Magazine;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

public class SamBlockEntity extends BlockEntity {
   public static final int SWEEP = 10;
   public static final int SLOTS = 2;
   public static final double SCOPE_RANGE = 48.0;
   static final double CANISTER_OFFSET = 0.33;
   static final double PACK_FLOOR = 1.1;
   static final double CANISTER_LENGTH = 4.3;
   public static final double PACK_HALF_WIDTH = 0.72;
   public static final double PACK_TOP = 5.430000000000001;
   @Nullable
   private UUID owner;
   private final Magazine stock = new Magazine(2, var0 -> var0.is((Item)ModItems.INTERCEPTOR.get()), this::setChanged);
   private final LazyOptional<IItemHandler> itemHandler = LazyOptional.of(this.stock::loader);
   private int ready;
   private int reload;
   private int lastTracks;
   private int lastHostile;
   private boolean covered;

   public SamBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)ModBlockEntities.SAM.get(), var1, var2);
   }

   public <T> LazyOptional<T> getCapability(Capability<T> var1, @Nullable Direction var2) {
      return var1 == ForgeCapabilities.ITEM_HANDLER ? this.itemHandler.cast() : super.getCapability(var1, var2);
   }

   public void invalidateCaps() {
      super.invalidateCaps();
      this.itemHandler.invalidate();
   }

   @Nullable
   public UUID owner() {
      return this.owner;
   }

   public void setOwner(@Nullable UUID var1) {
      this.owner = var1;
      this.setChanged();
   }

   public int ready() {
      return this.ready;
   }

   public int stockCount() {
      return this.stock.count();
   }

   public ItemStack load(ItemStack var1) {
      return this.stock.load(var1);
   }

   public int comparator() {
      return this.stock.comparator();
   }

   void dropContents(Level var1, BlockPos var2) {
      this.stock.dropAll(var1, var2);
      if (this.ready > 0) {
         Containers.dropItemStack(var1, var2.getX(), var2.getY(), var2.getZ(), new ItemStack((ItemLike)ModItems.INTERCEPTOR.get(), this.ready));
      }

      this.ready = 0;
   }

   public Component status() {
      return this.covered
         ? Component.translatable("inbound.sam.covered").withStyle(ChatFormatting.GOLD)
         : Component.translatable(
            "inbound.sam.status",
            new Object[]{
               String.valueOf(this.ready),
               String.valueOf(InboundConfig.SERVER.samRails.get()),
               String.valueOf(this.stockCount()),
               String.valueOf(this.lastHostile),
               String.valueOf(this.lastTracks)
            }
         );
   }

   public static void serverTick(Level var0, BlockPos var1, BlockState var2, SamBlockEntity var3) {
      if (var0 instanceof ServerLevel var4) {
         var3.tick(var4, var1);
      }
   }

   private void tick(ServerLevel var1, BlockPos var2) {
      this.reloadTick(var1, var2);
      if ((var1.getGameTime() + Math.floorMod(var2.hashCode(), 10)) % 10L == 0L) {
         this.sweep(var1, var2);
      }
   }

   private void reloadTick(ServerLevel var1, BlockPos var2) {
      if (this.ready < (Integer)InboundConfig.SERVER.samRails.get() && this.stockCount() != 0) {
         if (++this.reload >= (Integer)InboundConfig.SERVER.samReloadSeconds.get() * 20) {
            for (int var3 = 0; var3 < this.stock.getSlots(); var3++) {
               if (!this.stock.extractItem(var3, 1, false).isEmpty()) {
                  this.ready++;
                  var1.playSound((Player)null, var2, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, 0.6F);
                  break;
               }
            }

            this.reload = 0;
            this.setChanged();
         }
      } else {
         this.reload = 0;
      }
   }

   private void sweep(ServerLevel var1, BlockPos var2) {
      Vec3 var3 = Vec3.atCenterOf(var2).add(0.0, 1.0, 0.0);
      InterceptorSpec var4 = InterceptorSpec.SAM;
      List<Radar.Track> var5 = Radar.scan(var1, var3, var4.radarRange(), var4.engageRange(), this.owner);
      String var6 = this.owner == null ? null : Sides.side(var1.getServer(), this.owner);
      this.lastTracks = var5.size();
      this.lastHostile = 0;

      for (Radar.Track var8 : var5) {
         if (var8.hostile()) {
            this.lastHostile++;
            if (var6 != null) {
               Sightings.spot(var1, var6, var8.projectile(), Sightings.Source.RADAR);
            }
         }
      }

      AirAlert.sweep(var1, this.owner, var6, var5);
      this.covered = Terrain.height(var1, Types.MOTION_BLOCKING, var2.getX(), var2.getZ()) > var2.getY() + 1;
      if (this.ready > 0 && !this.covered) {
         Radar.Track var9 = FireControl.pick(var5, DefenseWorld.get(var1));
         if (var9 != null) {
            FireControl.launch(var1, rail(var2, this.ready - 1), var9, this.owner, var2.toShortString(), var4);
            this.ready--;
            this.setChanged();
         }
      }

      this.scope(var1, var3, var5);
   }

   static Vec3 rail(BlockPos var0, int var1) {
      return Vec3.atBottomCenterOf(var0).add((var1 & 1) == 0 ? -0.33 : 0.33, 3.25, (var1 & 2) == 0 ? -0.33 : 0.33);
   }

   private void scope(ServerLevel var1, Vec3 var2, List<Radar.Track> var3) {
      MinecraftServer var4 = var1.getServer();
      ArrayList<ServerPlayer> var5 = new ArrayList<>();

      for (ServerPlayer var7 : var1.players()) {
         if (!var7.isSpectator() && !(var7.position().distanceToSqr(var2) > 2304.0) && (this.owner == null || Sides.friendly(var4, this.owner, var7.getUUID()))) {
            var5.add(var7);
         }
      }

      if (!var5.isEmpty()) {
         DefenseWorld var12 = DefenseWorld.get(var1);
         ArrayList<S2C.Blip> var13 = new ArrayList<>();

         for (Radar.Track var9 : var3) {
            if (var13.size() >= 64) {
               break;
            }

            Vec3 var10 = var9.position().subtract(var2);
            int var11 = (var9.hostile() ? 1 : 0) | (var9.engageable() ? 2 : 0) | (var12.engaged(var9.id()) ? 4 : 0);
            var13.add(new S2C.Blip((float)var10.x, (float)var10.z, var9.projectile().getYRot(), var9.projectile().weapon().id(), var11));
         }

         S2C.RadarScope var14 = new S2C.RadarScope(
            var2, (int)InterceptorSpec.SAM.radarRange(), (int)InterceptorSpec.SAM.engageRange(), this.ready, this.stockCount(), var13
         );

         for (ServerPlayer var16 : var5) {
            InboundNetwork.sendToPlayer(var16, var14);
         }
      }
   }

   public void saveAdditional(CompoundTag var1) {
      super.saveAdditional(var1);
      if (this.owner != null) {
         var1.putUUID("owner", this.owner);
      }

      var1.put("stock", this.stock.serializeNBT());
      var1.putInt("ready", this.ready);
      var1.putInt("reload", this.reload);
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      this.owner = var1.hasUUID("owner") ? var1.getUUID("owner") : null;
      if (var1.contains("stock")) {
         this.stock.deserializeNBT(var1.getCompound("stock"));
      }

      this.ready = var1.getInt("ready");
      this.reload = var1.getInt("reload");
   }
}
