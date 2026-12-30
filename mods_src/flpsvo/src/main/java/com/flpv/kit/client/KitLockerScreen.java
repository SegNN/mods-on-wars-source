package com.flpv.kit.client;

import com.flpv.block.WardrobeBlock;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.hud.NewbieGuide;
import com.flpv.client.look.ClientLook;
import com.flpv.client.look.LockerGuard;
import com.flpv.client.look.LockerScene;
import com.flpv.client.look.LookEditorScreen;
import com.flpv.client.org.OrgTags;
import com.flpv.client.patch.FLPVPatchLayer;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.UiFont;
import com.flpv.kit.KitAnchor;
import com.flpv.kit.KitArmorItem;
import com.flpv.kit.KitBasics;
import com.flpv.kit.KitCamo;
import com.flpv.kit.KitCatalog;
import com.flpv.kit.KitData;
import com.flpv.kit.KitDonate;
import com.flpv.kit.KitFaction;
import com.flpv.kit.KitFp;
import com.flpv.kit.KitFpSets;
import com.flpv.kit.KitLockerBlock;
import com.flpv.kit.KitModelItem;
import com.flpv.kit.KitNetwork;
import com.flpv.kit.KitRules;
import com.flpv.kit.KitShop;
import com.flpv.kit.KitSlot;
import com.flpv.kit.KitStock;
import com.flpv.kit.KitWearItem;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.function.DoubleConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public class KitLockerScreen extends Screen {
   private static final int DW = 480;
   private static final int DH = 270;
   private static final float LX = 8.0F;
   private static final float LY = 8.0F;
   private static final float LW = 92.0F;
   private static final float HEAD_H = 18.0F;
   private static final float LROW = 21.0F;
   private static final float MX = 104.0F;
   private static final float MY = 8.0F;
   private static final float MW = 102.0F;
   private static final float MH = 254.0F;
   private static final float MROW = 23.0F;
   private static final float REMOVE_H = 14.0F;
   private static final float SEC_H = 15.0F;
   private static final float CAMO_H = 34.0F;
   private static final float VX = 208.0F;
   private static final float VY = 8.0F;
   private static final float VW = 264.0F;
   private static final float VH = 254.0F;
   private static final float PERSON_X = 306.0F;
   private static final float CX = 380.0F;
   private static final float CY = 8.0F;
   private static final float CW = 92.0F;
   private static final float ICON = 17.0F;
   private static final float PITCH = -8.0F;
   public static final float HOME_YAW = 20.0F;
   public static final float FIRST_ZOOM = 0.85F;
   public static final float ROOM_LAMP = 0.42F;
   private static final int PANEL = -233696234;
   private static final int LINE = -14013135;
   private static final int ROW_OVER = 318767103;
   private static final int ROW_ON = -14014687;
   private static final int ACCENT = -2504285;
   private static final int TEXT = -2567484;
   private static final int MUTED = -8422800;
   private static final int DIM = -11580345;
   private static final int WHITE = -1;
   private static final int GOOD = -7353493;
   private static final int BAD = -2071462;
   private static final int RF_C = -2071462;
   private static final int NATO_C = -9461792;
   private static final int ICON_BG = -15000288;
   private static final int BAR_BG = -14407894;
   private static final int BAR_ARMOR = -8412324;
   private static final int BAR_WEIGHT = -2504285;
   private static final int LABEL_BG = -535817708;
   private static final int LABEL_EDGE = -12960447;
   private static final Map<String, Float> WEIGHTS = Map.ofEntries(
      Map.entry("kit_helmet_fast", 1.5F),
      Map.entry("kit_helmet_fast_bare", 1.1F),
      Map.entry("kit_helmet_mich", 1.5F),
      Map.entry("kit_helmet_airframe", 1.2F),
      Map.entry("kit_helmet_6b47", 1.2F),
      Map.entry("kit_helmet_6b7", 1.6F),
      Map.entry("kit_helmet_ssh68", 1.4F),
      Map.entry("kit_helmet_zsh7", 2.1F),
      Map.entry("kit_helmet_hgu55", 1.9F),
      Map.entry("kit_helmet_pilot_pmc", 2.1F),
      Map.entry("kit_nvg_pvs14", 0.45F),
      Map.entry("kit_nvg_pvs31", 0.6F),
      Map.entry("kit_nvg_gpnvg", 0.75F),
      Map.entry("kit_cw_battery", 0.45F),
      Map.entry("kit_helmet_fast_cover", 1.2F),
      Map.entry("kit_vest_carrier", 6.1F),
      Map.entry("kit_backpack_assault", 2.4F),
      Map.entry("kit_jacket_tshirt", 0.2F),
      Map.entry("kit_jacket_telnyashka", 0.2F),
      Map.entry("kit_jacket_gorka", 1.3F),
      Map.entry("kit_pants_gorka", 1.0F),
      Map.entry("kit_vest_jpc", 4.2F),
      Map.entry("kit_vest_avs", 7.4F),
      Map.entry("kit_vest_iotv", 9.5F),
      Map.entry("kit_vest_6b45", 10.2F),
      Map.entry("kit_vest_6b23", 8.0F),
      Map.entry("kit_vest_korsar", 8.8F),
      Map.entry("kit_pack_assault", 1.6F),
      Map.entry("kit_pack_ruck", 3.2F),
      Map.entry("kit_pack_rd54", 1.3F),
      Map.entry("kit_pack_6sh118", 2.9F),
      Map.entry("kit_pack_sidor", 0.6F),
      Map.entry("kit_belt_battle", 1.9F),
      Map.entry("kit_belt_harness", 1.4F),
      Map.entry("kit_belt_light", 0.9F),
      Map.entry("kit_belt_rf", 1.7F)
   );
   private static final Map<KitSlot, Float> SLOT_WEIGHT = new EnumMap<>(
      Map.ofEntries(
         Map.entry(KitSlot.HEADGEAR, 1.4F),
         Map.entry(KitSlot.NVG, 0.5F),
         Map.entry(KitSlot.HEADSET, 0.4F),
         Map.entry(KitSlot.HGOGGLES, 0.2F),
         Map.entry(KitSlot.HBAND, 0.05F),
         Map.entry(KitSlot.HLIGHT_R, 0.15F),
         Map.entry(KitSlot.HLIGHT_L, 0.15F),
         Map.entry(KitSlot.HREAR, 0.35F),
         Map.entry(KitSlot.HSTROBE, 0.05F),
         Map.entry(KitSlot.HGHILLIE, 0.3F),
         Map.entry(KitSlot.VGHILLIE, 0.9F),
         Map.entry(KitSlot.HCOVER, 0.0F),
         Map.entry(KitSlot.NECK, 0.3F),
         Map.entry(KitSlot.ROLL, 0.8F),
         Map.entry(KitSlot.THIGH, 0.9F),
         Map.entry(KitSlot.KNEES, 0.3F),
         Map.entry(KitSlot.LGHILLIE, 0.6F),
         Map.entry(KitSlot.EYES, 0.05F),
         Map.entry(KitSlot.FACE, 0.1F),
         Map.entry(KitSlot.UNIFORM, 1.8F),
         Map.entry(KitSlot.JACKET, 0.8F),
         Map.entry(KitSlot.VEST, 8.5F),
         Map.entry(KitSlot.POUCHES, 0.3F),
         Map.entry(KitSlot.PATCHES, 0.02F),
         Map.entry(KitSlot.SHOULDERS, 1.6F),
         Map.entry(KitSlot.BACKPACK, 2.5F),
         Map.entry(KitSlot.GLOVES, 0.2F),
         Map.entry(KitSlot.WATCH, 0.1F),
         Map.entry(KitSlot.PANTS, 0.7F),
         Map.entry(KitSlot.BOOTS, 1.6F),
         Map.entry(KitSlot.BELT, 1.2F)
      )
   );
   private final KitNetwork.Open open;
   private KitLockerScreen.Group group = KitLockerScreen.Group.HELMET;
   private KitAnchor anchor = KitAnchor.PLACARD;
   private KitCamo camo;
   private int scroll;
   private float yaw = 20.0F;
   private float yawGoal = 20.0F;
   private float zoom;
   private float zoomGoal;
   private float anim;
   private float feetD;
   private long last;
   private float going;
   private boolean turning;
   private double turnFrom;
   private int mouseX;
   private int mouseY;
   private final Quaternionf poseQ;
   private final Quaternionf camQ;
   private final List<KitLockerScreen.Hit> hits;
   private KitLockerScreen.Hit hovered;
   private final LookEditorScreen back;
   private boolean toLook;
   private int age;
   private boolean broken;
   private int drawnX;
   private int drawnFeet;
   private int drawnSize;
   private float drawnR;
   private boolean placing;
   private String buyAsk;
   private long buyAskUntil;
   private static final String[] DON_TERMS = new String[]{
      "ДОНАТ · КУПЛЕНО РАЗ И НАВСЕГДА", "НАДЕВАЕТ ТОЛЬКО ВЛАДЕЛЕЦ", "ПРИ СМЕРТИ ВЫПАДАЕТ,", "НОВУЮ БЕСПЛАТНО ДАСТ ШКАФЧИК"
   };
   private static final String[] DON_TERMS_PACK = new String[]{DON_TERMS[0], DON_TERMS[1], "ПРИ СМЕРТИ ОСТАЁТСЯ НА ВАС,", "КАК ЛЮБОЙ РЮКЗАК"};
   private final float[] eyes;
   private final float[] eyesNow;
   private static final float STEP = 0.25F;
   private boolean eyesDirty;
   private boolean fitting;
   private long eyesMoved;
   private long holdAt;
   private double fitX;
   private double fitY;
   private Runnable hold;
   private static String noticeText;
   private static boolean noticeGood;
   private static long noticeUntil;
   private float[] guideBox;

   public KitLockerScreen(KitNetwork.Open var1) {
      this(var1, null);
   }

   public KitLockerScreen(KitNetwork.Open var1, LookEditorScreen var2) {
      super(Component.literal("Шкафчик снаряжения"));
      this.zoom = KitLockerScreen.Group.HELMET.zoom;
      this.zoomGoal = KitLockerScreen.Group.HELMET.zoom;
      this.going = -1.0F;
      this.poseQ = new Quaternionf();
      this.camQ = new Quaternionf();
      this.hits = new ArrayList<>();
      this.open = var1;
      this.back = var2;
      this.eyes = (float[])var1.eyes().clone();
      this.eyesNow = (float[])this.eyes.clone();
   }

   public void toLook() {
      if (this.back != null && this.going < 0.0F) {
         this.going = 0.0F;
      }
   }

   public static LockerScene.Cam cam(float var0) {
      KitPixelCanvas var1 = input();
      Window var2 = Minecraft.getInstance().getWindow();
      float var3 = var1.guiLen(254.0F);
      float var4 = Mth.lerp(var0, var3 * 0.42F, var3 * 0.95F);
      float var5 = var1.guiY(8.0F) + var3 * 0.5F + (1.02F + 0.64F * var0 * var0) * var4;
      return LockerScene.kitCam(var2.getGuiScaledWidth(), var2.getGuiScaledHeight(), var1.guiX(306.0F), var5, var4, 8.0F);
   }

   private void room(GuiGraphics var1) {
      LockerScene var2 = LockerScene.get();
      var2.open = var2.openRight = var2.manLamp = 1.0F;
      var2.lamp = 0.42F;
      var2.fade = this.back == null ? this.anim : 1.0F;
      var2.look(cam(this.zoom), this.width, this.height);
      var2.draw(var1, null, this.back == null ? null : this.back::things);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      LockerGuard.step("locker.kit.tick", this::tickWindow);
   }

   private void tickWindow() {
      LocalPlayer var1 = this.minecraft.player;
      if (this.eyesDirty && !this.fitting && this.hold == null && Util.getMillis() - this.eyesMoved > 250L) {
         this.sendEyes();
      }

      if (++this.age >= 20) {
         Block var2 = var1 == null ? null : var1.level().getBlockState(this.open.pos()).getBlock();
         if (var1 == null
            || !var1.isAlive()
            || var1.distanceToSqr(this.open.pos().getCenter()) > 64.0
            || !(var2 instanceof KitLockerBlock) && !(var2 instanceof WardrobeBlock)) {
            this.onClose();
         }
      }
   }

   public void removed() {
      this.sendEyes();
      FLPVPatchLayer.previewAt = null;
      this.placing = false;
      if (this.toLook) {
         this.toLook = false;
      } else {
         Minecraft var1 = this.minecraft;
         var1.tell(() -> {
            if (!(var1.screen instanceof KitLockerScreen var2 && var2.open.pos().equals(this.open.pos()))) {
               if (this.back == null || var1.screen != this.back) {
                  if (this.back != null) {
                     this.back.closedFromKit();
                  } else {
                     LockerScene.release();
                  }

                  KitClient.closed(this.open.pos());
               }
            }
         });
      }
   }

   public void select(KitSlot var1) {
      this.group = KitLockerScreen.Group.of(var1);
      if (var1.kind == KitSlot.Kind.VEST_PART && !Arrays.asList(var1.anchors()).contains(this.anchor)) {
         this.anchor = var1.anchors()[0];
      }

      this.scroll = 0;
      this.zoomGoal = this.group.zoom;
      this.yawGoal = this.turnTo(this.homeYaw());
   }

   public int[] box(String var1) {
      KitPixelCanvas var2 = input();

      for (KitLockerScreen.Hit var4 : this.hits) {
         if (var1.equals(var4.id)) {
            return new int[]{
               Math.round(var2.guiX(var4.x)),
               Math.round(var2.guiY(var4.y)),
               Math.max(1, Math.round(var2.guiLen(var4.w))),
               Math.max(1, Math.round(var2.guiLen(var4.h)))
            };
         }
      }

      return null;
   }

   private KitFaction side() {
      return this.open.all() ? KitFaction.ANY : this.open.side();
   }

   private KitSlot main() {
      if (this.group != KitLockerScreen.Group.RIG) {
         return this.group.main;
      } else {
         return Arrays.asList(KitSlot.PATCHES.anchors()).contains(this.anchor) ? KitSlot.PATCHES : KitSlot.POUCHES;
      }
   }

   private static boolean vestPart(KitSlot var0) {
      return var0.kind == KitSlot.Kind.VEST_PART;
   }

   private static KitSlot slotAt(KitAnchor var0) {
      return Arrays.asList(KitSlot.PATCHES.anchors()).contains(var0) ? KitSlot.PATCHES : KitSlot.POUCHES;
   }

   private ItemStack worn(KitSlot var1) {
      LocalPlayer var2 = this.minecraft.player;

      return switch (var1.kind) {
         case ARMOR -> var2.getItemBySlot(var1.armor);
         case CURIO -> (ItemStack)this.curio(var1).map(var0 -> var0.getStacks().getStackInSlot(0)).orElse(ItemStack.EMPTY);
         case HELMET_PART -> {
            KitData.Part var4 = KitData.helmetPart(this.carried(var1), var1.helmetAnchor());
            yield var4 == null ? ItemStack.EMPTY : var4.stack();
         }
         case VEST_PART -> {
            KitData.Part var3 = this.pouches().get(this.anchor);
            yield var3 != null && slotAt(this.anchor) == var1 ? var3.stack() : ItemStack.EMPTY;
         }
      };
   }

   private Optional<ICurioStacksHandler> curio(KitSlot var1) {
      String var2 = var1.curio != null ? var1.curio : "flpv_" + var1.name().toLowerCase(Locale.ROOT);
      return CuriosApi.getCuriosInventory(this.minecraft.player).resolve().flatMap(var1x -> {
         Optional<ICurioStacksHandler> var2x = var1x.getStacksHandler(var2);
         if (var2x.isEmpty() && "backpack".equals(var2)) {
            var2x = var1x.getStacksHandler("back");
         }

         return var2x.filter(var0x -> var0x.getSlots() > 0);
      });
   }

   private ItemStack helmet() {
      return this.minecraft.player.getItemBySlot(EquipmentSlot.HEAD);
   }

   private ItemStack vest() {
      return this.minecraft.player.getItemBySlot(EquipmentSlot.CHEST);
   }

   private ItemStack carried(KitSlot var1) {
      return this.minecraft.player.getItemBySlot(var1.carrier());
   }

   private boolean hasVest() {
      return KitArmorItem.takesPouches(this.vest());
   }

   private Map<KitAnchor, KitData.Part> pouches() {
      return this.hasVest() ? KitData.attachments(this.vest()) : Map.of();
   }

   private String blocked(KitSlot var1) {
      if (var1.kind == KitSlot.Kind.HELMET_PART && !(this.carried(var1).getItem() instanceof ArmorItem)) {
         return var1.helmetAnchor().needs();
      } else if (vestPart(var1) && !this.hasVest()) {
         return this.vest().getItem() instanceof ArmorItem ? "Только на базовый жилет" : "Сначала надень бронежилет";
      } else if (KitCatalog.of(var1).stream().noneMatch(var0 -> var0.item() != null)) {
         return "Модели в работе";
      } else {
         return var1.kind == KitSlot.Kind.CURIO && this.curio(var1).isEmpty() ? "Слот ещё не подключён" : null;
      }
   }

   private String blockedHint(KitSlot var1) {
      if (var1.kind == KitSlot.Kind.HELMET_PART && !(this.carried(var1).getItem() instanceof ArmorItem)) {
         return var1.carrier() == EquipmentSlot.HEAD
            ? "Шлем - первая строка слева"
            : (var1.carrier() == EquipmentSlot.LEGS ? "Штаны - строка слева" : "Бронежилет - строка слева");
      } else if (vestPart(var1) && !this.hasVest()) {
         return this.vest().getItem() instanceof ArmorItem ? "Подсумки вешаются на плитоноску" : "Бронежилет - строка слева";
      } else {
         return KitCatalog.of(var1).stream().noneMatch(var0 -> var0.item() != null) ? "Вещи ещё готовятся" : "Нет такого слота Curios";
      }
   }

   private List<KitCatalog.Entry> options(KitSlot var1) {
      ArrayList<KitCatalog.Entry> var2 = new ArrayList<>();

      for (KitCatalog.Entry var4 : KitCatalog.of(var1)) {
         if (var4.item() != null
            && KitCatalog.openTo(var4, this.side(), this.open.pmc())
            && (!KitCatalog.restricted(var4) || this.open.all() || this.open.allowed().contains(var4.id().toString()))
            && (!vestPart(var1) || var4.piece() != null && var4.piece().fits(this.anchor))) {
            var2.add(var4);
         }
      }

      if (this.open.pmc()) {
         var2.sort(Comparator.comparing(var0 -> KitFpSets.camo(var0.item()) != KitCamo.BLACK));
      }

      return var2;
   }

   private List<KitCamo> camos(KitSlot var1) {
      LinkedHashSet<KitCamo> var2 = new LinkedHashSet<>();

      for (KitCatalog.Entry var4 : KitCatalog.of(var1)) {
         if (var4.item() != null && var4.piece() != null) {
            var2.addAll(var4.piece().camos());
         }
      }

      if (!KitCatalog.uniform(var1)) {
         if (this.open.pmc()) {
            return new ArrayList<>(var2);
         } else {
            LinkedHashSet<KitCamo> var7 = new LinkedHashSet<>();

            for (KitCatalog.Entry var11 : this.options(var1)) {
               if (var11.piece() != null && KitDonate.thing(var11.id().getPath()) != null) {
                  var7.addAll(var11.piece().camos());
               }
            }

            List<KitCamo> var10 = var2.stream()
               .filter(var2x -> var2x.faction.openTo(this.side()) || var7.contains(var2x) && KitDonate.colourOpen(var2x, this.side()))
               .toList();
            return (List<KitCamo>)(var10.isEmpty() ? new ArrayList<>(var2) : var10);
         }
      } else {
         LinkedHashSet<KitCamo> var6 = new LinkedHashSet<>();

         for (KitCatalog.Entry var5 : this.options(var1)) {
            var6.addAll(KitCatalog.camos(var5, this.side(), this.open.pmc()));
         }

         return new ArrayList<>(var6);
      }
   }

   private KitCamo camoFor(KitSlot var1) {
      ItemStack var2 = vestPart(var1) ? ItemStack.EMPTY : this.worn(var1);
      if (var2.getItem() instanceof KitModelItem var5) {
         return var5.piece().camoOr(KitData.camo(var2));
      } else {
         List var3 = this.camos(var1);
         if (this.camo != null && var3.contains(this.camo)) {
            return this.camo;
         } else {
            KitCamo var6 = vestPart(var1) ? KitFpSets.camo(this.worn(KitSlot.VEST).getItem()) : null;
            if (var6 != null && var3.contains(var6)) {
               return var6;
            } else {
               return var3.isEmpty() ? null : (KitCamo)var3.get(0);
            }
         }
      }
   }

   private KitCamo camoFor(KitSlot var1, KitCatalog.Entry var2) {
      KitCamo var3 = this.camoFor(var1);
      if (var2 != null && var2.piece() != null && KitCatalog.uniform(var1)) {
         List var4 = KitCatalog.camos(var2, this.side(), this.open.pmc());
         return !var4.isEmpty() && (var3 == null || !var4.contains(var3)) ? (KitCamo)var4.get(0) : var2.piece().camoOr(var3);
      } else {
         return var2 != null && var2.piece() != null ? var2.piece().camoOr(var3) : var3;
      }
   }

   private boolean isWorn(KitSlot var1, KitCatalog.Entry var2) {
      ItemStack var3 = this.worn(var1);
      return !var3.isEmpty() && var3.getItem() == var2.item();
   }

   private ItemStack icon(KitCatalog.Entry var1, KitSlot var2) {
      if (var1.item() instanceof KitArmorItem var6) {
         return var6.create(this.camoFor(var2, var1));
      } else {
         ItemStack var3 = new ItemStack(var1.item());
         if (var1.item() instanceof KitModelItem var7) {
            KitData.setCamo(var3, this.camoFor(var2, var1));
         }

         return var3;
      }
   }

   private static String upper(String var0) {
      return var0.toUpperCase(Locale.ROOT);
   }

   private String wornText(KitLockerScreen.Group var1) {
      if (var1 == KitLockerScreen.Group.RIG) {
         return !this.hasVest() ? "-" : this.pouches().size() + " ИЗ " + (KitAnchor.VEST.length + KitAnchor.PATCHES.length) + " МЕСТ";
      } else {
         ItemStack var2 = this.worn(var1.main);
         if (var2.isEmpty()) {
            return "-";
         } else {
            String var3 = upper(var2.getItem().getDescription().getString());
            if (var2.getItem() instanceof KitModelItem var4 && var4.piece().camos().size() > 1) {
               KitCamo var6 = var4.piece().camoOr(KitData.camo(var2));
               if (var6 != null) {
                  var3 = var3 + " · " + upper(var6.title);
               }
            }

            return var3;
         }
      }
   }

   private static int sideColor(KitFaction var0) {
      return var0 == KitFaction.RF ? -2071462 : (var0 == KitFaction.NATO ? -9461792 : -8422800);
   }

   private static String sideTag(KitFaction var0) {
      return var0 == KitFaction.RF ? "РФ" : (var0 == KitFaction.NATO ? "НАТО" : "");
   }

   private static float weight(ItemStack var0, KitSlot var1) {
      if (var0.isEmpty()) {
         return 0.0F;
      } else {
         Float var2 = WEIGHTS.get(BuiltInRegistries.ITEM.getKey(var0.getItem()).getPath());
         return var2 != null ? var2 : SLOT_WEIGHT.getOrDefault(var1, 0.5F);
      }
   }

   private static float toughness(ItemStack var0) {
      return var0.getItem() instanceof ArmorItem var1 ? var1.getToughness() : 0.0F;
   }

   private static String fmt(float var0) {
      return String.format(Locale.ROOT, "%.1f", var0);
   }

   private static int defense(ItemStack var0) {
      return var0.getItem() instanceof ArmorItem var1 ? var1.getDefense() : 0;
   }

   private float kitWeight() {
      float var1 = 0.0F;

      for (KitSlot var5 : KitSlot.values()) {
         if (!vestPart(var5)) {
            var1 += weight(this.worn(var5), var5);
         }
      }

      for (Entry var7 : this.pouches().entrySet()) {
         var1 += weight(((KitData.Part)var7.getValue()).stack(), slotAt((KitAnchor)var7.getKey()));
      }

      return var1;
   }

   private float homeYaw() {
      if (this.group == KitLockerScreen.Group.BACKPACK) {
         return 180.0F;
      } else if (this.group != KitLockerScreen.Group.RIG) {
         return 20.0F;
      } else {
         return switch (this.anchor) {
            case L_FRONT -> 45.0F;
            case R_FRONT -> -45.0F;
            case L_REAR -> 135.0F;
            case R_REAR -> -135.0F;
            case BACK, PATCH_BACK -> 180.0F;
            default -> 20.0F;
         };
      }
   }

   private float turnTo(float var1) {
      return Math.round((this.yaw - var1) / 360.0F) * 360.0F + var1;
   }

   private KitLockerScreen.TryOn tryOn(KitCatalog.Entry var1, KitSlot var2) {
      return switch (var2.kind) {
         case ARMOR -> new KitLockerScreen.TryOn(var2.armor, this.icon(var1, var2));
         case CURIO -> {
            ItemStack var5 = this.icon(var1, var2);
            if (var2 == KitSlot.EYES) {
               KitData.setEyesAt(var5, this.eyesNow);
            }

            yield this.curio(var2).isPresent() ? new KitLockerScreen.TryOn(null, var5, var2) : null;
         }
         case HELMET_PART -> {
            ItemStack var4 = this.carried(var2).copy();
            KitData.setHelmetPart(
               var4, var2.helmetAnchor(), new KitData.Part(var1.item(), var1.piece() == null ? null : var1.piece().camoOr(this.camoFor(var2)))
            );
            yield new KitLockerScreen.TryOn(var2.carrier(), var4);
         }
         case VEST_PART -> {
            ItemStack var3 = this.vest().copy();
            KitData.setAttachment(var3, this.anchor, new KitData.Part(var1.item(), var1.piece() == null ? null : var1.piece().camoOr(this.camoFor(var2))));
            yield new KitLockerScreen.TryOn(EquipmentSlot.CHEST, var3);
         }
      };
   }

   private KitLockerScreen.TryOn tryOff(KitSlot var1) {
      return switch (var1.kind) {
         case ARMOR -> new KitLockerScreen.TryOn(var1.armor, ItemStack.EMPTY);
         case CURIO -> this.curio(var1).isPresent() ? new KitLockerScreen.TryOn(null, ItemStack.EMPTY, var1) : null;
         case HELMET_PART -> {
            ItemStack var3 = this.carried(var1).copy();
            KitData.setHelmetPart(var3, var1.helmetAnchor(), null);
            yield new KitLockerScreen.TryOn(var1.carrier(), var3);
         }
         case VEST_PART -> {
            ItemStack var2 = this.vest().copy();
            KitData.setAttachment(var2, this.anchor, null);
            yield new KitLockerScreen.TryOn(EquipmentSlot.CHEST, var2);
         }
      };
   }

   private KitSlot paintSlot(KitSlot var1) {
      return var1 == KitSlot.HEADGEAR && this.worn(KitSlot.HCOVER).getItem() instanceof KitModelItem var2 && !var2.piece().camos().isEmpty()
         ? KitSlot.HCOVER
         : var1;
   }

   private static boolean repaints(KitSlot var0, ItemStack var1, KitCamo var2) {
      return var0.kind == KitSlot.Kind.HELMET_PART
         && var1.getItem() instanceof KitModelItem var3
         && KitDonate.is(var1.getItem())
         && var3.piece().camos().contains(var2);
   }

   private KitLockerScreen.TryOn tryCamo(KitCamo var1, KitSlot var2) {
      ItemStack var3 = this.worn(var2);
      if (repaints(var2, var3, var1)) {
         ItemStack var6 = this.carried(var2).copy();
         KitData.setHelmetPart(var6, var2.helmetAnchor(), new KitData.Part(var3.getItem(), var1));
         return new KitLockerScreen.TryOn(var2.carrier(), var6);
      } else if ((var2.kind == KitSlot.Kind.ARMOR || var2.kind == KitSlot.Kind.CURIO)
         && var3.getItem() instanceof KitModelItem var4
         && var4.piece().camos().contains(var1)) {
         ItemStack var7 = var3.copy();
         KitData.setCamo(var7, var1);
         return var2.kind == KitSlot.Kind.CURIO ? new KitLockerScreen.TryOn(null, var7, var2) : new KitLockerScreen.TryOn(var2.armor, var7);
      } else {
         return null;
      }
   }

   private KitLockerScreen.Hit hit(String var1, float var2, float var3, float var4, float var5) {
      KitLockerScreen.Hit var6 = new KitLockerScreen.Hit(var1, var2, var3, var4, var5);
      this.hits.add(var6);
      return var6;
   }

   private static KitPixelCanvas input() {
      return KitPixelCanvas.forInputFit(480, 270);
   }

   private boolean over(KitPixelCanvas var1, float var2, float var3, float var4, float var5) {
      return var1.hit(this.mouseX, this.mouseY, var2, var3, var4, var5);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      if (!this.broken) {
         UiFont.enterCaps();

         try {
            if (!LockerGuard.draw("locker.kit", var1, () -> this.renderBody(var1, var2, var3), null)) {
               this.broken = true;
               LockerGuard.shut(this);
            }
         } finally {
            UiFont.exitCaps();
         }
      }
   }

   private void renderBody(GuiGraphics var1, int var2, int var3) {
      long var4 = Util.getNanos();
      float var6 = this.last == 0L ? 0.0F : Mth.clamp((float)(var4 - this.last) / 1.0E9F, 0.0F, 0.1F);
      float var7 = 1.0F - (float)Math.exp(-11.0F * var6);
      this.last = var4;
      if (this.going >= 0.0F && this.going <= 0.2F && (this.going += var6) > 0.2F) {
         this.minecraft.tell(() -> {
            if (this.minecraft.screen == this) {
               LockerScene.handCam = cam(this.zoom);
               LockerScene.handYaw = this.yaw;
               this.toLook = true;
               this.minecraft.setScreen(this.back);
            }
         });
      }

      this.anim = this.going >= 0.0F ? Math.max(0.0F, 1.0F - this.going / 0.2F) : Math.min(1.0F, this.anim + var6 / 0.28F);
      this.zoom = this.zoom + (this.zoomGoal - this.zoom) * var7;
      if (!this.turning) {
         this.yaw = this.yaw + (this.yawGoal - this.yaw) * var7;
      }

      this.mouseX = var2;
      this.mouseY = var3;
      KitPixelCanvas var8 = KitPixelCanvas.ofFit(var1, 480, 270);
      var8.alpha = this.anim;
      this.hovered = null;

      for (int var9 = this.hits.size() - 1; var9 >= 0; var9--) {
         KitLockerScreen.Hit var10 = this.hits.get(var9);
         if (var10.pointed() && var10.in(var8, var2, var3)) {
            this.hovered = var10;
            break;
         }
      }

      this.hits.clear();
      this.fitFrame(var7);
      float var16 = this.layout(var8);
      this.room(var1);
      KitLockerScreen.TryOn var17 = this.hovered == null ? null : this.hovered.tryOn;
      LockerGuard.draw("locker.kit.person", var1, () -> this.drawPlayer(var1, var8, var16, var17), null);
      var1.pose().pushPose();
      var1.pose().translate(0.0F, 0.0F, 400.0F);
      var8.begin();

      try {
         float var11 = 1.0F - (1.0F - this.anim) * (1.0F - this.anim) * (1.0F - this.anim);
         float var12 = (1.0F - var11) * 46.0F * var8.k;
         var1.pose().pushPose();
         var1.pose().translate(-var12, 0.0F, 0.0F);
         this.guideBox = null;
         this.gearList(var8);
         var1.pose().translate(-var12 * 0.6F, 0.0F, 0.0F);
         this.choices(var8);
         var1.pose().translate(var12 * 2.6F, 0.0F, 0.0F);
         this.fitPanel(var8, this.compare(var8) + 4.0F);
         var1.pose().popPose();
         this.cameraLabel(var8);
         this.notice(var8);
         this.keys(var8);
         this.newbieTip(var8);
      } finally {
         var8.end();
         var1.pose().popPose();
      }
   }

   private float layout(KitPixelCanvas var1) {
      double var2 = var1.guiScale;
      float var4 = var1.guiLen(254.0F);
      float var5 = var1.guiY(8.0F);
      float var6 = Mth.lerp(this.zoom, var4 * 0.42F, var4 * 0.95F);
      float var7 = 1.02F + 0.64F * this.zoom * this.zoom;
      float var8 = Math.round(var5 + var4 * 0.5F + var7 * var6);
      this.feetD = (float)((var8 * var2 - var1.originY) / var1.k);
      return var6;
   }

   private void drawPlayer(GuiGraphics var1, KitPixelCanvas var2, float var3, KitLockerScreen.TryOn var4) {
      LocalPlayer var5 = this.minecraft.player;
      if (var5 != null) {
         float var6 = var2.guiX(208.0F);
         float var7 = var2.guiLen(264.0F);
         int var8 = Math.round(var2.guiY(this.feetD));
         int var9 = -1;
         ItemStack var10 = null;
         ItemStack var11 = null;
         Optional var12 = Optional.empty();
         if (var4 != null && var4.curio() != null) {
            var12 = this.curio(var4.curio());
            if (var12.isPresent()) {
               var11 = ((ICurioStacksHandler)var12.get()).getStacks().getStackInSlot(0);
               ((ICurioStacksHandler)var12.get()).getStacks().setStackInSlot(0, var4.stack());
            }
         } else if (var4 != null) {
            var9 = var4.slot().getIndex();
            var10 = (ItemStack)var5.getInventory().armor.get(var9);
            var5.getInventory().armor.set(var9, var4.stack());
         }

         float var13 = var5.yBodyRot;
         float var14 = var5.yBodyRotO;
         float var15 = var5.getYRot();
         float var16 = var5.yRotO;
         float var17 = var5.getXRot();
         float var18 = var5.xRotO;
         float var19 = var5.yHeadRot;
         float var20 = var5.yHeadRotO;
         float var21 = 180.0F + this.yaw;
         this.camQ.identity().rotateX(-0.13962634F);
         this.poseQ.identity().rotateZ((float) Math.PI).mul(this.camQ);
         var1.enableScissor(Math.round(var6), 0, Math.round(var6 + var7), this.height);

         try {
            var5.yBodyRot = var21;
            var5.yBodyRotO = var21;
            var5.setYRot(var21);
            var5.yRotO = var21;
            var5.setXRot(0.0F);
            var5.xRotO = 0.0F;
            var5.yHeadRot = var21;
            var5.yHeadRotO = var21;
            KitBodyRender.preview = true;
            this.drawnX = Math.round(var2.guiX(306.0F));
            this.drawnFeet = var8;
            this.drawnSize = Math.round(var3);
            this.drawnR = var21;
            InventoryScreen.renderEntityInInventory(var1, Math.round(var2.guiX(306.0F)), var8, Math.round(var3), this.poseQ, this.camQ, var5);
         } finally {
            KitBodyRender.preview = false;
            var1.disableScissor();
            var5.yBodyRot = var13;
            var5.yBodyRotO = var14;
            var5.setYRot(var15);
            var5.yRotO = var16;
            var5.setXRot(var17);
            var5.xRotO = var18;
            var5.yHeadRot = var19;
            var5.yHeadRotO = var20;
            if (var10 != null) {
               var5.getInventory().armor.set(var9, var10);
            }

            if (var11 != null) {
               ((ICurioStacksHandler)var12.get()).getStacks().setStackInSlot(0, var11);
            }
         }
      }
   }

   private float[] pick(double var1, double var3) {
      float[] var5 = FLPVPatchLayer.box(this.vest());
      if (var5 != null && this.drawnSize > 0) {
         float var6 = 0.9375F * ClientLook.renderScale(this.minecraft.player);
         Matrix4f var7 = new Matrix4f()
            .translation(this.drawnX, this.drawnFeet, 50.0F)
            .scale(this.drawnSize, this.drawnSize, -this.drawnSize)
            .rotate(this.poseQ)
            .rotateY((180.0F - this.drawnR) * (float) (Math.PI / 180.0))
            .scale(-var6, -var6, var6)
            .translate(0.0F, -1.501F, 0.0F);
         float var8 = var5[0];
         float var9 = var5[1];
         float var10 = var5[2];
         float var11 = Math.max(2.5F, this.drawnSize / 16.0F * 0.6F);
         float[] var12 = null;
         float var13 = -Float.MAX_VALUE;
         Vector3f var14 = new Vector3f();

         for (int var15 = 0; var15 < 4; var15++) {
            for (float var16 = -4.0F; var16 <= 4.0F; var16 += 0.25F) {
               for (float var17 = 12.0F; var17 <= 24.0F; var17 += 0.25F) {
                  float var18;
                  float var19;
                  if (var15 < 2) {
                     var18 = var16;
                     var19 = var15 == 0 ? var8 : var9;
                  } else {
                     var19 = var8 + (var9 - var8) * (var16 + 4.0F) / 8.0F;
                     var18 = var15 == 2 ? -var10 : var10;
                  }

                  var14.set(-var18 / 16.0F, (24.0F - var17) / 16.0F, var19 / 16.0F);
                  var7.transformPosition(var14);
                  float var20 = (float)Math.hypot(var14.x - var1, var14.y - var3);
                  if (var20 <= var11 && var14.z > var13) {
                     var13 = var14.z;
                     var12 = new float[]{var18, var17, var19, var15};
                  }
               }
            }
         }

         for (int var21 = 4; var21 <= 5; var21++) {
            float var22 = var21 == 4 ? 8.6F : -8.6F;

            for (float var23 = -1.5F; var23 <= 1.5F; var23 += 0.25F) {
               for (float var24 = 15.0F; var24 <= 17.75F; var24 += 0.25F) {
                  var14.set(-var22 / 16.0F, (24.0F - var24) / 16.0F, var23 / 16.0F);
                  var7.transformPosition(var14);
                  float var25 = (float)Math.hypot(var14.x - var1, var14.y - var3);
                  if (var25 <= var11 && var14.z > var13) {
                     var13 = var14.z;
                     var12 = new float[]{var22, var24, var23, var21};
                  }
               }
            }
         }

         return var12;
      } else {
         return null;
      }
   }

   private boolean hasPatch() {
      ItemStack var1 = this.vest();
      return var1.hasTag() && var1.getTag().contains("WarbornPatches", 9) && !var1.getTag().getList("WarbornPatches", 8).isEmpty();
   }

   private void sendPatchAt(float[] var1) {
      String var2 = var1 == null ? "" : String.format(Locale.ROOT, "%.2f;%.2f;%.2f;%d", var1[0], var1[1], var1[2], (int)var1[3]);
      KitNetwork.toServer(new KitNetwork.Action(this.open.pos(), 6, KitSlot.VEST.name(), var2, null, null));
      this.click();
   }

   private void panelBox(KitPixelCanvas var1, float var2, float var3, float var4, float var5) {
      var1.rect(var2, var3, var4, var5, -233696234);
      var1.outlineThin(var2, var3, var4, var5, -14013135);
   }

   private void heading(KitPixelCanvas var1, float var2, float var3, float var4, String var5, String var6) {
      var1.text(var5, var2 + 6.0F, var3, 18.0F, 4.6F, -2567484);
      if (var6 != null) {
         var1.text(var6, var2, var3, var4 - 6.0F, 18.0F, KitPixelCanvas.Align.RIGHT, 3.2F, -8422800);
      }

      var1.hLine(var2, var3 + 18.0F, var4, -14013135);
   }

   private void iconBox(KitPixelCanvas var1, ItemStack var2, float var3, float var4, boolean var5) {
      var1.rect(var3, var4, 17.0F, 17.0F, -15000288);
      var1.outlineThin(var3, var4, 17.0F, 17.0F, var5 ? KitPixelCanvas.mix(-2504285, -16777216, 0.4F) : -14013135);
      if (var2.isEmpty()) {
         KitMilUi.icon(var1, KitMilUi.ICON_MINUS, var3 + 6.0F, var4 + 8.5F - 0.5F, 1.0F, -11580345);
      } else {
         var1.item(var2, var3, var4, 17.0F);
      }
   }

   private void gearList(KitPixelCanvas var1) {
      KitLockerScreen.Group[] var2 = KitLockerScreen.Group.values();
      float var3 = this.back != null ? 13.0F : 0.0F;
      float var4 = this.back != null ? 20.0F : 21.0F;
      float var5 = 18.0F + var3 + var2.length * var4 + 2.0F;
      this.panelBox(var1, 8.0F, 8.0F, 92.0F, var5);
      this.heading(var1, 8.0F, 8.0F, 92.0F, "СНАРЯЖЕНИЕ", this.open.all() ? "ВСЕ" : sideTag(this.open.side()));
      if (this.back != null) {
         this.segments(var1, 28.0F);
      }

      for (int var6 = 0; var6 < var2.length; var6++) {
         KitLockerScreen.Group var7 = var2[var6];
         float var8 = 26.0F + var3 + 1.0F + var6 * var4;
         boolean var9 = var7 == this.group;
         boolean var10 = !var9 && this.over(var1, 8.0F, var8, 92.0F, var4);
         KitLockerScreen.Hit var11 = this.hit("slot:" + var7.main.name(), 8.0F, var8, 92.0F, var4);
         var11.left = () -> {
            if (this.group != var7) {
               this.select(var7.main);
               this.click();
            }
         };
         if (!vestPart(var7.main) && !this.worn(var7.main).isEmpty()) {
            var11.right = () -> this.takeOff(var7.main);
         }

         if (var9) {
            var1.rect(9.0F, var8, 90.0F, var4, -14014687);
            var1.rect(9.0F, var8, 2.0F, var4, -2504285);
         } else if (var10) {
            var1.rect(9.0F, var8, 90.0F, var4, 318767103);
         }

         ItemStack var12 = var7 == KitLockerScreen.Group.RIG ? (this.hasVest() ? this.vest() : ItemStack.EMPTY) : this.worn(var7.main);
         this.iconBox(var1, var12, 14.0F, var8 + (var4 - 17.0F) / 2.0F, var9);
         float var13 = 36.0F;
         float var14 = 92.0F - (var13 - 8.0F) - 4.0F;
         var1.text(var7.title, var13, var8 + 3.0F, 8.0F, 4.2F, var9 ? -1 : -2567484);
         var1.text(var1.fit(this.wornText(var7), var14, 3.2F), var13, var8 + 11.0F, 7.0F, 3.2F, -8422800);
         if (var6 < var2.length - 1) {
            var1.hLine(12.0F, var8 + var4, 84.0F, -2145377498);
         }

         if (!var9 && var7.main == this.guideSlot()) {
            lit(var1, 9.0F, var8 + 1.0F, 90.0F, var4 - 2.0F);
            this.guideBox = new float[]{9.0F, var8 + 1.0F, 90.0F, var4 - 2.0F};
         }
      }
   }

   private void segments(KitPixelCanvas var1, float var2) {
      float var3 = 42.0F;
      float var4 = 11.0F;
      float var5 = var4 + var3 + 2.0F;
      boolean var6 = this.over(var1, var4, var2, var3, 10.0F);
      KitLockerScreen.Hit var7 = this.hit("look", var4, var2, var3, 10.0F);
      var7.left = () -> {
         this.click();
         this.toLook();
      };
      var1.rect(var4, var2, var3, 10.0F, var6 ? 318767103 : -15000288);
      var1.outlineThin(var4, var2, var3, 10.0F, -14013135);
      var1.text("ВНЕШНОСТЬ", var4, var2, var3, 10.0F, KitPixelCanvas.Align.CENTER, 3.2F, var6 ? -1 : -8422800);
      var1.rect(var5, var2, var3, 10.0F, -14014687);
      var1.rect(var5, var2 + 9.0F, var3, 1.0F, -2504285);
      var1.text("СНАРЯЖЕНИЕ", var5, var2, var3, 10.0F, KitPixelCanvas.Align.CENTER, 3.2F, -1);
   }

   private boolean missing(KitCatalog.Entry var1) {
      LocalPlayer var2 = this.minecraft.player;
      if (this.pmcFree(var1)) {
         return false;
      } else {
         KitDonate.Thing var3 = KitDonate.thing(var1.id().getPath());
         if (var3 != null) {
            return !var2.isCreative() && !KitClient.owns(var3.id());
         } else {
            return KitCatalog.counted(var1)
               ? !var2.isCreative() && stockOf(var1) <= 0 && !KitRules.has(var2, var1.item())
               : KitRules.ownedOnly(var1.item()) && !var2.isCreative() && !KitRules.has(var2, var1.item());
         }
      }
   }

   private boolean pmc() {
      return OrgTags.isPmc(this.minecraft.player.getUUID());
   }

   private boolean pmcFree(KitCatalog.Entry var1) {
      return OrgTags.isPmc(this.minecraft.player.getUUID()) && KitShop.pmcFree(var1);
   }

   private static int stockOf(KitCatalog.Entry var0) {
      return KitClient.stockAll(var0.id().toString());
   }

   private List<KitLockerScreen.Line> lines(KitSlot var1) {
      ArrayList var2 = new ArrayList();
      var2.add(new KitLockerScreen.Line(1, var1, null, null));
      ArrayList var3 = new ArrayList();

      for (KitCatalog.Entry var5 : this.options(var1)) {
         (donate(var5) ? var3 : var2).add(new KitLockerScreen.Line(2, var1, var5, null));
      }

      if (this.group.extraTitle != null) {
         ArrayList var9 = new ArrayList();

         for (KitSlot var6 : this.group.extra) {
            if (this.blocked(var6) == null) {
               for (KitCatalog.Entry var8 : this.options(var6)) {
                  (donate(var8) ? var3 : var9).add(new KitLockerScreen.Line(2, var6, var8, null));
               }
            }
         }

         if (!var9.isEmpty()) {
            var2.add(new KitLockerScreen.Line(0, null, null, this.group.extraTitle));
            var2.addAll(var9);
         }
      }

      if (!var3.isEmpty()) {
         var2.add(new KitLockerScreen.Line(0, null, null, "ЗА FP КОИНЫ"));
         var2.addAll(var3);
      }

      return var2;
   }

   private static boolean donate(KitCatalog.Entry var0) {
      return KitDonate.thing(var0.id().getPath()) != null;
   }

   private boolean asked(KitDonate.Thing var1) {
      return var1.id().equals(this.buyAsk) && Util.getMillis() < this.buyAskUntil;
   }

   private void clickDonate(KitDonate.Thing var1, KitCatalog.Entry var2, KitSlot var3) {
      int var4 = KitClient.donatePrice(var1.id());
      if (var4 <= 0) {
         this.say("Сейчас это не продаётся");
      } else if (KitClient.coins() < var4) {
         this.say("Нужно " + var4 + " FP коинов, у вас " + KitClient.coins());
      } else if (!this.asked(var1)) {
         this.buyAsk = var1.id();
         this.buyAskUntil = Util.getMillis() + 4000L;
         this.click();
      } else {
         this.buyAsk = null;
         this.send(8, var3, var2.id().toString(), null, vestPart(var3) ? this.anchor : null);
      }
   }

   private void say(String var1) {
      noticeText = var1;
      noticeGood = false;
      noticeUntil = Util.getMillis() + 3000L;
      this.click();
   }

   private void choices(KitPixelCanvas var1) {
      KitSlot var2 = this.main();
      this.panelBox(var1, 104.0F, 8.0F, 102.0F, 254.0F);
      String var3 = this.blocked(var2);
      List<KitLockerScreen.Line> var4 = var3 == null ? this.lines(var2) : List.of();
      int var5 = (int)var4.stream().filter(var0 -> var0.kind == 2).count();
      this.heading(var1, 104.0F, 8.0F, 102.0F, this.group.title, var3 == null ? var5 + " ШТ" : null);
      float var6 = 29.0F;
      if (var3 != null) {
         this.emptyBox(var1, var6, var3, this.blockedHint(var2));
      } else {
         if (this.group == KitLockerScreen.Group.RIG) {
            var6 = this.places(var1, var6);
         }

         KitSlot var7 = this.paintSlot(var2);
         List var8 = this.camos(var7);
         float var9 = 262.0F - (var8.isEmpty() ? 3.0F : camoH(var8.size()));
         int var10 = 0;
         float var11 = 0.0F;

         for (int var12 = var4.size() - 1; var12 >= 0; var12--) {
            var11 += ((KitLockerScreen.Line)var4.get(var12)).height();
            if (var11 > var9 - var6) {
               var10 = var12 + 1;
               break;
            }
         }

         int var18 = var10;
         this.scroll = Mth.clamp(this.scroll, 0, var18);
         KitLockerScreen.Hit var13 = this.hit("list", 104.0F, var6, 102.0F, var9 - var6);
         var13.scroll = var2x -> this.scroll = Mth.clamp(this.scroll - (int)Math.signum(var2x), 0, var18);
         float var14 = var6;

         for (int var15 = this.scroll; var15 < var4.size(); var15++) {
            KitLockerScreen.Line var16 = (KitLockerScreen.Line)var4.get(var15);
            if (var14 + var16.height() > var9 + 0.01F) {
               break;
            }

            switch (var16.kind) {
               case 0:
                  this.section(var1, var14, var16.title);
                  if ("ЗА FP КОИНЫ".equals(var16.title) && KitClient.donateKnown()) {
                     var1.text("У ВАС: " + KitClient.coins(), 104.0F, var14 + 2.0F, 95.0F, 12.0F, KitPixelCanvas.Align.RIGHT, 3.2F, -2504285);
                  }
                  break;
               case 1:
                  this.removeRow(var1, var16.slot, var14);
                  break;
               default:
                  this.entryRow(var1, var16, var14);
            }

            var14 += var16.height();
         }

         if (var5 == 0) {
            var1.text("Для этой стороны здесь ничего нет", 110.0F, var14 + 2.0F, 8.0F, 3.4F, -8422800);
         }

         if (var18 > 0) {
            float var19 = var9 - var6;
            float var20 = Math.max(8.0F, var19 * (var4.size() - var18) / var4.size());
            float var17 = var6 + (var19 - var20) * this.scroll / var18;
            var1.rect(203.0F, var6, 1.0F, var19, -14013135);
            var1.rect(203.0F, Math.round(var17), 1.0F, Math.round(var20), -2504285);
         }

         if (!var8.isEmpty()) {
            this.camoRow(var1, 262.0F - camoH(var8.size()), var8, var7);
         }
      }
   }

   private void section(KitPixelCanvas var1, float var2, String var3) {
      var1.hLine(104.0F, var2 + 1.0F, 102.0F, -14013135);
      var1.text(var3, 110.0F, var2 + 2.0F, 12.0F, 4.2F, -2567484);
      var1.hLine(104.0F, var2 + 15.0F - 1.0F, 102.0F, -14013135);
   }

   private float places(KitPixelCanvas var1, float var2) {
      Map var3 = this.pouches();
      ArrayList var4 = new ArrayList<>(List.of(KitAnchor.VEST));
      var4.addAll(List.of(KitAnchor.PATCHES));
      float var5 = 44.0F;
      float var6 = 11.0F;

      for (int var7 = 0; var7 < var4.size(); var7++) {
         KitAnchor var8 = (KitAnchor)var4.get(var7);
         float var9 = 109.0F + var7 % 2 * (var5 + 4.0F);
         float var10 = var2 + var7 / 2 * (var6 + 2.0F);
         KitData.Part var11 = (KitData.Part)var3.get(var8);
         KitLockerScreen.Hit var12 = this.hit("anchor:" + var8.name(), var9, var10, var5, var6);
         var12.left = () -> {
            this.anchor = var8;
            this.scroll = 0;
            this.yawGoal = this.turnTo(this.homeYaw());
            this.click();
         };
         if (var11 != null) {
            var12.right = () -> this.detachAt(var8);
         }

         boolean var13 = var8 == this.anchor;
         boolean var14 = !var13 && this.over(var1, var9, var10, var5, var6);
         var1.rect(var9, var10, var5, var6, var13 ? -14014687 : (var14 ? 318767103 : -15000288));
         var1.outlineThin(var9, var10, var5, var6, var13 ? -2504285 : -14013135);
         var1.rect(var9 + 3.0F, var10 + 4.0F, 3.0F, 3.0F, var11 != null ? (var13 ? -1 : -2504285) : -11580345);
         var1.text(var1.fit(upper(var8.title), var5 - 10.0F, 3.2F), var9 + 8.0F, var10, var6, 3.2F, var13 ? -1 : (var11 != null ? -2567484 : -8422800));
      }

      return var2 + (var4.size() + 1) / 2 * (var6 + 2.0F) + 2.0F;
   }

   private void removeRow(KitPixelCanvas var1, KitSlot var2, float var3) {
      boolean var4 = vestPart(var2) ? this.pouches().containsKey(this.anchor) : !this.worn(var2).isEmpty();
      boolean var5 = var4 && this.over(var1, 104.0F, var3, 102.0F, 14.0F);
      KitLockerScreen.Hit var6 = this.hit("remove", 104.0F, var3, 102.0F, 14.0F);
      var6.slot = var2;
      var6.remove = true;
      if (var4) {
         var6.left = () -> this.takeOff(var2);
         var6.tryOn = this.tryOff(var2);
      }

      if (var5) {
         var1.rect(105.0F, var3, 100.0F, 14.0F, 318767103);
      }

      KitMilUi.icon(var1, KitMilUi.ICON_CROSS, 118.0F, var3 + 3.5F, 1.0F, var4 ? (var5 ? -1 : -2567484) : -11580345);
      var1.text(var4 ? "СНЯТЬ" : "ПУСТО", 129.0F, var3, 14.0F, 4.0F, var4 ? (var5 ? -1 : -2567484) : -11580345);
   }

   private String subtitle(KitCatalog.Entry var1, KitSlot var2) {
      if (var2 != this.main() && var2.kind == KitSlot.Kind.HELMET_PART) {
         return upper(var2.title);
      } else if (var2 != this.main()) {
         return upper(var2.title);
      } else if (var1.item() instanceof KitArmorItem && var2 == KitSlot.VEST && var1.piece() != null) {
         return "МЕСТ ПОД ПОДСУМКИ: " + KitAnchor.VEST.length;
      } else if (var2 == KitSlot.HEADGEAR && KitArmorItem.closed(new ItemStack(var1.item()))) {
         return "ЛЁТНЫЙ, БЕЗ НАВЕСКИ";
      } else if (var1.item() instanceof KitArmorItem && var2 == KitSlot.HEADGEAR) {
         return "МЕСТ НА ШЛЕМЕ: " + KitAnchor.HELMET.length;
      } else if (KitFpSets.has(var1.id())) {
         if (KitArmorItem.takesPouches(new ItemStack(var1.item()))) {
            return "МЕСТ ПОД ПОДСУМКИ: " + KitAnchor.VEST.length;
         } else {
            return var2 == KitSlot.HEADGEAR ? "МЕСТ НА ШЛЕМЕ: " + (KitAnchor.HELMET.length - (KitFpSets.vision(var1.id()) ? 1 : 0)) : "FRONTPOLE";
         }
      } else if (!"flpv".equals(var1.id().getNamespace())) {
         return "FRACTUREPOINT";
      } else {
         return var1.piece() != null && var1.piece().camos().size() > 1 ? "КАМУФЛЯЖЕЙ: " + var1.piece().camos().size() : "FRONTPOLE";
      }
   }

   private void entryRow(KitPixelCanvas var1, KitLockerScreen.Line var2, float var3) {
      KitSlot var4 = var2.slot;
      KitCatalog.Entry var5 = var2.entry;
      boolean var6 = this.isWorn(var4, var5);
      boolean var7 = this.over(var1, 104.0F, var3, 102.0F, 23.0F);
      KitLockerScreen.Hit var8 = this.hit("opt:" + var5.id(), 104.0F, var3, 102.0F, 23.0F);
      var8.slot = var4;
      var8.entry = var5;
      KitDonate.Thing var9 = KitDonate.thing(var5.id().getPath());
      boolean var10 = var9 != null && !var6 && this.missing(var5);
      var8.left = var10 ? () -> this.clickDonate(var9, var5, var4) : () -> this.put(var5, var4);
      if (var6) {
         var8.right = () -> this.takeOff(var4);
      }

      var8.tryOn = this.tryOn(var5, var4);
      if (var6) {
         var1.rect(105.0F, var3, 100.0F, 23.0F, -14014687);
         var1.rect(105.0F, var3, 2.0F, 23.0F, -2504285);
      } else if (var7) {
         var1.rect(105.0F, var3, 100.0F, 23.0F, 318767103);
      }

      if (var9 != null) {
         var1.rect(105.0F, var3 + 1.0F, var6 ? 1.0F : 2.0F, 21.0F, var9.rarity().color);
      }

      ItemStack var11 = this.icon(var5, var4);
      boolean var12 = !var6 && !var10 && this.missing(var5);
      float var13 = var1.alpha;
      if (var12) {
         var1.alpha = var13 * 0.45F;
      }

      this.iconBox(var1, var11, 110.0F, var3 + 3.0F, var6);
      boolean var14 = KitCatalog.counted(var5);
      int var15 = var14 ? stockOf(var5) : 0;
      boolean var16 = var14 && !var6 && KitRules.has(this.minecraft.player, var5.item());
      boolean var17 = !var6 && !var16 && var15 <= 0 && this.pmcFree(var5);
      boolean var18 = !var6 && !var12 && (var14 ? var15 > 0 || var16 || var17 : KitRules.ownedOnly(var5.item()));
      String var19 = var6
         ? "НАДЕТО"
         : (
            var16
               ? "СДАТЬ"
               : (var14 && var15 > 0 ? "×" + var15 : (var17 ? "0 $" : (var18 ? "ЕСТЬ" : (var14 ? "НЕТ" : (this.pmc() ? "" : sideTag(var5.faction()))))))
         );
      int var20 = !var6 && !var18 ? (var14 ? -2071462 : sideColor(var5.faction())) : -7353493;
      boolean var21 = var10 && this.asked(var9);
      if (var9 != null && !var6) {
         var19 = !var10 ? "КУПЛЕНО" : (var21 ? "КУПИТЬ?" : KitClient.donatePrice(var9.id()) + " FP");
         var20 = var10 && !var21 ? (KitClient.coins() >= KitClient.donatePrice(var9.id()) ? -2504285 : -2071462) : -7353493;
      }

      float var22 = var19.isEmpty() ? 0.0F : Math.round(var1.textWidth(var19, 3.0F) + 6.0F);
      float var23 = 132.0F;
      float var24 = 200.0F - var22 - 3.0F - var23;
      String var25 = upper(var5.item().getDescription().getString());
      float var26 = var1.sizeToFit(var25, var24, 4.0F, 3.6F, 3.2F);
      var1.text(var1.fit(var25, var24, var26), var23, var3 + 4.0F, 8.0F, var26, var6 ? -1 : -2567484);
      String var27 = var12
         ? (var14 ? "НЕТ НА СКЛАДЕ · ВОЕНТОРГ" : "НЕТ В ИНВЕНТАРЕ · ЗАВОД")
         : (
            var14 && var15 > 0
               ? "В ШКАФЧИКЕ: " + var15 + " ШТ"
               : (
                  var17
                     ? "БЕСПЛАТНО ДЛЯ ЧВК"
                     : (
                        var18
                           ? "В ИНВЕНТАРЕ"
                           : (
                              var9 != null
                                 ? (
                                    var21
                                       ? "ЕЩЁ РАЗ: КУПИТЬ И НАДЕТЬ"
                                       : var9.rarity().label + (var9.role() != null ? " · " + var9.role().label : (var10 ? "" : " · ТОЛЬКО ВАШЕ"))
                                 )
                                 : this.subtitle(var5, var4)
                           )
                     )
               )
         );
      float var28 = var9 == null ? 3.0F : var1.sizeToFit(var27, var24, 3.0F, 2.7F, 2.5F);
      float var29 = var9 == null ? var24 + var22 : var24;
      var1.text(var1.fit(var27, var29, var28), var23, var3 + 12.5F, 7.0F, var28, var9 == null ? -8422800 : (var21 ? -7353493 : var9.rarity().color));
      if (!var19.isEmpty()) {
         float var30 = 200.0F - var22;
         float var31 = var3 + 7.5F;
         boolean var32 = var16 && this.over(var1, var30, var31, var22, 8.0F);
         if (var16) {
            KitLockerScreen.Hit var33 = this.hit("deposit:" + var5.id(), var30, var31, var22, 8.0F);
            var33.left = () -> this.send(7, var4, var5.id().toString(), null, null);
         }

         var1.rect(var30, var31, var22, 8.0F, KitPixelCanvas.mix(var20, -16777216, var32 ? 0.6F : 0.82F));
         var1.outlineThin(var30, var31, var22, 8.0F, KitPixelCanvas.mix(var20, -16777216, var32 ? 0.1F : 0.45F));
         var1.text(var19, var30, var31, var22, 8.0F, KitPixelCanvas.Align.CENTER, 3.0F, var32 ? -1 : var20);
      }

      var1.alpha = var13;
      if (var12) {
         var1.rect(110.0F, var3 + 3.0F, 17.0F, 17.0F, -1727329266);
      }

      if (var4 == this.guideSlot() && var5 == this.guideEntry(var4)) {
         lit(var1, 105.0F, var3 + 1.0F, 100.0F, 21.0F);
         this.guideBox = new float[]{105.0F, var3 + 1.0F, 100.0F, 21.0F};
      }
   }

   private static float camoH(int var0) {
      int var1 = Math.max(1, 6);
      int var2 = (var0 + var1 - 1) / var1;
      return 18.0F + var2 * 11 + 2.0F;
   }

   private void camoRow(KitPixelCanvas var1, float var2, List<KitCamo> var3, KitSlot var4) {
      this.section(var1, var2, var4 == KitSlot.HCOVER ? "РАСЦВЕТКА ОБЛИКА" : "КАМУФЛЯЖ");
      KitCamo var5 = this.camoFor(var4);
      ItemStack var6 = vestPart(var4) ? ItemStack.EMPTY : this.worn(var4);
      ResourceLocation var7 = !var6.isEmpty()
            && !KitData.fromLocker(var6)
            && KitCatalog.counted(var6.getItem())
            && !this.pmcFree(KitCatalog.findCounted(BuiltInRegistries.ITEM.getKey(var6.getItem())))
         ? BuiltInRegistries.ITEM.getKey(var6.getItem())
         : null;
      float var8 = 110.0F;
      float var9 = var2 + 15.0F + 3.0F;

      for (KitCamo var11 : var3) {
         if (var8 + 12.0F > 202.0F) {
            var8 = 110.0F;
            var9 += 11.0F;
         }

         KitLockerScreen.Hit var12 = this.hit("camo:" + var11.id, var8, var9, 12.0F, 9.0F);
         var12.left = () -> this.pickCamo(var11, var4);
         var12.tryOn = this.tryCamo(var11, var4);
         boolean var13 = var11 == var5;
         boolean var14 = this.over(var1, var8, var9, 12.0F, 9.0F);
         var1.rect(var8, var9, 12.0F, 9.0F, 0xFF000000 | var11.chip);
         if (var7 != null && !var13 && KitClient.stock(KitStock.key(var7, var11)) <= 0) {
            var1.rect(var8, var9, 12.0F, 9.0F, -1341453298);
         }

         var1.outlineThin(var8 - 1.0F, var9 - 1.0F, 14.0F, 11.0F, var13 ? -2504285 : (var14 ? -2567484 : 0));
         var8 += 15.0F;
      }
   }

   private void emptyBox(KitPixelCanvas var1, float var2, String var3, String var4) {
      float var5 = var2 + 10.0F;
      KitMilUi.icon(var1, KitMilUi.ICON_LOCK, 155.0F - KitMilUi.iconW(KitMilUi.ICON_LOCK), var5, 2.0F, -11580345);
      var1.text(var1.fit(upper(var3), 94.0F, 3.6F), 104.0F, var5 + 18.0F, 102.0F, 8.0F, KitPixelCanvas.Align.CENTER, 3.6F, -2567484);
      var1.text(var1.fit(var4, 94.0F, 3.2F), 104.0F, var5 + 28.0F, 102.0F, 8.0F, KitPixelCanvas.Align.CENTER, 3.2F, -8422800);
   }

   private float compare(KitPixelCanvas var1) {
      KitSlot var2 = this.main();
      KitLockerScreen.Hit var3 = this.hovered == null || this.hovered.entry == null && !this.hovered.remove ? null : this.hovered;
      KitSlot var4 = var3 != null ? var3.slot : var2;
      ItemStack var5 = this.worn(var4);
      ItemStack var6 = var3 == null ? var5 : (var3.remove ? ItemStack.EMPTY : this.icon(var3.entry, var4));
      String var7 = !var6.isEmpty() ? upper(var6.getItem().getDescription().getString()) : this.group.title;
      int var8 = this.minecraft.player.getArmorValue();
      int var9 = var4.kind == KitSlot.Kind.ARMOR ? var8 - defense(var5) + defense(var6) : var8;
      float var10 = this.kitWeight();
      float var11 = var10 - weight(var5, var4) + weight(var6, var4);
      ArrayList<String[]> var12 = new ArrayList<>();
      ItemStack var13 = var4 == KitSlot.VEST ? var6 : this.vest();
      boolean[] var14 = KitFp.plates(var13);
      if (var14 != null) {
         var12.add(new String[]{"ПЛИТЫ", (var14[0] ? "ПЕРЕД" : "-") + " / " + (var14[1] ? "ЗАД" : "-")});
      }

      if (var4 == KitSlot.VEST || this.group == KitLockerScreen.Group.VEST) {
         float var15 = toughness(this.vest());
         float var16 = toughness(var13);
         var12.add(new String[]{"СТОЙКОСТЬ", Math.abs(var15 - var16) < 0.01F ? fmt(var16) : fmt(var15) + " > " + fmt(var16)});
      }

      if (var4 == KitSlot.VEST || this.group == KitLockerScreen.Group.VEST || this.group == KitLockerScreen.Group.RIG) {
         var12.add(new String[]{"МЕСТА ПОДСУМКОВ", KitArmorItem.takesPouches(var13) ? String.valueOf(KitAnchor.VEST.length) : "-"});
      }

      if (var4 == KitSlot.HEADGEAR || this.group == KitLockerScreen.Group.HELMET) {
         ItemStack var22 = var4 == KitSlot.HEADGEAR ? var6 : this.helmet();
         int var24 = 0;

         for (KitAnchor var20 : KitAnchor.HELMET) {
            if (KitData.helmetPart(var22, var20) != null) {
               var24++;
            }
         }

         var12.add(
            new String[]{
               "НА ШЛЕМЕ",
               (!(var22.getItem() instanceof KitArmorItem) || KitArmorItem.noParts(var22))
                     && !KitFpSets.has(BuiltInRegistries.ITEM.getKey(var22.getItem()))
                  ? "-"
                  : var24 + " ИЗ " + KitAnchor.HELMET.length
            }
         );
      }

      KitDonate.Thing var23 = var6.isEmpty() ? null : KitDonate.of(var6.getItem());
      float var25 = 52.0F + var12.size() * 11 + 3.0F + (var23 == null ? 0 : 5 + DON_TERMS.length * 8);
      this.panelBox(var1, 380.0F, 8.0F, 92.0F, var25);
      var1.text(var1.fit(var7, 52.0F, 4.2F), 386.0F, 8.0F, 18.0F, 4.2F, -2567484);
      var1.text("СРАВНЕНИЕ", 380.0F, 8.0F, 86.0F, 18.0F, KitPixelCanvas.Align.RIGHT, 2.8F, -8422800);
      var1.hLine(380.0F, 26.0F, 92.0F, -14013135);
      float var26 = 30.0F;
      String var30 = var8 == var9 ? String.valueOf(var8) : var8 + " > " + var9;
      this.stat(var1, var26, "ЗАЩИТА", var30, var9 > var8 ? -7353493 : (var9 < var8 ? -2071462 : -2567484), var9 / 20.0F, -8412324);
      var26 += 15.0F;
      String var31 = String.format(Locale.ROOT, "%.1f КГ", var11);
      this.stat(var1, var26, "ВЕС", var31, var11 > var10 + 0.01F ? -2071462 : (var11 < var10 - 0.01F ? -7353493 : -2567484), var11 / 25.0F, -2504285);
      var26 += 15.0F;

      for (String[] var21 : var12) {
         var1.text(var21[0], 386.0F, var26, 9.0F, 3.2F, -8422800);
         var1.text(var21[1], 380.0F, var26, 86.0F, 9.0F, KitPixelCanvas.Align.RIGHT, 3.2F, -2567484);
         var26 += 11.0F;
      }

      if (var23 != null) {
         var1.hLine(380.0F, var26 + 1.0F, 92.0F, -14013135);
         var26 += 4.0F;
         String[] var33 = var23.slot() == KitSlot.BACKPACK ? DON_TERMS_PACK : DON_TERMS;

         for (int var34 = 0; var34 < var33.length; var34++) {
            var1.text(var1.fit(var33[var34], 80.0F, 3.0F), 386.0F, var26 + var34 * 8, 7.0F, 3.0F, var34 == 0 ? var23.rarity().color : -8422800);
         }
      }

      return 8.0F + var25;
   }

   private boolean fits() {
      return this.group == KitLockerScreen.Group.EYES && this.worn(KitSlot.EYES).getItem() instanceof KitWearItem;
   }

   private void moveEyes(float var1, float var2, float var3) {
      float[] var4 = KitData.eyesWithin(this.eyes[0] + var1, this.eyes[1] + var2, this.eyes[2] + var3);
      if (var4 != null) {
         System.arraycopy(var4, 0, this.eyes, 0, 3);
         this.eyesDirty = true;
         this.eyesMoved = Util.getMillis();
      }
   }

   private void sendEyes() {
      if (this.eyesDirty) {
         this.eyesDirty = false;
         KitNetwork.toServer(
            new KitNetwork.Action(
               this.open.pos(), 9, KitSlot.EYES.name(), String.format(Locale.ROOT, "%.3f;%.3f;%.3f", this.eyes[0], this.eyes[1], this.eyes[2]), null, null
            )
         );
      }
   }

   private void fitFrame(float var1) {
      long var2 = Util.getMillis();
      if (this.hold != null && var2 >= this.holdAt) {
         this.hold.run();
         this.holdAt = var2 + 70L;
      }

      boolean var4 = false;

      for (int var5 = 0; var5 < 3; var5++) {
         float var6 = this.eyes[var5] - this.eyesNow[var5];
         if (var6 != 0.0F) {
            this.eyesNow[var5] = Math.abs(var6) < 0.01F ? this.eyes[var5] : this.eyesNow[var5] + var6 * Math.min(1.0F, var1 * 1.8F);
            var4 = true;
         }
      }

      if (var4 || this.eyesDirty) {
         KitData.setEyesAt(this.worn(KitSlot.EYES), this.eyesNow);
      }
   }

   private void dragEyes(double var1, double var3) {
      float var5 = 0.9375F * ClientLook.renderScale(this.minecraft.player);
      Matrix4f var6 = new Matrix4f()
         .scale(this.drawnSize, this.drawnSize, -this.drawnSize)
         .rotate(this.poseQ)
         .rotateY((180.0F - this.drawnR) * (float) (Math.PI / 180.0))
         .scale(-var5, -var5, var5);
      float var7 = var6.transformDirection(new Vector3f(-0.0625F, 0.0F, 0.0F)).x;
      float var8 = var6.transformDirection(new Vector3f(0.0F, 0.0F, 0.0625F)).x;
      float var9 = var6.transformDirection(new Vector3f(0.0F, -0.0625F, 0.0F)).y;
      float var10 = (float)(var1 - this.fitX);
      float var11 = (float)(var3 - this.fitY);
      this.fitX = var1;
      this.fitY = var3;
      boolean var12 = Math.abs(var7) >= Math.abs(var8);
      this.moveEyes(var12 && var7 != 0.0F ? var10 / var7 : 0.0F, var9 != 0.0F ? var11 / var9 : 0.0F, !var12 && var8 != 0.0F ? var10 / var8 : 0.0F);
   }

   private void fitPanel(KitPixelCanvas var1, float var2) {
      if (this.fits()) {
         float var3 = var2 + 18.0F + 3.0F;
         float var4 = 75.0F;
         this.panelBox(var1, 380.0F, var2, 92.0F, var4);
         var1.text("ПОСАДКА ОЧКОВ", 386.0F, var2, 18.0F, 4.2F, -2567484);
         var1.hLine(380.0F, var2 + 18.0F, 92.0F, -14013135);
         this.fitRow(var1, var3, "up", "ВЫСОТА", this.eyes[1], 2, 0, () -> this.moveEyes(0.0F, -0.25F, 0.0F), () -> this.moveEyes(0.0F, 0.25F, 0.0F));
         this.fitRow(var1, var3 + 13.0F, "side", "ВБОК", -this.eyes[0], 3, 1, () -> this.moveEyes(0.25F, 0.0F, 0.0F), () -> this.moveEyes(-0.25F, 0.0F, 0.0F));
         this.fitRow(var1, var3 + 26.0F, "off", "ОТ ЛИЦА", -this.eyes[2], 4, 5, () -> this.moveEyes(0.0F, 0.0F, 0.25F), () -> this.moveEyes(0.0F, 0.0F, -0.25F));
         boolean var5 = this.eyes[0] == 0.0F && this.eyes[1] == 0.0F && this.eyes[2] == 0.0F;
         KitLockerScreen.Hit var6 = this.hit("eyes:reset", 386.0F, var3 + 40.0F, 80.0F, 10.0F);
         if (!var5) {
            var6.left = () -> {
               this.moveEyes(-this.eyes[0], -this.eyes[1], -this.eyes[2]);
               this.click();
            };
         }

         boolean var7 = !var5 && this.over(var1, var6.x, var6.y, var6.w, var6.h);
         var1.rect(var6.x, var6.y, var6.w, var6.h, var7 ? -14014687 : -15000288);
         var1.outlineThin(var6.x, var6.y, var6.w, var6.h, var7 ? -2504285 : -14013135);
         var1.text("КАК БЫЛО", var6.x, var6.y, var6.w, var6.h, KitPixelCanvas.Align.CENTER, 3.0F, var5 ? -11580345 : -2567484);
      }
   }

   private void fitRow(KitPixelCanvas var1, float var2, String var3, String var4, float var5, int var6, int var7, Runnable var8, Runnable var9) {
      var1.text(var4, 386.0F, var2, 10.0F, 3.2F, -8422800);
      float var10 = 418.0F;
      this.fitButton(var1, var10, var2, "eyes:" + var3 + "-", var6, var8);
      var1.text(
         Math.abs(var5) < 0.005F ? "0" : String.format(Locale.ROOT, "%+.2f", var5),
         var10 + 12.0F,
         var2,
         24.0F,
         10.0F,
         KitPixelCanvas.Align.CENTER,
         3.2F,
         -2567484
      );
      this.fitButton(var1, var10 + 36.0F, var2, "eyes:" + var3 + "+", var7, var9);
   }

   private void fitButton(KitPixelCanvas var1, float var2, float var3, String var4, int var5, Runnable var6) {
      KitLockerScreen.Hit var7 = this.hit(var4, var2, var3, 12.0F, 10.0F);
      var7.repeat = true;
      var7.left = var6;
      boolean var8 = this.over(var1, var2, var3, 12.0F, 10.0F);
      var1.rect(var2, var3, 12.0F, 10.0F, var8 ? -14014687 : -15000288);
      var1.outlineThin(var2, var3, 12.0F, 10.0F, var8 ? -2504285 : -14013135);
      int var9 = var8 ? -1 : -2567484;
      float var10 = var2 + 6.0F;
      float var11 = var3 + 5.0F;
      if (var5 >= 4) {
         var1.rect(var10 - 2.5F, var11 - 0.5F, 5.0F, 1.0F, var9);
         if (var5 == 5) {
            var1.rect(var10 - 0.5F, var11 - 2.5F, 1.0F, 5.0F, var9);
         }
      } else {
         for (int var12 = 0; var12 < 3; var12++) {
            float var13 = var12 - 1.5F;
            float var14 = 1 + 2 * var12;
            switch (var5) {
               case 0:
                  var1.rect(var10 - var14 / 2.0F, var11 + var13, var14, 1.0F, var9);
                  break;
               case 1:
                  var1.rect(var10 - var13 - 1.0F, var11 - var14 / 2.0F, 1.0F, var14, var9);
                  break;
               case 2:
                  var1.rect(var10 - var14 / 2.0F, var11 - var13 - 1.0F, var14, 1.0F, var9);
                  break;
               default:
                  var1.rect(var10 + var13, var11 - var14 / 2.0F, 1.0F, var14, var9);
            }
         }
      }
   }

   private void stat(KitPixelCanvas var1, float var2, String var3, String var4, int var5, float var6, int var7) {
      var1.text(var3, 386.0F, var2, 8.0F, 3.2F, -8422800);
      var1.text(var4, 380.0F, var2, 86.0F, 8.0F, KitPixelCanvas.Align.RIGHT, 3.4F, var5);
      var1.rect(386.0F, var2 + 10.0F, 80.0F, 2.0F, -14407894);
      var1.rect(386.0F, var2 + 10.0F, Math.round(80.0F * Mth.clamp(var6, 0.0F, 1.0F)), 2.0F, var7);
   }

   private void notice(KitPixelCanvas var1) {
      if (noticeText != null && Util.getMillis() <= noticeUntil) {
         String var2 = upper(noticeText);
         float var3 = Math.min(256.0F, (float)Math.round(var1.textWidth(var2, 3.6F) + 10.0F));
         float var4 = 208.0F + (264.0F - var3) / 2.0F;
         float var5 = 228.0F;
         var1.rect(var4, var5, var3, 11.0F, -535817708);
         var1.outlineThin(var4, var5, var3, 11.0F, noticeGood ? -7353493 : -2071462);
         var1.text(var1.fit(var2, var3 - 6.0F, 3.6F), var4, var5, var3, 11.0F, KitPixelCanvas.Align.CENTER, 3.6F, noticeGood ? -7353493 : -2071462);
      }
   }

   private KitSlot guideSlot() {
      if (!FLPVRecruitPathHud.guides("kit")) {
         return null;
      } else {
         for (KitSlot var2 : KitBasics.SLOTS) {
            if (this.worn(var2).isEmpty()
               && (var2 != KitSlot.JACKET && var2 != KitSlot.PANTS || this.worn(KitSlot.UNIFORM).isEmpty())
               && (var2.kind != KitSlot.Kind.CURIO || !this.curio(var2).isEmpty())) {
               return var2;
            }
         }

         return null;
      }
   }

   private KitCatalog.Entry guideEntry(KitSlot var1) {
      KitCatalog.Entry var2 = KitBasics.of(var1, this.open.side(), this.open.pmc());
      KitCatalog.Entry var3 = null;

      for (KitCatalog.Entry var5 : this.options(var1)) {
         if (!this.missing(var5)) {
            if (var2 != null && var5.id().equals(var2.id())) {
               return var5;
            }

            if (var3 == null) {
               var3 = var5;
            }
         }
      }

      return var3;
   }

   private static void lit(KitPixelCanvas var0, float var1, float var2, float var3, float var4) {
      float var5 = FLPVRecruitPathHud.pulse();
      var0.rect(var1, var2, var3, var4, KitPixelCanvas.withAlpha(-998837, 0.08F + 0.16F * var5));
      var0.outlineThin(var1, var2, var3, var4, KitPixelCanvas.withAlpha(-998837, 0.6F + 0.4F * var5));
   }

   private static List<String> split(KitPixelCanvas var0, String var1, float var2, float var3) {
      ArrayList var4 = new ArrayList();
      String var5 = "";

      for (String var9 : var1.split(" ")) {
         String var10 = var5.isEmpty() ? var9 : var5 + " " + var9;
         if (!var5.isEmpty() && var0.textWidth(var10, var3) > var2) {
            var4.add(var5);
            var5 = var9;
         } else {
            var5 = var10;
         }
      }

      if (!var5.isEmpty()) {
         var4.add(var5);
      }

      return var4;
   }

   private void newbieTip(KitPixelCanvas var1) {
      if (FLPVRecruitPathHud.guides("kit")) {
         KitSlot var2 = this.guideSlot();
         ArrayList var3 = new ArrayList();
         ArrayList var4 = new ArrayList();
         int var5 = 0;

         for (KitSlot var7 : KitBasics.SLOTS) {
            boolean var8 = !this.worn(var7).isEmpty() || (var7 == KitSlot.JACKET || var7 == KitSlot.PANTS) && !this.worn(KitSlot.UNIFORM).isEmpty();
            if (var7 == var2) {
               var5 = var3.size();
            }

            var3.add(KitLockerScreen.Group.of(var7).title);
            var4.add(var8);
         }

         FLPVPixelCanvas var9 = FLPVPixelCanvas.anchored(var1.graphics(), var1.originX, var1.originY, 480, 270, var1.k);
         var9.alpha = var1.alpha;
         String var10 = var2 == null ? "ВСЁ НАДЕТО!" : (this.group.main == var2 ? "НАЖМИ НА ВЕЩЬ" : "ОТКРОЙ «" + KitLockerScreen.Group.of(var2).title + "»");
         String var11 = var2 == null
            ? "Закрой окно и иди к следующему заданию. Новое снаряжение: МАРКЕТ > ВОЕНТОРГ, оно придёт в этот шкафчик."
            : (
               this.group.main == var2
                  ? "Она наденется сразу. Правая кнопка снимает её обратно в шкафчик."
                  : "Слева список: что куда надевается. Выбери подсвеченную строку."
            );
         NewbieGuide.draw(
            var9,
            366.0F,
            236.0F,
            106.0F,
            true,
            var10,
            var11,
            var3,
            var4,
            var2 == null ? var3.size() - 1 : var5,
            var2 == null ? null : this.guideBox,
            NewbieGuide.Mouse.CLICK
         );
      }
   }

   private void cameraLabel(KitPixelCanvas var1) {
      String var2 = this.zoom > 0.7F ? "ГОЛОВА · КОЛЕСО - ПРИБЛИЗИТЬ" : (this.zoom > 0.25F ? "ТОРС · КОЛЕСО - ПРИБЛИЗИТЬ" : "ВЕСЬ РОСТ (F)");
      String var3 = "КАМЕРА: " + var2;
      float var4 = Math.round(var1.textWidth(var3, 3.0F) + 8.0F);
      float var5 = 212.0F;
      float var6 = 12.0F;
      var1.rect(var5, var6, var4, 9.0F, -535817708);
      var1.outlineThin(var5, var6, var4, 9.0F, -12960447);
      var1.text(var3, var5, var6, var4, 9.0F, KitPixelCanvas.Align.CENTER, 3.0F, -2567484);
   }

   private void keys(KitPixelCanvas var1) {
      String[][] var2 = new String[][]{
         {"ЛКМ", "НАДЕТЬ"},
         {"ПКМ", "СНЯТЬ"},
         this.fits() ? new String[]{"ПКМ ПО ЛИЦУ", "ДВИГАТЬ ОЧКИ"} : new String[]{"ПКМ ПО ЖИЛЕТУ", "НАШИВКА"},
         {"ТЯНИ", "ПОВЕРНУТЬ"},
         {"F", "ВЕСЬ РОСТ"},
         {"ESC", this.back != null ? "В ШКАФЧИК" : "ЗАКРЫТЬ"}
      };
      float var3 = 3.0F;
      float var4 = 0.0F;

      for (String[] var8 : var2) {
         var4 += var1.textWidth(var8[0], var3) + 6.0F + 3.0F + var1.textWidth(var8[1], var3) + 7.0F;
      }

      float var12 = Math.round(472.0F - var4);
      float var14 = 254.0F;
      var1.rect(var12 - 4.0F, var14 - 3.0F, var4 + 5.0F, 15.0F, -535817708);

      for (String[] var10 : var2) {
         float var11 = Math.round(var1.textWidth(var10[0], var3) + 6.0F);
         var1.rect(var12, var14, var11, 9.0F, -535817708);
         var1.outlineThin(var12, var14, var11, 9.0F, -8422800);
         var1.text(var10[0], var12, var14, var11, 9.0F, KitPixelCanvas.Align.CENTER, var3, -2567484);
         var12 += var11 + 3.0F;
         var1.text(var10[1], var12, var14, 9.0F, var3, -8422800);
         var12 += Math.round(var1.textWidth(var10[1], var3)) + 7;
      }
   }

   private KitLockerScreen.Hit at(double var1, double var3) {
      KitPixelCanvas var5 = input();

      for (int var6 = this.hits.size() - 1; var6 >= 0; var6--) {
         KitLockerScreen.Hit var7 = this.hits.get(var6);
         if ((var7.left != null || var7.right != null) && var7.in(var5, var1, var3)) {
            return var7;
         }
      }

      return null;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      return LockerGuard.press("locker.kit.click", () -> this.clicked(var1, var3, var5));
   }

   private boolean clicked(double var1, double var3, int var5) {
      KitLockerScreen.Hit var6 = this.at(var1, var3);
      if (var6 != null) {
         Runnable var8 = var5 == 1 ? var6.right : (var5 == 0 ? var6.left : null);
         if (var8 != null) {
            var8.run();
         }

         if (var8 != null && var6.repeat) {
            this.hold = var8;
            this.holdAt = Util.getMillis() + 350L;
            this.click();
         }

         return true;
      } else {
         if (var5 == 0 && input().hit(var1, var3, 208.0F, 8.0F, 264.0F, 254.0F)) {
            this.turning = true;
            this.turnFrom = var1;
         }

         if (var5 == 1 && this.fits() && input().hit(var1, var3, 208.0F, 8.0F, 264.0F, 254.0F)) {
            this.fitting = true;
            this.fitX = var1;
            this.fitY = var3;
            return true;
         } else {
            if (var5 == 1 && input().hit(var1, var3, 208.0F, 8.0F, 264.0F, 254.0F)) {
               if (!this.hasPatch()) {
                  this.minecraft
                     .player
                     .displayClientMessage(
                        Component.literal(FLPVPatchLayer.box(this.vest()) == null ? "Сначала надень бронежилет" : "Сначала выбери нашивку во ВНЕШНОСТИ"),
                        true
                     );
                  return true;
               }

               float[] var7 = this.pick(var1, var3);
               if (var7 != null) {
                  this.placing = true;
                  FLPVPatchLayer.previewAt = var7;
               }
            }

            return true;
         }
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      return LockerGuard.press("locker.kit.drag", () -> this.dragged(var1, var3, var5, var6, var8));
   }

   private boolean dragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.fitting) {
         this.dragEyes(var1, var3);
         return true;
      } else if (this.placing) {
         float[] var10 = this.pick(var1, var3);
         if (var10 != null) {
            FLPVPatchLayer.previewAt = var10;
         }

         return true;
      } else if (this.turning) {
         this.yaw = this.yaw - (float)(var1 - this.turnFrom) * 1.6F;
         this.yawGoal = this.yaw;
         this.turnFrom = var1;
         return true;
      } else {
         return super.mouseDragged(var1, var3, var5, var6, var8);
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      return LockerGuard.press("locker.kit.release", () -> this.released(var1, var3, var5));
   }

   private boolean released(double var1, double var3, int var5) {
      this.turning = this.fitting = false;
      this.hold = null;
      if (this.placing && var5 == 1) {
         this.placing = false;
         float[] var6 = FLPVPatchLayer.previewAt;
         if (var6 != null) {
            this.sendPatchAt(var6);
         }
      }

      return super.mouseReleased(var1, var3, var5);
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      return LockerGuard.press("locker.kit.scroll", () -> this.scrolled(var1, var3, var5));
   }

   private boolean scrolled(double var1, double var3, double var5) {
      KitPixelCanvas var7 = input();

      for (int var8 = this.hits.size() - 1; var8 >= 0; var8--) {
         KitLockerScreen.Hit var9 = this.hits.get(var8);
         if (var9.scroll != null && var9.in(var7, var1, var3)) {
            var9.scroll.accept(var5);
            return true;
         }
      }

      if (var7.hit(var1, var3, 208.0F, 8.0F, 264.0F, 254.0F)) {
         this.zoomGoal = Mth.clamp(this.zoomGoal + (float)Math.signum(var5) * 0.15F, 0.0F, 1.0F);
      }

      return true;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 70) {
         this.zoomGoal = this.zoomGoal > 0.05F ? 0.0F : this.group.zoom;
         this.yawGoal = this.turnTo(this.homeYaw());
         this.click();
         return true;
      } else if (!this.fits() || var1 != 265 && var1 != 264 && var1 != 263 && var1 != 262) {
         if (var1 == 256 && this.back != null) {
            this.toLook();
            return true;
         } else {
            return super.keyPressed(var1, var2, var3);
         }
      } else {
         this.moveEyes(var1 == 263 ? 0.25F : (var1 == 262 ? -0.25F : 0.0F), var1 == 265 ? 0.25F : (var1 == 264 ? -0.25F : 0.0F), 0.0F);
         return true;
      }
   }

   private void pickCamo(KitCamo var1, KitSlot var2) {
      this.camo = var1;
      ItemStack var3 = this.worn(var2);
      if ((var2.kind == KitSlot.Kind.ARMOR || var2.kind == KitSlot.Kind.CURIO)
         && var3.getItem() instanceof KitModelItem var4
         && var4.piece().camos().contains(var1)) {
         this.send(4, var2, null, var1, null);
      } else if (repaints(var2, var3, var1)) {
         this.send(2, var2, BuiltInRegistries.ITEM.getKey(var3.getItem()).toString(), var1, var2.helmetAnchor());
      } else {
         this.click();
      }
   }

   private void put(KitCatalog.Entry var1, KitSlot var2) {
      KitCamo var3 = var1.piece() == null ? null : this.camoFor(var2, var1);
      switch (var2.kind) {
         case ARMOR:
         case CURIO:
            this.send(0, var2, var1.id().toString(), var3, null);
            break;
         case HELMET_PART:
            this.send(2, var2, var1.id().toString(), var3, var2.helmetAnchor());
            break;
         case VEST_PART:
            this.send(2, var2, var1.id().toString(), var3, this.anchor);
      }
   }

   private void takeOff(KitSlot var1) {
      switch (var1.kind) {
         case ARMOR:
         case CURIO:
            if (!this.worn(var1).isEmpty()) {
               this.send(1, var1, null, null, null);
            }
            break;
         case HELMET_PART:
            if (!this.worn(var1).isEmpty()) {
               this.send(3, var1, null, null, var1.helmetAnchor());
            }
            break;
         case VEST_PART:
            if (this.pouches().containsKey(this.anchor)) {
               this.send(3, var1, null, null, this.anchor);
            }
      }
   }

   private void detachAt(KitAnchor var1) {
      this.send(3, slotAt(var1), null, null, var1);
   }

   private void send(int var1, KitSlot var2, String var3, KitCamo var4, KitAnchor var5) {
      KitNetwork.toServer(new KitNetwork.Action(this.open.pos(), var1, var2.name(), var3, var4 == null ? null : var4.id, var5 == null ? null : var5.name()));
      this.click();
   }

   private void click() {
      this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, 0.6F));
   }

   private static enum Group {
      HELMET(
         "ШЛЕМ",
         KitSlot.HEADGEAR,
         0.85F,
         "НА ШЛЕМ",
         KitSlot.NVG,
         KitSlot.HEADSET,
         KitSlot.HGOGGLES,
         KitSlot.HBAND,
         KitSlot.HLIGHT_R,
         KitSlot.HLIGHT_L,
         KitSlot.HREAR,
         KitSlot.HSTROBE,
         KitSlot.HGHILLIE,
         KitSlot.HCOVER
      ),
      NVG("ПНВ", KitSlot.NVG, 0.85F, null),
      EYES("ОЧКИ", KitSlot.EYES, 0.85F, null),
      FACE("ЛИЦО", KitSlot.FACE, 0.85F, null),
      JACKET("КУРТКА", KitSlot.JACKET, 0.45F, "ФОРМА ЦЕЛИКОМ", KitSlot.UNIFORM),
      VEST("БРОНЕЖИЛЕТ", KitSlot.VEST, 0.45F, "НА БРОНЕЖИЛЕТ", KitSlot.SHOULDERS, KitSlot.VGHILLIE, KitSlot.NECK, KitSlot.ROLL),
      RIG("НАВЕСКА", KitSlot.POUCHES, 0.45F, null),
      BACKPACK("РЮКЗАК", KitSlot.BACKPACK, 0.45F, null),
      HANDS("ПЕРЧАТКИ", KitSlot.GLOVES, 0.3F, "ЧАСЫ", KitSlot.WATCH),
      LEGS("ШТАНЫ", KitSlot.PANTS, 0.0F, "НА ШТАНЫ", KitSlot.BELT, KitSlot.LGHILLIE, KitSlot.THIGH, KitSlot.KNEES),
      FEET("БОТИНКИ", KitSlot.BOOTS, 0.0F, null);

      final String title;
      final String extraTitle;
      final KitSlot main;
      final float zoom;
      final List<KitSlot> extra;

      private Group(String var3, KitSlot var4, float var5, String var6, KitSlot... var7) {
         this.title = var3;
         this.main = var4;
         this.zoom = var5;
         this.extraTitle = var6;
         this.extra = List.of(var7);
      }

      static KitLockerScreen.Group of(KitSlot var0) {
         if (var0 == KitSlot.PATCHES) {
            return RIG;
         } else {
            for (KitLockerScreen.Group var4 : values()) {
               if (var4.main == var0) {
                  return var4;
               }
            }

            for (KitLockerScreen.Group var8 : values()) {
               if (var8.extra.contains(var0)) {
                  return var8;
               }
            }

            return HELMET;
         }
      }
   }

   private static final class Hit {
      final String id;
      final float x;
      final float y;
      final float w;
      final float h;
      Runnable left;
      Runnable right;
      KitLockerScreen.TryOn tryOn;
      DoubleConsumer scroll;
      KitSlot slot;
      KitCatalog.Entry entry;
      boolean remove;
      boolean repeat;

      Hit(String var1, float var2, float var3, float var4, float var5) {
         this.id = var1;
         this.x = var2;
         this.y = var3;
         this.w = var4;
         this.h = var5;
      }

      boolean in(KitPixelCanvas var1, double var2, double var4) {
         return var1.hit(var2, var4, this.x, this.y, this.w, this.h);
      }

      boolean pointed() {
         return this.left != null || this.right != null || this.tryOn != null;
      }
   }

   private record Line(int kind, KitSlot slot, KitCatalog.Entry entry, String title) {
      static final int HEAD = 0;
      static final int REMOVE = 1;
      static final int ENTRY = 2;

      float height() {
         return this.kind == 0 ? 15.0F : (this.kind == 1 ? 14.0F : 23.0F);
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class Notices {
      @SubscribeEvent
      public static void chat(net.minecraftforge.client.event.ClientChatReceivedEvent.System var0) {
         if (var0.isOverlay()) {
            Screen var1 = Minecraft.getInstance().screen;
            if (var1 instanceof KitLockerScreen) {
               KitLockerScreen.noticeText = var0.getMessage().getString();
               TextColor var2 = var0.getMessage().getStyle().getColor();
               KitLockerScreen.noticeGood = var2 != null && var2.equals(TextColor.fromLegacyFormat(ChatFormatting.GREEN));
               KitLockerScreen.noticeUntil = Util.getMillis() + 3000L;
            }
         }
      }
   }

   private record TryOn(EquipmentSlot slot, ItemStack stack, KitSlot curio) {
      TryOn(EquipmentSlot var1, ItemStack var2) {
         this(var1, var2, null);
      }
   }
}
