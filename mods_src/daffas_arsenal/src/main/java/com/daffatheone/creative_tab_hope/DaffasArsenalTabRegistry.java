package com.daffatheone.creative_tab_hope;

import com.tacz.guns.init.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class DaffasArsenalTabRegistry {
   public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "daffas_arsenal");
   public static final RegistryObject<CreativeModeTab> DAFFAS_ARSENAL_TAB = CREATIVE_MODE_TABS.register(
      "daffas_arsenal_guns",
      () -> CreativeModeTab.builder()
            .icon(() -> createCustomNBTItem((Item)ModItems.MODERN_KINETIC_GUN.get(), "daffas_arsenal:hk45", 10, "SEMI", true, "daffas_arsenal.gun.hk45"))
            .title(Component.translatable("daffas_arsenal.creativetab.title").withStyle(s -> s.withItalic(false)))
            .displayItems(
               (parameters, output) -> {
                  Item gunItem = (Item)ModItems.MODERN_KINETIC_GUN.get();
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:hk45", 10, "SEMI", false, "daffas_arsenal.gun.hk45"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:hk45_sup", 17, "SEMI", false, "daffas_arsenal.gun.hk45_sup"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:taurus", 5, "SEMI", false, "daffas_arsenal.gun.taurus"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:taurus2", 5, "SEMI", false, "daffas_arsenal.gun.taurus2"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:p99_nohak", 15, "SEMI", false, "daffas_arsenal.gun.p99_nohak"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:p99_hak", 15, "SEMI", false, "daffas_arsenal.gun.p99_hak"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:welrod", 5, "SEMI", false, "daffas_arsenal.gun.welrod"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:wawan2000", 6, "SEMI", false, "daffas_arsenal.gun.wawan2000"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:wawan20002", 6, "SEMI", false, "daffas_arsenal.gun.wawan20002"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:ssg69", 5, "SEMI", false, "daffas_arsenal.gun.ssg69"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:ssg69s", 10, "SEMI", false, "daffas_arsenal.gun.ssg69s"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:sl8", 10, "SEMI", false, "daffas_arsenal.gun.sl8"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:sgputer", 7, "SEMI", false, "daffas_arsenal.gun.sgputer"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:sgputer2", 7, "SEMI", false, "daffas_arsenal.gun.sgputer2"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:spasi15", 5, "SEMI", false, "daffas_arsenal.gun.spasi15"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:harpa9", 30, "AUTO", false, "daffas_arsenal.gun.harpa9"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:mp5k", 15, "AUTO", false, "daffas_arsenal.gun.mp5k"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:apacoba9", 30, "AUTO", false, "daffas_arsenal.gun.apacoba9"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:apacoba9_sup", 30, "AUTO", false, "daffas_arsenal.gun.apacoba9_sup"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:makten_single", 15, "AUTO", false, "daffas_arsenal.gun.makten_single"));
                  output.accept(
                     createCustomNBTItem(gunItem, "daffas_arsenal:makten_single_taktis", 15, "AUTO", false, "daffas_arsenal.gun.makten_single_taktis")
                  );
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:uji", 60, "BURST", false, "daffas_arsenal.gun.uji"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:pego", 50, "AUTO", false, "daffas_arsenal.gun.pego"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:pegont", 50, "AUTO", false, "daffas_arsenal.gun.pegont"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:g36c", 30, "AUTO", false, "daffas_arsenal.gun.g36c"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:g36c_commando", 30, "AUTO", false, "daffas_arsenal.gun.g36c_commando"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:hk416", 30, "AUTO", false, "daffas_arsenal.gun.hk416"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:hk416_sup", 30, "AUTO", false, "daffas_arsenal.gun.hk416_sup"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:hk417", 20, "AUTO", false, "daffas_arsenal.gun.hk417"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:ss1_v5", 30, "AUTO", false, "daffas_arsenal.gun.ss1_v5"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:ss1_v2", 30, "AUTO", false, "daffas_arsenal.gun.ss1_v2"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:ak47", 30, "AUTO", false, "daffas_arsenal.gun.ak47"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:aksopmod", 30, "AUTO", false, "daffas_arsenal.gun.aksopmod"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:gerosa", 20, "AUTO", false, "daffas_arsenal.gun.gerosa"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:sg550", 15, "AUTO", false, "daffas_arsenal.gun.sg550"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:sg552", 15, "AUTO", false, "daffas_arsenal.gun.sg552"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:pegomc", 30, "AUTO", false, "daffas_arsenal.gun.pegomc"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:pegontmc", 30, "BURST", false, "daffas_arsenal.gun.pegontmc"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:migraine3", 100, "AUTO", false, "daffas_arsenal.gun.migraine3"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:g36", 100, "AUTO", false, "daffas_arsenal.gun.g36"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:pego762", 75, "AUTO", false, "daffas_arsenal.gun.pego762"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:m79", 1, "SEMI", false, "daffas_arsenal.gun.m79"));
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:m79sohrt", 1, "SEMI", false, "daffas_arsenal.gun.m79sohrt"));
                  output.accept(
                     createCustomNBTItem(gunItem, "daffas_arsenal:southeastmomssecretweapon", 50, "AUTO", false, "daffas_arsenal.gun.southeastmomssecretweapon")
                  );
                  output.accept(
                     createCustomNBTItem(
                        gunItem, "daffas_arsenal:southeastmomssecretweapon2", 10, "AUTO", false, "daffas_arsenal.gun.southeastmomssecretweapon2"
                     )
                  );
                  output.accept(
                     createCustomNBTItem(
                        gunItem, "daffas_arsenal:southeastmomssecretweapon3", 1, "AUTO", false, "daffas_arsenal.gun.southeastmomssecretweapon3"
                     )
                  );
                  output.accept(createCustomNBTItem(gunItem, "daffas_arsenal:samula3", 30, "AUTO", false, "daffas_arsenal.gun.samula3"));
               }
            )
            .build()
   );

   private static ItemStack createCustomNBTItem(Item baseItem, String gunId, int ammoCount, String fireMode, boolean hasBulletInBarrel, String displayNameKey) {
      ItemStack stack = new ItemStack(baseItem);
      CompoundTag tag = stack.getOrCreateTag();
      tag.putString("GunId", gunId);
      tag.putInt("GunCurrentAmmoCount", ammoCount);
      tag.putString("GunFireMode", fireMode);
      tag.putBoolean("HasBulletInBarrel", hasBulletInBarrel);
      stack.setTag(tag);
      stack.setHoverName(Component.translatable(displayNameKey).withStyle(s -> s.withItalic(false)));
      return stack;
   }
}
