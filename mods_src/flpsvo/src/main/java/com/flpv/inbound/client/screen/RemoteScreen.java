package com.flpv.inbound.client.screen;

import com.flpv.inbound.client.map.MapPlayers;
import com.flpv.inbound.client.map.MapTarget;
import com.flpv.inbound.client.map.TerrainTiles;
import com.flpv.inbound.client.nuclear.NukeArming;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.item.DesignatorItem;
import com.flpv.inbound.launcher.LauncherLinks;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.nuclear.model.Yield;
import com.flpv.inbound.registry.ModDataComponents;
import com.flpv.inbound.strike.Loadout;
import com.flpv.inbound.strike.TargetMode;
import com.flpv.inbound.strike.Waypoints;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.target.TargetPicker;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class RemoteScreen extends Screen {
   private static final int W = 320;
   private static final int LINE = 9;
   private static final int BASE_H = 204;
   private static final int HINT_LINES = 2;
   private static final int PAGE = 8;
   private static Loadout detached = Loadout.DEFAULT;
   @Nullable
   private final InteractionHand hand;
   private Loadout loadout;
   @Nullable
   private UUID aircraft;
   private int page;
   private final List<RemoteScreen.Choice> choices = new ArrayList<>();
   private int descLines = 1;
   private int h = 231;
   private static final int PLAYERS_PERIOD = 10;
   private int ticks;
   private List<String> shownPlayers = List.of();

   public RemoteScreen() {
      super(Component.translatable("inbound.remote.title"));
      LocalPlayer var1 = Minecraft.getInstance().player;
      InteractionHand var2 = null;
      if (var1 != null) {
         for (InteractionHand var6 : InteractionHand.values()) {
            if (var1.getItemInHand(var6).getItem() instanceof DesignatorItem) {
               var2 = var6;
               break;
            }
         }
      }

      this.hand = var2;
      this.loadout = var2 != null && var1 != null ? DesignatorItem.loadout(var1.getItemInHand(var2)) : detached;
   }

   public void init() {
      List<WeaponType> var1 = WeaponType.menu();
      this.descLines = Math.max(1, var1.stream().mapToInt(var1x -> this.font.split(var1x.description(), 312).size()).max().orElse(1));
      this.h = 204 + (this.descLines + 2) * 9;
      int var2 = (this.width - 320) / 2;
      int var3 = (this.height - this.h) / 2;
      int var4 = var3 + 22;
      ArrayList<RemoteScreen.Cell> var5 = new ArrayList<>();

      for (WeaponType var7 : var1) {
         var5.add(
            new RemoteScreen.Cell(
               Button.builder(label(var7.displayName(), this.loadout.weapon() == var7), var2x -> this.set(this.loadout.withWeapon(var7)))
                  .bounds(0, var4, 0, 20)
                  .tooltip(Tooltip.create(var7.description()))
                  .build()
            )
         );
      }

      this.row(var5, var2);
      var4 += 22 + this.descLines * 9 + 3;
      short var18 = 154;
      Loadout.Nuke var19 = this.loadout.nuke();
      if (this.loadout.weapon() == WeaponType.NUKE && var19.highExplosiveTier() > 0) {
         this.addRenderableWidget(this.icbmMode(var19, var2 + 4, var4, 312));
      } else if (this.loadout.nuclear()) {
         WeaponSpec.Warhead var8 = this.loadout.weapon().spec().warhead();
         ArrayList var9 = new ArrayList();
         if (!var8.always()) {
            var9.add(new RemoteScreen.Cell(this.warheadButton(var19, 0, var4, 0)));
         }

         if (this.loadout.weapon() == WeaponType.NUKE) {
            var9.add(new RemoteScreen.Cell(this.icbmMode(var19, 0, var4, 0)));
         }

         ArrayList var10 = new ArrayList();

         for (int var11 = 1; var11 <= 25; var11++) {
            var10.add(yieldLabel(var11));
         }

         var9.add(
            new RemoteScreen.Cell(
               new RemoteScreen.IntSlider(
                  0,
                  var4,
                  0,
                  20,
                  RemoteScreen::yieldLabel,
                  1,
                  25,
                  var19.yieldKt(),
                  var1x -> this.commit(this.loadout.withNuke(this.loadout.nuke().withYield(var1x)))
               ),
               var10
            )
         );
         if (var8.chooseBurst()) {
            MutableComponent var26 = Component.translatable("inbound.remote.burst.air");
            MutableComponent var12 = Component.translatable("inbound.remote.burst.ground");
            var9.add(
               new RemoteScreen.Cell(
                  Button.builder(
                        var19.airBurst() ? var26 : var12,
                        var1x -> this.set(this.loadout.withNuke(this.loadout.nuke().withAirBurst(!this.loadout.nuke().airBurst())))
                     )
                     .bounds(0, var4, 0, 20)
                     .tooltip(Tooltip.create(Component.translatable("inbound.remote.burst.tooltip")))
                     .build(),
                  List.of(var26, var12)
               )
            );
         }

         this.row(var9, var2);
      } else if (Loadout.carriesNuke(this.loadout.weapon())) {
         byte var20 = 101;
         this.addRenderableWidget(
            new RemoteScreen.IntSlider(
               var2 + 4, var4, var20, 20, "inbound.remote.count", 1, 30, this.loadout.count(), var1x -> this.commit(this.loadout.withCount(var1x))
            )
         );
         this.addRenderableWidget(
            new RemoteScreen.IntSlider(
               var2 + 8 + var20, var4, var20, 20, "inbound.remote.spread", 0, 150, this.loadout.spread(), var1x -> this.commit(this.loadout.withSpread(var1x))
            )
         );
         this.addRenderableWidget(this.warheadButton(var19, var2 + 12 + 2 * var20, var4, var20));
      } else {
         this.addRenderableWidget(
            new RemoteScreen.IntSlider(
               var2 + 4, var4, var18, 20, "inbound.remote.count", 1, 30, this.loadout.count(), var1x -> this.commit(this.loadout.withCount(var1x))
            )
         );
         this.addRenderableWidget(
            new RemoteScreen.IntSlider(
               var2 + 8 + var18, var4, var18, 20, "inbound.remote.spread", 0, 150, this.loadout.spread(), var1x -> this.commit(this.loadout.withSpread(var1x))
            )
         );
      }

      var4 += 26;
      ArrayList var21 = new ArrayList();

      for (TargetMode var30 : TargetMode.values()) {
         var21.add(new RemoteScreen.Cell(Button.builder(label(var30.displayName(), this.loadout.mode() == var30), var2x -> {
            this.page = 0;
            this.set(this.loadout.withMode(var30));
         }).bounds(0, var4, 0, 20).build()));
      }

      this.row(var21, var2);
      var4 += 24;
      if (this.loadout.mode() == TargetMode.MAP) {
         this.addRenderableWidget(
            Button.builder(Component.translatable("inbound.remote.open_map").withStyle(ChatFormatting.YELLOW), var1x -> this.openMap())
               .bounds(var2 + 4, var4, 312, 20)
               .build()
         );
      }

      this.choices.clear();
      if (this.loadout.mode() == TargetMode.PLAYER) {
         this.collectPlayers();
      }

      if (this.loadout.mode() == TargetMode.AIRCRAFT) {
         this.collectAircraft();
      }

      short var23 = 154;
      int var25 = Math.max(1, (this.choices.size() + 8 - 1) / 8);
      this.page = Mth.clamp(this.page, 0, var25 - 1);

      for (int var28 = 0; var28 < 8 && this.page * 8 + var28 < this.choices.size(); var28++) {
         RemoteScreen.Choice var31 = this.choices.get(this.page * 8 + var28);
         boolean var13 = var31.aircraft != null ? var31.aircraft.equals(this.aircraft) : var31.player.equals(this.loadout.player());
         int var14 = var2 + 4 + var28 % 2 * (var23 + 4);
         this.addRenderableWidget(Button.builder(label(var31.label, var13), var2x -> {
            if (var31.aircraft != null) {
               this.aircraft = var31.aircraft;
            }

            this.set(var31.aircraft != null ? this.loadout : this.loadout.withPlayer(var31.player));
         }).bounds(var14, var4 + var28 / 2 * 20, var23, 18).build());
      }

      if (var25 > 1) {
         this.addRenderableWidget(Button.builder(Component.literal("◀"), var2x -> {
            this.page = (this.page + var25 - 1) % var25;
            this.rebuildWidgets();
         }).bounds(var2 + 320 - 48, var3 + 4, 20, 14).build());
         this.addRenderableWidget(Button.builder(Component.literal("▶"), var2x -> {
            this.page = (this.page + 1) % var25;
            this.rebuildWidgets();
         }).bounds(var2 + 320 - 24, var3 + 4, 20, 14).build());
      }

      int var29 = var3 + this.h - 26;
      int var32 = this.linked();
      MutableComponent var33 = var32 > 0 ? Component.translatable("inbound.remote.assign", new Object[]{var32}) : Component.translatable("inbound.remote.fire");
      boolean var34 = this.loadout.mode() == TargetMode.MAP;
      this.addRenderableWidget(
         Button.builder(
               var33.copy().withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}),
               var2x -> this.fire(var34 ? MapTarget.waypoints(this.minecraft.level) : Waypoints.NONE, var34 ? this.launchFrom() : Optional.empty())
            )
            .bounds(var2 + 4, var29, 128, 22)
            .build()
      );
      this.addRenderableWidget(Button.builder(Component.translatable("inbound.remote.clear"), var1x -> {
         InboundNetwork.sendToServer(new C2S.Clear());
         this.onClose();
      }).bounds(var2 + 136, var29, 70, 22).tooltip(Tooltip.create(Component.translatable("inbound.remote.clear.tooltip"))).build());
      this.addRenderableWidget(
         Button.builder(Component.translatable("inbound.remote.settings"), var1x -> this.openConfig()).bounds(var2 + 210, var29, 106, 22).build()
      );
   }

   private Button icbmMode(Loadout.Nuke var1, int var2, int var3, int var4) {
      MutableComponent var5 = var1.highExplosiveTier() == 0
         ? Component.translatable("inbound.remote.icbm.nuclear")
         : Component.translatable("inbound.remote.icbm.he", new Object[]{var1.highExplosiveKg()});
      return Button.builder(var5, var2x -> this.set(this.loadout.withNuke(var1.withHighExplosiveTier((var1.highExplosiveTier() + 1) % 4))))
         .bounds(var2, var3, var4, 20)
         .build();
   }

   int linked() {
      LocalPlayer var1 = Minecraft.getInstance().player;
      return this.hand != null && var1 != null ? LauncherLinks.of(var1.getItemInHand(this.hand)).size() : 0;
   }

   Optional<Vec3> launchFrom() {
      return this.linked() <= 0 && MapScreen.mayPickLaunchSite() && this.loadout.weapon().spec().launch() != WeaponSpec.Launch.ICBM
         ? MapTarget.launchPoint(Minecraft.getInstance().level)
         : Optional.empty();
   }

   private void collectPlayers() {
      this.shownPlayers = MapPlayers.targets(Minecraft.getInstance().level);

      for (String var2 : this.shownPlayers) {
         this.choices.add(new RemoteScreen.Choice(Component.literal(var2), var2, (UUID)null));
      }
   }

   public void tick() {
      if (this.loadout.mode() == TargetMode.PLAYER) {
         if (this.ticks++ % 10 == 0) {
            MapPlayers.request();
         }

         if (!MapPlayers.targets(Minecraft.getInstance().level).equals(this.shownPlayers)) {
            this.rebuildWidgets();
         }
      }
   }

   private void collectAircraft() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null && var1.player != null) {
         List<SubLevelAccess> var2 = SubLevels.near(var1.level, var1.player.position(), 600.0);
         var2.sort(Comparator.comparingDouble(var1x -> SubLevels.center(var1x).distanceTo(var1.player.position())));

         for (SubLevelAccess var4 : var2) {
            int var5 = (int)SubLevels.center(var4).distanceTo(var1.player.position());
            this.choices
               .add(
                  new RemoteScreen.Choice(
                     Component.translatable("inbound.remote.aircraft_entry", new Object[]{SubLevels.describe(var4), var5}), "", var4.getUniqueId()
                  )
               );
         }
      }
   }

   private Button warheadButton(Loadout.Nuke var1, int var2, int var3, int var4) {
      MutableComponent var5 = var1.onCarrier()
         ? Component.translatable("inbound.remote.warhead.nuclear").withStyle(ChatFormatting.GOLD)
         : Component.translatable("inbound.remote.warhead.conventional");
      return Button.builder(var5, var1x -> this.set(this.loadout.withNuke(this.loadout.nuke().withOnCarrier(!this.loadout.nuke().onCarrier()))))
         .bounds(var2, var3, var4, 20)
         .tooltip(Tooltip.create(Component.translatable("inbound.remote.warhead.tooltip")))
         .build();
   }

   private static Component yieldLabel(int var0) {
      for (Yield var4 : Yield.values()) {
         if ((int)var4.kt() == var0) {
            return Component.translatable("inbound.remote.yield", new Object[]{var0, Component.translatable(var4.key())});
         }
      }

      return Component.translatable("inbound.remote.yield", new Object[]{var0, Component.empty()});
   }

   private static Component label(Component var0, boolean var1) {
      return var1
         ? var0.copy().withStyle(new ChatFormatting[]{ChatFormatting.YELLOW, ChatFormatting.UNDERLINE})
         : var0.copy().withStyle(ChatFormatting.GRAY);
   }

   private void row(List<RemoteScreen.Cell> var1, int var2) {
      int var3 = var1.size();
      int var4 = 312 - 4 * (var3 - 1);
      int[] var5 = new int[var3];
      int var6 = 0;

      for (int var7 = 0; var7 < var3; var7++) {
         var6 += var5[var7] = ((RemoteScreen.Cell)var1.get(var7)).texts().stream().mapToInt(this.font::width).max().orElse(0) + 8;
      }

      int var12 = var4 - var6;
      int var8 = var2 + 4;

      for (int var9 = 0; var9 < var3; var9++) {
         int var10 = var12 >= 0 ? var5[var9] + var12 * (var9 + 1) / var3 - var12 * var9 / var3 : var4 * (var9 + 1) / var3 - var4 * var9 / var3;
         AbstractWidget var11 = ((RemoteScreen.Cell)var1.get(var9)).button();
         var11.setX(var8);
         var11.setWidth(var10);
         this.addRenderableWidget(var11);
         var8 += var10 + 4;
      }
   }

   private void set(Loadout var1) {
      this.loadout = var1;
      this.save();
      this.rebuildWidgets();
   }

   void commit(Loadout var1) {
      this.loadout = var1;
      this.save();
   }

   void preview(Loadout var1) {
      this.loadout = var1;
   }

   private void save() {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (this.hand != null && var1 != null) {
         ItemStack var2 = var1.getItemInHand(this.hand);
         if (var2.getItem() instanceof DesignatorItem) {
            ModDataComponents.loadout(var2, this.loadout);
            InboundNetwork.sendToServer(new C2S.SetLoadout(this.hand, this.loadout));
         }
      } else {
         detached = this.loadout;
      }
   }

   Loadout loadout() {
      return this.loadout;
   }

   private void openMap() {
      Minecraft.getInstance().setScreen(new MapScreen(this));
   }

   void aimAtPlace() {
      if (this.loadout.mode() != TargetMode.MAP) {
         this.loadout = this.loadout.withMode(TargetMode.MAP);
         this.save();
      }
   }

   void aimAtPlayer(String var1) {
      this.loadout = this.loadout.withMode(TargetMode.PLAYER).withPlayer(var1);
      this.save();
   }

   void fire(Waypoints var1, Optional<Vec3> var2) {
      if ((this.loadout.mode() != TargetMode.AIRCRAFT || this.aircraft != null)
         && (this.loadout.mode() != TargetMode.PLAYER || !this.loadout.player().isEmpty())) {
         if (!this.loadout.weapon().spec().route().waypoints()) {
            var1 = Waypoints.NONE;
         }

         Optional<C2S.AimHint> var3;
         if (this.loadout.mode() == TargetMode.MAP) {
            Optional<MapTarget.Place> var4 = MapTarget.get(Minecraft.getInstance().level);
            LocalPlayer var5 = Minecraft.getInstance().player;
            if (var4.isEmpty()
               || var5 == null
               || !var1.isEmpty()
                  && !var1.within(
                     this.loadout.weapon(), var2.orElse(var5.position()), new Vec3(((MapTarget.Place)var4.get()).x(), 0.0, ((MapTarget.Place)var4.get()).z())
                  )) {
               this.openMap();
               return;
            }

            var3 = var4.map(var0 -> C2S.AimHint.ground(var0.x(), var0.z(), TerrainTiles.height(Mth.floor(var0.x()), Mth.floor(var0.z()))));
         } else {
            var3 = this.lookPoint();
         }

         C2S.Fire var6 = new C2S.Fire(this.loadout, var3, Optional.ofNullable(this.aircraft), var1, var2);
         Minecraft.getInstance().setScreen((Screen)null);
         if (this.loadout.nuclear()) {
            NukeArming.toggle(() -> InboundNetwork.sendToServer(var6));
         } else {
            InboundNetwork.sendToServer(var6);
         }
      }
   }

   Optional<C2S.AimHint> lookPoint() {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var1 != null && Minecraft.getInstance().level != null) {
         return switch (this.loadout.mode()) {
            case LOOK -> {
               TargetPicker.Pick var3 = TargetPicker.pick(Minecraft.getInstance().level, var1, var1.getEyePosition(), var1.getLookAngle(), 400.0);
               if (var3 == null) {
                  yield Optional.empty();
               } else if (var3.entity() != null) {
                  yield Optional.of(new C2S.AimHint(1, var3.point(), var3.entity().getId(), Vec3.ZERO));
               } else if (var3.target() instanceof Target.OfSubLevel var5) {
                  yield Optional.of(new C2S.AimHint(2, var3.point(), 0, var5.plotPos()));
               } else {
                  yield Optional.of(new C2S.AimHint(0, var3.point(), 0, Vec3.ZERO));
               }
            }
            case AROUND_ME -> this.loadout.weapon().spec().warhead().always()
               ? Optional.of(new C2S.AimHint(0, var1.position(), 0, Vec3.ZERO))
               : Optional.empty();
            default -> Optional.empty();
         };
      } else {
         return Optional.empty();
      }
   }

   private void openConfig() {
      this.minecraft.setScreen(new InboundClientConfigScreen(this));
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      this.drawBackground(var1);
      super.render(var1, var2, var3, var4);
      int var5 = (this.height - this.h) / 2;
      var1.drawCenteredString(
         this.font,
         Component.translatable("inbound.remote.title").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD}),
         this.width / 2,
         var5 + 7,
         -1
      );
      this.lines(var1, this.loadout.weapon().description().copy().withStyle(ChatFormatting.GRAY), var5 + 44, false);

      Component var9 = (Component)(
         switch (this.loadout.mode()) {
            case LOOK -> Component.translatable("inbound.remote.hint.look");
            case AROUND_ME -> Component.translatable("inbound.remote.hint.around_me");
            case PLAYER -> this.choices.isEmpty() ? Component.translatable("inbound.remote.hint.no_players") : this.movingHint("player");
            case AIRCRAFT -> this.choices.isEmpty() ? Component.translatable("inbound.remote.hint.no_aircraft") : this.movingHint("aircraft");
            case MAP -> {
               int var7 = this.loadout.weapon().spec().route().waypoints() ? MapTarget.route(this.minecraft.level).size() : 0;
               Component var8 = (Component)MapTarget.get(this.minecraft.level)
                  .map(
                     var1x -> var7 > 0
                        ? Component.translatable("inbound.remote.hint.map_route", new Object[]{Mth.floor(var1x.x()), Mth.floor(var1x.z()), var7})
                        : Component.translatable("inbound.remote.hint.map", new Object[]{Mth.floor(var1x.x()), Mth.floor(var1x.z())})
                  )
                  .orElse(Component.translatable("inbound.remote.hint.no_map"));
               yield this.launchFrom()
                  .map(
                     var1x -> (Component)var8.copy()
                        .append(Component.translatable("inbound.remote.hint.launch", new Object[]{Mth.floor(var1x.x), Mth.floor(var1x.z)}))
                  )
                  .orElse(var8);
            }
         }
      );
      this.lines(var1, var9.copy().withStyle(ChatFormatting.DARK_GRAY), var5 + this.h - 28, true);
   }

   private void lines(GuiGraphics var1, Component var2, int var3, boolean var4) {
      List var5 = this.font.split(var2, 312);
      int var6 = var4 ? var3 - var5.size() * 9 : var3;

      for (int var7 = 0; var7 < var5.size(); var7++) {
         var1.drawCenteredString(this.font, (FormattedCharSequence)var5.get(var7), this.width / 2, var6 + var7 * 9, -1);
      }
   }

   private Component movingHint(String var1) {
      return this.loadout.weapon().spec().tracking() == WeaponSpec.Tracking.CAMERA
         ? Component.translatable("inbound.remote.hint." + var1 + ".camera", new Object[]{Component.keybind("key.inbound.camera")})
         : Component.translatable("inbound.remote.hint." + var1 + ".point");
   }

   private void drawBackground(GuiGraphics var1) {
      super.renderBackground(var1);
      int var2 = (this.width - 320) / 2;
      int var3 = (this.height - this.h) / 2;
      var1.fill(var2, var3, var2 + 320, var3 + this.h, -535818220);
      var1.renderOutline(var2, var3, 320, this.h, -7726566);
      var1.fill(var2 + 1, var3 + 18, var2 + 320 - 1, var3 + 19, -7726566);
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Cell(AbstractWidget button, List<Component> texts) {
      Cell(AbstractWidget var1) {
         this(var1, List.of(var1.getMessage()));
      }
   }

   private record Choice(Component label, String player, @Nullable UUID aircraft) {
   }

   private static final class IntSlider extends AbstractSliderButton {
      private final IntFunction<Component> label;
      private final int min;
      private final int max;
      private final IntConsumer onCommit;
      private int committed;

      IntSlider(int var1, int var2, int var3, int var4, String var5, int var6, int var7, int var8, IntConsumer var9) {
         this(var1, var2, var3, var4, var1x -> Component.translatable(var5, new Object[]{var1x}), var6, var7, var8, var9);
      }

      IntSlider(int var1, int var2, int var3, int var4, IntFunction<Component> var5, int var6, int var7, int var8, IntConsumer var9) {
         super(var1, var2, var3, var4, Component.empty(), (double)(Mth.clamp(var8, var6, var7) - var6) / (var7 - var6));
         this.label = var5;
         this.min = var6;
         this.max = var7;
         this.onCommit = var9;
         this.committed = this.intValue();
         this.updateMessage();
      }

      int intValue() {
         return this.min + (int)Math.round(this.value * (this.max - this.min));
      }

      public void updateMessage() {
         this.setMessage(this.label.apply(this.intValue()));
      }

      public void applyValue() {
      }

      public void onRelease(double var1, double var3) {
         super.onRelease(var1, var3);
         this.commit();
      }

      public boolean keyPressed(int var1, int var2, int var3) {
         boolean var4 = super.keyPressed(var1, var2, var3);
         if (var4) {
            this.commit();
         }

         return var4;
      }

      private void commit() {
         int var1 = this.intValue();
         if (var1 != this.committed) {
            this.committed = var1;
            this.onCommit.accept(var1);
         }
      }
   }
}
