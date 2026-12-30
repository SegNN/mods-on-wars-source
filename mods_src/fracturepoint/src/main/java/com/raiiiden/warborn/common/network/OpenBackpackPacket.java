package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.common.object.BackpackMenu;
import com.raiiiden.warborn.common.object.capability.BackpackItemStackHandler;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkEvent.Context;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public class OpenBackpackPacket {
   private static final Logger LOGGER = LogManager.getLogger();
   private final ItemStack backpackItem;

   public OpenBackpackPacket(ItemStack backpackItem) {
      this.backpackItem = backpackItem;
   }

   public OpenBackpackPacket(FriendlyByteBuf buf) {
      this.backpackItem = buf.readItem();
   }

   public static void handle(OpenBackpackPacket packet, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         ServerPlayer player = ctx.get().getSender();
         if (player != null) {
            final ItemStack actualBackpack = findActualBackpack(player, packet.backpackItem);
            if (!actualBackpack.isEmpty()) {
               actualBackpack.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
                  if (handler instanceof BackpackItemStackHandler backpackHandler && backpackHandler.isUninitialized()) {
                     LOGGER.warn("Backpack capability is uninitialized (0 slots). Open manually once to sync NBT.");
                  }
               });
               NetworkHooks.openScreen(player, new MenuProvider() {
                  public Component getDisplayName() {
                     return Component.translatable("menu.warborn.backpack");
                  }

                  public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player playerx) {
                     return new BackpackMenu(containerId, inventory, actualBackpack);
                  }
               }, buf -> buf.writeItem(actualBackpack));
            }
         }
      });
      ctx.get().setPacketHandled(true);
   }

   private static ItemStack findActualBackpack(ServerPlayer player, ItemStack packetBackpack) {
      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (ItemStack.isSameItemSameTags(stack, packetBackpack)) {
            return stack;
         }
      }

      for (ItemStack stack : player.getArmorSlots()) {
         if (ItemStack.isSameItemSameTags(stack, packetBackpack)) {
            return stack;
         }
      }

      LazyOptional<ICuriosItemHandler> curiosOpt = CuriosApi.getCuriosInventory(player);
      if (curiosOpt.isPresent()) {
         ICuriosItemHandler curios = (ICuriosItemHandler)curiosOpt.resolve().get();

         for (Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            ICurioStacksHandler handler = entry.getValue();

            for (int ix = 0; ix < handler.getStacks().getSlots(); ix++) {
               ItemStack stackx = handler.getStacks().getStackInSlot(ix);
               if (ItemStack.isSameItemSameTags(stackx, packetBackpack)) {
                  return stackx;
               }
            }
         }
      }

      return ItemStack.EMPTY;
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeItem(this.backpackItem);
   }
}
