package ru.frontpole.salut.client;

import com.flpv.client.gui.work.WorkWindow;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import ru.frontpole.salut.Kind;
import ru.frontpole.salut.Net;

final class ShopWindow extends WorkWindow {
   private Kind pick = Kind.T150;
   private int times = 1;
   private int coins;
   private long dollars;
   private long left;
   private long at;
   private long saidAt;
   private boolean sale;
   private boolean ok;
   private String said = "";
   private CompoundTag prices = new CompoundTag();
   private CompoundTag bought = new CompoundTag();

   ShopWindow(Runnable close) {
      super(close);
   }

   void state(CompoundTag t) {
      this.sale = t.getBoolean("Sale");
      this.left = t.getLong("Left");
      this.at = System.currentTimeMillis();
      this.dollars = t.getLong("Dollars");
      this.coins = t.getInt("Coins");
      this.prices = t.getCompound("Prices");
      this.bought = t.getCompound("Bought");
      if (!t.getString("Text").isEmpty()) {
         this.said = t.getString("Text");
         this.ok = t.getBoolean("Ok");
         this.saidAt = this.at;
      }
   }

   protected float wantW() {
      return 1190.0F;
   }

   protected float wantH() {
      return 640.0F;
   }

   protected String title() {
      return "Фейерверки";
   }

   protected String subtitle() {
      long s = Math.max(0L, this.left - (System.currentTimeMillis() - this.at)) / 1000L;
      return !this.sale
         ? "Продажа закончилась"
         : "Продажа закроется через " + (s >= 86400L ? s / 86400L + " д " : "") + s % 86400L / 3600L + " ч " + s % 3600L / 60L + " мин";
   }

   protected void headRight(float x1, float cy) {
      String a = num((long)this.coins) + " FP";
      String b = num(this.dollars) + " $";
      this.textMid(b, x1, cy + 1.0F, 21.0F, -998837, 2);
      this.textMid(a, x1 - this.tw(b, 21.0F) - 26.0F, cy + 1.0F, 21.0F, -990520, 2);
   }

   private int price(Kind k) {
      return this.prices.getInt(k.id);
   }

   private int can(Kind k) {
      return k.fp ? 1 : Math.min(10, k.daily - this.bought.getInt(k.id));
   }

   private void still(Kind k, float cx, float cy, float s) {
      this.texSmooth(new ResourceLocation("fpsalut", "textures/gui/" + k.id + ".png"), cx - s / 2.0F, cy - s / 2.0F, cx + s / 2.0F, cy + s / 2.0F, -1);
   }

   protected void body(float a, float b, float c, float d) {
      float side = 320.0F;
      float r = c - side;
      float gap = 10.0F;
      float foot = 64.0F;
      float y = b + 16.0F;
      float w2 = (r - 20.0F - a - gap) / 2.0F;
      float h2 = 190.0F;
      int i = 0;

      for (Kind k : new Kind[]{Kind.T150, Kind.TSAR}) {
         this.tile(k, a + (float)i * (w2 + gap), y, a + (float)(i++) * (w2 + gap) + w2, y + h2, 128.0F);
      }

      y += h2 + 14.0F;
      this.textMid("За доллары: лежат в закладке в 1–2 км от базы", a, y + 8.0F, 15.0F, -5003631, 0);
      y += 24.0F;
      float w = (r - 20.0F - a - gap * 3.0F) / 4.0F;
      float h = Math.min(146.0F, (d - foot - 12.0F - y - gap) / 2.0F);
      i = 0;

      for (Kind k : Kind.values()) {
         if (!k.fp) {
            float x = a + (float)(i % 4) * (w + gap);
            float yy = y + (float)(i / 4) * (h + gap);
            this.tile(k, x, yy, x + w, yy + h, Math.min(84.0F, h - 58.0F));
            i++;
         }
      }

      this.side(r, b + 16.0F, c);
      this.fill(this.x0 + 1.0F, d - foot, this.x1 - 1.0F, d - 1.0F, -15791094);
      this.rule(this.x0 + 1.0F, d - foot, this.x1 - 1.0F);
      float cy = d - foot / 2.0F;
      boolean fresh = !this.said.isEmpty() && System.currentTimeMillis() - this.saidAt < 7000L;
      this.textMid(
         this.fit(fresh ? this.said : "Поджигать зажигалкой. Урона фейерверки не наносят.", 16.0F, r - 180.0F - a),
         a,
         cy,
         16.0F,
         fresh ? (this.ok ? -7552913 : -2070182) : -8161174,
         0
      );
      int max = this.can(this.pick);
      this.times = Math.max(1, Math.min(this.times, Math.max(1, max)));
      if (!this.pick.fp) {
         this.btn("−", r - 150.0F, cy - 20.0F, r - 112.0F, cy + 20.0F, this.times > 1 ? 1 : 3, 20.0F, "minus", () -> this.times--);
         this.textMid(String.valueOf(this.times), r - 85.0F, cy, 19.0F, -923173, 1);
         this.btn("+", r - 58.0F, cy - 20.0F, r - 20.0F, cy + 20.0F, this.times < max ? 1 : 3, 20.0F, "plus", () -> this.times++);
      }

      int cost = this.price(this.pick) * this.times;
      boolean money = this.pick.fp ? this.coins >= cost : this.dollars >= (long)cost;
      String label = !this.sale
         ? "Продажа закончилась"
         : (
            max <= 0
               ? "На сегодня хватит"
               : (
                  !money
                     ? "Не хватает " + num((long)cost - (this.pick.fp ? (long)this.coins : this.dollars)) + (this.pick.fp ? " FP" : " $")
                     : "Купить за " + num((long)cost) + (this.pick.fp ? " FP" : " $")
               )
         );
      this.btn(label, r, cy - 21.0F, c, cy + 21.0F, this.sale && max > 0 && money ? 0 : 3, 18.0F, "buy", () -> {
         CompoundTag t = new CompoundTag();
         t.putString("Kind", this.pick.id);
         t.putInt("Times", this.times);
         t.putInt("Price", this.price(this.pick));
         Net.up(2, t);
      });
   }

   private void tile(Kind k, float a, float b, float c, float d, float pic) {
      float warm = this.ease(7100 + k.ordinal(), this.click(a, b, c, d, () -> {
         if (this.pick != k) {
            this.times = 1;
         }

         this.pick = k;
      }));
      this.card(a, b, c, d, this.pick == k, warm);
      if (k.fp) {
         this.gradient(a + 2.0F, b + 2.0F, c - 2.0F, d - 2.0F, 1724408862, 1724408862, 274344464, 274344464);
      }

      float cx = (a + c) / 2.0F;
      this.still(k, cx, b + 7.0F + pic / 2.0F, pic * (1.0F + 0.06F * warm));
      if (k.pack > 1) {
         this.textMid("×" + k.pack, c - 10.0F, b + 18.0F, 14.5F, -5003631, 2);
      }

      this.textMid(this.fit(k.title, k.fp ? 20.0F : 15.0F, c - a - 16.0F), cx, d - (float)(k.fp ? 42 : 38), k.fp ? 20.0F : 15.0F, -923173, 1);
      boolean can = k.fp ? this.coins >= this.price(k) : this.dollars >= (long)this.price(k);
      this.textMid(num((long)this.price(k)) + (k.fp ? " FP" : " $"), cx, d - 17.0F, k.fp ? 21.0F : 18.0F, can ? -998837 : -2070182, 1);
   }

   private void side(float a, float b, float c) {
      float y = b + 220.0F;
      this.gradient(a, b, c, y, -12966380, -12966380, -15791094, -15791094);
      this.outline(a, b, c, y, 1.0F, -12963544);
      this.still(this.pick, (a + c) / 2.0F, b + 110.0F, 190.0F);
      y += 28.0F;
      this.textMid(this.fit(this.pick.title, 23.0F, c - a), a, y, 23.0F, -923173, 0);
      y = this.words(this.pick.about, a, y + 20.0F, 15.5F, c - a, 21.0F, 4, -5003631) + 8.0F;
      y = this.row(a, c, y, "Фитиль", this.pick.fuse / 20 + " с");
      y = this.row(a, c, y, "Видно", this.pick == Kind.T150 ? "всему серверу" : "за 64 чанка");
      y = this.row(a, c, y, "Как получить", this.pick.fp ? "сразу в инвентарь" : "закладка");
      if (!this.pick.fp) {
         this.row(a, c, y, "Сегодня осталось", Math.max(0, this.pick.daily - this.bought.getInt(this.pick.id)) + " из " + this.pick.daily);
      }
   }

   private float row(float a, float c, float y, String l, String r) {
      this.textMid(l, a, y + 15.0F, 15.5F, -5003631, 0);
      this.textMid(r, c, y + 15.0F, 15.5F, -923173, 2);
      this.rule(a, y + 30.0F, c);
      return y + 31.0F;
   }
}
