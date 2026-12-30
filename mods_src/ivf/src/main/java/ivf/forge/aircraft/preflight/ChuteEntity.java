package ivf.forge.aircraft.preflight;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public final class ChuteEntity extends Entity {
   public ChuteEntity(EntityType<? extends ChuteEntity> type, Level level) {
      super(type, level);
      this.noPhysics = false;
   }

   static void spawn(Level level, double x, double y, double z, float yaw) {
      if (!level.isClientSide) {
         ChuteEntity e = new ChuteEntity((EntityType<? extends ChuteEntity>)PreflightItems.CHUTE.get(), level);
         BlockPos pos = BlockPos.containing(x, y, z);
         int floor = pos.getY();

         for (int i = 0; i < 12 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty(); i++) {
            pos = pos.below();
            floor = pos.getY();
         }

         e.moveTo(x, floor, z, yaw, 0.0F);
         level.addFreshEntity(e);
      }
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && !this.onGround()) {
         this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.04, 0.0).scale(0.9));
         this.move(MoverType.SELF, this.getDeltaMovement());
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         ItemStack stack = new ItemStack((ItemLike)PreflightItems.CHUTE_LOOSE.get());
         if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
         }

         player.displayClientMessage(Component.translatable("chute.ivf.picked_up"), true);
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
         Preflight.LOG.info("PREFLIGHT brake chute picked up from the runway by {}", player.getGameProfile().getName());
         this.discard();
         return InteractionResult.CONSUME;
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }
}
