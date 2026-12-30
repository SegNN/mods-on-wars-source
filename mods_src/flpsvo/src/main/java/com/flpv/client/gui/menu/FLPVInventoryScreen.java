package com.flpv.client.gui.menu;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVTitleScreen;
import com.flpv.client.kpk.app.PatchEditorApp;
import com.flpv.client.patch.FLPVPatchManager;
import com.flpv.client.ui.FLPVFont;
import com.flpv.network.EquipItemRequestPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.FLPVCaseOpener;
import com.flpv.server.FLPVKits;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class FLPVInventoryScreen extends FLPVTitleBaseScreen {
   private final List<FLPVInventoryScreen.DisplayItem> allItems = new ArrayList<>();
   private final List<FLPVInventoryScreen.DisplayItem> visibleItems = new ArrayList<>();
   private FLPVInventoryScreen.InvCategory selectedCategory = FLPVInventoryScreen.InvCategory.ALL;
   private int selectedItemIdx = 0;
   private boolean searchActive = false;
   private String searchText = "";
   private boolean searchFocused = false;
   private int cursorTick = 0;
   private float searchProgress = 0.0F;
   private float searchIconHover = 0.0F;
   private final float[] catHovers = new float[FLPVInventoryScreen.InvCategory.values().length];
   private double scrollY = 0.0;
   private double targetScrollY = 0.0;
   private float equipBtnHover = 0.0F;
   private float inspectBtnHover = 0.0F;

   public FLPVInventoryScreen() {
      this(null);
   }

   public FLPVInventoryScreen(String var1) {
      super(Component.literal("FrontPole Inventory"), FLPVTopBar.NavTab.INVENTORY);
      this.syncFromClientData();
      if (var1 != null && !var1.isBlank()) {
         for (FLPVInventoryScreen.DisplayItem var3 : this.allItems) {
            if (var3.name.equalsIgnoreCase(var1)) {
               this.selectedCategory = var3.category;
               break;
            }
         }
      }

      this.updateCategoryFilter(true);
      if (var1 != null && !var1.isBlank()) {
         for (int var4 = 0; var4 < this.visibleItems.size(); var4++) {
            if (this.visibleItems.get(var4).name.equalsIgnoreCase(var1)) {
               this.selectedItemIdx = var4;
               this.scrollToSelectedItem();
               break;
            }
         }
      }
   }

   public static ResourceLocation safeLoc(String var0, String var1) {
      if (var1 != null && !var1.isBlank()) {
         try {
            String var2 = var1.toLowerCase(Locale.ROOT).trim();
            return !var2.matches("^[a-z0-9/_.-]+$") ? null : new ResourceLocation(var0, var2);
         } catch (Throwable var3) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static ResourceLocation getItemTexture(FLPVInventoryScreen.DisplayItem var0) {
      if (var0 == null) {
         return null;
      } else if (var0.patchId == null || !var0.patchId.startsWith("custom_patch_")) {
         return getItemTextureForName(var0.name, var0.type, var0.patchId);
      } else {
         return FLPVPatchManager.hasSavedPatch(var0.patchId)
            ? FLPVPatchManager.getPatchTexture(var0.patchId)
            : safeLoc("flpv", "textures/gui/patches/empty_custom_patch.png");
      }
   }

   public static ResourceLocation getItemTextureForName(String var0, String var1) {
      return getItemTextureForName(var0, var1, "");
   }

   public static ResourceLocation getItemTextureForName(String var0, String var1, String var2) {
      if (var0 == null) {
         var0 = "";
      }

      String var3 = var0.toLowerCase(Locale.ROOT);
      String var4 = var2 != null && !var2.isEmpty() ? var2 : "";
      if ("Контейнер".equals(var1) || var3.contains("кейс") || var3.contains("case")) {
         return FLPVCaseScreen.getTextureForCase(var0);
      } else if (var3.contains("сборник ссо") || var3.contains("elite_pass") || var3.contains("сco")) {
         return safeLoc("flpv", "textures/gui/shop/offer_sso.png");
      } else if (var3.contains("морфин") || var3.contains("morphine")) {
         return safeLoc("marbledsfirstaid", "textures/item/morphine.png");
      } else if (var3.contains("dm51") || var3.contains("dms1") || var3.contains("dm51a3") || var3.contains("dms1a3")) {
         return safeLoc("explosives", "textures/item/dm51a3.png");
      } else if (var3.contains("rgd") || var3.contains("ргд")) {
         return safeLoc("explosives", "textures/item/rgd-5.png");
      } else if (var3.contains("rgo") || var3.contains("рго")) {
         return safeLoc("explosives", "textures/item/rgo.png");
      } else if (var3.contains("rgn") || var3.contains("ргн")) {
         return safeLoc("explosives", "textures/item/rgn.png");
      } else if (var3.contains("f1") || var3.contains("ф-1") || var3.contains("ф1")) {
         return safeLoc("explosives", "textures/item/f_1.png");
      } else if (var3.contains("m67")) {
         return safeLoc("explosives", "textures/item/m67.png");
      } else if (var3.contains("l109")) {
         return safeLoc("explosives", "textures/item/l109a2.png");
      } else if (var3.contains("m18")) {
         return safeLoc("explosives", "textures/item/m18.png");
      } else if (var3.contains("rdg") || var3.contains("рдг")) {
         return safeLoc("explosives", "textures/item/rdg_2.png");
      } else if (var3.contains("tm-62") || var3.contains("тм-62") || var3.contains("тм62")) {
         return safeLoc("explosives", "textures/item/tm-62.png");
      } else if (var3.contains("lepestok") || var3.contains("лепесток") || var3.contains("пфм-1") || var3.contains("пфм1")) {
         return safeLoc("explosives", "textures/item/lepestok.png");
      } else if (var3.contains("pmn") || var3.contains("пмн")) {
         return safeLoc("explosives", "textures/item/pmn-2.png");
      } else if (var3.contains("hk45")
         || var3.contains("hk 45")
         || var3.contains("hk_45")
         || var3.contains("daffas_arsenal:hk45")
         || var3.contains("daffas_arsenal_hk45")) {
         return safeLoc("flpv", "textures/icons/hk45.png");
      } else if (var3.contains("p99")
         || var3.contains("walther")
         || var3.contains("walter")
         || var3.contains("p99_nohak")
         || var3.contains("p99_nokhak")
         || var3.contains("nohak")
         || var3.contains("daffas_arsenal:p99")
         || var3.contains("daffas_arsenal_p99")) {
         return safeLoc("flpv", "textures/icons/p99_nohak.png");
      } else if (var3.contains("mk23") || var3.contains("hk_mk23") || var3.contains("hk mk23")) {
         return safeLoc("flpv", "textures/gui/icons/hk_mk23_icon.png");
      } else if (var3.contains("spr15") || var3.contains("spr15hb") || var3.contains("spr-15")) {
         return safeLoc("flpv", "textures/gui/icons/spr15hb_hud_icon.png");
      } else if (var3.contains("рюкзак") || var3.contains("rukzak") || var3.contains("backpack")) {
         return safeLoc("flpv", "textures/gui/icons/rukzak.png");
      } else if (!"Нож".equals(var1)
         && !"Перчатки".equals(var1)
         && !var3.contains("нож")
         && !var3.contains("керамбит")
         && !var3.contains("стилет")
         && !var3.contains("кинжал")
         && !var3.contains("бабочк")
         && !var3.contains("тычков")
         && !var3.contains("штык")
         && !var3.contains("dagger")
         && !var3.contains("knife")) {
         if (!var4.isEmpty()) {
            if (var4.startsWith("custom_patch_") || var3.contains("кастомная нашивка")) {
               ResourceLocation var5 = FLPVPatchManager.getPatchTexture(var4);
               if (var5 != null) {
                  return var5;
               }
            }

            String var8 = var4.endsWith(".png") ? var4.substring(0, var4.length() - 4) : var4;
            ResourceLocation var6 = safeLoc("flpv", "textures/gui/patches/" + var8 + ".png");
            if (var6 != null) {
               return var6;
            }
         }

         if (var3.contains("пустая нашивка") || var3.contains("empty_custom_patch") || var3.contains("custom_patch_blank") || var3.contains("empty_patch")) {
            return safeLoc("flpv", "textures/gui/patches/empty_custom_patch.png");
         } else if (var3.contains("кастомная нашивка")) {
            return FLPVPatchManager.getPatchTexture(var0);
         } else if ("Патч".equals(var1)
            || "Нашивка".equals(var1)
            || var3.contains("нашив")
            || var3.contains("шеврон")
            || var3.contains("патч")
            || var3.contains("флаг")
            || var3.endsWith("_patch")) {
            String var9 = FLPVCaseOpener.getPatchIdByName(var0);
            if (var9 != null && !var9.isEmpty()) {
               String var10 = var9.endsWith(".png") ? var9.substring(0, var9.length() - 4) : var9;
               ResourceLocation var7 = safeLoc("flpv", "textures/gui/patches/" + var10 + ".png");
               if (var7 != null) {
                  return var7;
               }
            }

            String[] var11 = new String[]{
               "russian_flag_patch",
               "belorussian_flag_patch",
               "american_flag_patch",
               "urban_american_flag_patch",
               "centurion_patch",
               "covenant_patch",
               "crimson_patch",
               "crown_patch",
               "battle_scarred_patch",
               "kill_joy_patch",
               "new_york_patch",
               "omicron_patch",
               "operative_patch",
               "praetorian_patch",
               "stalwart_patch",
               "titan_patch",
               "titan_ii_patch",
               "british_flag_patch",
               "german_flag_patch"
            };
            int var12 = Math.abs(var0.hashCode()) % var11.length;
            return safeLoc("flpv", "textures/gui/patches/" + var11[var12] + ".png");
         } else if (var3.contains("броня бмд") || var3.contains("bmd_armor")) {
            return safeLoc("flpv", "textures/icons/bmd_armor.png");
         } else if (var3.contains("кустарн") || var3.contains("bmd_kustar")) {
            return safeLoc("flpv", "textures/icons/bmd_kustar.png");
         } else if (var3.contains("бревно") || var3.contains("brevno")) {
            return safeLoc("flpv", "textures/icons/brevno.png");
         } else if (var3.contains("маскировочн")
            || var3.contains("маскировка")
            || var3.contains("сеть")
            || var3.contains("mask_set")
            || var3.contains("листва")) {
            return safeLoc("flpv", "textures/icons/mask_set.png");
         } else if (var3.contains("мангал") || var3.contains("mangal")) {
            return safeLoc("flpv", "textures/icons/mangal.png");
         } else if (var3.contains("баррикад") || var3.contains("barricade")) {
            return safeLoc("flpv", "textures/structures/barricades.png");
         } else if (var3.contains("тент") || var3.contains("tent")) {
            return safeLoc("flpv", "textures/icons/tent.png");
         } else if (var3.contains("ящик") || var3.contains("yashik")) {
            return safeLoc("flpv", "textures/icons/yashik.png");
         } else if (var3.contains("в-46") || var3.contains("v46") || var3.contains("дизель")) {
            return safeLoc("flpv", "textures/icons/v46.png");
         } else if ("Обвес".equals(var1)
            || var3.contains("прицел")
            || var3.contains("коллиматор")
            || var3.contains("глушитель")
            || var3.contains("приклад")
            || var3.contains("рукоятка")
            || var3.contains("магазин")) {
            return null;
         } else if (var3.contains("рпо") || var3.contains("шмель") || var3.contains("rpo_a")) {
            return safeLoc("flpv", "textures/icons/rpo_a.png");
         } else if (var3.contains("рпг-29") || var3.contains("вампир") || var3.contains("rpg29")) {
            return safeLoc("flpv", "textures/icons/rpg29.png");
         } else if (var3.contains("рпг-27") || var3.contains("таволга") || var3.contains("rpg27")) {
            return safeLoc("flpv", "textures/icons/rpg27.png");
         } else if (var3.contains("рпг-26") || var3.contains("аглень") || var3.contains("rpg26")) {
            return safeLoc("flpv", "textures/icons/rpg26.png");
         } else if (var3.contains("рпг-18") || var3.contains("муха") || var3.contains("rpg18")) {
            return safeLoc("flpv", "textures/icons/rpg18.png");
         } else if (var3.contains("рпг-7") || var3.contains("rpg7")) {
            return safeLoc("flpv", "textures/icons/rpg7og.png");
         } else if (var3.contains("m72") || var3.contains("м72") || var3.contains("law")) {
            return safeLoc("flpv", "textures/icons/m72.png");
         } else if (var3.contains("at4") || var3.contains("ат4")) {
            return safeLoc("flpv", "textures/icons/at4.png");
         } else if (var3.contains("javelin") || var3.contains("джавелин")) {
            return safeLoc("flpv", "textures/icons/javelin.png");
         } else if (var3.contains("stinger") || var3.contains("стингер")) {
            return safeLoc("flpv", "textures/icons/stinger.png");
         } else if (var3.contains("игла") || var3.contains("igla")) {
            return safeLoc("flpv", "textures/icons/igla_s.png");
         } else if (var3.contains("конкурс") || var3.contains("konkurs")) {
            return safeLoc("flpv", "textures/icons/ptrk_konkurs.png");
         } else {
            return !var3.contains("smaw") && !var3.contains("mark153") ? null : safeLoc("flpv", "textures/icons/mark153.png");
         }
      } else if (var3.contains("керамбит") || var3.contains("karambit")) {
         return safeLoc("flpv", "textures/icons/knife_karambit.png");
      } else if (var3.contains("мачете") || var3.contains("machete")) {
         return safeLoc("flpv", "textures/icons/knife_machete.png");
      } else if (var3.contains("бабочка") || var3.contains("butterfly")) {
         return safeLoc("flpv", "textures/icons/knife_butterfly.png");
      } else if (var3.contains("стилет") || var3.contains("stiletto")) {
         return safeLoc("flpv", "textures/icons/knife_stiletto.png");
      } else if (var3.contains("скелет") || var3.contains("skeleton")) {
         return safeLoc("flpv", "textures/icons/knife_skeleton.png");
      } else if (var3.contains("тактическ") || var3.contains("tactical")) {
         return safeLoc("flpv", "textures/icons/knife_tactical.png");
      } else if (var3.contains("дефолт") || var3.contains("default") || var3.contains("кинжал") || var3.contains("dagger")) {
         return safeLoc("flpv", "textures/icons/knife_dagger.png");
      } else if (var3.contains("тычков") || var3.contains("push")) {
         return safeLoc("flpv", "textures/icons/knife_push.png");
      } else {
         return !var3.contains("штык") && !var3.contains("bayonet")
            ? safeLoc("flpv", "textures/icons/knife_dagger.png")
            : safeLoc("flpv", "textures/icons/knife_bayonet.png");
      }
   }

   private static FLPVInventoryScreen.InvCategory mapTypeToCategory(String var0, String var1) {
      if (var0 == null) {
         var0 = "";
      }

      String var2 = var1 != null ? var1.toLowerCase(Locale.ROOT) : "";
      if (var0.equals("Контейнер") || var2.contains("кейс") || var2.contains("case")) {
         return FLPVInventoryScreen.InvCategory.CASES;
      } else if (var0.equals("Патч")
         || var0.equals("Нашивка")
         || var2.contains("нашив")
         || var2.contains("шеврон")
         || var2.contains("патч")
         || var2.contains("patch")
         || var2.endsWith("_patch")
         || var2.contains("флаг")) {
         return FLPVInventoryScreen.InvCategory.PATCHES;
      } else if (var0.equals("Нож")
         || var0.equals("Перчатки")
         || var2.contains("нож")
         || var2.contains("керамбит")
         || var2.contains("стилет")
         || var2.contains("кинжал")) {
         return FLPVInventoryScreen.InvCategory.KNIVES;
      } else if (var0.equals("Тех. обвес") || var2.contains("бмд") || var2.contains("бревно") || var2.contains("мангал") || var2.contains("сеть")) {
         return FLPVInventoryScreen.InvCategory.TECH_ATTACHMENTS;
      } else if (!var0.equals("Огнестрельное") && !var0.equals("Снайперская винтовка")) {
         return !var0.equals("Обвес")
               && !var2.contains("прицел")
               && !var2.contains("магазин")
               && !var2.contains("глушитель")
               && !var2.contains("коллиматор")
               && !var2.contains("рукоятка")
               && !var2.contains("приклад")
            ? FLPVInventoryScreen.InvCategory.ALL
            : FLPVInventoryScreen.InvCategory.ATTACHMENTS;
      } else {
         return !FLPVTitleScreen.isSecondaryWeapon(var1) && !var2.contains("рпо") && !var2.contains("рпг") && !var2.contains("law") && !var2.contains("шмель")
            ? FLPVInventoryScreen.InvCategory.WEAPONS
            : FLPVInventoryScreen.InvCategory.SECONDARY;
      }
   }

   private static String getItemDescription(String var0, String var1) {
      if (var0 == null) {
         return "Снаряжение игрока FrontPole.";
      } else {
         String var2 = var0.toLowerCase(Locale.ROOT);
         if (var2.contains("кейс") || "Контейнер".equals(var1)) {
            return "ОТКРЫТЬ ДЛЯ ПОЛУЧЕНИЯ НАГРАДЫ";
         } else if (var2.contains("броня бмд")) {
            return "Комплект дополнительного бронирования для боевой машины десанта.";
         } else if (var2.contains("кустарная защита")) {
            return "Полевая навесная защита от кумулятивных боеприпасов и дронов.";
         } else if (var2.contains("маскировочная сеть")) {
            return "Маскировочное покрытие, снижающее заметность техники на местности.";
         } else if (var2.contains("бревно")) {
            return "Штатное бревно самовытаскивания для преодоления тяжелого бездорожья.";
         } else if (var2.contains("мангал")) {
            return "Защитный противодроновый навес над башней бронетехники.";
         } else if (var2.contains("рпо-а")) {
            return "Реактивный пехотный огнемет 'Шмель' термобарического действия.";
         } else if (var2.contains("рпг-27")) {
            return "Реактивная противотанковая граната 'Таволга' с тандемной кумулятивной частью.";
         } else if (var2.contains("рпг-26")) {
            return "Одноразовый реактивный противотанковый гранатомет 'Аглень'.";
         } else if (var2.contains("рпг-18")) {
            return "Советская реактивная противотанковая граната 'Муха'.";
         } else if (var2.contains("m72") || var2.contains("law")) {
            return "Легкое противотанковое оружие калибра 66 мм производства США.";
         } else if (var2.contains("увеличенный магазин 3") || var2.contains("увел. магазин 3")) {
            return "Оружейный обвес (Магазин). Максимальное увеличение боезапаса оружия. Доступен для установки на совместимое оружие в меню экипировки.";
         } else if (var2.contains("увеличенный магазин 2") || var2.contains("увел. магазин 2")) {
            return "Оружейный обвес (Магазин). Среднее расширение боекомплекта. Доступен для установки на совместимое оружие в меню экипировки.";
         } else if (var2.contains("снайперский увел. магазин")) {
            return "Оружейный обвес (Магазин). Увеличенный магазин для снайперских и марксманских винтовок. Доступен для установки в меню экипировки.";
         } else if (var2.contains("дробовой увел. магазин")) {
            return "Оружейный обвес (Магазин). Увеличенный магазин повышенной емкости для дробовиков. Доступен для установки в меню экипировки.";
         } else if (var2.contains("elcan") || var2.contains("элкан")) {
            return "Оружейный обвес (Прицел). Тактический оптический прицел ELCAN SpecterDR 4x. Доступен для установки на оружие в меню экипировки.";
         } else if (var2.contains("retro") || var2.contains("ретро")) {
            return "Оружейный обвес (Прицел). Оптический прицел Retro 2x малой кратности. Доступен для установки на оружие в меню экипировки.";
         } else if (var2.contains("552")) {
            return "Оружейный обвес (Прицел). Голографический коллиматорный прицел 552. Доступен для установки на оружие в меню экипировки.";
         } else if (var2.contains("coyote") || var2.contains("койот")) {
            return "Оружейный обвес (Прицел). Компактный коллиматорный прицел Coyote. Доступен для установки на оружие в меню экипировки.";
         } else if (var2.contains("heknah") || var2.contains("хекнах")) {
            return "Оружейный обвес (Дульный). Элитный глушитель Heknah. Снижает вспышку и звук выстрела. Доступен для установки в меню экипировки.";
         } else if (var2.contains("ursus") || var2.contains("урсус")) {
            return "Оружейный обвес (Дульный). Тактический глушитель Ursus. Снижает звук выстрела. Доступен для установки в меню экипировки.";
         } else if (var2.contains("рукоятка td")) {
            return "Оружейный обвес (Рукоятка). Тактическая передняя рукоятка TD. Снижает отдачу. Доступна для установки в меню экипировки.";
         } else if (var2.contains("осовец")) {
            return "Оружейный обвес (Рукоятка). Тактическая рукоятка Осовец (Черная). Улучшает контроль отдачи. Доступна в меню экипировки.";
         } else if (var2.contains("se-5") || var2.contains("se5")) {
            return "Оружейный обвес (Рукоятка). Эргономичная рукоятка SE-5. Улучшает стабилизацию при стрельбе. Доступна в меню экипировки.";
         } else if (var2.contains("тактический приклад")) {
            return "Оружейный обвес (Приклад). Тактический регулируемый приклад. Улучшает эргономику и контроль оружия в меню экипировки.";
         } else if (var2.contains("легкий приклад") || var2.contains("oem")) {
            return "Оружейный обвес (Приклад). Облегченный приклад OEM. Увеличивает скорость прицеливания. Доступен в меню экипировки.";
         } else {
            return !"Обвес".equals(var1)
                  && !var2.contains("обвес")
                  && !var2.contains("прицел")
                  && !var2.contains("глушитель")
                  && !var2.contains("рукоятка")
                  && !var2.contains("магазин")
               ? "Тактическое снаряжение FrontPole. Тип: " + var1
               : "Оружейный обвес. Можно экипировать и устанавливать на совместимое оружие в меню экипировки (Лодаут / Вооружение).";
         }
      }
   }

   private void syncFromClientData() {
      this.allItems.clear();
      synchronized (FLPVClientData.cachedInventory) {
         boolean var2 = false;

         for (FLPVTitleScreen.InventoryItem var4 : FLPVClientData.cachedInventory) {
            if (var4.name != null) {
               FLPVInventoryScreen.ItemQuality var5 = FLPVInventoryScreen.ItemQuality.fromRarity(var4.rarity != null ? var4.rarity.name() : "COMMON");
               FLPVInventoryScreen.InvCategory var6 = mapTypeToCategory(var4.type, var4.name);
               boolean var7 = var6 == FLPVInventoryScreen.InvCategory.CASES || var4.type != null && var4.type.equals("Контейнер");
               if (var6 == FLPVInventoryScreen.InvCategory.KNIVES) {
                  var2 = true;
               }

               String var8 = getItemDescription(var4.name, var4.type != null ? var4.type : "");
               String var9 = var4.patchId;
               if ((var9 == null || var9.isEmpty()) && (var4.name.contains("Кастомная нашивка") || var4.name.contains("Пустая нашивка"))) {
                  var9 = "custom_patch_1";
               }

               boolean var10 = var4.equipped;
               if (var6 == FLPVInventoryScreen.InvCategory.PATCHES) {
                  var10 = var4.equipped || var9 != null && !var9.isEmpty() && var9.equals(FLPVClientData.equippedPatch);
               }

               this.allItems.add(new FLPVInventoryScreen.DisplayItem(var4.name, var9, var4.type, var5, var6, var8, var4.count, var7, var10));
            }
         }

         if (!var2) {
            this.allItems
               .add(
                  0,
                  new FLPVInventoryScreen.DisplayItem(
                     "Кинжал (Дефолтный)",
                     "Нож",
                     FLPVInventoryScreen.ItemQuality.GRAY,
                     FLPVInventoryScreen.InvCategory.KNIVES,
                     "Стандартный армейский кинжал.",
                     1,
                     false,
                     true
                  )
               );
         }
      }
   }

   public void scrollToSelectedItem() {
      if (this.selectedItemIdx >= 0 && this.selectedItemIdx < this.visibleItems.size()) {
         byte var1 = 3;
         byte var2 = 20;
         short var3 = 140;
         int var4 = this.selectedItemIdx / var1;
         int var5 = var4 * (var3 + var2);
         int var6 = var5 + var3;
         short var7 = 460;
         if (var5 < this.targetScrollY) {
            this.targetScrollY = var5;
         } else if (var6 > this.targetScrollY + var7) {
            this.targetScrollY = Math.max(0, var6 - var7);
         }
      }
   }

   private void updateCategoryFilter() {
      this.updateCategoryFilter(true);
   }

   private void updateCategoryFilter(boolean var1) {
      this.visibleItems.clear();
      String var2 = this.searchText.trim().toLowerCase(Locale.ROOT);

      for (FLPVInventoryScreen.DisplayItem var4 : this.allItems) {
         boolean var5 = this.selectedCategory == FLPVInventoryScreen.InvCategory.ALL || var4.category == this.selectedCategory;
         boolean var6 = var2.isEmpty() || var4.name.toLowerCase(Locale.ROOT).contains(var2);
         if (var5 && var6) {
            this.visibleItems.add(var4);
         }
      }

      if (this.selectedItemIdx >= this.visibleItems.size()) {
         this.selectedItemIdx = this.visibleItems.isEmpty() ? 0 : this.visibleItems.size() - 1;
      }

      if (var1) {
         this.targetScrollY = 0.0;
         this.scrollY = 0.0;
      } else {
         this.scrollToSelectedItem();
      }
   }

   @Override
   public void tick() {
      super.tick();
      this.cursorTick++;
      if (FLPVClientData.inventorySynced) {
         this.syncFromClientData();
         this.updateCategoryFilter(false);
         FLPVClientData.inventorySynced = false;
      }
   }

   @Override
   protected void renderMenuContent(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      PoseStack var7 = var1.pose();
      Minecraft var8 = Minecraft.getInstance();
      this.scrollY = lerp((float)this.scrollY, (float)this.targetScrollY, 0.25F);
      this.searchProgress = lerp(this.searchProgress, this.searchActive ? 1.0F : 0.0F, 0.22F);
      FLPVFont var9 = FLPVFont.get(34.0F);
      FLPVFont var10 = FLPVFont.get(24.0F);
      FLPVFont var11 = FLPVFont.get(18.0F);
      FLPVFont var12 = FLPVFont.get(18.0F);
      FLPVFont var13 = FLPVFont.get(14.0F);
      FLPVFont var14 = FLPVFont.get(12.0F);
      FLPVFont var15 = FLPVFont.get(24.0F);
      FLPVFont var16 = FLPVFont.get(18.0F);
      FLPVFont var17 = FLPVFont.get(15.0F);
      FLPVFont var18 = FLPVFont.get(22.0F);
      FLPVFont var19 = FLPVFont.get(18.0F);
      var1.fillGradient(0, 98, var2, var3, 1142692116, -587202560);
      int var20 = FLPVMenusDesign.drawHeaderBar(var1, var9, "ИНВЕНТАРЬ", var2);
      short var21 = 460;
      int var22 = var3 - var20 - 32;
      byte var23 = 52;
      int var24 = var20 + 20;
      var1.fill(var23, var24, var23 + var21, var24 + var22, -16251131);
      FLPVMenusDesign.drawOutline(var1, var23, var24, var21, var22, 2, -13620959);
      byte var25 = 56;
      var1.fill(var23, var24, var23 + var21, var24 + var25, -15659252);
      FLPVMenusDesign.drawOutline(var1, var23, var24, var21, var25, 2, -13620959);
      String var26 = var8.getUser() != null ? var8.getUser().getName().toUpperCase() : "PLAYER";
      int var27 = var24 + (var25 - var10.getLineHeight()) / 2;
      if (FLPVClientData.hasElite) {
         int var28 = var10.width(var26);
         int var29 = var10.width("  [ССО ✓]");
         int var30 = var28 + var29;
         float var31 = var23 + (var21 - var30) / 2.0F;
         var10.draw(var7, var26, var31, var27, -1);
         var10.draw(var7, "  [ССО ✓]", var31 + var28, var27, -2307672);
      } else {
         var10.drawCentered(var7, var26, var23 + var21 / 2.0F, var27, -1);
      }

      int var111 = var24 + var22 - 42;
      int var112 = var24 + var25 + 12;
      int var113 = var21 - 48;
      byte var114 = 48;
      int var32 = var23 + 24;
      int var33 = var111 - var19.getLineHeight() - 14 - var114;
      int var34 = var33 - 10;
      FLPVMenusDesign.startScissor(this, var23 + 2, var24 + var25 + 2, var23 + var21 - 2, var34);
      FLPVMenusDesign.renderPlayerModelInsideBounds(var1, var23 + var21 / 2, var112, var34, var4, var5);
      FLPVMenusDesign.endScissor();
      var1.fill(var32, var33, var32 + var113, var33 + var114, -15659252);
      FLPVMenusDesign.drawOutline(var1, var32, var33, var113, var114, 1, -13620959);
      int var35 = FLPVClientData.coins;
      int var36 = FLPVClientData.dollars;
      String var37 = String.format(Locale.US, "%,d", Math.max(0, var35)) + " ⛃";
      String var38 = String.format(Locale.US, "%,d", Math.max(0, var36)) + " $";
      FLPVFont var39 = FLPVFont.get(14.0F);
      FLPVFont var40 = FLPVFont.get(16.0F);
      int var41 = var33 + 6;
      int var42 = var33 + 26;
      var39.draw(var7, "МОНЕТЫ:", var32 + 14, var41, -7699842);
      var40.draw(var7, var37, var32 + 88, var41, -10496);
      var39.draw(var7, "ДОЛЛАРЫ:", var32 + 14, var42, -7699842);
      var40.draw(var7, var38, var32 + 88, var42, -11870106);
      int var43 = Math.max(1, 1 + FLPVClientData.clientLevel / 100);
      int var44 = Math.max(0, FLPVClientData.clientLevel % 100);
      byte var45 = 100;
      float var46 = Math.min(1.0F, (float)var44 / var45);
      int var47 = var21 - 48;
      byte var48 = 14;
      int var49 = var23 + 24;
      var19.draw(var7, "УРОВЕНЬ: " + var43, var49, var111 - var19.getLineHeight() - 6, -1);
      String var50 = var44 + " / " + var45 + " ОПЫТА";
      var19.draw(var7, var50, var49 + var47 - var19.width(var50), var111 - var19.getLineHeight() - 6, -2307672);
      var1.fill(var49, var111, var49 + var47, var111 + var48, -15264752);
      FLPVMenusDesign.drawOutline(var1, var49, var111, var47, var48, 1, -13620959);
      int var51 = (int)(var47 * var46);
      if (var51 > 0) {
         var1.fill(var49 + 1, var111 + 1, var49 + var51 - 1, var111 + var48 - 1, -2307672);
      }

      int var52 = var23 + var21 + 32;
      int var53 = var2 - var52 - 52;
      int var56 = var24 + 10;
      int var57 = var52 + 6;
      int var58 = var56 - 2;
      boolean var59 = var4 >= var57 && var4 <= var57 + 32 && var5 >= var58 && var5 <= var58 + 32;
      this.searchIconHover = lerp(this.searchIconHover, var59 ? 1.0F : 0.0F, 0.25F);
      int var60 = FLPVTopBar.interpolateColor(-1, -2307672, this.searchIconHover);
      if (this.searchActive) {
         int var61 = var57 + 4;
         int var62 = var58 + 4;
         var1.fill(var61, var62, var61 + 12, var62 + 2, var60);
         var1.fill(var61 + 5, var62 - 5, var61 + 7, var62 + 7, var60);
      } else {
         FLPVMenusDesign.drawSearchIcon(var1, var57 + 10, var58 + 10, 16, var60);
      }

      int var115 = var52 + 44;
      int var116 = var53 - 60;
      byte var63 = 34;
      if (this.searchProgress > 0.02F) {
         int var64 = (int)(this.searchProgress * 255.0F);
         int var65 = var64 / 2 << 24 | 1249549;
         int var66 = var64 << 24 | (this.searchFocused ? -2307672 : -13620959) & 16777215;
         var1.fill(var115, var56, var115 + var116, var56 + var63, var65);
         FLPVMenusDesign.drawOutline(var1, var115, var56, var116, var63, 1, var66);
         int var67 = var56 + (var63 - var11.getLineHeight()) / 2;
         if (this.searchText.isEmpty() && !this.searchFocused) {
            int var125 = var64 / 2 << 24 | 4734514;
            var11.draw(var7, "ВВЕДИТЕ НАЗВАНИЕ ДЛЯ ПОИСКА...", var115 + 12, var67, var125);
         } else {
            int var68 = var64 << 24 | 16777215;
            var11.draw(var7, this.searchText, var115 + 12, var67, var68);
            if (this.searchFocused && this.cursorTick / 10 % 2 == 0) {
               int var69 = var115 + 12 + var11.width(this.searchText) + 2;
               var1.fill(var69, var67 - 2, var69 + 2, var67 + var11.getLineHeight() + 2, var64 << 24 | 14469544);
            }
         }
      }

      if (this.searchProgress < 0.98F) {
         int var117 = (int)((1.0F - this.searchProgress) * 255.0F);
         int var119 = var52 + 44;
         byte var121 = 28;

         for (FLPVInventoryScreen.InvCategory var70 : FLPVInventoryScreen.InvCategory.values()) {
            int var71 = var11.width(var70.title);
            boolean var72 = var70 == this.selectedCategory;
            boolean var73 = var4 >= var119 - 4 && var4 <= var119 + var71 + 4 && var5 >= var56 && var5 <= var56 + 26;
            this.catHovers[var70.ordinal()] = lerp(this.catHovers[var70.ordinal()], var73 ? 1.0F : 0.0F, 0.25F);
            int var74 = var72 ? -1 : FLPVTopBar.interpolateColor(-7699842, -1, this.catHovers[var70.ordinal()]);
            int var75 = var117 << 24 | var74 & 16777215;
            var11.draw(var7, var70.title, var119, var56, var75);
            if (var72) {
               var1.fill(var119, var56 + var11.getLineHeight() + 4, var119 + var71, var56 + var11.getLineHeight() + 8, var117 << 24 | 14469544);
            }

            var119 += var71 + var121;
         }
      }

      int var118 = var56 + 46;
      short var120 = 460;
      int var122 = var118 + var120 + 20;
      short var124 = 260;
      byte var127 = 3;
      byte var129 = 24;
      byte var130 = 20;
      int var131 = (var53 - (var127 - 1) * var129) / var127;
      short var132 = 140;
      int var133 = (int)Math.ceil((double)this.visibleItems.size() / var127);
      int var134 = var133 * var132 + Math.max(0, var133 - 1) * var130;
      double var135 = Math.max(0, var134 - var120);
      this.targetScrollY = Math.max(0.0, Math.min(this.targetScrollY, var135));
      FLPVMenusDesign.startScissor(this, var52, var118, var52 + var53, var118 + var120);

      for (int var77 = 0; var77 < this.visibleItems.size(); var77++) {
         int var78 = var77 / var127;
         int var79 = var77 % var127;
         int var80 = var52 + var79 * (var131 + var129);
         int var81 = (int)(var118 + var78 * (var132 + var130) - this.scrollY);
         if (var81 + var132 > var118 - 100 && var81 < var118 + var120 + 100) {
            boolean var82 = var4 >= var80 && var4 <= var80 + var131 && var5 >= Math.max(var81, var118) && var5 <= Math.min(var81 + var132, var118 + var120);
            boolean var83 = var77 == this.selectedItemIdx;
            FLPVInventoryScreen.DisplayItem var84 = this.visibleItems.get(var77);
            FLPVInventoryScreen.ItemQuality var85 = var84.quality;
            var84.hoverAnim = lerp(var84.hoverAnim, var82 ? 1.0F : 0.0F, 0.25F);
            var1.fill(var80, var81, var80 + var131, var81 + var132, -15987959);
            var1.fillGradient(var80 + 2, var81 + 2, var80 + var131 - 2, var81 + var132 - 2, var85.gradientTopColor, -16251131);
            int var86 = !var84.equipped && !var83 ? FLPVTopBar.interpolateColor(var85.borderColor, -1, var84.hoverAnim) : -2307672;
            FLPVMenusDesign.drawOutline(var1, var80, var81, var131, var132, !var84.equipped && !var83 ? 1 : 2, var86);
            var1.fill(var80 + 2, var81 + var132 - 4, var80 + var131 - 2, var81 + var132, var85.color);
            int var87 = var81 + 18;
            String var88 = trimToWidth(var12, var84.name, var131 - 100);
            var12.draw(var7, var88, var80 + 18, var87, -1);
            var13.draw(var7, var85.label.toUpperCase(Locale.ROOT), var80 + 18, var87 + var12.getLineHeight() + 6, var85.color);
            ResourceLocation var89 = getItemTexture(var84);
            if (var89 != null) {
               byte var90 = 64;
               int var91 = var80 + var131 - var90 - 16;
               int var92 = var81 + (var132 - var90) / 2 + 6;
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               var1.blit(var89, var91, var92, 0.0F, 0.0F, var90, var90, var90, var90);
               RenderSystem.disableBlend();
            } else {
               ItemStack var154 = FLPVKits.getKitItemStackForName(var84.name);
               if (var154 != null && !var154.isEmpty()) {
                  var7.pushPose();
                  var7.translate(var80 + var131 - 48, var81 + var132 / 2.0F - 16.0F, 100.0F);
                  var7.scale(2.2F, 2.2F, 2.2F);
                  var1.renderItem(var154, 0, 0);
                  var7.popPose();
               }
            }

            if (var84.count > 1) {
               String var155 = "x" + var84.count;
               int var158 = var14.width(var155) + 12;
               byte var161 = 20;
               int var93 = var80 + 18;
               int var94 = var81 + var132 - var161 - 12;
               var1.fill(var93, var94, var93 + var158, var94 + var161, -300346095);
               FLPVMenusDesign.drawOutline(var1, var93, var94, var158, var161, 1, -7699842);
               var14.drawCentered(var7, var155, var93 + var158 / 2.0F, var94 + (var161 - var14.getLineHeight()) / 2, -2307672);
            }

            if (var84.equipped) {
               int var156 = var14.width("ЭКИПИРОВАНО") + 16;
               byte var159 = 22;
               int var162 = var80 + var131 - var156 - 14;
               int var164 = var81 + 14;
               var1.fill(var162, var164, var162 + var156, var164 + var159, -2307672);
               FLPVMenusDesign.drawOutline(var1, var162, var164, var156, var159, 1, -990520);
               var14.drawCentered(var7, "ЭКИПИРОВАНО", var162 + var156 / 2.0F, var164 + (var159 - var14.getLineHeight()) / 2, -1);
            }
         }
      }

      FLPVMenusDesign.endScissor();
      if (var135 > 0.0) {
         int var136 = var52 + var53 - 6;
         byte var139 = 4;
         var1.fill(var136, var118, var136 + var139, var118 + var120, 1427904788);
         float var142 = (float)var120 / var134;
         int var144 = Math.max(28, (int)(var120 * var142));
         int var146 = var118 + (int)(this.scrollY / var135 * (var120 - var144));
         var1.fill(var136 - 1, var146, var136 + var139 + 1, var146 + var144, -2307672);
         var1.fill(var136, var146 + 1, var136 + var139, var146 + var144 - 1, -990520);
      }

      var1.fill(var52, var122, var52 + var53, var122 + var124, -16251131);
      FLPVMenusDesign.drawOutline(var1, var52, var122, var53, var124, 2, -13620959);
      short var137 = 320;
      int var138 = var124 - 32;
      int var140 = var52 + 16;
      int var141 = var122 + 16;
      var1.fill(var140, var141, var140 + var137, var141 + var138, -15527667);
      FLPVMenusDesign.drawOutline(var1, var140, var141, var137, var138, 2, -13620959);
      short var143 = 280;
      byte var145 = 64;
      int var147 = var52 + var53 - var143 - 24;
      int var148 = var122 + 28;
      int var149 = var148 + var145 + 16;
      FLPVInventoryScreen.DisplayItem var150 = this.selectedItemIdx < this.visibleItems.size() ? this.visibleItems.get(this.selectedItemIdx) : null;
      String var151 = var150 != null ? var150.name : "ВЫБЕРИТЕ ПРЕДМЕТ";
      String var152 = var150 != null ? "РЕДКОСТЬ: " + var150.quality.label.toUpperCase(Locale.ROOT) : "РЕДКОСТЬ: БАЗОВАЯ";
      int var153 = var150 != null ? var150.quality.color : FLPVInventoryScreen.ItemQuality.GRAY.color;
      String var157 = var150 != null ? var150.description : "Снаряжение игрока FrontPole.";
      boolean var160 = var150 != null && var150.equipped;
      boolean var163 = var150 != null && var150.isCase;
      if (var150 != null) {
         ResourceLocation var165 = getItemTexture(var150);
         if (var165 != null) {
            short var167 = 180;
            int var95 = var140 + (var137 - var167) / 2;
            int var96 = var141 + (var138 - var167) / 2;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            var1.blit(var165, var95, var96, 0.0F, 0.0F, var167, var167, var167, var167);
            RenderSystem.disableBlend();
         } else {
            ItemStack var168 = FLPVKits.getKitItemStackForName(var150.name);
            if (var168 != null && !var168.isEmpty()) {
               var7.pushPose();
               var7.translate(var140 + var137 / 2.0F, var141 + var138 / 2.0F, 100.0F);
               var7.scale(90.0F, -90.0F, 90.0F);
               Minecraft.getInstance()
                  .getItemRenderer()
                  .renderStatic(var168, ItemDisplayContext.GUI, 15728880, OverlayTexture.NO_OVERLAY, var7, var1.bufferSource(), Minecraft.getInstance().level, 0);
               var1.bufferSource().endBatch();
               var7.popPose();
            }
         }
      }

      int var166 = var140 + var137 + 28;
      int var169 = var122 + 20;
      var15.draw(var7, var151, var166, var169, -1);
      int var170 = var169 + var15.getLineHeight() + 6;
      var16.draw(var7, var152, var166, var170, var153);
      String var171;
      if (var150 == null || var150.category != FLPVInventoryScreen.InvCategory.KNIVES && var150.category != FLPVInventoryScreen.InvCategory.PATCHES) {
         var171 = "СРОК: 30 ДНЕЙ (С МОМЕНТА ПОЛУЧЕНИЯ)  |  ВЛАДЕЛЕЦ: " + var26;
      } else {
         var171 = "СРОК: НАВСЕГДА  |  ВЛАДЕЛЕЦ: " + var26;
      }

      int var97 = var170 + var16.getLineHeight() + 6;
      var16.draw(var7, var171, var166, var97, -2307672);
      int var98 = var147 - var166 - 24;
      List<String> var99 = var17.wrap(var157, var98);
      int var100 = var97 + var16.getLineHeight() + 8;

      for (String var102 : var99) {
         var17.draw(var7, var102, var166, var100, -7699842);
         var100 += var17.getLineHeight() + 4;
      }

      boolean var172 = var4 >= var147 && var4 <= var147 + var143 && var5 >= var148 && var5 <= var148 + var145;
      this.equipBtnHover = lerp(this.equipBtnHover, var172 ? 1.0F : 0.0F, 0.25F);
      boolean var173 = var150 != null
         && (
            var150.category == FLPVInventoryScreen.InvCategory.PATCHES
               || var150.name.contains("Кастомная нашивка")
               || var150.name.contains("Пустая нашивка")
               || var150.patchId != null && var150.patchId.startsWith("custom_patch_")
         );
      boolean var103 = var173 && !FLPVPatchManager.hasSavedPatch(var150.patchId);
      String var104 = var163 ? "ОТКРЫТЬ" : (var103 ? "РИСОВАТЬ" : (var160 ? "СНЯТЬ" : "НАДЕТЬ"));
      int var105 = FLPVTopBar.interpolateColor(-2307672, -2307672, this.equipBtnHover);
      var1.fill(var147, var148, var147 + var143, var148 + var145, var105);
      FLPVMenusDesign.drawOutline(var1, var147, var148, var143, var145, 2, -990520);
      int var106 = var148 + (var145 - var18.getLineHeight()) / 2;
      var18.drawCentered(var7, var104, var147 + var143 / 2.0F, var106, -1);
      boolean var107 = var4 >= var147 && var4 <= var147 + var143 && var5 >= var149 && var5 <= var149 + var145;
      this.inspectBtnHover = lerp(this.inspectBtnHover, var107 ? 1.0F : 0.0F, 0.25F);
      String var108 = var173 ? (var103 ? "НЕДОСТУПНО" : "ОСМОТРЕТЬ") : "ОСМОТРЕТЬ";
      int var109 = FLPVTopBar.interpolateColor(-15001837, -14607081, this.inspectBtnHover);
      var1.fill(var147, var149, var147 + var143, var149 + var145, var109);
      FLPVMenusDesign.drawOutline(var1, var147, var149, var143, var145, 2, -7699842);
      int var110 = var149 + (var145 - var18.getLineHeight()) / 2;
      var18.drawCentered(var7, var108, var147 + var143 / 2.0F, var110, var103 ? -7699842 : -1);
   }

   @Override
   protected boolean onMenuMouseClicked(int var1, int var2, int var3) {
      if (var3 != 0) {
         return false;
      } else {
         float var4 = this.getScale();
         int var5 = (int)(this.width / var4);
         int var6 = (int)(this.height / var4);
         byte var7 = 122;
         FLPVFont var8 = FLPVFont.get(34.0F);
         int var9 = var7 + var8.getLineHeight() + 8;
         short var10 = 460;
         byte var11 = 52;
         int var12 = var11 + var10 + 32;
         int var13 = var5 - var12 - 52;
         int var14 = var9 + 20;
         int var15 = var14 + 10;
         int var16 = var12 + 6;
         int var17 = var15 - 2;
         if (var1 >= var16 && var1 <= var16 + 32 && var2 >= var17 && var2 <= var17 + 32) {
            this.searchActive = !this.searchActive;
            if (this.searchActive) {
               this.searchFocused = true;
            } else {
               this.searchText = "";
               this.searchFocused = false;
               this.updateCategoryFilter();
            }

            FLPVMenusDesign.playClickSound();
            return true;
         } else {
            int var18 = var12 + 44;
            int var19 = var13 - 60;
            byte var20 = 34;
            if (this.searchActive && var1 >= var18 && var1 <= var18 + var19 && var2 >= var15 && var2 <= var15 + var20) {
               this.searchFocused = true;
               return true;
            } else {
               this.searchFocused = false;
               if (!this.searchActive) {
                  int var21 = var12 + 44;
                  byte var22 = 28;
                  FLPVFont var23 = FLPVFont.get(18.0F);

                  for (FLPVInventoryScreen.InvCategory var27 : FLPVInventoryScreen.InvCategory.values()) {
                     int var28 = var23.width(var27.title);
                     if (var1 >= var21 - 10 && var1 <= var21 + var28 + 10 && var2 >= var15 - 6 && var2 <= var15 + 36) {
                        this.selectedCategory = var27;
                        this.updateCategoryFilter();
                        FLPVMenusDesign.playClickSound();
                        return true;
                     }

                     var21 += var28 + var22;
                  }
               }

               int var37 = var15 + 46;
               short var38 = 460;
               byte var39 = 3;
               byte var40 = 24;
               byte var41 = 20;
               int var42 = (var13 - (var39 - 1) * var40) / var39;
               short var43 = 140;
               if (var1 >= var12 && var1 <= var12 + var13 && var2 >= var37 && var2 <= var37 + var38) {
                  for (int var44 = 0; var44 < this.visibleItems.size(); var44++) {
                     int var29 = var44 / var39;
                     int var30 = var44 % var39;
                     int var31 = var12 + var30 * (var42 + var40);
                     int var32 = (int)(var37 + var29 * (var43 + var41) - this.scrollY);
                     if (var1 >= var31 && var1 <= var31 + var42 && var2 >= Math.max(var32, var37) && var2 <= Math.min(var32 + var43, var37 + var38)) {
                        this.selectedItemIdx = var44;
                        this.scrollToSelectedItem();
                        FLPVMenusDesign.playClickSound();
                        return true;
                     }
                  }
               }

               int var45 = var37 + var38 + 20;
               short var46 = 280;
               byte var47 = 64;
               int var48 = var12 + var13 - var46 - 24;
               int var49 = var45 + 28;
               int var33 = var49 + var47 + 16;
               if (var1 >= var48 && var1 <= var48 + var46 && var2 >= var49 && var2 <= var49 + var47 && this.selectedItemIdx < this.visibleItems.size()) {
                  FLPVInventoryScreen.DisplayItem var50 = this.visibleItems.get(this.selectedItemIdx);
                  FLPVMenusDesign.playClickSound();
                  if (var50.isCase) {
                     Minecraft.getInstance().setScreen(new FLPVCaseScreen(var50.name));
                     return true;
                  } else {
                     boolean var51 = var50.category == FLPVInventoryScreen.InvCategory.PATCHES
                        && (
                           var50.name.contains("Кастомная нашивка")
                              || var50.name.contains("Пустая нашивка")
                              || var50.patchId != null && var50.patchId.startsWith("custom_patch_")
                        );
                     boolean var52 = var51 && !FLPVPatchManager.hasSavedPatch(var50.patchId);
                     if (var52) {
                        PatchEditorApp.open(var50.patchId != null ? var50.patchId : "custom_patch_1", var50.name);
                        return true;
                     } else if (Minecraft.getInstance().level == null) {
                        if (Minecraft.getInstance().player != null) {
                           Minecraft.getInstance().player.sendSystemMessage(Component.literal("§cДля этого действия необходимо зайти на сервер ( NUVKY BETA )"));
                        }

                        return true;
                     } else {
                        var50.equipped = !var50.equipped;
                        FLPVNetwork.sendToServerSafe(new EquipItemRequestPacket(var50.name));
                        return true;
                     }
                  }
               } else {
                  if (var1 >= var48 && var1 <= var48 + var46 && var2 >= var33 && var2 <= var33 + var47 && this.selectedItemIdx < this.visibleItems.size()) {
                     FLPVInventoryScreen.DisplayItem var34 = this.visibleItems.get(this.selectedItemIdx);
                     boolean var35 = var34.category == FLPVInventoryScreen.InvCategory.PATCHES
                        || var34.name.contains("Кастомная нашивка")
                        || var34.name.contains("Пустая нашивка")
                        || var34.patchId != null && var34.patchId.startsWith("custom_patch_");
                     boolean var36 = var35 && !FLPVPatchManager.hasSavedPatch(var34.patchId);
                     if (!var36) {
                        Minecraft.getInstance().setScreen(new FLPVInspectScreen(var34));
                        FLPVMenusDesign.playClickSound();
                        return true;
                     }
                  }

                  return false;
               }
            }
         }
      }
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5) {
      this.targetScrollY -= var5 * 60.0;
      return true;
   }

   public boolean charTyped(char var1, int var2) {
      if (this.searchFocused && this.searchActive) {
         this.searchText = this.searchText + var1;
         this.updateCategoryFilter();
         return true;
      } else {
         return super.charTyped(var1, var2);
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.searchFocused && this.searchActive) {
         if (var1 == 259) {
            if (!this.searchText.isEmpty()) {
               this.searchText = this.searchText.substring(0, this.searchText.length() - 1);
               this.updateCategoryFilter();
            }

            return true;
         }

         if (var1 == 256 || var1 == 257) {
            this.searchFocused = false;
            return true;
         }
      }

      return super.keyPressed(var1, var2, var3);
   }

   private static String trimToWidth(FLPVFont var0, String var1, int var2) {
      if (var0.width(var1) <= var2) {
         return var1;
      } else {
         String var3 = var1;

         while (!var3.isEmpty() && var0.width(var3 + "...") > var2) {
            var3 = var3.substring(0, var3.length() - 1);
         }

         return var3 + "...";
      }
   }

   private static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   public static final class DisplayItem {
      public final String name;
      public final String patchId;
      public final String type;
      public final FLPVInventoryScreen.ItemQuality quality;
      public final FLPVInventoryScreen.InvCategory category;
      public final String description;
      public final int count;
      public final boolean isCase;
      public boolean equipped;
      public float hoverAnim = 0.0F;

      public DisplayItem(
         String var1,
         String var2,
         String var3,
         FLPVInventoryScreen.ItemQuality var4,
         FLPVInventoryScreen.InvCategory var5,
         String var6,
         int var7,
         boolean var8,
         boolean var9
      ) {
         this.name = var1;
         this.patchId = var2 != null ? var2 : var1;
         this.type = var3 != null ? var3 : "";
         this.quality = var4;
         this.category = var5;
         this.description = var6;
         this.count = var7;
         this.isCase = var8;
         this.equipped = var9;
      }

      public DisplayItem(
         String var1,
         String var2,
         FLPVInventoryScreen.ItemQuality var3,
         FLPVInventoryScreen.InvCategory var4,
         String var5,
         int var6,
         boolean var7,
         boolean var8
      ) {
         this(var1, "", var2, var3, var4, var5, var6, var7, var8);
      }
   }

   public static enum InvCategory {
      ALL("ВСЕ ПРЕДМЕТЫ"),
      WEAPONS("ОГНЕСТРЕЛЬНОЕ"),
      SECONDARY("ДОП. ОРУЖИЕ"),
      KNIVES("НОЖИ"),
      ATTACHMENTS("ОБВЕСЫ"),
      TECH_ATTACHMENTS("ТЕХ. ОБВЕСЫ"),
      PATCHES("НАШИВКИ"),
      CASES("КОНТЕЙНЕРЫ");

      public final String title;

      private InvCategory(String var3) {
         this.title = var3;
      }
   }

   public static enum ItemQuality {
      GRAY("Базовое", -9409946, -13818080, 577792614),
      GREEN("Армейское", -11751600, -13738448, 575450960),
      PURPLE("Засекреченное", -5552196, -10604946, 581650364),
      GOLD("Тайное", -10496, -7705324, 587192064);

      public final String label;
      public final int color;
      public final int borderColor;
      public final int gradientTopColor;

      private ItemQuality(String var3, int var4, int var5, int var6) {
         this.label = var3;
         this.color = var4;
         this.borderColor = var5;
         this.gradientTopColor = var6;
      }

      public static FLPVInventoryScreen.ItemQuality fromRarity(String var0) {
         if (var0 == null) {
            return GRAY;
         } else {
            String var1 = var0.toUpperCase(Locale.ROOT);

            return switch (var1) {
               case "COVERT" -> GOLD;
               case "CLASSIFIED" -> PURPLE;
               case "RARE" -> PURPLE;
               case "UNCOMMON" -> GREEN;
               default -> GRAY;
            };
         }
      }
   }
}
