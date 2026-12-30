package com.flpv.tech;

import com.flpv.loadout.FLPVLoadoutManager;
import com.flpv.server.FLPVKits;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public record WeaponResearchNode(
   String id,
   String displayName,
   String categoryName,
   String description,
   WeaponFaction faction,
   WeaponSpecialization specialization,
   int requiredLevel,
   int costDollars,
   String parentNodeId,
   List<String> childNodeIds,
   List<String> requiredNodeIds,
   ItemStack displayStack,
   String itemResId,
   String itemNbt,
   Map<String, String> stats,
   int gridX,
   int gridY,
   WeaponResearchNode.NodeType nodeType,
   boolean isDefaultUnlocked,
   boolean isSponsorItem
) {
   public ItemStack getResolvedStack() {
      if (this.displayStack != null && !this.displayStack.isEmpty() && this.displayStack.getItem() != null && this.displayStack.getItem() != Items.AIR) {
         return this.displayStack;
      } else {
         if (this.itemResId != null && !this.itemResId.isEmpty()) {
            try {
               if (this.itemResId.startsWith("gun:")) {
                  String var1 = this.itemResId.substring(4);
                  Item var2 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
                  if (var2 != null) {
                     ItemStack var3 = new ItemStack(var2);
                     CompoundTag var4 = new CompoundTag();
                     var4.putString("GunId", var1);
                     var4.putString("GunFireMode", "AUTO");
                     var4.putInt("GunCurrentAmmoCount", FLPVLoadoutManager.getGunDefaultAmmoCount(var1));
                     var4.putBoolean("HasBulletInBarrel", true);
                     if (this.itemNbt != null && !this.itemNbt.isEmpty()) {
                        try {
                           var4.merge(TagParser.parseTag(this.itemNbt));
                        } catch (Throwable var7) {
                        }
                     }

                     var3.setTag(var4);
                     return var3;
                  }
               } else if (this.itemResId.startsWith("attachment:")) {
                  String var9 = this.itemResId.substring(11);
                  Item var12 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "attachment"));
                  if (var12 != null) {
                     ItemStack var14 = new ItemStack(var12);
                     CompoundTag var15 = new CompoundTag();
                     var15.putString("AttachmentId", var9);
                     var14.setTag(var15);
                     return var14;
                  }
               } else {
                  Item var10 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(this.itemResId));
                  if (var10 != null) {
                     ItemStack var13 = new ItemStack(var10);
                     if (this.itemNbt != null && !this.itemNbt.isEmpty()) {
                        var13.setTag(TagParser.parseTag(this.itemNbt));
                     }

                     return var13;
                  }
               }
            } catch (Throwable var8) {
            }
         }

         try {
            ItemStack var11 = FLPVKits.getKitItemStackForName(this.displayName);
            if (var11 != null && !var11.isEmpty()) {
               return var11;
            }
         } catch (Throwable var6) {
         }

         return ItemStack.EMPTY;
      }
   }

   public String gunId() {
      return this.itemResId != null && this.itemResId.startsWith("gun:") ? this.itemResId.substring(4) : null;
   }

   public String attachmentId() {
      return this.itemResId != null && this.itemResId.startsWith("attachment:") ? this.itemResId.substring(11) : null;
   }

   public static WeaponResearchNode.Builder builder(String var0) {
      return new WeaponResearchNode.Builder(var0);
   }

   public static class Builder {
      private final String id;
      private String displayName = "";
      private String categoryName = "ВООРУЖЕНИЕ";
      private String description = "";
      private WeaponFaction faction = WeaponFaction.RF;
      private WeaponSpecialization specialization = WeaponSpecialization.ASSAULT;
      private int requiredLevel = 1;
      private int costDollars = 100;
      private String parentNodeId = null;
      private List<String> childNodeIds = new ArrayList<>();
      private List<String> requiredNodeIds = new ArrayList<>();
      private ItemStack displayStack = ItemStack.EMPTY;
      private String itemResId = null;
      private String itemNbt = null;
      private Map<String, String> stats = Collections.emptyMap();
      private int gridX = 0;
      private int gridY = 0;
      private WeaponResearchNode.NodeType nodeType = WeaponResearchNode.NodeType.PRIMARY_GUN;
      private boolean isDefaultUnlocked = false;
      private boolean isSponsorItem = false;

      public Builder(String var1) {
         this.id = var1;
      }

      public WeaponResearchNode.Builder name(String var1) {
         this.displayName = var1;
         return this;
      }

      public WeaponResearchNode.Builder category(String var1) {
         this.categoryName = var1;
         return this;
      }

      public WeaponResearchNode.Builder description(String var1) {
         this.description = var1;
         return this;
      }

      public WeaponResearchNode.Builder faction(WeaponFaction var1) {
         this.faction = var1;
         return this;
      }

      public WeaponResearchNode.Builder spec(WeaponSpecialization var1) {
         this.specialization = var1;
         return this;
      }

      public WeaponResearchNode.Builder level(int var1) {
         this.requiredLevel = var1;
         return this;
      }

      public WeaponResearchNode.Builder cost(int var1) {
         this.costDollars = var1;
         return this;
      }

      public WeaponResearchNode.Builder parent(String var1) {
         this.parentNodeId = var1;
         return this;
      }

      public WeaponResearchNode.Builder children(List<String> var1) {
         this.childNodeIds = var1 != null ? new ArrayList<>(var1) : new ArrayList<>();
         return this;
      }

      public WeaponResearchNode.Builder requires(String... var1) {
         if (var1 != null) {
            for (String var5 : var1) {
               if (var5 != null && !var5.isEmpty()) {
                  this.requiredNodeIds.add(var5);
               }
            }
         }

         return this;
      }

      public WeaponResearchNode.Builder defaultUnlocked(boolean var1) {
         this.isDefaultUnlocked = var1;
         return this;
      }

      public WeaponResearchNode.Builder sponsorItem(boolean var1) {
         this.isSponsorItem = var1;
         return this;
      }

      public WeaponResearchNode.Builder sponsorItem() {
         this.isSponsorItem = true;
         return this;
      }

      public WeaponResearchNode.Builder item(ItemStack var1) {
         this.displayStack = var1 != null ? var1 : ItemStack.EMPTY;
         return this;
      }

      public WeaponResearchNode.Builder gun(String var1, String var2) {
         this.itemResId = "gun:" + var1;
         this.itemNbt = var2;
         return this;
      }

      public WeaponResearchNode.Builder gun(String var1) {
         this.itemResId = "gun:" + var1;
         return this;
      }

      public WeaponResearchNode.Builder attachment(String var1) {
         this.itemResId = "attachment:" + var1;
         return this;
      }

      public WeaponResearchNode.Builder item(String var1) {
         this.itemResId = var1;
         return this;
      }

      public WeaponResearchNode.Builder item(String var1, String var2) {
         this.itemResId = var1;
         this.itemNbt = var2;
         return this;
      }

      public WeaponResearchNode.Builder stats(Map<String, String> var1) {
         this.stats = var1 != null ? var1 : Collections.emptyMap();
         return this;
      }

      public WeaponResearchNode.Builder pos(int var1, int var2) {
         this.gridX = var1;
         this.gridY = var2;
         return this;
      }

      public WeaponResearchNode.Builder type(WeaponResearchNode.NodeType var1) {
         this.nodeType = var1;
         return this;
      }

      public WeaponResearchNode build() {
         return new WeaponResearchNode(
            this.id,
            this.displayName,
            this.categoryName,
            this.description,
            this.faction,
            this.specialization,
            this.requiredLevel,
            this.costDollars,
            this.parentNodeId,
            this.childNodeIds,
            this.requiredNodeIds,
            this.displayStack,
            this.itemResId,
            this.itemNbt,
            this.stats,
            this.gridX,
            this.gridY,
            this.nodeType,
            this.isDefaultUnlocked,
            this.isSponsorItem
         );
      }
   }

   public static enum NodeType {
      CENTER,
      SPECIALIZATION_HUB,
      SPECIALIZATION_HEADER,
      PRIMARY_GUN,
      PISTOL,
      SHOTGUN,
      GRENADE,
      RPG,
      ATTACHMENT,
      EQUIPMENT,
      HELMET,
      CHEST_ARMOR,
      PANTS,
      BACKPACK;
   }
}
