package ru.frontpole.salut;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

public final class StashEntity extends Entity {
   public static Consumer<StashEntity> glitter = e -> {
   };
   UUID owner;
   private int age;

   public StashEntity(EntityType<? extends StashEntity> t, Level l) {
      super(t, l);
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         glitter.accept(this);
      }

      if (!this.level().isClientSide && ++this.age % 100 == 0 && !Server.stashStands(this)) {
         this.discard();
      }
   }

   public InteractionResult interact(Player p, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp) {
         Server.take(sp, this);
      }

      return InteractionResult.CONSUME;
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean hurt(DamageSource s, float a) {
      return false;
   }

   public boolean skipAttackInteraction(Entity e) {
      if (e instanceof ServerPlayer sp) {
         Server.take(sp, this);
      }

      return true;
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag t) {
   }

   protected void addAdditionalSaveData(CompoundTag t) {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
