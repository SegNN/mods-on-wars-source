package com.flpv.inbound.client.screen;

import com.flpv.inbound.client.hud.ClientFlights;
import com.flpv.inbound.client.map.MapPlayers;
import com.flpv.inbound.client.map.MapTarget;
import com.flpv.inbound.client.map.PdaRelief;
import com.flpv.inbound.client.nuclear.NukeArming;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.PdaSurveyPackets;
import com.flpv.inbound.strike.Loadout;
import com.flpv.inbound.strike.TargetMode;
import com.flpv.inbound.strike.Waypoints;
import com.flpv.inbound.strike.WeaponType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class MwcRocketPda extends Screen {
   private static final int BACK = -16182759;
   private static final int PANEL = -15720407;
   private static final int BORDER = -14071984;
   private static final int TEXT = -1772817;
   private static final int MUTED = -6703431;
   private static final int MINT = -9118528;
   private static final int AMBER = -14463;
   private static int nextSession;
   private final int session;
   private final RemoteScreen orders;
   private final PdaRelief relief;
   private final List<MwcRocketPda.Action> actions;
   private final long opened;
   private double x;
   private double z;
   private double altitude;
   private double yaw;
   private double tilt;
   private int zoom;
   private int ticks;
   private int mapRight;
   private int mapBottom;
   private boolean rebuild;
   private boolean dragged;
   private MwcRocketPda.ChargeSlider charge;
   private boolean coordsDirty;
   private EditBox targetX;
   private EditBox targetY;
   private EditBox targetZ;
   private Vec3 preciseTarget;
   private UUID aircraft;
   private Component notice;

   public static void open() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null && var0.level != null) {
         var0.setScreen(new MwcRocketPda(var0.player.position()));
      }
   }

   private MwcRocketPda(Vec3 var1) {
      super(Component.translatable("inbound.pda.title"));
      this.session = ++nextSession;
      this.orders = new RemoteScreen();
      this.relief = new PdaRelief();
      this.actions = new ArrayList<>();
      this.opened = System.nanoTime();
      this.yaw = Math.PI / 6;
      this.tilt = 0.64;
      this.zoom = 0;
      this.rebuild = true;
      this.notice = Component.empty();
      this.x = var1.x;
      this.z = var1.z;
      this.altitude = var1.y;
   }

   protected void init() {
      this.charge = null;
      this.mapRight = this.width - Mth.clamp(this.width * 2 / 5, 108, 194) - 8;
      this.mapBottom = this.height - 60;
      int var1 = Math.max(27, Math.min(66, (this.mapRight - 58) / 3));
      String var2 = this.targetX == null ? "" : this.targetX.getValue();
      String var3 = this.targetY == null ? "" : this.targetY.getValue();
      String var4 = this.targetZ == null ? "" : this.targetZ.getValue();
      this.targetX = this.field("X", 9, var1, var2);
      this.targetY = this.field("Y", 13 + var1, var1, var3);
      this.targetZ = this.field("Z", 17 + 2 * var1, var1, var4);
      this.rebuild = true;
   }

   private EditBox field(String var1, int var2, int var3, String var4) {
      EditBox var5 = new EditBox(this.font, var2, this.height - 42, var3, 16, Component.literal(var1));
      var5.setHint(Component.literal(var1));
      var5.setMaxLength(10);
      var5.setFilter(var0 -> var0.matches("-?[0-9]*"));
      var5.setValue(var4);
      var5.setResponder(var1x -> this.coordsDirty = true);
      return (EditBox)this.addWidget(var5);
   }

   public void acceptTerrain(PdaSurveyPackets.Tiles var1) {
      if (var1.session() == this.session) {
         this.relief.accept(var1);
         this.rebuild = true;
      }
   }

   public void tick() {
      if (this.minecraft != null && this.minecraft.player != null && this.minecraft.level != null) {
         if (this.ticks % 12 == 0) {
            InboundNetwork.sendToServer(new PdaSurveyPackets.Request(this.session, Mth.floor(this.x) >> 4, Mth.floor(this.z) >> 4));
            if (this.orders.loadout().mode() == TargetMode.PLAYER) {
               MapPlayers.request();
            }
         }

         if (++this.ticks % 12 == 0) {
            this.rebuild = true;
         }
      }
   }

   private double step() {
      return 2 << this.zoom;
   }

   private float scale() {
      return (float)(Math.max(20.0, Math.min((double)(this.mapRight - 16), (this.mapBottom - 38) * 1.45)) / (this.step() * 18.0));
   }

   private void buildMap() {
      this.altitude = this.relief.height(this.x, this.z, this.altitude);
      this.relief
         .rebuild(
            this.minecraft.level,
            new PdaRelief.View(
               this.x, this.z, this.altitude, this.yaw, this.tilt, this.step(), (this.mapRight + 8) / 2, (36 + this.mapBottom) / 2, this.scale()
            )
         );
      this.rebuild = false;
   }

   public float approach() {
      float var1 = Mth.clamp((float)(System.nanoTime() - this.opened) / 2.85E8F, 0.0F, 1.0F);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      if (this.minecraft != null && this.minecraft.level != null && this.minecraft.player != null && !(this.approach() < 1.0F)) {
         this.actions.clear();
         if (this.charge != null) {
            this.charge.visible = false;
         }

         if (this.rebuild) {
            this.buildMap();
         }

         var1.fill(0, 0, this.width, this.height, -16182759);
         var1.fillGradient(0, 0, this.width, 29, -14533820, -15720407);
         var1.fill(0, 28, this.width, 29, -14071984);
         var1.fill(9, 9, 13, 19, -9118528);
         var1.drawString(this.font, this.title, 19, 10, -1772817);
         MutableComponent var5 = Component.translatable("inbound.pda.live");
         var1.drawString(this.font, var5, this.width - this.font.width(var5) - 10, 10, -9118528);
         this.map(var1, var4);
         this.controls(var1, var2, var3);
         this.coordinateBar(var1, var2, var3, var4);
         var1.fill(0, this.height - 28, this.width, this.height, -15720407);
         var1.fill(0, this.height - 28, this.width, this.height - 27, -14071984);
         var1.drawString(
            this.font,
            (Component)(this.notice.getString().isEmpty() ? Component.translatable("inbound.pda.gestures") : this.notice),
            9,
            this.height - 17,
            -6703431
         );
      }
   }

   private void coordinateBar(GuiGraphics var1, int var2, int var3, float var4) {
      var1.fill(8, this.height - 58, this.width - 8, this.height - 24, -15720407);
      var1.hLine(8, this.width - 9, this.height - 58, -14071984);
      var1.drawString(this.font, Component.translatable("inbound.pda.coordinates"), 9, this.height - 54, -9118528);

      for (EditBox var6 : List.of(this.targetX, this.targetY, this.targetZ)) {
         var6.render(var1, var2, var3, var4);
      }

      int var9 = this.targetZ.getX() + this.targetZ.getWidth() + 4;
      this.button(
         var1,
         var2,
         var3,
         var9,
         this.height - 42,
         Math.max(32, this.mapRight - var9),
         16,
         Component.translatable("inbound.pda.apply_coords"),
         false,
         this::applyCoordinates
      );
      int var10 = this.mapRight + 7;
      int var7 = this.width - var10 - 8;
      int var8 = (var7 - 4) / 2;
      this.button(
         var1,
         var2,
         var3,
         var10,
         this.height - 45,
         var8,
         19,
         Component.translatable(this.orders.linked() > 0 ? "inbound.pda.assign" : "inbound.pda.fire"),
         true,
         this::launch
      );
      this.button(
         var1,
         var2,
         var3,
         var10 + var8 + 4,
         this.height - 45,
         var8,
         19,
         Component.translatable("inbound.pda.abort"),
         false,
         () -> InboundNetwork.sendToServer(new C2S.Clear())
      );
   }

   private boolean applyCoordinates() {
      try {
         int var1 = Integer.parseInt(this.targetX.getValue());
         int var2 = Integer.parseInt(this.targetZ.getValue());
         Integer var3 = this.targetY.getValue().isBlank() ? null : Integer.parseInt(this.targetY.getValue());
         ClientLevel var4 = this.minecraft.level;
         if (var4.getWorldBorder().isWithinBounds(var1 + 0.5, var2 + 0.5) && (var3 == null || var3 >= var4.getMinBuildHeight() && var3 < var4.getMaxBuildHeight())) {
            this.x = var1 + 0.5;
            this.z = var2 + 0.5;
            this.preciseTarget = var3 == null ? null : new Vec3(this.x, var3.intValue() + 0.5, this.z);
            MapTarget.set(var4, new MapTarget.Place(this.x, this.z));
            this.orders.aimAtPlace();
            InboundNetwork.sendToServer(new C2S.Pick(this.x, this.z));
            this.notice = Component.literal("X " + var1 + "   Y " + (var3 == null ? "—" : var3) + "   Z " + var2);
            this.coordsDirty = false;
            this.rebuild = true;
            return true;
         } else {
            throw new NumberFormatException();
         }
      } catch (NumberFormatException var5) {
         this.notice = Component.translatable("inbound.pda.invalid_coords");
         return false;
      }
   }

   private void map(GuiGraphics var1, float var2) {
      var1.fillGradient(8, 36, this.mapRight, this.mapBottom, -14993340, -16050913);
      var1.enableScissor(8, 36, this.mapRight, this.mapBottom);

      for (byte var3 = 8; var3 < this.mapRight; var3 += 16) {
         var1.fill(var3, 36, var3 + 1, this.mapBottom, -15586506);
      }

      for (byte var7 = 36; var7 < this.mapBottom; var7 += 16) {
         var1.fill(8, var7, this.mapRight, var7 + 1, -15586506);
      }

      this.relief.draw(var1);
      Vec3 var8 = this.minecraft.player.position();
      this.mark(var1, var8.x, var8.y, var8.z, -9118528, Component.translatable("inbound.map.you"));

      for (ClientFlights.Tracked var5 : ClientFlights.all()) {
         if (var5.phase() != FlightPhase.READY) {
            Vec3 var6 = var5.position(var2);
            this.mark(var1, var6.x, var6.y, var6.z, -14463, Component.translatable("inbound.hud.number", new Object[]{var5.number}));
         }
      }

      this.drawRoute(var1);
      MapTarget.get(this.minecraft.level)
         .ifPresent(
            var2x -> {
               if (this.preciseTarget != null && this.preciseTarget.x == var2x.x() && this.preciseTarget.z == var2x.z()) {
                  this.mark(
                     var1,
                     this.preciseTarget.x,
                     this.preciseTarget.y,
                     this.preciseTarget.z,
                     -14463,
                     Component.translatable("inbound.pda.target")
                  );
               } else {
                  this.groundMark(var1, var2x, -14463, Component.translatable("inbound.pda.target"));
               }
            }
         );
      MapTarget.launch(this.minecraft.level).ifPresent(var2x -> this.groundMark(var1, var2x, -9118528, Component.translatable("inbound.pda.launch_site")));
      int var9 = 1;

      for (MapTarget.Place var11 : MapTarget.route(this.minecraft.level)) {
         this.groundMark(var1, var11, -6310145, Component.literal("W" + var9++));
      }

      var1.disableScissor();
      var1.renderOutline(8, 36, this.mapRight - 8, this.mapBottom - 36, -14071984);
      var1.fill(13, 40, Math.min(this.mapRight - 5, 143), 55, -401596375);
      var1.drawString(
         this.font, Component.translatable("inbound.pda.stream", new Object[]{this.relief.columns() * 100 / this.relief.capacity()}), 17, 43, -9118528
      );
      var1.drawString(this.font, Mth.floor(this.x) + " / " + Mth.floor(this.z), 14, this.mapBottom - 11, -1772817);
   }

   private void drawRoute(GuiGraphics var1) {
      List<MapTarget.Place> var2 = MapTarget.route(this.minecraft.level);
      if (!var2.isEmpty() && this.orders.loadout().weapon().spec().route().waypoints()) {
         Vec3 var3 = this.orders.launchFrom().orElse(this.minecraft.player.position());
         int[] var4 = this.relief.marker(var3.x, this.relief.height(var3.x, var3.z, this.altitude), var3.z);
         ArrayList<MapTarget.Place> var5 = new ArrayList<>(var2);
         MapTarget.get(this.minecraft.level).ifPresent(var5::add);

         for (MapTarget.Place var7 : var5) {
            int[] var8 = this.relief.marker(var7.x(), this.relief.height(var7.x(), var7.z(), this.altitude), var7.z());
            int var9 = var8[0] - var4[0];
            int var10 = var8[1] - var4[1];
            PoseStack var11 = var1.pose();
            var11.pushPose();
            var11.translate(var4[0], var4[1], 0.0F);
            var11.mulPose(Axis.ZP.rotation((float)Math.atan2(var10, var9)));
            var1.fill(0, 0, Math.min(1500, (int)Math.hypot(var9, var10)), 1, -7230771);
            var11.popPose();
            var4 = var8;
         }
      }
   }

   private void groundMark(GuiGraphics var1, MapTarget.Place var2, int var3, Component var4) {
      this.mark(var1, var2.x(), this.relief.height(var2.x(), var2.z(), this.altitude), var2.z(), var3, var4);
   }

   private void mark(GuiGraphics var1, double var2, double var4, double var6, int var8, Component var9) {
      int[] var10 = this.relief.marker(var2, var4, var6);
      var1.fill(var10[0] - 3, var10[1] - 3, var10[0] + 4, var10[1] + 4, -16182759);
      var1.fill(var10[0] - 2, var10[1] - 2, var10[0] + 3, var10[1] + 3, var8);
      var1.drawString(this.font, var9, var10[0] + 6, var10[1] - 4, var8);
   }

   private void controls(GuiGraphics var1, int var2, int var3) {
      int var4 = this.mapRight + 7;
      int var5 = this.width - var4 - 8;
      int var6 = Mth.clamp((this.mapBottom - 43) / 8, 9, 22);
      int var7 = 34;
      var1.fill(var4 - 2, 35, this.width - 6, this.mapBottom + 1, -15720407);
      var1.drawString(this.font, Component.translatable("inbound.pda.inventory"), var4 + 3, var7 + 2, -9118528);
      var7 += 11;
      Loadout var8 = this.orders.loadout();
      List var9 = WeaponType.menu();
      int var10 = (var5 - 3) / 2;
      if (this.height < 205) {
         this.button(
            var1,
            var2,
            var3,
            var4,
            var7,
            var5,
            var6 - 2,
            var8.displayName().copy().append("  ›"),
            true,
            () -> this.save(var8.withWeapon((WeaponType)var9.get((var9.indexOf(var8.weapon()) + 1) % var9.size())))
         );
         var7 += var6;
      } else {
         for (int var11 = 0; var11 < var9.size(); var11++) {
            WeaponType var12 = (WeaponType)var9.get(var11);
            Object var13 = var12 == WeaponType.NUKE && var8.nuke().highExplosiveTier() > 0
               ? Component.translatable("inbound.pda.he_missile")
               : var12.displayName();
            this.button(
               var1,
               var2,
               var3,
               var4 + var11 % 2 * (var10 + 3),
               var7 + var11 / 2 * var6,
               var10,
               var6 - 2,
               (Component)var13,
               var8.weapon() == var12,
               () -> this.save(this.orders.loadout().withWeapon(var12))
            );
         }
      }

      if (this.height >= 205) {
         var7 += (var9.size() + 1) / 2 * var6;
      }

      this.button(var1, var2, var3, var4, var7, var5, var6 - 2, var8.mode().displayName(), true, this::nextTargetMode);
      var7 += var6;
      if (var8.mode() == TargetMode.PLAYER || var8.mode() == TargetMode.AIRCRAFT) {
         String var18 = var8.mode() == TargetMode.PLAYER ? var8.player() : (this.aircraft == null ? "" : this.aircraft.toString().substring(0, 8));
         this.button(
            var1,
            var2,
            var3,
            var4,
            var7,
            var5,
            var6 - 2,
            var18.isEmpty() ? Component.translatable("inbound.pda.choose") : Component.literal(var18),
            false,
            this::nextContact
         );
         var7 += var6;
      }

      if (var8.weapon() == WeaponType.NUKE) {
         this.button(
            var1,
            var2,
            var3,
            var4,
            var7,
            var10,
            var6 - 2,
            Component.translatable("inbound.pda.nuclear_short"),
            !var8.heavyConventional(),
            () -> this.save(var8.withNuke(var8.nuke().withHighExplosiveTier(0)))
         );
         this.button(var1, var2, var3, var4 + var10 + 3, var7, var10, var6 - 2, Component.translatable("inbound.pda.he_short"), var8.heavyConventional(), () -> {
            if (!var8.heavyConventional()) {
               this.save(var8.withNuke(var8.nuke().withHighExplosiveTier(1)));
            }
         });
         var7 += var6;
      } else if (Loadout.carriesNuke(var8.weapon())) {
         MutableComponent var19 = Component.translatable(var8.nuke().onCarrier() ? "inbound.remote.warhead.nuclear" : "inbound.remote.warhead.conventional");
         this.button(var1, var2, var3, var4, var7, var5, var6 - 2, var19, false, () -> this.changePayload(this.orders.loadout()));
         var7 += var6;
      }

      if (var8.weapon() == WeaponType.NUKE && var8.nuke().highExplosiveTier() > 0) {
         this.chargeSlider(var1, var2, var3, var4, var7, var5, var6 - 2, var8);
         var7 += var6;
      } else if (var8.nuclear()) {
         this.chargeSlider(var1, var2, var3, var4, var7, var5, var6 - 2, var8);
         if (var8.weapon().spec().warhead().chooseBurst()) {
            var7 += var6;
            this.button(
               var1,
               var2,
               var3,
               var4,
               var7,
               var5,
               var6 - 2,
               Component.translatable(var8.nuke().airBurst() ? "inbound.remote.burst.air" : "inbound.remote.burst.ground"),
               false,
               () -> this.save(var8.withNuke(var8.nuke().withAirBurst(!var8.nuke().airBurst())))
            );
         }

         var7 += var6;
      } else {
         this.counter(
            var1,
            var2,
            var3,
            var4,
            var7,
            var5,
            var6 - 2,
            Component.translatable("inbound.pda.rounds", new Object[]{var8.count()}),
            var2x -> this.save(var8.withCount(var8.count() + var2x * (hasShiftDown() ? 5 : 1)))
         );
         var7 += var6;
         this.counter(
            var1,
            var2,
            var3,
            var4,
            var7,
            var5,
            var6 - 2,
            Component.translatable("inbound.pda.spread", new Object[]{var8.spread()}),
            var2x -> this.save(var8.withSpread(var8.spread() + var2x * (hasShiftDown() ? 10 : 1)))
         );
         var7 += var6;
      }

      if (supportsClearance(var8.weapon())) {
         int var20 = var8.nuke().flightClearance();
         this.counter(
            var1,
            var2,
            var3,
            var4,
            var7,
            var5,
            Math.max(8, var6 - 1),
            var20 == 0 ? Component.translatable("inbound.pda.height_auto") : Component.translatable("inbound.pda.height", new Object[]{var20}),
            var3x -> this.save(var8.withNuke(var8.nuke().withFlightClearance(var20 + var3x * 20)))
         );
      }
   }

   private static boolean supportsClearance(WeaponType var0) {
      return var0 == WeaponType.MISSILE || var0 == WeaponType.DRONE || var0 == WeaponType.LOITER;
   }

   private void counter(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, Component var8, IntConsumer var9) {
      this.button(var1, var2, var3, var4, var5, 13, var7, Component.literal("−"), false, () -> var9.accept(-1));
      this.button(var1, var2, var3, var4 + var6 - 13, var5, 13, var7, Component.literal("+"), false, () -> var9.accept(1));
      var1.drawCenteredString(this.font, this.font.plainSubstrByWidth(var8.getString(), var6 - 31), var4 + var6 / 2, var5 + (var7 - 8) / 2, -1772817);
   }

   private void chargeSlider(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, Loadout var8) {
      boolean var9 = var8.heavyConventional();
      if (this.charge == null || this.charge.he != var9) {
         if (this.charge != null) {
            this.removeWidget(this.charge);
         }

         this.charge = (MwcRocketPda.ChargeSlider)this.addWidget(new MwcRocketPda.ChargeSlider(var4, var5, var6, Math.max(10, var7), var9));
      }

      this.charge.setX(var4);
      this.charge.setY(var5);
      this.charge.visible = true;
      this.charge.render(var1, var2, var3, 0.0F);
   }

   private void button(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, Component var8, boolean var9, Runnable var10) {
      MwcRocketPda.Action var11 = new MwcRocketPda.Action(var4, var5, var6, var7, var10);
      this.actions.add(var11);
      boolean var12 = var11.contains(var2, var3);
      var1.fill(var4, var5, var4 + var6, var5 + var7, var9 ? -14397372 : (var12 ? -14006963 : -15126727));
      var1.renderOutline(var4, var5, var6, var7, var9 ? -9118528 : -14071984);
      var1.drawCenteredString(this.font, this.font.plainSubstrByWidth(var8.getString(), var6 - 6), var4 + var6 / 2, var5 + (var7 - 8) / 2, -1772817);
   }

   private void save(Loadout var1) {
      this.orders.commit(var1);
   }

   public void onClose() {
      this.save(this.orders.loadout());
      super.onClose();
   }

   private void nextTargetMode() {
      TargetMode[] var1 = TargetMode.values();
      Loadout var2 = this.orders.loadout();
      this.save(var2.withMode(var1[(var2.mode().ordinal() + 1) % var1.length]));
      if (this.orders.loadout().mode() == TargetMode.PLAYER) {
         MapPlayers.request();
      }
   }

   private void nextContact() {
      Loadout var1 = this.orders.loadout();
      if (var1.mode() == TargetMode.PLAYER) {
         List var2 = MapPlayers.targets(this.minecraft.level);
         if (!var2.isEmpty()) {
            this.save(var1.withPlayer((String)var2.get((var2.indexOf(var1.player()) + 1) % var2.size())));
         }
      } else {
         List var3 = SubLevels.near(this.minecraft.level, this.minecraft.player.position(), 600.0)
            .stream()
            .map(var0 -> var0.getUniqueId())
            .sorted()
            .toList();
         if (!var3.isEmpty()) {
            this.aircraft = (UUID)var3.get((var3.indexOf(this.aircraft) + 1) % var3.size());
         }
      }
   }

   private void changePayload(Loadout var1) {
      Loadout.Nuke var2 = var1.nuke();
      this.save(var1.withNuke(var2.withOnCarrier(!var2.onCarrier())));
   }

   private void launch() {
      if (!this.coordsDirty || this.applyCoordinates()) {
         Loadout var1 = this.orders.loadout();
         LocalPlayer var2 = this.minecraft.player;
         ClientLevel var3 = this.minecraft.level;
         if (var3 != null && var2 != null) {
            Optional<Vec3> var4 = var1.mode() == TargetMode.MAP ? this.orders.launchFrom() : Optional.empty();
            Waypoints var5 = var1.mode() == TargetMode.MAP && var1.weapon().spec().route().waypoints() ? MapTarget.waypoints(var3) : Waypoints.NONE;
            Optional<C2S.AimHint> var6 = this.orders.lookPoint();
            if (var1.mode() == TargetMode.MAP) {
               Optional<MapTarget.Place> var7 = MapTarget.get(var3);
               if (var7.isEmpty()) {
                  this.notice = Component.translatable("inbound.pda.pick_target");
                  return;
               }

               MapTarget.Place var8 = (MapTarget.Place)var7.get();
               if (!var5.isEmpty() && !var5.within(var1.weapon(), var4.orElse(var2.position()), new Vec3(var8.x(), 0.0, var8.z()))) {
                  this.notice = Component.translatable("inbound.pda.bad_route");
                  return;
               }

               var6 = this.preciseTarget != null && this.preciseTarget.x == var8.x() && this.preciseTarget.z == var8.z()
                  ? Optional.of(new C2S.AimHint(4, this.preciseTarget, 0, Vec3.ZERO))
                  : Optional.of(C2S.AimHint.ground(var8.x(), var8.z(), OptionalInt.of(Mth.floor(this.relief.height(var8.x(), var8.z(), this.altitude)))));
            }

            if ((var1.mode() != TargetMode.PLAYER || !var1.player().isEmpty()) && (var1.mode() != TargetMode.AIRCRAFT || this.aircraft != null)) {
               C2S.Fire var9 = new C2S.Fire(var1, var6, Optional.ofNullable(var1.mode() == TargetMode.AIRCRAFT ? this.aircraft : null), var5, var4);
               if (var1.nuclear() && !var1.heavyConventional()) {
                  this.minecraft.setScreen((Screen)null);
                  NukeArming.toggle(() -> InboundNetwork.sendToServer(var9));
               } else {
                  InboundNetwork.sendToServer(var9);
                  this.notice = Component.translatable("inbound.pda.sent");
               }
            } else {
               this.notice = Component.translatable("inbound.pda.choose");
            }
         }
      }
   }

   private boolean onMap(double var1, double var3) {
      return var1 >= 8.0 && var1 < this.mapRight && var3 >= 36.0 && var3 < this.mapBottom;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      this.dragged = false;
      if (super.mouseClicked(var1, var3, var5)) {
         return true;
      } else {
         this.setFocused((GuiEventListener)null);
         if (var5 == 0) {
            for (MwcRocketPda.Action var7 : this.actions) {
               if (var7.contains(var1, var3)) {
                  var7.run.run();
                  return true;
               }
            }
         }

         return this.onMap(var1, var3) || super.mouseClicked(var1, var3, var5);
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      if (this.getFocused() == this.charge && this.charge != null && var5 == 0) {
         return super.mouseReleased(var1, var3, var5);
      } else if (this.dragged || !this.onMap(var1, var3)) {
         return false;
      } else if (var5 == 1) {
         List var8 = MapTarget.route(this.minecraft.level);
         if (!var8.isEmpty()) {
            MapTarget.remove(this.minecraft.level, var8.size() - 1);
         }

         return true;
      } else if (var5 != 0) {
         return false;
      } else {
         PdaRelief.Point var6 = this.relief.pick(var1, var3);
         if (var6 == null) {
            return false;
         } else {
            MapTarget.Place var7 = new MapTarget.Place(var6.x(), var6.z());
            if (hasControlDown() && MapScreen.mayPickLaunchSite()) {
               MapTarget.setLaunch(this.minecraft.level, var7);
            } else if (hasShiftDown() && this.orders.loadout().weapon().spec().route().waypoints()) {
               MapTarget.add(this.minecraft.level, var7);
            } else {
               MapTarget.set(this.minecraft.level, var7);
               this.preciseTarget = null;
               this.targetX.setValue(Integer.toString(Mth.floor(var6.x())));
               this.targetY.setValue("");
               this.targetZ.setValue(Integer.toString(Mth.floor(var6.z())));
               this.coordsDirty = false;
               this.orders.aimAtPlace();
               InboundNetwork.sendToServer(new C2S.Pick(var6.x(), var6.z()));
               this.notice = Component.literal("X " + Mth.floor(var6.x()) + "   Y " + Mth.floor(var6.y()) + "   Z " + Mth.floor(var6.z()));
            }

            return true;
         }
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (!(this.getFocused() instanceof EditBox) && (this.getFocused() != this.charge || this.charge == null)) {
         if (!this.onMap(var1, var3)) {
            return false;
         } else {
            this.dragged = true;
            if (var5 == 1) {
               this.yaw += var6 * 0.012;
               this.tilt = Mth.clamp(this.tilt + var8 * 0.008, 0.31, 1.31);
            } else if (var5 == 0) {
               double var10 = var8 / (this.scale() * Math.sin(this.tilt));
               double var12 = var6 / this.scale();
               this.x = this.x - (var12 * Math.cos(this.yaw) + var10 * Math.sin(this.yaw));
               this.z = this.z - (-var12 * Math.sin(this.yaw) + var10 * Math.cos(this.yaw));
               double var14 = 24000.0;
               this.x = Mth.clamp(this.x, this.minecraft.player.getX() - var14, this.minecraft.player.getX() + var14);
               this.z = Mth.clamp(this.z, this.minecraft.player.getZ() - var14, this.minecraft.player.getZ() + var14);
            }

            this.rebuild = true;
            return true;
         }
      } else {
         return super.mouseDragged(var1, var3, var5, var6, var8);
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (!this.onMap(var1, var3)) {
         return false;
      } else {
         this.zoom = Mth.clamp(this.zoom - (int)Math.signum(var5), 0, 4);
         this.rebuild = true;
         return true;
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (!(this.getFocused() instanceof EditBox)) {
         if (var1 == 268 && this.minecraft.player != null) {
            this.x = this.minecraft.player.getX();
            this.z = this.minecraft.player.getZ();
            this.altitude = this.minecraft.player.getY();
            this.rebuild = true;
            return true;
         } else {
            return super.keyPressed(var1, var2, var3);
         }
      } else {
         return var1 != 257 && var1 != 335 ? super.keyPressed(var1, var2, var3) : this.applyCoordinates();
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Action(int x, int y, int w, int h, Runnable run) {
      boolean contains(double var1, double var3) {
         return var1 >= this.x && var1 < this.x + this.w && var3 >= this.y && var3 < this.y + this.h;
      }
   }

   private final class ChargeSlider extends AbstractSliderButton {
      private final boolean he;

      ChargeSlider(int var2, int var3, int var4, int var5, boolean var6) {
         super(
            var2,
            var3,
            var4,
            var5,
            Component.empty(),
            var6
               ? (MwcRocketPda.this.orders.loadout().nuke().highExplosiveKg() - 1000) / 9000.0
               : (MwcRocketPda.this.orders.loadout().nuke().yieldKt() - 1) / 24.0
         );
         this.he = var6;
         this.updateMessage();
      }

      private int selected() {
         return this.he ? 1000 + (int)Math.round(this.value * 9000.0 / 250.0) * 250 : 1 + (int)Math.round(this.value * 24.0);
      }

      public void updateMessage() {
         this.setMessage(this.he ? Component.translatable("inbound.pda.tnt", new Object[]{this.selected()}) : Component.literal(this.selected() + " kt"));
      }

      public void applyValue() {
         Loadout var1 = MwcRocketPda.this.orders.loadout();
         MwcRocketPda.this.orders.preview(var1.withNuke(this.he ? var1.nuke().withHighExplosiveKg(this.selected()) : var1.nuke().withYield(this.selected())));
      }

      public void onRelease(double var1, double var3) {
         super.onRelease(var1, var3);
         MwcRocketPda.this.save(MwcRocketPda.this.orders.loadout());
      }

      public boolean keyPressed(int var1, int var2, int var3) {
         boolean var4 = super.keyPressed(var1, var2, var3);
         if (var4) {
            MwcRocketPda.this.save(MwcRocketPda.this.orders.loadout());
         }

         return var4;
      }

      public void renderWidget(GuiGraphics var1, int var2, int var3, float var4) {
         var1.fill(
            this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, this.isHoveredOrFocused() ? -14071726 : -15720407
         );
         int var5 = this.getX() + 4 + (int)Math.round(this.value * (this.width - 8));
         var1.fill(
            this.getX() + 4, this.getY() + this.height - 3, this.getX() + this.width - 4, this.getY() + this.height - 1, -14071984
         );
         var1.fill(this.getX() + 4, this.getY() + this.height - 3, var5, this.getY() + this.height - 1, -9118528);
         var1.fill(var5 - 2, this.getY() + this.height - 4, var5 + 2, this.getY() + this.height, -9118528);
         var1.drawCenteredString(
            MwcRocketPda.this.font,
            MwcRocketPda.this.font.plainSubstrByWidth(this.getMessage().getString(), this.width - 8),
            this.getX() + this.width / 2,
            this.getY() + (this.height - 10) / 2,
            -1772817
         );
      }
   }
}
