package com.raiiiden.warborn.client.renderer;

import com.raiiiden.warborn.common.init.ModItemRegistry;
import com.raiiiden.warborn.common.object.plate.Plate;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class PhantomPlateRenderManager {
   private static PhantomPlateRenderManager INSTANCE;
   private ItemStack phantomStack = ItemStack.EMPTY;
   private int remainingTicks = 0;
   private boolean isActive = false;
   private UUID playerUUID = null;

   private PhantomPlateRenderManager() {
   }

   public static PhantomPlateRenderManager getInstance() {
      if (INSTANCE == null) {
         INSTANCE = new PhantomPlateRenderManager();
      }

      return INSTANCE;
   }

   public void startPhantomRender(Plate plate, int durationTicks, UUID playerUUID) {
      if (plate != null) {
         this.phantomStack = ModItemRegistry.getPlateItem(plate.getTier(), plate.getMaterial()).getDefaultInstance();
         CompoundTag tag = this.phantomStack.getOrCreateTag();
         tag.putBoolean("warborn_phantom_render", true);
         tag.putBoolean("warborn_pending_remove", true);
         tag.putInt("warborn_remove_delay", 55);
         this.remainingTicks = durationTicks;
         this.isActive = true;
         this.playerUUID = playerUUID;
      }
   }

   public void tick() {
      if (this.isActive) {
         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null && player.getUUID().equals(this.playerUUID)) {
            this.remainingTicks--;
            if (this.remainingTicks <= 0) {
               this.clear();
            }
         } else {
            this.clear();
         }
      }
   }

   public boolean shouldRenderPhantom(InteractionHand hand) {
      if (this.isActive && !this.phantomStack.isEmpty()) {
         LocalPlayer player = Minecraft.getInstance().player;
         return player == null ? false : hand == InteractionHand.MAIN_HAND;
      } else {
         return false;
      }
   }

   @Nullable
   public ItemStack getPhantomStack() {
      return this.isActive ? this.phantomStack : ItemStack.EMPTY;
   }

   public void clear() {
      this.phantomStack = ItemStack.EMPTY;
      this.remainingTicks = 0;
      this.isActive = false;
      this.playerUUID = null;
   }

   public boolean isActive() {
      return this.isActive;
   }
}
