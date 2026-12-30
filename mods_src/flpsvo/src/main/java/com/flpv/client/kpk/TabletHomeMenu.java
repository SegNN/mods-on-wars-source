package com.flpv.client.kpk;

import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.kpk.app.MessengerApp;
import com.flpv.client.kpk.app.SideGoalsWidget;
import com.flpv.client.org.OrgTags;
import com.flpv.client.ui.UiFont;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector2f;

public final class TabletHomeMenu implements TabletWindow {
   private static final ResourceLocation WALLPAPER = new ResourceLocation("kpk", "textures/menu/wallpaper.png");
   private static final ResourceLocation RUSSIA = new ResourceLocation("flpv", "textures/gui/flags/flag_igil.png");
   private static final ResourceLocation NATO = new ResourceLocation("flpv", "textures/gui/flags/flag_usa.png");
   private static final float SWIPE = 0.42F;
   private static final float COME = 0.16F;
   private static final float FROM = 0.35F;
   private static final TabletHomeMenu.Letters LETTERS = new TabletHomeMenu.Letters();
   private static final TabletType TYPE = new TabletType(LETTERS);
   private static int faces = -1;
   private static long clearedAt;
   private Consumer<MenuSection> sectionHandler = var0 -> {};
   private final TabletHomeData data = new TabletHomeData();
   private final TabletHomePage page = new TabletHomePage();
   private final TabletHomeMap map = new TabletHomeMap();
   private final SideGoalsWidget goals = new SideGoalsWidget(this::open);
   private final Matrix4f matrix = new Matrix4f();
   private final Matrix4f glass = new Matrix4f();
   private final MapGfx gfx = new MapGfx(this.matrix);
   private float densityX = 1.0F;
   private float densityY = 1.0F;
   private float builtX = 1.0F;
   private float builtY = 1.0F;
   private float shiftX;
   private float shiftY;
   private float steady;
   private boolean placed;
   private int stamp;
   private long checkedAt;
   private long mapAt;
   private long drawnAt;
   private boolean mapped;
   private TabletMenuLayout.ImageCrop wallpaper;
   private ResourceLocation sign;
   private boolean locked = true;
   private boolean unlocking;
   private float unlock;
   private float coming;
   private final float[] shown = new float[17];
   private final int[] lift = new int[17];
   private TabletHomePage.Spot hot;
   private int pressAct;
   private long pressArg;
   private boolean pressed;
   private boolean goalsDown;
   private boolean focused;
   private MenuSection selected;
   private Vector2f origin;

   public boolean isLocked() {
      return this.locked && this.unlock < 1.0F;
   }

   public void unlock() {
      if (this.locked) {
         this.unlocking = true;
      }
   }

   public void unlockNow() {
      this.locked = false;
      this.unlocking = false;
      this.unlock = 1.0F;
      this.coming = 1.0F;
   }

   private boolean menuOpen() {
      return !this.locked || this.unlock >= 1.0F;
   }

   public void setSectionHandler(Consumer<MenuSection> var1) {
      this.sectionHandler = Objects.requireNonNull(var1);
   }

   public MenuSection selectedSection() {
      return this.selected;
   }

   @Override
   public boolean isOpaque() {
      return true;
   }

   public Vector2f origin(MenuSection var1) {
      if (this.origin != null) {
         return this.origin;
      } else {
         int var2 = Math.max(0, TabletAccess.indexOf(var1));
         int var3 = TabletAccess.visibleSections().size();
         return new Vector2f(TabletHomePage.tileX(var2, var3), TabletHomePage.tileY(var2, var3));
      }
   }

   public Vector2f place(int var1, long var2) {
      for (int var4 = 0; var4 < this.page.spotCount; var4++) {
         if (this.page.spots[var4].act == var1 && this.page.spots[var4].arg == var2) {
            return this.middle(this.page.spots[var4]);
         }
      }

      return null;
   }

   public String sayForTests() {
      return this.data.title
         + " | "
         + this.data.line
         + this.data.left
         + " | threads "
         + this.data.chats
         + ", goals "
         + this.data.goals
         + ", sections "
         + this.data.sections
         + ", map "
         + (this.mapped ? "yes" : "no")
         + ", letters "
         + TYPE.side();
   }

   public boolean asksForTests() {
      return this.goals.dialogOpen();
   }

   private Vector2f middle(TabletHomePage.Spot var1) {
      return new Vector2f((var1.x0 + var1.x1) / 2.0F / this.builtX, (var1.y0 + var1.y1) / 2.0F / this.builtY);
   }

   @Override
   public void prepareSurface(TabletSurfaceView var1) {
      this.goals.prepareSurface(var1);
      if (!this.placed || !this.glass.equals(var1.glass())) {
         this.placed = true;
         this.glass.set(var1.glass());
         this.densityX = Math.max(0.01F, var1.scaleX());
         this.densityY = Math.max(0.01F, var1.scaleY());
         Vector2f var2 = var1.rest() == null ? var1.project(0.0, 0.0) : null;
         this.shiftX = var2 == null ? 0.0F : Math.round(var2.x) - var2.x;
         this.shiftY = var2 == null ? 0.0F : Math.round(var2.y) - var2.y;
      }

      int var7 = (int)(800.0F * this.densityX + 0.01F);
      int var3 = (int)(528.0F * this.densityY + 0.01F);
      long var4 = System.nanoTime();
      boolean var6 = var7 != this.page.w || var3 != this.page.h;
      if (!var6) {
         this.steady = 0.0F;
      }

      if (this.page.w != 0 && (!var6 || !(this.steady > 0.1F))) {
         if (var4 - this.checkedAt > 100000000L) {
            this.checkedAt = var4;
            if (TabletHomeFeed.stamp() != this.stamp || faces != UiFont.generation() || TYPE.full()) {
               this.build(this.page.w, this.page.h);
            }
         }
      } else {
         this.build(var7, var3);
      }
   }

   private void build(int var1, int var2) {
      this.checkedAt = System.nanoTime();
      this.steady = 0.0F;
      if (var1 != this.page.w || var2 != this.page.h) {
         this.builtX = this.densityX;
         this.builtY = this.densityY;
      }

      this.stamp = TabletHomeFeed.stamp();
      TabletHomeFeed.fill(this.data);
      this.page.locked = this.locked;
      if (this.locked) {
         this.wallpaper = TabletMenuLayout.wallpaperCrop(var1, var2);
         Minecraft.getInstance().getTextureManager().getTexture(WALLPAPER).setFilter(true, false);
      }

      this.sign = this.data.flag == 1 ? NATO : (this.data.flag == 2 ? RUSSIA : null);
      if (this.sign != null) {
         MapGfx.mipmaps(this.sign);
      }

      int var3 = Math.max(TYPE.side(), var1 <= 1600 ? 1024 : 2048);
      boolean var4 = var3 != TYPE.side() || faces != UiFont.generation() || TYPE.full();

      for (int var5 = 0; var5 < 4; var5++) {
         if (var4) {
            if (TYPE.full() && System.currentTimeMillis() - clearedAt < 20000L) {
               var3 = Math.min(4096, var3 * 2);
            }

            clearedAt = System.currentTimeMillis();
            faces = UiFont.generation();
            TYPE.clear(var3);
            this.map.forgetInks();
         }

         this.page.build(this.data, TYPE, var1, var2);
         if (!TYPE.full()) {
            break;
         }

         var4 = true;
      }

      this.hot = null;
      this.mapAt = 0L;
   }

   private void map(Minecraft var1) {
      MapStore.tick();
      MapSettings var2 = MapStore.settings();
      long var3 = System.nanoTime();
      if (var3 - this.mapAt >= 100000000L) {
         this.mapAt = var3;
         this.mapped = MapStore.state() == MapStore.State.READY && var2 != null && var1.player != null;
         if (this.mapped) {
            boolean var5 = var1.level != null && var1.level.dimension() == Level.OVERWORLD;
            KpkCapture.State var6 = KpkCapture.state();
            TabletHomeFeed.marks(this.map, var1);
            this.map
               .aim(
                  var2,
                  var6,
                  var5 ? var1.player.getX() : (var2.minX() + var2.maxX()) / 2.0,
                  var5 ? var1.player.getZ() : (var2.minZ() + var2.maxZ()) / 2.0,
                  this.page
               );
            this.map.lay(var2, var6, KpkCapture.sectors(), KpkCapture.grid(), TYPE, this.page);
            if (!var6.spots().isEmpty()) {
               this.map.badges(var6.spots(), TYPE, this.page);
            }
         }
      }
   }

   @Override
   public void render(GuiGraphics var1, double var2, double var4, float var6) {
      var1.fill(0, 0, 800, 528, -15856630);
      Minecraft var7 = Minecraft.getInstance();
      long var8 = System.currentTimeMillis();
      if (this.drawnAt != 0L && var8 - this.drawnAt > 500L && this.menuOpen()) {
         this.goals.ask();
      }

      this.drawnAt = var8;
      this.steady += var6;
      if (this.locked && this.unlocking) {
         this.unlock = Math.min(1.0F, this.unlock + Math.min(var6, 0.1F) / 0.42F);
         if (this.unlock >= 1.0F) {
            this.locked = false;
         }
      }

      if (this.unlock >= 0.35F && this.coming < 1.0F) {
         this.coming = this.coming + Math.min(var6, 0.05F);
      }

      for (int var10 = 0; var10 < this.shown.length; var10++) {
         float var11 = var10 == 3 ? 0.03F : (var10 == 2 ? 0.06F : (var10 == 4 ? 0.09F : (var10 >= 6 ? 0.1F + 0.008F * (var10 - 6) : 0.0F)));
         float var12 = Math.max(0.0F, Math.min(1.0F, (this.coming - var11) / 0.16F));
         this.shown[var10] = 1.0F - (1.0F - var12) * (1.0F - var12) * (1.0F - var12);
         this.lift[var10] = var10 <= 1 ? 0 : Math.round(9.0F * this.page.u * (1.0F - this.shown[var10]));
      }

      this.shown[5] = 1.0F;
      this.lift[5] = 0;
      if (this.locked && !this.unlocking) {
         MapStore.tick();
      } else {
         this.map(var7);
      }

      this.hot = this.menuOpen() && !this.goals.isMouseOver(var2, var4) ? this.spotAt(var2, var4) : null;
      float var14 = 1.0F - (float)Math.exp(-var6 * 18.0F);
      float var15 = 1.0F - (float)Math.exp(-var6 * 10.0F);

      for (int var16 = 0; var16 < this.page.spotCount; var16++) {
         TabletHomePage.Spot var13 = this.page.spots[var16];
         var13.warm = var13.warm + ((var13 == this.hot ? 1 : 0) - var13.warm) * (var13 == this.hot ? var14 : var15);
      }

      if (this.menuOpen()) {
         this.goals.render(var1, var2, var4, var6);
      }
   }

   @Override
   public void renderSurfaceOverlay(TabletSurfaceView var1) {
      if (this.page.w != 0) {
         this.matrix
            .set(var1.glass())
            .translate(-7.825F, 10.45F, 0.35599998F)
            .scale(0.0195625F / this.builtX, -0.017992424F / this.builtY, 1.0F)
            .translate(this.shiftX, this.shiftY, 0.0F);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         if (!this.locked || this.unlock > 0.0F) {
            this.quads(this.page.flats, 0, 0.0F);
            this.picture();
            this.light();
            this.flag(this.shown[0], 0.0F);
            this.quads(this.page.inks, LETTERS.id, 0.0F);
            this.quads(this.page.overFlats, 0, 0.0F);
            this.quads(this.page.overInks, LETTERS.id, 0.0F);
            if (this.page.hintX1 > this.page.hintX0) {
               this.hint();
            }
         }

         if (this.locked) {
            this.lock();
         }

         if (this.menuOpen() && this.goals.shown()) {
            this.goals.renderSurfaceOverlay(var1);
         }
      }
   }

   private void picture() {
      float var1 = this.shown[1];
      MapSettings var2 = MapStore.settings();
      if (!(var1 <= 0.004F) && this.mapped && var2 != null && MapStore.state() == MapStore.State.READY) {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var1);
         double var3 = Math.max(this.map.minX, var2.minX());
         double var5 = Math.min(this.map.maxX, var2.maxX());
         double var7 = Math.max(this.map.minZ, var2.minZ());
         double var9 = Math.min(this.map.maxZ, var2.maxZ());
         if (var5 > var3 && var9 > var7) {
            float var11 = this.map.screenX(var3);
            float var12 = this.map.screenX(var5);
            float var13 = this.map.screenY(var7);
            float var14 = this.map.screenY(var9);
            MapStore.magnifyWithPixels(this.map.scale() * var2.width() / MapStore.imageWidth() >= 2.5);
            this.gfx
               .texture(
                  MapStore.texture(),
                  var11,
                  var13,
                  var12,
                  var14,
                  (float)((var3 - var2.minX()) / var2.width()),
                  (float)((var7 - var2.minZ()) / var2.height()),
                  (float)((var5 - var2.minX()) / var2.width()),
                  (float)((var9 - var2.minZ()) / var2.height()),
                  -1
               );
            if (MapFog.hides()) {
               MapFog.draw(this.gfx, var2, var3, var7, var5, var9, var11, var13, var12, var14);
            }
         }

         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         this.quads(this.map.ground, 0, 0.0F);
         if (this.map.look) {
            this.look(var1);
         }

         RenderSystem.setShaderTexture(0, MapIcons.SHEET);
         this.quads(this.map.icons, -1, 0.0F);
         this.quads(this.map.words, LETTERS.id, 0.0F);
      }
   }

   private void look(float var1) {
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var2 = Tesselator.getInstance().getBuilder();
      var2.begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
      var2.vertex(this.matrix, this.map.eyeX, this.map.eyeY, 0.0F).color(214, 236, 255, Math.round(112.0F * var1)).endVertex();

      for (int var3 = 0; var3 <= 14; var3++) {
         var2.vertex(this.matrix, this.map.rayX[var3], this.map.rayY[var3], 0.0F)
            .color(214, 236, 255, Math.round(112.0F * var1 * this.map.rayFade[var3]))
            .endVertex();
      }

      BufferUploader.drawWithShader(var2.end());
   }

   private void light() {
      BufferBuilder var1 = null;
      int var2 = Math.max(1, Math.round(this.page.u * 0.85F));

      for (int var3 = 0; var3 < this.page.spotCount; var3++) {
         TabletHomePage.Spot var4 = this.page.spots[var3];
         float var5 = var4.warm * this.shown[var4.block];
         boolean var6 = this.pressed && var4.act == this.pressAct && var4.arg == this.pressArg && var4 == this.hot;
         if (!(var5 < 0.01F)) {
            if (var1 == null) {
               RenderSystem.setShader(GameRenderer::getPositionColorShader);
               var1 = Tesselator.getInstance().getBuilder();
               var1.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            }

            switch (var4.look) {
               case 1:
                  this.rect(var1, var4.x0, var4.y0, var4.x1, var4.y1, 14469544, (var6 ? 0.12F : 0.07F) * var5);
                  break;
               case 2:
                  this.rect(var1, var4.x0, var4.y0, var4.x1, var4.y1, var6 ? 0 : 16777215, 0.28F * var5);
                  break;
               default:
                  if (var4.look != 4) {
                     this.rect(var1, var4.x0 + var2, var4.y0 + var2, var4.x1 - var2, var4.y1 - var2, 14469544, (var6 ? 0.16F : 0.09F) * var5);
                  }

                  int var7 = var4.look == 4 ? 2 * var2 : var2;
                  float var8 = var4.look == 0 ? 0.55F * var5 : 0.8F * var5;
                  this.rect(var1, var4.x0, var4.y0, var4.x1, var4.y0 + var7, 14469544, var8);
                  this.rect(var1, var4.x0, var4.y1 - var7, var4.x1, var4.y1, 14469544, var8);
                  this.rect(var1, var4.x0, var4.y0 + var7, var4.x0 + var7, var4.y1 - var7, 14469544, var8);
                  this.rect(var1, var4.x1 - var7, var4.y0 + var7, var4.x1, var4.y1 - var7, 14469544, var8);
            }
         }
      }

      if (var1 != null) {
         BufferUploader.drawWithShader(var1.end());
      }
   }

   private void rect(BufferBuilder var1, float var2, float var3, float var4, float var5, int var6, float var7) {
      int var8 = var6 >> 16 & 0xFF;
      int var9 = var6 >> 8 & 0xFF;
      int var10 = var6 & 0xFF;
      int var11 = Math.round(255.0F * var7);
      var1.vertex(this.matrix, var2, var5, 0.0F).color(var8, var9, var10, var11).endVertex();
      var1.vertex(this.matrix, var4, var5, 0.0F).color(var8, var9, var10, var11).endVertex();
      var1.vertex(this.matrix, var4, var3, 0.0F).color(var8, var9, var10, var11).endVertex();
      var1.vertex(this.matrix, var2, var3, 0.0F).color(var8, var9, var10, var11).endVertex();
   }

   private void hint() {
      float var1 = FLPVRecruitPathHud.pulse();
      float var2 = this.shown[6];
      float var3 = Math.round((1.0F + 2.0F * var1) * this.page.u);
      float var4 = this.page.hintX0 - var3;
      float var5 = this.page.hintY0 - var3;
      float var6 = this.page.hintX1 + var3;
      float var7 = this.page.hintY1 + var3;
      float var8 = Math.max(2, Math.round(2.4F * this.page.u));
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var9 = Tesselator.getInstance().getBuilder();
      var9.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      this.rect(var9, var4, var5, var6, var7, 15778379, (0.05F + 0.11F * var1) * var2);
      this.rect(var9, var4, var5, var6, var5 + var8, 15778379, var2);
      this.rect(var9, var4, var7 - var8, var6, var7, 15778379, var2);
      this.rect(var9, var4, var5 + var8, var4 + var8, var7 - var8, 15778379, var2);
      this.rect(var9, var6 - var8, var5 + var8, var6, var7 - var8, 15778379, var2);
      BufferUploader.drawWithShader(var9.end());
   }

   private void flag(float var1, float var2) {
      if (this.data.flag != 0 && !(this.page.flagY1 + var2 <= 0.0F)) {
         OrgTags.Tag var3 = this.data.flag >= 3 ? OrgTags.ownPmc() : null;
         ResourceLocation var4 = var3 == null ? this.sign : TabletSign.picture(var3);
         if (var4 != null) {
            float var5 = Math.max(0.0F, -(this.page.flagY0 + var2));
            float var6 = this.page.flagY1 - this.page.flagY0;
            this.gfx
               .texture(
                  var4,
                  this.page.flagX0,
                  this.page.flagY0 + var2 + var5,
                  this.page.flagX1,
                  this.page.flagY1 + var2,
                  0.0F,
                  var5 / var6,
                  1.0F,
                  1.0F,
                  MapGfx.alpha(-1, var1)
               );
         }
      }
   }

   private void lock() {
      float var1 = -(1.0F - (float)Math.pow(1.0F - this.unlock, 3.0)) * this.page.h;
      float var2 = Math.max(0.0F, var1);
      float var3 = this.page.h + var1;
      if (!(var3 <= 1.0F)) {
         float var4 = this.wallpaper.v() / 1080.0F;
         float var5 = (this.wallpaper.v() + this.wallpaper.height()) / 1080.0F;
         this.gfx
            .texture(
               WALLPAPER,
               0.0F,
               var2,
               this.page.w,
               var3,
               this.wallpaper.u() / 1920.0F,
               var4 + (var5 - var4) * (var2 - var1) / this.page.h,
               (this.wallpaper.u() + this.wallpaper.width()) / 1920.0F,
               var5,
               -5166
            );
         this.quads(this.page.lockFlats, 0, var1);
         this.flag(1.0F, var1);
         this.quads(this.page.lockInks, LETTERS.id, var1);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.62F + 0.38F * (float)Math.sin(System.currentTimeMillis() % 1000000L / 420.0));
         this.quads(this.page.lockHint, LETTERS.id, var1);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   private void quads(TabletHomePage.Quads var1, int var2, float var3) {
      if (var1.n != 0) {
         boolean var4 = var2 == 0;
         if (var2 > 0) {
            RenderSystem.setShaderTexture(0, var2);
         }

         RenderSystem.setShader(var4 ? GameRenderer::getPositionColorShader : GameRenderer::getPositionTexColorShader);
         BufferBuilder var5 = Tesselator.getInstance().getBuilder();
         var5.begin(Mode.QUADS, var4 ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.POSITION_TEX_COLOR);
         int var6 = 0;

         for (byte var7 = 0; var6 < var1.n; var7 += 4) {
            byte var8 = var1.block[var6];
            float var9 = this.shown[var8];
            float var10 = var1.at[var7];
            float var11 = var1.at[var7 + 1] + var3 + this.lift[var8];
            float var12 = var1.at[var7 + 2];
            float var13 = var1.at[var7 + 3] + var3 + this.lift[var8];
            if (!(var9 <= 0.004F) && !(var13 <= 0.0F)) {
               float var14 = var1.uv[var7 + 1];
               float var15 = var1.uv[var7 + 3];
               if (var11 < 0.0F) {
                  var14 -= (var15 - var14) * var11 / (var13 - var11);
                  var11 = 0.0F;
               }

               int var16 = var1.top[var6];
               int var17 = var1.low[var6];
               this.corner(var5, var4, var10, var13, var1.uv[var7], var15, var17, var9);
               this.corner(var5, var4, var12, var13, var1.uv[var7 + 2], var15, var17, var9);
               this.corner(var5, var4, var12, var11, var1.uv[var7 + 2], var14, var16, var9);
               this.corner(var5, var4, var10, var11, var1.uv[var7], var14, var16, var9);
            }

            var6++;
         }

         RenderedBuffer var18 = var5.endOrDiscardIfEmpty();
         if (var18 != null) {
            BufferUploader.drawWithShader(var18);
         }
      }
   }

   private void corner(BufferBuilder var1, boolean var2, float var3, float var4, float var5, float var6, int var7, float var8) {
      var1.vertex(this.matrix, var3, var4, 0.0F);
      if (!var2) {
         var1.uv(var5, var6);
      }

      var1.color(var7 >> 16 & 0xFF, var7 >> 8 & 0xFF, var7 & 0xFF, Math.round((var7 >>> 24) * var8)).endVertex();
   }

   static void vertex(BufferBuilder var0, TabletSurfaceView var1, float var2, float var3, float var4, float var5) {
      var0.vertex(var1.glass(), -7.825F + var2 * 15.65F / 800.0F, 10.45F - var3 * 9.5F / 528.0F, 0.35599998F)
         .uv(var4, var5)
         .color(1.0F, 1.0F, 1.0F, 1.0F)
         .endVertex();
   }

   private TabletHomePage.Spot spotAt(double var1, double var3) {
      float var5 = (float)var1 * this.builtX;
      float var6 = (float)var3 * this.builtY;

      for (int var7 = this.page.spotCount - 1; var7 >= 0; var7--) {
         if (this.page.spots[var7].holds(var5, var6)) {
            return this.page.spots[var7];
         }
      }

      return null;
   }

   private void act(TabletHomePage.Spot var1) {
      this.origin = this.middle(var1);

      try {
         switch (var1.act) {
            case 1:
               this.open(MenuSection.values()[(int)var1.arg]);
               break;
            case 2:
               MessengerApp.openThread(var1.arg);
               this.open(MenuSection.MESSENGER);
               break;
            case 3:
               this.goals.fill((int)var1.arg);
               break;
            case 4:
               this.goals.add();
               break;
            case 5:
               this.goals.remove((int)var1.arg);
         }
      } finally {
         this.origin = null;
      }
   }

   private void open(MenuSection var1) {
      this.selected = var1;
      this.sectionHandler.accept(var1);
   }

   public boolean isMouseOver(double var1, double var3) {
      return var1 >= 0.0 && var1 < 800.0 && var3 >= 0.0 && var3 < 528.0;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (!this.locked) {
         if (this.goals.isMouseOver(var1, var3)) {
            this.goalsDown = true;
            return this.goals.mouseClicked(var1, var3, var5);
         } else {
            TabletHomePage.Spot var6 = var5 == 0 ? this.spotAt(var1, var3) : null;
            if (var6 == null) {
               return false;
            } else {
               this.pressed = true;
               this.pressAct = var6.act;
               this.pressArg = var6.arg;
               return true;
            }
         }
      } else {
         if (var5 == 0 || var5 == 1) {
            this.unlock();
         }

         return true;
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      if (this.goalsDown) {
         this.goalsDown = false;
         this.goals.mouseReleased(var1, var3, var5);
         return true;
      } else if (var5 == 0 && this.pressed) {
         this.pressed = false;
         TabletHomePage.Spot var6 = this.spotAt(var1, var3);
         if (var6 != null && var6.act == this.pressAct && var6.arg == this.pressArg) {
            this.act(var6);
         }

         return true;
      } else {
         return false;
      }
   }

   @Override
   public void mouseCaptureCancelled(double var1, double var3, int var5) {
      if (this.goalsDown) {
         this.goalsDown = false;
         this.goals.mouseCaptureCancelled(var1, var3, var5);
      }

      if (var5 == 0) {
         this.pressed = false;
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (!this.locked && this.goals.capturesKeyboard()) {
         return this.goals.keyPressed(var1, var2, var3);
      } else if (!this.locked || var1 != 257 && var1 != 335 && var1 != 32 && var1 != 265) {
         return false;
      } else {
         this.unlock();
         return true;
      }
   }

   public boolean charTyped(char var1, int var2) {
      return !this.locked && this.goals.capturesKeyboard() && this.goals.charTyped(var1, var2);
   }

   @Override
   public boolean capturesKeyboard() {
      return !this.locked && this.goals.capturesKeyboard();
   }

   @Override
   public boolean handleBack() {
      return this.goals.back();
   }

   public void setFocused(boolean var1) {
      this.focused = var1;
   }

   public boolean isFocused() {
      return this.focused;
   }

   private static final class Letters implements TabletType.Sheet {
      private int id;

      @Override
      public void size(int var1) {
         if (this.id == 0) {
            this.id = TextureUtil.generateTextureId();
         }

         TextureUtil.prepareImage(this.id, var1, var1);
         NativeImage var2 = new NativeImage(var1, var1, true);

         try {
            RenderSystem.bindTexture(this.id);
            var2.upload(0, 0, 0, 0, 0, var1, var1, true, true, false, false);
         } catch (Throwable var6) {
            try {
               var2.close();
            } catch (Throwable var5) {
               var6.addSuppressed(var5);
            }

            throw var6;
         }

         var2.close();
      }

      @Override
      public void put(int var1, int var2, int var3, int var4, int[] var5) {
         NativeImage var6 = new NativeImage(var3, var4, false);

         try {
            for (int var7 = 0; var7 < var4; var7++) {
               for (int var8 = 0; var8 < var3; var8++) {
                  var6.setPixelRGBA(var8, var7, var5[var7 * var3 + var8]);
               }
            }

            RenderSystem.bindTexture(this.id);
            var6.upload(0, var1, var2, 0, 0, var3, var4, true, true, false, false);
         } catch (Throwable var10) {
            try {
               var6.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }

            throw var10;
         }

         var6.close();
      }
   }
}
