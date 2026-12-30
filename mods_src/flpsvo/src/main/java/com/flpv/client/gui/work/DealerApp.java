package com.flpv.client.gui.work;

import com.flpv.client.kpk.KpkWeedDealer;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.item.FLPVItems;
import com.flpv.item.VapeItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class DealerApp extends ShopWindow {
   private static final int MAX = 16;
   private static final float MAN = 236.0F;
   private static final float SIDE = 292.0F;
   private static final String[] TRUST = new String[]{"незнакомец", "знакомый", "покупатель", "свой", "братан"};
   private static final int[] TRUST_FROM = new int[]{0, 30, 100, 250, 500};
   private static final ResourceLocation SKIN = new ResourceLocation("flpv", "textures/entity/weed_dealer.png");
   public final int npcId;
   private final long opened = System.currentTimeMillis();
   private List<ShopWindow.Good> goods = new ArrayList<>();
   private List<ShopWindow.Part> parts = List.of();
   private int spent;
   private int had;
   private long hadAt;
   private boolean known;
   private String remark = "";
   private int remarkFor = 1;

   public DealerApp(Runnable var1, int var2) {
      super(var1);
      this.npcId = var2;
   }

   public void state(int var1, List<ShopWindow.Good> var2, String var3) {
      boolean var4 = this.known && var1 < this.money;
      if (var4) {
         this.spent = this.spent + (this.money - var1);
      }

      this.known = true;
      this.money = var1;
      this.goods = var2;
      this.parts = List.of(new ShopWindow.Part("", var2));
      this.hadAt = 0L;
      this.remark = "";
      if (!var3.isEmpty()) {
         this.answer(var4, var3);
      }

      this.keepPick(var2);
   }

   @Override
   protected String about(ShopWindow.Good var1) {
      Item var2 = var1.stack().getItem();
      if (var2 == FLPVItems.WEED_TABLE.get()) {
         return "Фасовка, закладки, косяки, сигареты, сигары, трубки и никотин";
      } else if (var2 == FLPVItems.WEED_POT.get()) {
         return "Для одного куста. Нужно 2 ведра земли";
      } else if (var2 == FLPVItems.WEED_BUCKET.get()) {
         return "Носит землю или песок в горшок";
      } else if (var2 == FLPVItems.WEED_WATERING_CAN.get()) {
         return "Проливает землю перед посадкой";
      } else if (var2 == FLPVItems.WEED_SEED.get()) {
         return "Сажают в полный и политый горшок";
      } else if (var2 == FLPVItems.WEED_PRUNER.get()) {
         return "Срезает шишки и листья, режет трубки. Хватает на 100 раз";
      } else if (var2 == FLPVItems.TOBACCO_SEED.get()) {
         return "Растёт в том же горшке втрое быстрее. С куста 9 листьев";
      } else if (var2 == Items.PAPER) {
         return "Для самокруток: косяк или 4 сигареты из листа табака";
      } else if (var2 == Items.GLASS_BOTTLE) {
         return "На столе с тремя листьями табака выйдет никотин";
      } else if (var2 == FLPVItems.PIPE_BLANK.get()) {
         return "На столе секатором вырежешь любую из десяти трубок";
      } else if (var2 instanceof VapeItem) {
         return "Зажигалка не нужна. 10 зарядов, потом флакон никотина";
      } else if (var2 == FLPVItems.WEED_ZIPBAG.get()) {
         return "Для фасовки на столе";
      } else if (var2 == FLPVItems.WEED_TAPE_BLACK.get()) {
         return "Первый слой закладки, хватает на 35 штук";
      } else {
         return var2 == FLPVItems.WEED_TAPE_ORANGE.get() ? "Второй слой, поверх чёрной. Хватает на 35 штук" : "";
      }
   }

   private String remark(Item var1, int var2) {
      if (var2 >= 16) {
         return "Больше не дам, и так палево";
      } else if (var1 == FLPVItems.WEED_SEED.get() && var2 >= 6) {
         return "Плантацию заводишь? Смотри, чтоб не накрыли";
      } else if (var1 == FLPVItems.WEED_POT.get() && var2 >= 6) {
         return "Горшков как на рынке. Ты оптовик, что ли?";
      } else if ((var1 == FLPVItems.WEED_TAPE_BLACK.get() || var1 == FLPVItems.WEED_TAPE_ORANGE.get()) && var2 >= 4) {
         return "Изоленты на весь район. Уважаю";
      } else if (var1 == FLPVItems.WEED_ZIPBAG.get() && var2 >= 8) {
         return "Пакетов-то сколько. Работы много, да?";
      } else if (var2 >= 10) {
         return "Оптом берёшь? Деньги вперёд";
      } else if (var2 >= 5) {
         return "О, серьёзный покупатель";
      } else {
         return var2 >= 2 ? "Пару штук? Можно" : "Одну? Ну смотри сам";
      }
   }

   private long stood() {
      return (System.currentTimeMillis() - this.opened) / 1000L;
   }

   @Override
   protected float wantW() {
      return 1190.0F;
   }

   @Override
   protected float wantH() {
      return 660.0F;
   }

   @Override
   protected String title() {
      return "Чёрный торговец";
   }

   @Override
   protected String subtitle() {
      return "Платишь вперёд, вопросов не задаёшь";
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      float var5 = var2 + 20.0F;
      float var6 = var4 - 64.0F;
      float var7 = var6 - 14.0F;
      float var8 = Math.min(236.0F, (var3 - var1) * 0.235F);
      float var9 = Math.min(292.0F, (var3 - var1) * 0.29F);
      this.man(var1, var5, var1 + var8, var7);
      this.grid(this.parts, var1 + var8 + 18.0F, var5, var3 - var9 - 18.0F, var7, 162.0F, false);
      if (this.pick != null) {
         float var10 = this.side(this.pick, var3 - var9, var5, var3, 204.0F);
         var10 = this.factLine("Цена за штуку", num(this.pick.dollars()) + " $", var3 - var9, var10, var3, 31.0F, -998837, true);
         long var11 = System.currentTimeMillis();
         if (var11 - this.hadAt > 500L) {
            this.hadAt = var11;
            this.had = has(this.pick);
         }

         var10 = this.factLine(
            "С собой", this.had == 0 ? "нет" : num(this.had) + " шт.", var3 - var9, var10, var3, 31.0F, this.had == 0 ? -8161174 : -923173, true
         );
         if (this.times > 1) {
            this.factLine(
               "Останется", num(Math.max(0L, this.money - (long)this.pick.dollars() * this.times)) + " $", var3 - var9, var10, var3, 31.0F, -923173, true
            );
         }
      }

      this.rule(var1, var6, var3);
      float var15 = var6 + 11.0F;
      float var16 = var4 - 13.0F;
      float var12 = this.till(this.pick, 16, "Купить", var15, var3, var16);
      if (this.times != this.remarkFor) {
         this.remarkFor = this.times;
         this.remark = this.pick == null ? "" : this.remark(this.pick.stack().getItem(), this.times);
         this.said = "";
      }

      this.say(
         !this.remark.isEmpty() ? this.remark : (this.stood() > 60L ? "Долго стоишь. Бери или вали" : "Чего встал? Бери что надо и вали"),
         var1,
         var12,
         (var15 + var16) / 2.0F
      );
   }

   @Override
   protected void choose(ShopWindow.Good var1) {
      super.choose(var1);
      this.hadAt = 0L;
   }

   private void man(float var1, float var2, float var3, float var4) {
      KpkWeedDealer.State var5 = KpkWeedDealer.state();
      float var6 = var3 - var1;
      float var7 = var4 - (var5 == null ? 98 : 158);
      float var8 = Math.min(var6 / 0.98F, (var7 - var2) * 0.84F);
      float var9 = var7 - var8;
      float var10 = (var1 + var3) / 2.0F;
      this.fill(var1, var2, var3, var4, -15265009);
      this.gradient(var1, var2, var3, var7, -15593716, -15593716, -14870510, -14870510);
      this.clip(var1 + 1.0F, var2 + 1.0F, var3 - 1.0F, var7);
      float var11 = Math.sin(this.time * 31.0) > 0.2 && this.time % 7.3 < 0.35 ? 0.45F : 1.0F;
      int var12 = Math.round(23.0F * var11) << 24 | 15785392;

      for (int var13 = 0; var13 < 3; var13++) {
         this.triangle(var10, var2 - 10.0F, var10 - var6 * (0.66F - var13 * 0.15F), var7, var10 + var6 * (0.66F - var13 * 0.15F), var7, var12);
      }

      this.wedge(var10, var2 + 13.0F, var6 * 0.34F, 0.0F, 360.0F, Math.round(102.0F * var11) << 24 | 15785392, 15785392);
      this.fill(var10 - 1.0F, var2, var10 + 1.0F, var2 + 6.0F, -12963544);
      this.fill(var10 - 17.0F, var2 + 6.0F, var10 + 17.0F, var2 + 11.0F, -12963544);
      this.fill(var10 - 11.0F, var2 + 11.0F, var10 + 11.0F, var2 + 14.0F, mix(-9741501, -3633, var11));
      LivingEntity var27 = Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(this.npcId) instanceof LivingEntity var14
         ? var14
         : null;
      int var28 = var27 == null ? 0 : ShopStage.man(var27, Math.round(var8 * this.u), (this.mx - var10) / 420.0F);
      if (var28 != 0) {
         this.texId(var28, var10 - var8 * 0.98F / 2.0F, var9, var10 + var8 * 0.98F / 2.0F, var7, -1);
      } else {
         float var29 = var8 * 0.46F;
         float var16 = var9 + var8 * 0.3F;
         this.texUv(SKIN, var10 - var29 / 2.0F, var16, var10 + var29 / 2.0F, var16 + var29, 0.125F, 0.125F, 0.25F, 0.25F, -1);
         this.texUv(SKIN, var10 - var29 / 2.0F, var16, var10 + var29 / 2.0F, var16 + var29, 0.625F, 0.125F, 0.75F, 0.25F, -1);
      }

      for (int var30 = 0; var30 < 16; var30++) {
         float var32 = (float)((this.time * (16 + var30 % 5 * 6) + var30 * 61) % (var7 - var2 + 8.0F));
         float var17 = var1 + var30 * 47 % 100 / 100.0F * var6 + (float)Math.sin(this.time * 0.8 + var30) * 7.0F;
         float var18 = var30 % 3 == 0 ? 3.0F : 2.0F;
         this.fill(var17, var2 + var32, var17 + var18, var2 + var32 + var18, (var30 % 3 == 0 ? 102 : 68) << 24 | 16777215);
      }

      this.gradient(var1, var7 - 34.0F, var3, var7, 1512207, 1512207, -15265009, -15265009);
      this.unclip();
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      float var31 = var1 + 16.0F;
      float var33 = var3 - 16.0F;
      var7 += 4.0F;
      if (var5 != null) {
         long var34 = Math.max(0L, (var5.until() - System.currentTimeMillis()) / 60000L);
         var7 = this.factLine(
            "Уйдёт через",
            var34 >= 60L ? var34 / 60L + " ч " + var34 % 60L + " мин" : var34 + " мин",
            var31,
            var7,
            var33,
            30.0F,
            var34 < 10L ? -2070182 : -923173,
            true
         );
         var7 = this.factLine("Квадрат", var5.code(), var31, var7, var33, 30.0F, -923173, true);
      }

      long var35 = this.stood();
      var7 = this.factLine(
         "Вокруг",
         var35 < 20L ? "тихо" : (var35 < 60L ? "кто-то смотрит" : "палевно"),
         var31,
         var7,
         var33,
         30.0F,
         var35 < 20L ? -7552913 : (var35 < 60L ? -998837 : -2070182),
         true
      );
      int var19 = 0;

      for (int var20 = 0; var20 < TRUST_FROM.length; var20++) {
         if (this.spent >= TRUST_FROM[var20]) {
            var19 = var20;
         }
      }

      var7 = this.factLine("Доверие", TRUST[var19], var31, var7, var33, 30.0F, var19 >= 3 ? -7552913 : (var19 >= 1 ? -998837 : -923173), false);
      float var36 = 4.0F;
      float var21 = (var33 - var31 - var36 * 4.0F) / 5.0F;

      for (int var22 = 0; var22 < 5; var22++) {
         this.fill(
            var31 + var22 * (var21 + var36),
            var7,
            var31 + var22 * (var21 + var36) + var21,
            var7 + 5.0F,
            var22 <= var19 ? (var19 >= 3 ? -7552913 : -998837) : -13752545
         );
      }
   }

   @Override
   public List<ShopWindow.Good> goodsForTests() {
      return this.goods;
   }

   @Override
   protected void buy(ShopWindow.Good var1, int var2) {
      int var3 = this.goods.indexOf(var1);

      for (int var4 = 0; var4 < this.goods.size() && var3 < 0; var4++) {
         if (this.goods.get(var4).key().equals(var1.key())) {
            var3 = var4;
         }
      }

      if (var3 >= 0) {
         int var5 = var3;
         AppsClient.send("weed", 1, var3x -> {
            var3x.writeInt(this.npcId);
            var3x.writeVarInt(var5);
            var3x.writeVarInt(var2);
         });
      }
   }
}
