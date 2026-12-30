package com.flpv.client.gui.rp;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.rp.paper.PaperPhoto;
import com.flpv.client.gui.rp.paper.PaperScreen;
import com.flpv.client.gui.rp.paper.PaperUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVTradePacket;
import com.flpv.network.interaction.FLPVTradeSerializer;
import com.fpsvo.client.intro.IntroUi;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class FLPVTradeScreen extends PaperScreen {
   private static final int EDGE = -12963544;
   private static final int SLOT = -15462128;
   private static final int TEXT = -923173;
   private static final int SOFT = -5003631;
   private static final int GREEN = -7552913;
   private static final int RED = -2070182;
   private static final int SAND = -2307672;
   private static final float X = 60.4F;
   private static final float Y = 42.0F;
   private static final float W = 519.2F;
   private static final float H = 274.0F;
   private static final float MID = 320.0F;
   private static final float LOW = 202.0F;
   private static final float MY = 72.4F;
   private static final float HIS = 332.4F;
   private static final float CELL = 33.6F;
   private static final float STEP = 36.8F;
   private static final float INV = 32.8F;
   private static final float INV_STEP = 36.0F;
   private static final int OFFER = 12;
   private static final int COLS = 10;
   private static final int INV_ROWS = 2;
   private static final long FLY = 280L;
   private final int partnerEntityId;
   private final UUID partnerUuid;
   private final String partnerName;
   private final List<FLPVTradeScreen.Slot> inventory = new ArrayList<>();
   private final List<ItemStack> mine = new ArrayList<>();
   private final List<ItemStack> his = new ArrayList<>();
   private final long[] minePop = new long[12];
   private final long[] hisPop = new long[12];
   private final List<FLPVTradeScreen.Fly> flies = new ArrayList<>();
   private int myDollars;
   private int hisDollars;
   private float myShown;
   private float hisShown;
   private boolean myReady;
   private boolean myConfirmed;
   private boolean hisReady;
   private boolean hisConfirmed;
   private String typed = "";
   private boolean typing;
   private int row;
   private String hisItems = "";
   private long changedAt;
   private long finished;
   private boolean success;
   private boolean crossed;
   private ItemStack hovered = ItemStack.EMPTY;

   public FLPVTradeScreen(int var1, UUID var2, String var3) {
      super("Обмен предметами");
      this.partnerEntityId = var1;
      this.partnerUuid = var2;
      this.partnerName = var3 != null && !var3.isBlank() ? var3 : "Игрок";
      Minecraft var4 = Minecraft.getInstance();
      if (var4.player != null) {
         Inventory var5 = var4.player.getInventory();

         for (int var6 = 0; var6 < 36; var6++) {
            ItemStack var7 = var5.getItem(var6);
            if (!var7.isEmpty() && (!var7.hasTag() || !var7.getTag().getBoolean("FlpvRangeGun"))) {
               this.inventory.add(new FLPVTradeScreen.Slot(var7));
            }
         }
      }
   }

   @Override
   protected long openMs() {
      return 260L;
   }

   @Override
   protected boolean still() {
      return this.finished == 0L;
   }

   @Override
   protected boolean inside(float var1, float var2) {
      return true;
   }

   public void handlePartnerUpdate(int var1, int var2, boolean var3, boolean var4, String var5, boolean var6) {
      String var7 = var5 == null ? "" : var5;
      if (var6 && !var3 || var1 != this.hisDollars || !var7.equals(this.hisItems)) {
         if (this.myReady) {
            this.changedAt = System.currentTimeMillis();
         }

         this.myReady = false;
         this.myConfirmed = false;
         List var8 = deserializeItemStacks(var7);
         long var9 = System.currentTimeMillis();

         for (int var11 = 0; var11 < Math.min(12, var8.size()); var11++) {
            ItemStack var12 = var11 < this.his.size() ? this.his.get(var11) : ItemStack.EMPTY;
            if (!ItemStack.matches(var12, (ItemStack)var8.get(var11))) {
               this.hisPop[var11] = var9;
            }
         }

         this.his.clear();
         this.his.addAll(var8);
         this.hisItems = var7;
         this.hisDollars = var1;
         PaperUi.sound(SoundEvents.ITEM_PICKUP, 1.3F, 0.25F);
      }

      if (!var3 || !var4 && this.hisConfirmed) {
         this.myConfirmed = false;
      }

      if (var3 && !this.hisReady) {
         PaperUi.sound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.4F, 0.5F);
      }

      this.hisReady = var3;
      this.hisConfirmed = var4;
   }

   public void finish(boolean var1) {
      if (this.closing == 0L && this.finished == 0L) {
         this.finished = System.currentTimeMillis();
         this.success = var1;
         this.typing = false;
         if (!var1) {
            PaperUi.sound(SoundEvents.VILLAGER_NO, 0.9F, 0.4F);
         } else {
            PaperUi.sound(SoundEvents.PLAYER_LEVELUP, 1.5F, 0.25F);

            for (int var2 = 0; var2 < Math.max(this.mine.size(), this.his.size()) && var2 < 12; var2++) {
               float var3 = slotX(false, var2);
               float var4 = slotX(true, var2);
               float var5 = slotY(var2);
               if (var2 < this.mine.size()) {
                  this.flies.add(new FLPVTradeScreen.Fly(this.mine.get(var2), var3, var5, var4, var5, this.finished + var2 * 35L, 460L));
               }

               if (var2 < this.his.size()) {
                  this.flies.add(new FLPVTradeScreen.Fly(this.his.get(var2), var4, var5, var3, var5, this.finished + var2 * 35L, 460L));
               }
            }
         }
      }
   }

   private void send(int var1, boolean var2, boolean var3) {
      FLPVNetwork.sendToServerSafe(
         new FLPVTradePacket(var1, this.partnerEntityId, this.partnerUuid, this.partnerName, this.myDollars, 0, var2, var3, serializeItemStacks(this.mine))
      );
   }

   private void offer() {
      this.myReady = false;
      this.myConfirmed = false;
      this.hisReady = false;
      this.hisConfirmed = false;
      this.send(3, false, false);
   }

   private void ready(boolean var1) {
      this.endTyping();
      this.myReady = var1;
      this.changedAt = 0L;
      this.myConfirmed = false;
      this.hisConfirmed = false;
      press();
      this.send(5, var1, false);
   }

   private void confirm() {
      if (this.myReady && this.hisReady && !this.myConfirmed) {
         this.myConfirmed = true;
         press();
         this.send(6, true, true);
      }
   }

   private void cancel() {
      FLPVNetwork.sendToServerSafe(new FLPVTradePacket(7, this.partnerEntityId, this.partnerUuid, this.partnerName, 0, 0, false, false, ""));
      this.close();
   }

   private static void press() {
      PaperUi.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.25F);
   }

   private static float slotX(boolean var0, int var1) {
      return (var0 ? 332.4F : 72.4F) + var1 % 6 * 36.8F;
   }

   private static float slotY(int var0) {
      return 86.4F + var0 / 6 * 36.8F;
   }

   private static float invX(int var0) {
      return 72.4F + var0 % 10 * 36.0F;
   }

   private static float invY(int var0) {
      return 224.0F + var0 / 10 * 36.0F;
   }

   private void give(int var1, boolean var2) {
      int var3 = var1 + this.row * 10;
      if (!this.myReady && var3 < this.inventory.size() && this.inventory.get(var3).count > 0) {
         FLPVTradeScreen.Slot var4 = this.inventory.get(var3);
         int var5 = var2 ? var4.count : 1;
         int var6 = 0;
         int var7 = -1;

         while (var5 > 0) {
            int var8 = -1;

            for (int var9 = 0; var9 < this.mine.size(); var9++) {
               if (ItemStack.isSameItemSameTags(this.mine.get(var9), var4.item) && this.mine.get(var9).getCount() < var4.item.getMaxStackSize()) {
                  var8 = var9;
                  break;
               }
            }

            if (var8 < 0) {
               if (this.mine.size() >= 12) {
                  break;
               }

               var8 = this.mine.size();
               this.mine.add(var4.item.copyWithCount(1));
               var5--;
               var6++;
               var7 = var8;
            } else {
               int var12 = Math.min(var5, var4.item.getMaxStackSize() - this.mine.get(var8).getCount());
               this.mine.get(var8).grow(var12);
               var5 -= var12;
               var6 += var12;
               var7 = var8;
            }
         }

         if (var6 != 0) {
            var4.count -= var6;
            long var11 = System.currentTimeMillis();
            this.flies.add(new FLPVTradeScreen.Fly(var4.item.copyWithCount(var6), invX(var1), invY(var1), slotX(false, var7), slotY(var7), var11, 280L));
            this.minePop[var7] = var11 + 280L - 40L;
            PaperUi.sound(SoundEvents.ITEM_PICKUP, 0.9F, 0.25F);
            this.offer();
         }
      }
   }

   private void take(int var1, boolean var2) {
      if (!this.myReady && var1 < this.mine.size()) {
         ItemStack var3 = this.mine.get(var1);
         int var4 = var2 ? var3.getCount() : 1;
         int var5 = var4;
         int var6 = 0;

         for (int var7 = 0; var7 < this.inventory.size() && var5 > 0; var7++) {
            FLPVTradeScreen.Slot var8 = this.inventory.get(var7);
            if (ItemStack.isSameItemSameTags(var8.item, var3)) {
               int var9 = Math.min(var5, var8.item.getMaxStackSize() - var8.count);
               if (var9 > 0) {
                  var8.count += var9;
                  var5 -= var9;
                  var6 = var7;
               }
            }
         }

         if (var5 <= 0) {
            this.flies
               .add(
                  new FLPVTradeScreen.Fly(
                     var3.copyWithCount(var4),
                     slotX(false, var1),
                     slotY(var1),
                     invX(Mth.clamp(var6 - this.row * 10, 0, 19)),
                     invY(Mth.clamp(var6 - this.row * 10, 0, 19)),
                     System.currentTimeMillis(),
                     280L
                  )
               );
            var3.shrink(var4);
            if (var3.isEmpty()) {
               this.mine.remove(var1);
               System.arraycopy(this.minePop, var1 + 1, this.minePop, var1, 11 - var1);
            }

            PaperUi.sound(SoundEvents.ITEM_PICKUP, 0.7F, 0.25F);
            this.offer();
         }
      }
   }

   private void money(int var1) {
      if (!this.myReady) {
         this.endTyping();
         this.setMoney(this.myDollars + var1);
         press();
      }
   }

   private void setMoney(long var1) {
      int var3 = (int)Mth.clamp((float)var1, 0.0F, Math.max(0, FLPVClientData.dollars));
      if (var3 != this.myDollars) {
         this.myDollars = var3;
         this.offer();
      }
   }

   private void endTyping() {
      if (this.typing) {
         this.typing = false;
         if (!this.typed.isEmpty()) {
            this.setMoney(Long.parseLong(this.typed));
         }

         this.typed = "";
      }
   }

   @Override
   protected void unfocus() {
      this.endTyping();
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.finished != 0L) {
         if (var1 == 256) {
            this.close();
         }

         return true;
      } else if (!this.typing) {
         if (var1 == 256) {
            this.cancel();
            return true;
         } else {
            return super.keyPressed(var1, var2, var3);
         }
      } else {
         if (var1 == 259 && !this.typed.isEmpty()) {
            this.typed = this.typed.substring(0, this.typed.length() - 1);
         } else if (var1 == 257 || var1 == 335) {
            this.endTyping();
         } else if (var1 == 256) {
            this.typing = false;
            this.typed = "";
         }

         return true;
      }
   }

   public boolean charTyped(char var1, int var2) {
      if (this.typing && var1 >= '0' && var1 <= '9') {
         if (this.typed.length() < 7) {
            this.typed = this.typed.equals("0") ? String.valueOf(var1) : this.typed + var1;
         }

         return true;
      } else {
         return super.charTyped(var1, var2);
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      this.row = Mth.clamp(this.row - (int)Math.signum(var5), 0, Math.max(0, (this.inventory.size() + 10 - 1) / 10 - 2));
      return true;
   }

   @Override
   protected void paint(FLPVPixelCanvas var1, float var2) {
      long var3 = System.currentTimeMillis();
      if (this.finished != 0L && this.closing == 0L && var3 - this.finished > (this.success ? 1700L : 1100L)) {
         this.close();
      }

      this.hovered = ItemStack.EMPTY;
      float var5 = PaperUi.ease(var2);
      float var6 = this.finished == 0L ? 0.0F : PaperUi.part(this.finished, 0L, 420L);
      float var7 = this.finished != 0L && !this.success ? Mth.sin(var6 * 22.0F) * 5.0F * (1.0F - var6) : 0.0F;
      var1.alpha = Mth.clamp(var2 * 2.0F, 0.0F, 1.0F);
      PaperUi.push(var1, 320.0F, 179.0F, 0.96F + 0.04F * var5, 0.96F + 0.04F * var5, 0.0F);
      PaperUi.shift(var1, var7, 14.0F * (1.0F - var5));
      PaperUi.shadow(var1, 60.4F, 42.0F, 519.2F, 274.0F, 3.0F, 1.0F);
      PaperUi.box(var1, 60.4F, 42.0F, 519.2F, 274.0F, 3.0F, PaperUi.thin(var1), -12963544, -99742710);
      var1.rect(61.4F, 43.0F, 517.2F, 159.0F, -15001837);
      var1.rect(61.4F, 202.0F, 517.2F, 0.6F, -12963544);
      var1.rect(320.0F, 43.0F, 0.6F, 160.0F, -12963544);
      this.half(var1, false, var3);
      this.half(var1, true, var3);
      boolean var8 = this.zone(552.0F, 44.0F, 24.0F, 22.0F, this::cancel);
      float var9 = IntroUi.hover("trade x", var8);
      var1.line(562.0F, 50.0F, 569.5F, 57.5F, 0.9F, IntroUi.mix(-8161174, -2070182, var9));
      var1.line(569.5F, 50.0F, 562.0F, 57.5F, 0.9F, IntroUi.mix(-8161174, -2070182, var9));
      this.bag(var1);
      this.buttons(var1, var3);
      this.flies.removeIf(var2x -> var3 - var2x.at() > var2x.len());

      for (FLPVTradeScreen.Fly var11 : this.flies) {
         float var12 = PaperUi.smooth(Mth.clamp((float)(var3 - var11.at()) / (float)var11.len(), 0.0F, 1.0F));
         float var13 = Mth.sin(var12 * (float) Math.PI) * -14.0F;
         item(
            var1,
            var11.stack(),
            var11.x0() + (var11.x1() - var11.x0()) * var12,
            var11.y0() + (var11.y1() - var11.y0()) * var12 + var13,
            33.6F,
            1.0F + 0.2F * Mth.sin(var12 * (float) Math.PI),
            150.0F
         );
      }

      if (this.finished != 0L) {
         this.ending(var1, var3);
      }

      PaperUi.pop(var1);
      PaperUi.pop(var1);
      var1.alpha = var2;
      if (this.finished == 0L) {
         PaperUi.hint(var1, 320.0F, 324.0F, "Esc", "отменить обмен");
      }

      var1.alpha = 1.0F;
   }

   private void half(FLPVPixelCanvas var1, boolean var2, long var3) {
      float var5 = var2 ? 332.4F : 72.4F;
      boolean var6 = var2 ? this.hisReady : this.myReady;
      boolean var7 = var2 ? this.hisConfirmed : this.myConfirmed;
      float var8 = IntroUi.hover("trade side" + var2, var6);
      if (var8 > 0.0F) {
         float var9 = 258.6F * var8;
         var1.rect(var2 ? 578.60004F - var9 : 61.4F, 43.0F, var9, 1.4F, -7552913);
         PaperUi.quad(
            var1,
            var2 ? 321.0F : 61.4F,
            44.0F,
            257.6F,
            26.0F,
            PaperUi.a(9224303, 0.16F * var8),
            PaperUi.a(9224303, 0.16F * var8),
            PaperUi.a(9224303, 0.0F),
            PaperUi.a(9224303, 0.0F)
         );
      }

      Minecraft var24 = Minecraft.getInstance();
      face(var1, var2 ? this.partnerUuid : (var24.player == null ? null : var24.player.getUUID()), var2 ? this.partnerName : "", var5, 52.0F, 26.0F);
      String var10 = var2 ? this.partnerName + " отдаёт" : "Вы отдаёте";
      PaperUi.line(var1, var10, var5 + 33.0F, 51.0F, var2 ? 180.0F : 200.0F, 15.0F, FLPVPixelCanvas.Align.LEFT, 10.0F, -923173);
      String var11 = var7 ? (var2 ? "Подтвердил" : "Вы подтвердили") : (var6 ? (var2 ? "Готов" : "Вы готовы") : (var2 ? "Ещё выбирает" : "Выбирайте предметы"));
      var1.text(var11, var5 + 33.0F, 66.0F, 12.0F, 7.2F, var6 ? -7552913 : (var2 ? -2307672 : -5003631));
      List var12 = var2 ? this.his : this.mine;
      long[] var13 = var2 ? this.hisPop : this.minePop;

      for (int var14 = 0; var14 < 12; var14++) {
         float var15 = slotX(var2, var14);
         float var16 = slotY(var14);
         int var17 = var14;
         boolean var18 = var2 ? this.over(var15, var16, 33.6F, 33.6F) : this.zone(var15, var16, 33.6F, 33.6F, () -> this.take(var17, hasShiftDown()));
         boolean var19 = var14 < var12.size() && (!this.success || this.finished == 0L);
         slot(var1, "t" + var2 + var14, var15, var16, 33.6F, var18 && var19 && (!this.myReady || var2), var19);
         if (var19) {
            float var20 = Mth.clamp((float)(var3 - var13[var14]) / 260.0F, 0.0F, 1.0F);
            if (var3 >= var13[var14] || ((ItemStack)var12.get(var14)).getCount() != 1) {
               item(
                  var1,
                  (ItemStack)var12.get(var14),
                  var15,
                  var16,
                  33.6F,
                  var3 < var13[var14] ? 1.0F : 1.0F + 0.28F * Mth.sin(var20 * (float) Math.PI),
                  0.0F
               );
               if (var18) {
                  this.hovered = (ItemStack)var12.get(var14);
               }
            }
         }
      }

      float var25 = 164.0F;
      if (var2) {
         this.hisShown = this.hisShown + (this.hisDollars - this.hisShown) * 0.2F;
         if (Math.abs(this.hisDollars - this.hisShown) < 0.6F) {
            this.hisShown = this.hisDollars;
         }

         moneyBox(var1, var5, var25, 217.6F, Math.round(this.hisShown) + " $", this.hisDollars > 0, false);
      } else {
         this.myShown = this.myShown + (this.myDollars - this.myShown) * 0.25F;
         if (Math.abs(this.myDollars - this.myShown) < 0.6F) {
            this.myShown = this.myDollars;
         }

         String[] var26 = new String[]{"-100", "-10", "+10", "+100"};
         int[] var27 = new int[]{-100, -10, 10, 100};
         float[] var28 = new float[]{var5, var5 + 32.0F, var5 + 157.6F, var5 + 187.6F};
         float[] var29 = new float[]{29.0F, 26.0F, 27.0F, 30.0F};

         for (int var30 = 0; var30 < 4; var30++) {
            int var32 = var27[var30];
            boolean var21 = !this.myReady && (var32 < 0 ? this.myDollars > 0 : this.myDollars < FLPVClientData.dollars);
            boolean var22 = this.zone(var28[var30], var25, var29[var30], 23.0F, () -> this.money(var32)) && var21;
            float var23 = IntroUi.hover("trade m" + var30, var22);
            PaperUi.box(
               var1,
               var28[var30],
               var25,
               var29[var30],
               23.0F,
               2.0F,
               PaperUi.thin(var1),
               IntroUi.mix(-12963544, -2307672, var23),
               IntroUi.mix(-15462128, -14015717, var23)
            );
            var1.text(var26[var30], var28[var30], var25, var29[var30], 23.0F, FLPVPixelCanvas.Align.CENTER, 7.4F, var21 ? -923173 : -9740205);
         }

         this.zone(var5 + 61.0F, var25, 93.6F, 23.0F, () -> {
            if (!this.myReady) {
               this.typing = true;
               this.typed = this.myDollars > 0 ? String.valueOf(this.myDollars) : "";
            }
         });
         boolean var31 = this.typing && var3 / 500L % 2L == 0L;
         moneyBox(
            var1,
            var5 + 61.0F,
            var25,
            93.6F,
            this.typing ? this.typed + (var31 ? "|" : " ") : Math.round(this.myShown) + " $",
            this.myDollars > 0 || this.typing,
            this.typing
         );
      }
   }

   private static void moneyBox(FLPVPixelCanvas var0, float var1, float var2, float var3, String var4, boolean var5, boolean var6) {
      PaperUi.box(var0, var1, var2, var3, 23.0F, 2.0F, PaperUi.thin(var0) * (var6 ? 2 : 1), var6 ? -2307672 : -12963544, -15462128);
      var0.text("Доллары", var1 + 7.0F, var2, 23.0F, 6.6F, -5003631);
      PaperUi.line(var0, var4, var1 + 40.0F, var2, var3 - 47.0F, 23.0F, FLPVPixelCanvas.Align.RIGHT, 9.6F, var5 ? -923173 : -8161174);
   }

   private static void slot(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, boolean var5, boolean var6) {
      float var7 = IntroUi.hover(var1, var5);
      PaperUi.box(
         var0,
         var2,
         var3,
         var4,
         var4,
         2.0F,
         PaperUi.thin(var0),
         IntroUi.mix(-12963544, -2307672, var7),
         IntroUi.mix(var6 ? -15265009 : -15462128, -14015717, var7)
      );
   }

   private static void item(FLPVPixelCanvas var0, ItemStack var1, float var2, float var3, float var4, float var5, float var6) {
      if (!(var0.alpha < 0.35F)) {
         GuiGraphics var7 = var0.graphics();
         float var8 = var4 * 0.74F * var5;
         float var9 = var0.originX + (var2 + (var4 - var8) / 2.0F) * var0.k;
         float var10 = var0.originY + (var3 + (var4 - var8) / 2.0F) * var0.k;
         var7.pose().pushPose();
         var7.pose().translate(var9, var10, var6);
         var7.pose().scale(var8 * var0.k / 16.0F, var8 * var0.k / 16.0F, 1.0F);
         var7.renderItem(var1, 0, 0);
         var7.pose().popPose();
         if (var1.getCount() >= 2) {
            var7.pose().pushPose();
            var7.pose().translate(0.0F, 0.0F, var6 + 200.0F);
            String var11 = String.valueOf(var1.getCount());
            var0.text(var11, var2 + 0.7F, var3 + var4 - 10.3F, var4 - 3.0F, 9.0F, FLPVPixelCanvas.Align.RIGHT, 7.4F, -1073741824);
            var0.text(var11, var2, var3 + var4 - 11.0F, var4 - 3.0F, 9.0F, FLPVPixelCanvas.Align.RIGHT, 7.4F, -1);
            var7.pose().popPose();
         }
      }
   }

   private static void face(FLPVPixelCanvas var0, UUID var1, String var2, float var3, float var4, float var5) {
      PaperUi.box(var0, var3 - 1.0F, var4 - 1.0F, var5 + 2.0F, var5 + 2.0F, 1.0F, 0, 0, -12963544);
      PaperPhoto.of(var1, var2).draw(var0, var3, var4, var5, var5, 1.0F);
   }

   private void bag(FLPVPixelCanvas var1) {
      var1.text("Ваш инвентарь. Клик кладёт предмет, Shift всю стопку", 72.4F, 208.0F, 12.0F, 6.6F, -5003631);
      int var2 = Math.max(2, (this.inventory.size() + 10 - 1) / 10);
      var1.text("Баланс " + FLPVClientData.dollars + " $", 442.0F, 208.0F, 125.6F, 12.0F, FLPVPixelCanvas.Align.RIGHT, 6.6F, -5003631);

      for (int var3 = 0; var3 < 20; var3++) {
         float var4 = invX(var3);
         float var5 = invY(var3);
         int var6 = var3 + this.row * 10;
         int var7 = var3;
         boolean var8 = var6 < this.inventory.size() && this.inventory.get(var6).count > 0;
         boolean var9 = this.zone(var4, var5, 32.8F, 32.8F, () -> this.give(var7, hasShiftDown())) && var8;
         slot(var1, "bag" + var3, var4, var5, 32.8F, var9 && !this.myReady, var8);
         if (var8) {
            ItemStack var10 = this.inventory.get(var6).item.copyWithCount(this.inventory.get(var6).count);
            item(var1, var10, var4, var5, 32.8F, 1.0F + 0.08F * IntroUi.hover("bag" + var3, var9 && !this.myReady), 0.0F);
            if (var9) {
               this.hovered = var10;
            }
         }
      }

      if (this.myReady) {
         var1.rect(72.4F, 224.0F, 357.0F, 69.0F, 2014186506);
      }

      if (var2 > 2) {
         float var11 = 136.0F / var2;
         float var12 = 224.0F + (68.0F - var11) * this.row / (var2 - 2);
         PaperUi.box(var1, 432.4F, 224.0F, 2.0F, 68.0F, 1.0F, 0, 0, -12963544);
         PaperUi.box(var1, 432.4F, var12, 2.0F, var11, 1.0F, 0, 0, -2307672);
         var1.text("колесо листает", 72.4F, 295.0F, 10.0F, 6.0F, -8161174);
      }
   }

   private void buttons(FLPVPixelCanvas var1, long var2) {
      float var4 = 442.0F;
      float var5 = 125.6F;
      boolean var6 = this.myReady && this.hisReady;
      boolean var7 = var2 - this.changedAt < 4500L;
      String var8 = var7
         ? this.partnerName + " изменил предложение"
         : (
            this.myConfirmed
               ? "Ждём подтверждения " + this.partnerName
               : (
                  var6
                     ? "Проверьте и подтвердите"
                     : (this.myReady ? "Ждём готовности " + this.partnerName : (this.hisReady ? this.partnerName + " готов, решайте" : "Соберите предложение"))
               )
         );
      PaperUi.line(var1, var8, var4 - 4.0F, 231.0F, var5 + 8.0F, 14.0F, FLPVPixelCanvas.Align.CENTER, 6.8F, var7 ? -2070182 : -5003631);
      String var9 = this.myConfirmed ? "Подтверждено" : (var6 ? "Подтвердить" : (this.myReady ? "Вы готовы" : "Готов"));
      int var10 = var6 && !this.myConfirmed ? -2307672 : (this.myReady ? -12956882 : -9544899);
      int var11 = var6 && !this.myConfirmed ? -15001837 : -722968;
      boolean var12 = !this.myReady || var6 && !this.myConfirmed;
      if (var6 && !this.myConfirmed) {
         float var13 = 0.5F + 0.5F * Mth.sin((float)(var2 % 1400L) / 1400.0F * (float) (Math.PI * 2));

         for (int var14 = 3; var14 >= 1; var14--) {
            PaperUi.box(
               var1, var4 - var14 * 1.4F, 249.0F - var14 * 1.4F, var5 + var14 * 2.8F, 30.0F + var14 * 2.8F, 3.0F, 0, 0, PaperUi.a(14469544, 0.1F * var13)
            );
         }
      }

      boolean var19 = this.zone(var4, 249.0F, var5, 30.0F, () -> {
         if (!this.myReady) {
            this.ready(true);
         } else {
            this.confirm();
         }
      }) && var12;
      PaperUi.button(var1, "trade main", "", var4, 249.0F, var5, 30.0F, var19, var10, var11);
      float var20 = var1.textWidth(var9, 9.4F);
      boolean var15 = this.myReady && (!var6 || this.myConfirmed);
      var1.text(var9, var4 + (var15 ? 7 : 0), 249.0F, var5, 30.0F, FLPVPixelCanvas.Align.CENTER, 9.4F, var11);
      PaperUi.tick(
         var1,
         var4 + var5 / 2.0F - var20 / 2.0F - 8.0F,
         259.0F,
         10.0F,
         var11,
         var15 ? IntroUi.hover("trade tick", true) : 0.0F * IntroUi.hover("trade tick", false)
      );
      float var16 = var4;
      float var17 = var5;
      if (this.myReady) {
         boolean var18 = this.zone(var4, 285.0F, var5 / 2.0F - 2.0F, 22.0F, () -> this.ready(false));
         outline(var1, "trade edit", "Изменить", var4, 285.0F, var5 / 2.0F - 2.0F, var18, -2307672);
         var16 = var4 + var5 / 2.0F + 2.0F;
         var17 = var5 / 2.0F - 2.0F;
      }

      outline(var1, "trade cancel", "Отменить", var16, 285.0F, var17, this.zone(var16, 285.0F, var17, 22.0F, this::cancel), -2070182);
   }

   private static void outline(FLPVPixelCanvas var0, String var1, String var2, float var3, float var4, float var5, boolean var6, int var7) {
      float var8 = IntroUi.hover(var1, var6);
      PaperUi.box(var0, var3, var4, var5, 22.0F, 2.0F, PaperUi.thin(var0), IntroUi.mix(-12963544, var7, var8), IntroUi.mix(-15856630, -14739181, var8));
      var0.text(var2, var3, var4, var5, 22.0F, FLPVPixelCanvas.Align.CENTER, 7.8F, IntroUi.mix(-5003631, var7, var8));
   }

   private void ending(FLPVPixelCanvas var1, long var2) {
      long var4 = var2 - this.finished;
      float var6 = Mth.clamp((float)(var4 - (this.success ? 480L : 0L)) / 260.0F, 0.0F, 1.0F);
      PoseStack var7 = var1.graphics().pose();
      var7.pushPose();
      var7.translate(0.0F, 0.0F, 380.0F);
      var1.rect(61.4F, 43.0F, 517.2F, 272.0F, PaperUi.a(920586, 0.72F * var6));
      float var8 = Mth.clamp((float)(var4 - (this.success ? 560L : 60L)) / 380.0F, 0.0F, 1.0F);
      PaperUi.word(var1, this.success ? "ОБМЕН СОСТОЯЛСЯ" : "ОБМЕН ОТМЕНЁН", 320.0F, 172.0F, 22.0F, -4.0F, this.success ? -7552913 : -2070182, var8);
      if (var8 >= 0.6F && !this.crossed) {
         this.crossed = true;
         PaperUi.stampSound();
      }

      var7.popPose();
   }

   @Override
   protected void over(GuiGraphics var1, int var2, int var3) {
      if (!this.hovered.isEmpty() && this.flies.isEmpty() && this.settled() && this.still()) {
         var1.renderTooltip(this.font, this.hovered, var2, var3);
      }
   }

   public void clickForTests(char var1, int var2) {
      switch (var1) {
         case 'C':
            this.confirm();
            break;
         case 'D':
            this.money(var2 == 0 ? -100 : (var2 == 1 ? -10 : (var2 == 3 ? 10 : 100)));
         case 'M':
            break;
         case 'R':
            this.ready(!this.myReady);
            break;
         case 'S':
            this.give(var2, false);
            break;
         default:
            this.cancel();
      }
   }

   public static String serializeItemStacks(List<ItemStack> var0) {
      return FLPVTradeSerializer.serializeItemStacks(var0);
   }

   public static List<ItemStack> deserializeItemStacks(String var0) {
      return FLPVTradeSerializer.deserializeItemStacks(var0);
   }

   private record Fly(ItemStack stack, float x0, float y0, float x1, float y1, long at, long len) {
   }

   private static final class Slot {
      final ItemStack item;
      int count;

      Slot(ItemStack var1) {
         this.item = var1.copyWithCount(1);
         this.count = var1.getCount();
      }
   }
}
