package com.flpv.kit;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public final class KitData {
   public static final String ROOT = "flpv_kit";
   public static final String LOCKER = "flpv_locker";
   private static final String[] VISION_KEYS = new String[]{"goggle", "nvg"};
   public static final String EYES_AT = "FlpvEyesAt";
   public static final float EYES_SIDE = 2.0F;
   public static final float EYES_UP = 3.5F;
   public static final float EYES_OFF = 1.5F;
   public static final float EYES_IN = 0.5F;
   private static final float[] AS_MADE = new float[]{0.0F, 0.0F, 0.0F};

   private KitData() {
   }

   public static KitCamo camo(ItemStack var0) {
      CompoundTag var1 = var0.getTagElement("flpv_kit");
      return var1 == null ? null : KitCamo.byId(var1.getString("camo"));
   }

   public static void setCamo(ItemStack var0, KitCamo var1) {
      if (var1 == null) {
         CompoundTag var2 = var0.getTagElement("flpv_kit");
         if (var2 != null) {
            var2.remove("camo");
         }
      } else {
         var0.getOrCreateTagElement("flpv_kit").putString("camo", var1.id);
      }
   }

   public static Map<KitAnchor, KitData.Part> attachments(ItemStack var0) {
      CompoundTag var1 = var0.getTagElement("flpv_kit");
      if (var1 != null && var1.contains("att", 10)) {
         EnumMap var2 = new EnumMap<>(KitAnchor.class);
         CompoundTag var3 = var1.getCompound("att");

         for (String var5 : var3.getAllKeys()) {
            KitAnchor var6 = KitAnchor.byName(var5);
            KitData.Part var7 = readPart(var3.getCompound(var5));
            if (var6 != null && var7 != null) {
               var2.put(var6, var7);
            }
         }

         return var2;
      } else {
         return KitFpSets.pouches(var0.getItem());
      }
   }

   public static void setAttachment(ItemStack var0, KitAnchor var1, KitData.Part var2) {
      CompoundTag var3 = var0.getOrCreateTagElement("flpv_kit");
      Map var4 = KitFpSets.pouches(var0.getItem());
      CompoundTag var5 = own(var3, "att", var4);
      if (var2 == null) {
         var5.remove(var1.name());
      } else {
         var5.put(var1.name(), writePart(var2));
      }

      if (var5.isEmpty() && var4.isEmpty()) {
         var3.remove("att");
      } else {
         var3.put("att", var5);
      }
   }

   private static CompoundTag own(CompoundTag var0, String var1, Map<KitAnchor, KitData.Part> var2) {
      if (var0.contains(var1, 10)) {
         return var0.getCompound(var1);
      } else {
         CompoundTag var3 = new CompoundTag();
         var2.forEach((var1x, var2x) -> var3.put(var1x.name(), writePart(var2x)));
         return var3;
      }
   }

   public static boolean covered(ItemStack var0) {
      CompoundTag var1 = var0.isEmpty() ? null : var0.getTagElement("flpv_kit");
      return var1 != null && var1.contains("hp", 10) && var1.getCompound("hp").contains(KitAnchor.HCOVER.name(), 10);
   }

   static boolean coveredFace(ItemStack var0) {
      return covered(var0) && var0.getTagElement("flpv_kit").getCompound("hp").getCompound(KitAnchor.HCOVER.name()).getString("id").endsWith("helmet_heavy");
   }

   public static KitData.Part helmetPart(ItemStack var0, KitAnchor var1) {
      if (var1 == KitAnchor.NVG) {
         return nvg(var0);
      } else {
         CompoundTag var2 = var0.getTagElement("flpv_kit");
         if (var2 != null && var2.contains("hp", 10)) {
            CompoundTag var3 = var2.getCompound("hp");
            return var3.contains(var1.name(), 10) ? readPart(var3.getCompound(var1.name())) : null;
         } else {
            return KitFpSets.parts(var0.getItem()).get(var1);
         }
      }
   }

   public static void setHelmetPart(ItemStack var0, KitAnchor var1, KitData.Part var2) {
      if (var1 == KitAnchor.NVG) {
         setNvg(var0, var2);
      } else {
         CompoundTag var3 = var0.getOrCreateTagElement("flpv_kit");
         Map var4 = KitFpSets.parts(var0.getItem());
         CompoundTag var5 = own(var3, "hp", var4);
         if (var2 == null) {
            var5.remove(var1.name());
         } else {
            var5.put(var1.name(), writePart(var2));
         }

         if (var5.isEmpty() && var4.isEmpty()) {
            var3.remove("hp");
         } else {
            var3.put("hp", var5);
         }
      }
   }

   public static KitData.Part nvg(ItemStack var0) {
      CompoundTag var1 = var0.getTagElement("flpv_kit");
      return var1 != null && var1.contains("nvg", 10) ? readPart(var1.getCompound("nvg")) : null;
   }

   public static void setNvg(ItemStack var0, KitData.Part var1) {
      CompoundTag var2 = var0.getOrCreateTag();
      CompoundTag var3 = var0.getOrCreateTagElement("flpv_kit");
      ListTag var4 = var3.getList("vision", 8);

      for (int var5 = 0; var5 < var4.size(); var5++) {
         var2.remove(var4.getString(var5));
      }

      var3.remove("vision");
      if (var1 == null) {
         var3.remove("nvg");
      } else {
         var3.put("nvg", writePart(var1));
         ListTag var10 = new ListTag();

         for (String var9 : VISION_KEYS) {
            if (!var2.contains(var9)) {
               var2.putBoolean(var9, true);
               var10.add(StringTag.valueOf(var9));
            }
         }

         if (!var10.isEmpty()) {
            var3.put("vision", var10);
         }
      }
   }

   public static void markLocker(ItemStack var0) {
      var0.getOrCreateTag().putBoolean("flpv_locker", true);
   }

   public static boolean fromLocker(ItemStack var0) {
      return var0.hasTag() && var0.getTag().getBoolean("flpv_locker");
   }

   public static float[] eyesAt(ItemStack var0) {
      return var0.hasTag() ? eyesAt(var0.getTag()) : AS_MADE;
   }

   public static float[] eyesAt(CompoundTag var0) {
      if (!var0.contains("FlpvEyesAt", 9)) {
         return AS_MADE;
      } else {
         ListTag var1 = var0.getList("FlpvEyesAt", 5);
         return var1.size() == 3 ? new float[]{var1.getFloat(0), var1.getFloat(1), var1.getFloat(2)} : AS_MADE;
      }
   }

   public static float[] eyesWithin(float var0, float var1, float var2) {
      return Float.isFinite(var0) && Float.isFinite(var1) && Float.isFinite(var2)
         ? new float[]{Mth.clamp(var0, -2.0F, 2.0F), Mth.clamp(var1, -3.5F, 3.5F), Mth.clamp(var2, -1.5F, 0.5F)}
         : null;
   }

   public static void setEyesAt(CompoundTag var0, float[] var1) {
      if (var1[0] == 0.0F && var1[1] == 0.0F && var1[2] == 0.0F) {
         var0.remove("FlpvEyesAt");
      } else {
         ListTag var2 = new ListTag();

         for (float var6 : var1) {
            var2.add(FloatTag.valueOf(var6));
         }

         var0.put("FlpvEyesAt", var2);
      }
   }

   public static void setEyesAt(ItemStack var0, float[] var1) {
      if (!var0.isEmpty() && (var0.hasTag() || var1[0] != 0.0F || var1[1] != 0.0F || var1[2] != 0.0F)) {
         setEyesAt(var0.getOrCreateTag(), var1);
      }
   }

   private static CompoundTag writePart(KitData.Part var0) {
      CompoundTag var1 = new CompoundTag();
      ResourceLocation var2 = ForgeRegistries.ITEMS.getKey(var0.item());
      var1.putString("id", var2 == null ? "minecraft:air" : var2.toString());
      if (var0.camo() != null) {
         var1.putString("camo", var0.camo().id);
      }

      if (var0.free()) {
         var1.putBoolean("free", true);
      }

      return var1;
   }

   private static KitData.Part readPart(CompoundTag var0) {
      ResourceLocation var1 = ResourceLocation.tryParse(var0.getString("id"));
      Item var2 = var1 == null ? null : (Item)ForgeRegistries.ITEMS.getValue(var1);
      return var2 != null && var2 != Items.AIR ? new KitData.Part(var2, KitCamo.byId(var0.getString("camo")), var0.getBoolean("free")) : null;
   }

   public record Part(Item item, KitCamo camo, boolean free) {
      public Part(Item var1, KitCamo var2) {
         this(var1, var2, false);
      }

      public ItemStack stack() {
         ItemStack var1 = new ItemStack(this.item);
         if (this.camo != null) {
            KitData.setCamo(var1, this.camo);
         }

         return var1;
      }
   }
}
