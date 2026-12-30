package com.flpv.client.gui.work;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gunskin.GunSkinPreview;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.ItemIcons;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
import com.tacz.guns.client.resource.index.ClientAttachmentIndex;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class RangeApp extends WorkWindow {
   private static final String[] SLOTS = new String[]{"SCOPE", "MUZZLE", "STOCK", "GRIP", "LASER", "EXTENDED_MAG"};
   private static final String[] LOCK = new String[]{"..###..", ".#...#.", ".#...#.", "#######", "#######", "###.###", "#######", "#######"};
   private static final Map<String, List<RangeApp.Att>> COMPAT = new HashMap<>();
   public final int npcId;
   private int maxAtts = 6;
   private final List<RangeApp.Gun> guns = new ArrayList<>();
   private boolean inRange;
   private boolean hasGun;
   private boolean noteOk = true;
   private String note = "";
   private int selected = -1;
   private int slotTab;
   private final Map<String, String> chosen = new LinkedHashMap<>();
   private float gunScroll;
   private float attScroll;
   private float gunAt;
   private float attAt;
   private GunSkinPreview prev;
   private String prevGun = "";
   private float prevAspect;
   private float viewMx;
   private float viewMy;
   private boolean touched;
   private List<RangeApp.Att> slotCache = List.of();
   private String slotCacheKey = "";
   private final Map<String, String> attNames = new HashMap<>();

   public RangeApp(Runnable var1, int var2) {
      super(var1);
      this.npcId = var2;
   }

   private static String t(String var0, Object... var1) {
      return I18n.get("flpv.gunsmith." + var0, var1);
   }

   public void state(FriendlyByteBuf var1) {
      var1.readByte();
      int var2 = var1.readVarInt();
      String var3 = this.gun() == null ? "" : this.gun().id();
      this.guns.clear();

      for (int var4 = 0; var4 < var2 && var4 < 120; var4++) {
         this.guns.add(new RangeApp.Gun(var1.readUtf(80), var1.readUtf(60), var1.readVarInt(), var1.readUtf(24), var1.readBoolean()));
      }

      this.inRange = var1.readBoolean();
      this.hasGun = var1.readBoolean();
      this.note = var1.readUtf(160);
      this.noteOk = this.note.isEmpty();
      if (var1.isReadable()) {
         this.maxAtts = var1.readVarInt();
      }

      this.selected = -1;

      for (int var5 = 0; var5 < this.guns.size(); var5++) {
         if (this.guns.get(var5).id().equals(var3)) {
            this.selected = var5;
         }
      }

      if (this.selected < 0) {
         for (int var6 = 0; var6 < this.guns.size(); var6++) {
            if (this.guns.get(var6).open()) {
               this.pick(var6);
               break;
            }
         }
      }
   }

   public static void compat(FriendlyByteBuf var0, RangeApp var1) {
      String var2 = var0.readUtf(80);
      int var3 = var0.readVarInt();
      ArrayList var4 = new ArrayList();

      for (int var5 = 0; var5 < var3 && var5 < 200; var5++) {
         var4.add(new RangeApp.Att(var0.readUtf(80), var0.readUtf(16)));
      }

      if (COMPAT.size() > 200) {
         COMPAT.clear();
      }

      COMPAT.put(var2, var4);
      if (var1 != null) {
         var1.applyChosen();
      }
   }

   public void result(boolean var1, String var2, boolean var3) {
      this.note = var2;
      this.noteOk = var1;
      this.hasGun = var3;
   }

   private RangeApp.Gun gun() {
      return this.selected >= 0 && this.selected < this.guns.size() ? this.guns.get(this.selected) : null;
   }

   private void pick(int var1) {
      if (var1 >= 0 && var1 < this.guns.size() && this.guns.get(var1).open()) {
         this.selected = var1;
         this.chosen.clear();
         this.attScroll = 0.0F;
         this.slotTab = 0;
         String var2 = this.guns.get(var1).id();
         if (!COMPAT.containsKey(var2)) {
            AppsClient.send("gsmith", 1, var2x -> {
               var2x.writeInt(this.npcId);
               var2x.writeUtf(var2, 80);
            });
         }

         this.applyChosen();
      }
   }

   private List<RangeApp.Att> compat() {
      RangeApp.Gun var1 = this.gun();
      return var1 == null ? List.of() : COMPAT.getOrDefault(var1.id(), List.of());
   }

   private List<RangeApp.Att> slotList() {
      List<RangeApp.Att> var1 = this.compat();
      String var2 = (this.gun() == null ? "" : this.gun().id()) + "|" + this.slotTab + "|" + System.identityHashCode(var1);
      if (!var2.equals(this.slotCacheKey)) {
         ArrayList var3 = new ArrayList();

         for (RangeApp.Att var5 : var1) {
            if (var5.type().equals(SLOTS[this.slotTab])) {
               var3.add(var5);
            }
         }

         this.slotCache = var3;
         this.slotCacheKey = var2;
      }

      return this.slotCache;
   }

   private void choose(RangeApp.Att var1) {
      if (var1 == null) {
         this.chosen.remove(SLOTS[this.slotTab]);
      } else if (var1.id().equals(this.chosen.get(var1.type()))) {
         this.chosen.remove(var1.type());
      } else {
         this.chosen.put(var1.type(), var1.id());
      }

      this.applyChosen();
   }

   private void applyChosen() {
      if (this.prev != null) {
         try {
            ItemStack var1 = this.prev.stack;
            IGun var2 = IGun.getIGunOrNull(var1);
            if (var2 == null) {
               return;
            }

            for (String var6 : SLOTS) {
               AttachmentType var7 = AttachmentType.valueOf(var6);
               String var8 = this.chosen.get(var6);
               var2.unloadAttachment(var1, var7);
               if (var8 != null) {
                  ResourceLocation var9 = ResourceLocation.tryParse(var8);
                  if (var9 != null) {
                     ItemStack var10 = AttachmentItemBuilder.create().setId(var9).build();
                     var2.installAttachment(var1, var10);
                     if (!var9.equals(var2.getAttachmentId(var1, var7))) {
                        CompoundTag var11 = new CompoundTag();
                        var10.save(var11);
                        var1.getOrCreateTag().put("Attachment" + var6, var11);
                     }
                  }
               }
            }

            this.prev.markDirty();
         } catch (Throwable var12) {
         }
      }
   }

   private String attName(String var1) {
      return this.attNames.computeIfAbsent(var1, RangeApp::attNameNow);
   }

   private static String attNameNow(String var0) {
      try {
         ResourceLocation var1 = ResourceLocation.tryParse(var0);
         if (var1 != null) {
            Optional var2 = TimelessAPI.getClientAttachmentIndex(var1);
            if (var2.isPresent()) {
               String var3 = I18n.get(((ClientAttachmentIndex)var2.get()).getName(), new Object[0]);
               if (var3 != null && !var3.isEmpty() && !var3.equals(((ClientAttachmentIndex)var2.get()).getName())) {
                  return var3.replaceAll("§.", "");
               }
            }
         }
      } catch (Throwable var4) {
      }

      String var5 = var0.substring(var0.indexOf(58) + 1).replaceFirst("^(muzzle|sight|scope|stock|grip|laser|extended_mag)_", "").replace('_', ' ');
      return (String)(var5.isEmpty() ? var0 : Character.toUpperCase(var5.charAt(0)) + var5.substring(1));
   }

   private void closePreview() {
      if (this.prev != null && GunSkinPreview.current() == this.prev) {
         GunSkinPreview.close();
      }

      this.prev = null;
      this.prevGun = "";
   }

   @Override
   protected void onClosed() {
      this.closePreview();
   }

   @Override
   protected float wantW() {
      return 1240.0F;
   }

   @Override
   protected float wantH() {
      return 690.0F;
   }

   @Override
   protected String title() {
      return t("title");
   }

   @Override
   protected String subtitle() {
      return t("subtitle");
   }

   @Override
   protected void headRight(float var1, float var2) {
      String var3 = this.inRange ? t("zone.in") : t("zone.out");
      this.textMid(var3, var1, var2 + 1.0F, 15.0F, this.inRange ? -7552913 : -2070182, 2);
      this.circle(var1 - this.tw(var3, 15.0F) - 14.0F, var2 + 1.0F, 5.0F, this.inRange ? -7552913 : -2070182);
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      float var5 = var2 + 18.0F;
      float var6 = var4 - 72.0F;
      float var7 = var1 + 292.0F;
      float var8 = var3 - 310.0F;
      this.list(var1, var5, var7, var6);
      this.view(var7 + 14.0F, var5, var8 - 14.0F, var6);
      this.attachments(var8, var5, var3, var6);
      this.rule(var1, var4 - 58.0F, var3);
      float var9 = var4 - 48.0F;
      float var10 = 38.0F;
      String var11 = this.note.isEmpty() ? t("hint2") : this.note;
      this.textMid(
         this.fit(var11, 15.0F, var3 - var1 - 490.0F),
         var1,
         var9 + var10 / 2.0F,
         15.0F,
         this.note.isEmpty() ? -5003631 : (this.noteOk ? -7552913 : -2070182),
         0
      );
      this.btn(
         t("return"),
         var3 - 460.0F,
         var9,
         var3 - 270.0F,
         var9 + var10,
         this.hasGun ? 1 : 3,
         16.0F,
         "return",
         () -> AppsClient.send("gsmith", 3, var1x -> var1x.writeInt(this.npcId))
      );
      RangeApp.Gun var12 = this.gun();
      this.btn(t("equip"), var3 - 254.0F, var9, var3, var9 + var10, var12 != null && var12.open() && this.inRange ? 0 : 3, 17.0F, "equip", () -> {
         if (var12 != null) {
            AppsClient.send("gsmith", 2, var2x -> {
               var2x.writeInt(this.npcId);
               var2x.writeUtf(var12.id(), 80);
               var2x.writeVarInt(this.chosen.size());

               for (String var4x : this.chosen.values()) {
                  var2x.writeUtf(var4x, 80);
               }
            });
            this.note = "";
         }
      });
   }

   private void handle(float var1, float var2, float var3, float var4, float var5, float var6) {
      if (!(var6 <= var5)) {
         this.fill(var1, var2, var1 + 4.0F, var3, -13752545);
         float var7 = Math.max(24.0F, (var3 - var2) * var5 / var6);
         float var8 = var2 + (var3 - var2 - var7) * var4 / (var6 - var5);
         this.fill(var1, var8, var1 + 4.0F, var8 + var7, -10793409);
      }
   }

   private float glide(float var1, float var2) {
      return Math.abs(var2 - var1) < 0.4F ? var2 : var1 + (var2 - var1) * Math.min(1.0F, this.dt * 16.0F);
   }

   private void list(float var1, float var2, float var3, float var4) {
      this.fill(var1, var2, var3, var4, -15791094);
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      if (this.guns.isEmpty()) {
         this.words(t("empty"), var1 + 16.0F, var2 + 16.0F, 15.0F, var3 - var1 - 32.0F, 20.0F, 4, -5003631);
      } else {
         float var5 = 58.0F;
         float var6 = var4 - var2 - 2.0F;
         float var7 = this.guns.size() * var5;
         this.gunScroll = Math.max(0.0F, Math.min(this.gunScroll, Math.max(0.0F, var7 - var6)));
         this.gunAt = this.glide(this.gunAt, this.gunScroll);
         this.wheel(var1, var2, var3, var4, var2x -> this.gunScroll -= var2x * var5 * 1.5F);
         float var8 = var7 > var6 ? var3 - 8.0F : var3 - 1.0F;
         this.clip(var1 + 1.0F, var2 + 1.0F, var3 - 1.0F, var4 - 1.0F);

         for (int var9 = 0; var9 < this.guns.size(); var9++) {
            float var10 = var2 + 1.0F + var9 * var5 - this.gunAt;
            if (!(var10 > var4) && !(var10 + var5 < var2)) {
               RangeApp.Gun var11 = this.guns.get(var9);
               int var12 = var9;
               boolean var13 = var9 == this.selected;
               boolean var14 = this.click(var1 + 1.0F, var10, var8, var10 + var5 - 1.0F, () -> {
                  FLPVMenusDesign.playClickSound();
                  if (var11.open()) {
                     this.pick(var12);
                  } else {
                     this.note = t("locked.hint");
                     this.noteOk = false;
                  }
               });
               float var15 = this.ease(7000 + var9, var14);
               this.fill(var1 + 1.0F, var10, var8, var10 + var5 - 1.0F, var13 ? -13424358 : mix(-15396338, -14475752, var15));
               if (var13) {
                  this.fill(var1 + 1.0F, var10, var1 + 4.0F, var10 + var5 - 1.0F, -998837);
               }

               this.fill(var1 + 1.0F, var10 + var5 - 1.0F, var8, var10 + var5, -14541545);
               this.mark("gun:" + var11.id(), var1 + 1.0F, var10, var8, var10 + var5 - 1.0F);
               int var16 = ItemIcons.textureLarge("tacz:modern_kinetic_gun", "{GunId:\"" + var11.id() + "\"}");
               if (var16 != 0) {
                  this.texId(var16, var1 + 10.0F, var10 + 1.0F, var1 + 66.0F, var10 + var5 - 1.0F, var11.open() ? -1 : 1358954495);
               }

               float var17 = var1 + 76.0F;
               float var18 = var8 - var17 - (var11.open() ? 8 : 34);
               this.textMid(this.fit(var11.name(), 16.0F, var18), var17, var10 + 21.0F, 16.0F, var11.open() ? -923173 : -8161174, 0);
               this.textMid(
                  t("tier", var11.tier()) + (var11.label().isEmpty() ? "" : " · " + var11.label()), var17, var10 + 41.0F, 13.0F, var13 ? -998837 : -8161174, 0
               );
               if (!var11.open()) {
                  this.pixelArt(LOCK, var8 - 28.0F, var10 + 18.0F, 2.0F, -8161174);
               }
            }
         }

         this.unclip();
         this.handle(var3 - 6.0F, var2 + 2.0F, var4 - 2.0F, this.gunAt, var6, var7);
      }
   }

   private void view(float var1, float var2, float var3, float var4) {
      this.gradient(var1, var2, var3, var4, -14607338, -14607338, -15791094, -15791094);
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      RangeApp.Gun var5 = this.gun();
      if (var5 == null) {
         this.closePreview();
         this.textMid(t("pick"), (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 17.0F, -5003631, 1);
      } else {
         float var6 = 74.0F;
         float var7 = var1 + 2.0F;
         float var8 = var2 + 58.0F;
         float var9 = var3 - 2.0F;
         float var10 = var4 - var6;
         float var11 = var9 - var7;
         float var12 = var10 - var8;
         this.wedge((var1 + var3) / 2.0F, (var8 + var10) / 2.0F, Math.min(var11, var12) * 0.72F, 0.0F, 360.0F, 819775912, 14469544);
         float var13 = var11 / var12;
         if (this.prev == null
            || GunSkinPreview.current() != this.prev
            || !var5.id().equals(this.prevGun)
            || Math.abs(var13 - this.prevAspect) > 0.12F * this.prevAspect) {
            this.prev = GunSkinPreview.openPlain(var5.id(), var13);
            this.prevGun = var5.id();
            this.prevAspect = var13;
            this.touched = false;
            this.applyChosen();
         }

         int var14 = 0;
         if (this.prev != null) {
            this.prev.touch();
            var14 = this.prev.viewTexture();
            this.click(var7, var8, var9, var10, () -> {});
            boolean var15 = this.isPressed(var7, var8, var9, var10) && this.heldButton() == 0;
            float var16 = this.mx - this.viewMx;
            float var17 = this.my - this.viewMy;
            if (var15 && !this.prev.fitting && (var16 != 0.0F || var17 != 0.0F)) {
               this.touched = true;
               if (Screen.hasShiftDown()) {
                  this.prev.pan(var16 * 0.6F, var17 * 0.6F);
               } else {
                  this.prev.rotate(var16, var17);
               }
            } else if (!this.touched && !this.prev.fitting) {
               this.prev.rotate(this.dt * 12.0F, 0.0F);
            }

            this.wheel(var7, var8, var9, var10, var1x -> {
               if (this.prev != null) {
                  this.prev.zoomBy(var1x > 0 ? 1.12F : 0.89285713F);
               }
            });
         }

         this.viewMx = this.mx;
         this.viewMy = this.my;
         if (var14 != 0) {
            float var24 = Math.min(var11, var12 * this.prev.w / this.prev.h);
            float var26 = var24 * this.prev.h / this.prev.w;
            float var28 = (var7 + var9) / 2.0F;
            float var18 = (var8 + var10) / 2.0F;
            this.texId(var14, var28 - var24 / 2.0F, var18 - var26 / 2.0F, var28 + var24 / 2.0F, var18 + var26 / 2.0F, -1);
         } else {
            this.textMid(this.prev == null ? t("no3d") : t("loading"), (var7 + var9) / 2.0F, (var8 + var10) / 2.0F, 16.0F, -8161174, 1);
         }

         this.mark("view", var7, var8, var9, var10);
         this.textMid(this.fit(var5.name(), 24.0F, var3 - var1 - 150.0F), var1 + 18.0F, var2 + 26.0F, 24.0F, -923173, 0);
         this.textMid(t("tier", var5.tier()) + (var5.label().isEmpty() ? "" : " · " + var5.label()), var1 + 18.0F, var2 + 48.0F, 14.0F, -998837, 0);
         this.btn(t("reset"), var3 - 110.0F, var2 + 14.0F, var3 - 14.0F, var2 + 42.0F, 1, 14.0F, "reset", () -> {
            this.touched = false;
            if (this.prev != null) {
               this.prev.refit();
            }
         });
         this.textMid(t("hint"), (var1 + var3) / 2.0F, var10 - 12.0F, 13.0F, -8161174, 1);
         this.rule(var1, var10, var3);
         this.textMid(t("atts", this.chosen.size(), this.maxAtts), var1 + 18.0F, var10 + 20.0F, 14.0F, -5003631, 0);
         if (this.chosen.isEmpty()) {
            this.textMid(t("bare"), var1 + 18.0F, var10 + 48.0F, 15.0F, -8161174, 0);
         } else {
            float var25 = var1 + 18.0F;
            float var27 = var10 + 34.0F;

            for (String var20 : SLOTS) {
               String var21 = this.chosen.get(var20);
               if (var21 != null) {
                  String var22 = this.fit(this.attName(var21), 13.5F, 190.0F);
                  float var23 = this.tw(var22, 13.5F) + 18.0F;
                  if (var25 + var23 > var3 - 14.0F) {
                     this.textMid("…", var25 + 4.0F, var27 + 13.0F, 16.0F, -5003631, 0);
                     break;
                  }

                  this.fill(var25, var27, var25 + var23, var27 + 26.0F, -13948388);
                  this.outline(var25, var27, var25 + var23, var27 + 26.0F, 1.0F, -10785985);
                  this.textMid(var22, var25 + var23 / 2.0F, var27 + 13.0F, 13.5F, -3152962, 1);
                  var25 += var23 + 8.0F;
               }
            }
         }
      }
   }

   private void attachments(float var1, float var2, float var3, float var4) {
      float var5 = 6.0F;
      float var6 = (var3 - var1 - 2.0F * var5) / 3.0F;
      float var7 = 34.0F;

      for (int var8 = 0; var8 < SLOTS.length; var8++) {
         float var9 = var1 + var8 % 3 * (var6 + var5);
         float var10 = var2 + var8 / 3 * (var7 + var5);
         boolean var11 = var8 == this.slotTab;
         boolean var12 = false;

         for (RangeApp.Att var14 : this.compat()) {
            if (var14.type().equals(SLOTS[var8])) {
               var12 = true;
               break;
            }
         }

         int var27 = var8;
         float var29 = this.ease(7900 + var8, this.click(var9, var10, var9 + var6, var10 + var7, () -> {
            FLPVMenusDesign.playClickSound();
            this.slotTab = var27;
            this.attScroll = this.attAt = 0.0F;
         }));
         this.fill(var9, var10, var9 + var6, var10 + var7, var11 ? -2307672 : mix(-14475752, -13949666, var29));
         if (!var11) {
            this.outline(var9, var10, var9 + var6, var10 + var7, 1.0F, mix(-12963544, -10793409, var29));
         }

         if (this.chosen.containsKey(SLOTS[var8])) {
            this.fill(var9, var10 + var7 - 3.0F, var9 + var6, var10 + var7, -7552913);
         }

         this.textMid(
            t("slot." + SLOTS[var8].toLowerCase(Locale.ROOT)),
            var9 + var6 / 2.0F,
            var10 + var7 / 2.0F,
            14.0F,
            var11 ? -15068147 : (var12 ? -923173 : -8161174),
            1
         );
         this.mark("slot:" + var8, var9, var10, var9 + var6, var10 + var7);
      }

      float var22 = var2 + 2.0F * (var7 + var5) + 4.0F;
      this.fill(var1, var22, var3, var4, -15791094);
      this.outline(var1, var22, var3, var4, 1.0F, -12963544);
      RangeApp.Gun var23 = this.gun();
      if (var23 != null && COMPAT.containsKey(var23.id())) {
         List var24 = this.slotList();
         if (var24.isEmpty()) {
            this.words(t("nofit"), var1 + 16.0F, var22 + 16.0F, 15.0F, var3 - var1 - 32.0F, 20.0F, 3, -5003631);
         } else {
            float var25 = 44.0F;
            float var26 = var4 - var22 - 2.0F;
            float var28 = (var24.size() + 1) * var25;
            this.attScroll = Math.max(0.0F, Math.min(this.attScroll, Math.max(0.0F, var28 - var26)));
            this.attAt = this.glide(this.attAt, this.attScroll);
            this.wheel(var1, var22, var3, var4, var2x -> this.attScroll -= var2x * var25 * 1.5F);
            float var30 = var28 > var26 ? var3 - 8.0F : var3 - 1.0F;
            this.clip(var1 + 1.0F, var22 + 1.0F, var3 - 1.0F, var4 - 1.0F);

            for (int var15 = 0; var15 <= var24.size(); var15++) {
               float var16 = var22 + 1.0F + var15 * var25 - this.attAt;
               if (!(var16 > var4) && !(var16 + var25 < var22)) {
                  RangeApp.Att var17 = var15 == 0 ? null : (RangeApp.Att)var24.get(var15 - 1);
                  boolean var18 = var17 == null ? !this.chosen.containsKey(SLOTS[this.slotTab]) : var17.id().equals(this.chosen.get(var17.type()));
                  float var19 = this.ease(
                     (var17 == null ? 1 : var17.id().hashCode()) * 31 + this.slotTab, this.click(var1 + 1.0F, var16, var30, var16 + var25 - 1.0F, () -> {
                        FLPVMenusDesign.playClickSound();
                        this.choose(var17);
                     })
                  );
                  this.fill(var1 + 1.0F, var16, var30, var16 + var25 - 1.0F, var18 ? -13424358 : mix(-15396338, -14475752, var19));
                  if (var18) {
                     this.fill(var1 + 1.0F, var16, var1 + 4.0F, var16 + var25 - 1.0F, -998837);
                  }

                  this.fill(var1 + 1.0F, var16 + var25 - 1.0F, var30, var16 + var25, -14541545);
                  this.mark("att:" + var15, var1 + 1.0F, var16, var30, var16 + var25 - 1.0F);
                  float var20 = var1 + 16.0F;
                  if (var17 != null) {
                     int var21 = ItemIcons.texture("tacz:attachment", "{AttachmentId:\"" + var17.id() + "\"}");
                     if (var21 != 0) {
                        this.texId(var21, var1 + 10.0F, var16 + 3.0F, var1 + 48.0F, var16 + 41.0F, -1);
                     }

                     var20 = var1 + 58.0F;
                  }

                  this.textMid(
                     this.fit(var17 == null ? t("none") : this.attName(var17.id()), 15.0F, var30 - var20 - 12.0F),
                     var20,
                     var16 + var25 / 2.0F,
                     15.0F,
                     var18 ? -923173 : (var17 == null ? -8161174 : -5003631),
                     0
                  );
               }
            }

            this.unclip();
            this.handle(var3 - 6.0F, var22 + 2.0F, var4 - 2.0F, this.attAt, var26, var28);
         }
      } else {
         this.textMid(var23 == null ? t("pick") : t("loading"), (var1 + var3) / 2.0F, var22 + 30.0F, 15.0F, -5003631, 1);
      }
   }

   private record Att(String id, String type) {
   }

   private record Gun(String id, String name, int tier, String label, boolean open) {
   }
}
