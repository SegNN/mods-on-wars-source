package ivf.forge.vehicle;

import ivf.humvee.HumveeWeaponSystem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class WeaponItems {
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "ivf");
   public static final RegistryObject<Item> M2_BELT;
   public static final RegistryObject<Item> DSHK_BELT;
   public static final RegistryObject<Item> MK19_BELT;
   public static final RegistryObject<Item> TOW_MISSILE;
   public static final RegistryObject<Item> SMOKE_CHARGE;
   public static final RegistryObject<Item> AP30_BELT;
   public static final RegistryObject<Item> HE30_BELT;
   public static final RegistryObject<Item> PKT_BELT;
   public static final RegistryObject<Item> KPVT_BELT;
   public static final RegistryObject<Item> S60_HE_CLIP;
   public static final RegistryObject<Item> S60_AP_CLIP;
   public static final RegistryObject<Item> KONKURS_MISSILES;
   public static final RegistryObject<Item> APFSDS_125;
   public static final RegistryObject<Item> HEAT_125;
   public static final RegistryObject<Item> HE_125;
   public static final RegistryObject<Item> NSVT_BELT;
   public static final RegistryObject<Item> APFSDS_25;
   public static final RegistryObject<Item> HEI_25;
   public static final RegistryObject<Item> M240_BELT;
   public static final RegistryObject<Item> APFSDS_120;
   public static final RegistryObject<Item> MPAT_120;
   public static final RegistryObject<Item> KOBRA_MISSILES;
   public static final RegistryObject<Item> KOMBAT_MISSILES;
   public static final RegistryObject<Item> DM53_120;
   public static final RegistryObject<Item> DM12_120;
   public static final RegistryObject<Item> DM11_120;
   public static final RegistryObject<Item> OF_100;
   public static final RegistryObject<Item> ARKAN_MISSILES;
   public static final RegistryObject<Item> KORNET_MISSILES;
   public static final RegistryObject<Item> AGS30_BELT;
   public static final RegistryObject<Item> TOS_ROCKET;
   public static final RegistryObject<Item> APFSDS_35;
   public static final RegistryObject<Item> KETF_35;
   public static final RegistryObject<Item> OFL_120;
   public static final RegistryObject<Item> OECC_120;
   public static final RegistryObject<Item> OE_120;
   public static final RegistryObject<Item> GRAD_ROCKET;
   private static final String LEFT = "IvfLeft";

   private WeaponItems() {
   }

   private static RegistryObject<Item> ammo(String name, int stack) {
      return ITEMS.register(name, () -> new Item(new Properties().stacksTo(stack)) {
         public void appendHoverText(ItemStack item, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.ivf." + name + ".help").withStyle(ChatFormatting.GRAY));
            if (WeaponItems.left(item) > 0) {
               lines.add(Component.translatable("item.ivf.ammo_left", new Object[]{WeaponItems.left(item)}).withStyle(ChatFormatting.GOLD));
            }
         }
      });
   }

   public static List<Item> ammunition() {
      return List.of(
         (Item)M2_BELT.get(),
         (Item)DSHK_BELT.get(),
         (Item)MK19_BELT.get(),
         (Item)TOW_MISSILE.get(),
         (Item)SMOKE_CHARGE.get(),
         (Item)AP30_BELT.get(),
         (Item)HE30_BELT.get(),
         (Item)PKT_BELT.get(),
         (Item)KPVT_BELT.get(),
         (Item)KONKURS_MISSILES.get(),
         (Item)APFSDS_125.get(),
         (Item)HEAT_125.get(),
         (Item)HE_125.get(),
         (Item)NSVT_BELT.get(),
         (Item)APFSDS_25.get(),
         (Item)HEI_25.get(),
         (Item)M240_BELT.get(),
         (Item)APFSDS_120.get(),
         (Item)MPAT_120.get(),
         (Item)S60_HE_CLIP.get(),
         (Item)S60_AP_CLIP.get(),
         (Item)KOBRA_MISSILES.get(),
         (Item)KOMBAT_MISSILES.get(),
         (Item)DM53_120.get(),
         (Item)DM12_120.get(),
         (Item)DM11_120.get(),
         (Item)OF_100.get(),
         (Item)ARKAN_MISSILES.get(),
         (Item)KORNET_MISSILES.get(),
         (Item)AGS30_BELT.get(),
         (Item)TOS_ROCKET.get(),
         (Item)APFSDS_35.get(),
         (Item)KETF_35.get(),
         (Item)OFL_120.get(),
         (Item)OECC_120.get(),
         (Item)OE_120.get(),
         (Item)GRAD_ROCKET.get()
      );
   }

   public static void register(IEventBus bus) {
      ITEMS.register(bus);
      SOUNDS.register(bus);
   }

   public static Item forWeapon(HumveeWeaponSystem system, HumveeWeaponSystem.Weapon weapon) {
      return weapon == HumveeWeaponSystem.Weapon.MK19 && system.ags30() ? (Item)AGS30_BELT.get() : forWeapon(weapon);
   }

   public static Item forWeapon(HumveeWeaponSystem.Weapon weapon) {
      return switch (weapon) {
         case M2 -> (Item)M2_BELT.get();
         case DSHK -> (Item)DSHK_BELT.get();
         case MK19 -> (Item)MK19_BELT.get();
         case TOW -> (Item)TOW_MISSILE.get();
         case SMOKE -> (Item)SMOKE_CHARGE.get();
         case NONE -> Items.AIR;
         case KPVT -> (Item)KPVT_BELT.get();
         case PKT -> (Item)PKT_BELT.get();
         case S60_HE -> (Item)S60_HE_CLIP.get();
         case S60_AP -> (Item)S60_AP_CLIP.get();
         case A72_AP -> (Item)AP30_BELT.get();
         case A72_HE -> (Item)HE30_BELT.get();
         case SPRUT_AP -> (Item)APFSDS_125.get();
         case SPRUT_HEAT -> (Item)HEAT_125.get();
         case SPRUT_HE -> (Item)HE_125.get();
         case TOS -> Items.AIR;
         case GRAD, TURNTABLE -> (Item)GRAD_ROCKET.get();
      };
   }

   public static Item forBmp2(Bmp2Weapons.Ammo ammo) {
      return switch (ammo) {
         case AP -> (Item)AP30_BELT.get();
         case HE -> (Item)HE30_BELT.get();
         case PKT -> (Item)PKT_BELT.get();
         case SMOKE -> (Item)SMOKE_CHARGE.get();
         case ATGM -> (Item)KONKURS_MISSILES.get();
         case APFSDS_125 -> (Item)APFSDS_125.get();
         case HEAT_125 -> (Item)HEAT_125.get();
         case HE_125 -> (Item)HE_125.get();
         case NSVT -> (Item)NSVT_BELT.get();
         case AP_25 -> (Item)APFSDS_25.get();
         case HE_25 -> (Item)HEI_25.get();
         case TOW -> (Item)TOW_MISSILE.get();
         case M240, M240_LOADER, ANF1 -> (Item)M240_BELT.get();
         case APFSDS_120 -> (Item)APFSDS_120.get();
         case HEAT_120 -> (Item)MPAT_120.get();
         case M2HB, M2_COAX -> (Item)M2_BELT.get();
         case KOBRA -> (Item)KOBRA_MISSILES.get();
         case KOMBAT -> (Item)KOMBAT_MISSILES.get();
         case DM53 -> (Item)DM53_120.get();
         case DM12 -> (Item)DM12_120.get();
         case DM11 -> (Item)DM11_120.get();
         case OF_100 -> (Item)OF_100.get();
         case ARKAN -> (Item)ARKAN_MISSILES.get();
         case AP_2A72 -> (Item)AP30_BELT.get();
         case HE_2A72 -> (Item)HE30_BELT.get();
         case KORNET -> (Item)KORNET_MISSILES.get();
         case AGS30 -> (Item)AGS30_BELT.get();
         case TOS_220 -> (Item)TOS_ROCKET.get();
         case AP_35 -> (Item)APFSDS_35.get();
         case HE_35 -> (Item)KETF_35.get();
         case OFL_120 -> (Item)OFL_120.get();
         case OECC_120 -> (Item)OECC_120.get();
         case OE_120 -> (Item)OE_120.get();
      };
   }

   public static int left(ItemStack box) {
      CompoundTag tag = box.getTag();
      return tag == null ? 0 : Math.max(0, Math.min(99, tag.getInt("IvfLeft")));
   }

   public static ItemStack opened(Item item, int percent) {
      ItemStack box = new ItemStack(item);
      box.getOrCreateTag().putInt("IvfLeft", percent);
      return box;
   }

   public static int percent(int rounds, int full) {
      return (int)(full < 100 ? (rounds * 100L + full - 1L) / full : rounds * 100L / full);
   }

   public static int holds(ItemStack box, int full) {
      int left = left(box);
      return left == 0 ? full : Math.max(1, (int)((long)full * left / 100L));
   }

   public static int perItem(Bmp2Weapons.Ammo ammo, int capacity) {
      return switch (ammo) {
         case TOW, TOS_220 -> 1;
         case M2HB, M2_COAX -> 250;
         default -> capacity;
      };
   }

   static {
      for (String id : new String[]{
         "weapon_m2", "weapon_dshk", "weapon_mk19", "weapon_tow", "weapon_smoke", "weapon_impact", "weapon_reload", "spatial_explosion", "weapon_kpvt"
      }) {
         SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("ivf", id)));
      }

      M2_BELT = ammo("m2_belt", 16);
      DSHK_BELT = ammo("dshk_belt", 16);
      MK19_BELT = ammo("mk19_belt", 16);
      TOW_MISSILE = ammo("tow_missile", 8);
      SMOKE_CHARGE = ammo("smoke_charge", 16);
      AP30_BELT = ammo("2a42_ap_belt", 4);
      HE30_BELT = ammo("2a42_he_belt", 4);
      PKT_BELT = ammo("pkt_belt", 8);
      KPVT_BELT = ammo("kpvt_belt", 16);
      S60_HE_CLIP = ammo("s60_he_clip", 16);
      S60_AP_CLIP = ammo("s60_ap_clip", 16);
      KONKURS_MISSILES = ammo("9m113_missiles", 4);
      APFSDS_125 = ammo("125mm_apfsds", 4);
      HEAT_125 = ammo("125mm_heat", 4);
      HE_125 = ammo("125mm_he", 4);
      NSVT_BELT = ammo("nsvt_belt", 8);
      APFSDS_25 = ammo("25mm_apfsds", 4);
      HEI_25 = ammo("25mm_hei", 4);
      M240_BELT = ammo("m240_belt", 8);
      APFSDS_120 = ammo("120mm_apfsds", 4);
      MPAT_120 = ammo("120mm_mpat", 4);
      KOBRA_MISSILES = ammo("9m112_missiles", 4);
      KOMBAT_MISSILES = ammo("kombat_missiles", 4);
      DM53_120 = ammo("120mm_dm53", 4);
      DM12_120 = ammo("120mm_dm12", 4);
      DM11_120 = ammo("120mm_dm11", 4);
      OF_100 = ammo("100mm_3of32", 4);
      ARKAN_MISSILES = ammo("9m117_missiles", 4);
      KORNET_MISSILES = ammo("9m133_missiles", 4);
      AGS30_BELT = ammo("ags30_belt", 8);
      TOS_ROCKET = ammo("220mm_mo1", 8);
      APFSDS_35 = ammo("35mm_apfsds", 4);
      KETF_35 = ammo("35mm_ketf", 4);
      OFL_120 = ammo("120mm_ofl", 4);
      OECC_120 = ammo("120mm_oecc", 4);
      OE_120 = ammo("120mm_oe", 4);
      GRAD_ROCKET = ammo("122mm_9m22u", 10);
   }
}
