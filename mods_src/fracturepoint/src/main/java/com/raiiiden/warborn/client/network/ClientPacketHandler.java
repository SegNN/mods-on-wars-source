package com.raiiiden.warborn.client.network;

import com.raiiiden.warborn.client.gui.PatchAdjustScreen;
import com.raiiiden.warborn.client.gui.PatchMenuScreen;
import com.raiiiden.warborn.client.patch.PatchClientData;
import com.raiiiden.warborn.client.renderer.PhantomPlateRenderManager;
import com.raiiiden.warborn.client.sound.WarbornClientSounds;
import com.raiiiden.warborn.common.item.ArmorPlateItem;
import com.raiiiden.warborn.common.network.ClientboundPhantomPlatePacket;
import com.raiiiden.warborn.common.network.PatchCatalogPacket;
import com.raiiiden.warborn.common.network.PatchTexturePacket;
import com.raiiiden.warborn.common.object.plate.MaterialType;
import com.raiiiden.warborn.common.object.plate.Plate;
import com.raiiiden.warborn.common.object.plate.ProtectionTier;
import com.raiiiden.warborn.common.patch.PatchConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;

public class ClientPacketHandler {
   public static void handlePatchCatalog(PatchCatalogPacket packet) {
      PatchClientData.receiveCatalog(packet);
   }

   public static void handlePatchTexture(PatchTexturePacket packet) {
      PatchCatalogPacket.PatchEntry def = PatchClientData.getDefinition(packet.getPatchId());
      String expectedHash = def != null && def.textureHash() != null && !def.textureHash().isEmpty()
         ? def.textureHash()
         : PatchConfig.sha256Hex(packet.getPngData());
      PatchClientData.receiveTexture(packet.getPatchId(), packet.getPngData(), expectedHash);
   }

   public static void openPatchMenu() {
      Minecraft.getInstance().setScreen(new PatchMenuScreen());
   }

   public static void openPatchAdjust() {
      PatchAdjustScreen.openFromPlayer();
   }

   public static void handlePhantomPlate(ClientboundPhantomPlatePacket packet) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         try {
            ProtectionTier tier = ProtectionTier.valueOf(packet.getTierName());
            MaterialType material = MaterialType.valueOf(packet.getMaterialName());
            Plate plate = new Plate(tier, material);
            plate.setCurrentDurability(packet.getCurrentDurability());
            PhantomPlateRenderManager.getInstance().startPhantomRender(plate, packet.getDurationTicks(), packet.getPlayerUUID());
            ItemStack phantomStack = PhantomPlateRenderManager.getInstance().getPhantomStack();
            if (!phantomStack.isEmpty() && phantomStack.getItem() instanceof ArmorPlateItem plateItem) {
               CompoundTag tag = phantomStack.getOrCreateTag();
               long geckoId;
               if (tag.contains("GeckoLibID")) {
                  geckoId = tag.getLong("GeckoLibID");
               } else {
                  geckoId = GeoItem.getId(phantomStack);
                  tag.putLong("GeckoLibID", geckoId);
               }

               AnimatableManager<GeoAnimatable> animatableManager = plateItem.getAnimatableInstanceCache().getManagerForId(geckoId);
               if (animatableManager != null) {
                  AnimationController<GeoAnimatable> controller = (AnimationController<GeoAnimatable>)animatableManager.getAnimationControllers()
                     .get("controller");
                  if (controller != null) {
                     controller.forceAnimationReset();
                  }
               }

               plateItem.triggerAnim(mc.player, geckoId, "controller", "remove");
               WarbornClientSounds.playArmorRemoveSound(mc.player, plateItem);
            }
         } catch (IllegalArgumentException var12) {
            var12.printStackTrace();
            mc.player.displayClientMessage(Component.literal("Error: Invalid plate data"), false);
         }
      }
   }
}
