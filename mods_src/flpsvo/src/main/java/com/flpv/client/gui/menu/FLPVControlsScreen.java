package com.flpv.client.gui.menu;

import com.flpv.FLPV;
import com.flpv.client.FLPVSettingsHide;
import com.flpv.client.GuiScaleRule;
import com.flpv.client.IvfClientOptions;
import com.flpv.client.IvfHitPanelSwitch;
import com.flpv.client.OpZoom;
import com.flpv.client.PerfModsOptions;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.atmo.FLPVShaders;
import com.flpv.client.hud.FLPVHudPrefs;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.hud.FLPVScoreboardRenderer;
import com.flpv.client.hud.FLPVVehicleHintsHud;
import com.flpv.client.kpk.MinimapHud;
import com.flpv.client.setup.FirstSetup;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.UiFont;
import com.fpsvo.client.Footprints;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.forgespi.language.IModInfo;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVControlsScreen extends Screen {
   public static final KeyMapping OPEN = new KeyMapping("key.flpv.controls", KeyConflictContext.UNIVERSAL, Type.KEYSYM, 296, "key.categories.flpv");
   private static final int BG = -15856630;
   private static final int CARD = -15001837;
   private static final int HOT = -13884132;
   private static final int WELL = -15593459;
   private static final int FILLED = -13686754;
   private static final int FILLED_HOT = -12897754;
   private static final int LINE = -13423838;
   private static final int LINE2 = -12634581;
   private static final int SAND = -2307672;
   private static final int SAND_LIGHT = -990520;
   private static final int KNOB = -4478840;
   private static final int INK = -15068147;
   private static final int TEXT = -1055018;
   private static final int NAME = -3292755;
   private static final int MUTED = -6056318;
   private static final int FAINT = -9082020;
   private static final int BAD = -1552326;
   private static final float BOX_H = 20.0F;
   private static final float STEP = 24.0F;
   private static final float GAP = 10.0F;
   private static final float KEY_H = 18.0F;
   private static final float HEAD_H = 13.0F;
   private static final float KNOB_W = 4.0F;
   private static final float KEY_W = 92.0F;
   private static final float RESET_W = 48.0F;
   private static final float[] SIZES = new float[]{6.4F, 5.6F, 4.9F, 4.3F};
   private static final float T_TITLE = 9.0F;
   private static final float T_HEAD = 6.6F;
   private static final float T_CHIP = 5.6F;
   private static final float T_TIP = 5.2F;
   public static final int TAB_GRAPHICS = 0;
   public static final int TAB_INTERFACE = 4;
   public static final int TAB_CHAT = 5;
   public static final int TAB_OPTIMIZATION = 6;
   public static final int TAB_SOUND = 1;
   public static final int TAB_CONTROLS = 2;
   public static final int TAB_KEYBINDS = 3;
   private static final int TAB_KEYS = 3;
   private static final int P_MAIN = 7;
   private static final int P_MOUSE = 8;
   private static final int P_SKIN = 9;
   private static final int P_ACCESS = 10;
   private static final int P_MODS = 11;
   private static final String[] TITLES = new String[]{
      "Настройки графики",
      "Музыка и звуки",
      "Управление",
      "Привязка клавиш",
      "Настройки FrontPole",
      "Настройки чата",
      "Настройки FrontPole",
      "Настройки",
      "Настройки мыши",
      "Настройка скина",
      "Специальные возможности",
      "Настройки модов"
   };
   private static final String[] KEY_CHIPS = new String[]{"Все", "Игра", "FrontPole", "Техника", "Моды"};
   private static final int KEYS_ALL = 0;
   private static final int KEYS_GAME = 1;
   private static final int KEYS_OURS = 2;
   private static final int KEYS_VEHICLES = 3;
   private static final int KEYS_MODS = 4;
   private static final List<String> GAME_KEYS = List.of(
      "key.categories.movement",
      "key.categories.gameplay",
      "key.categories.inventory",
      "key.categories.creative",
      "key.categories.multiplayer",
      "key.categories.ui",
      "key.categories.misc"
   );
   private static final List<String> OUR_KEYS = List.of("key.categories.flpv", "key.categories.voicechat", "key.categories.inbound");
   private static final String ON = "Вкл";
   private static final String OFF = "Выкл";
   private static final int K_HEAD = 0;
   private static final int K_VALUE = 1;
   private static final int K_SLIDER = 2;
   private static final int K_BUTTON = 3;
   private static final int K_KEY = 4;
   private static final BooleanSupplier ALWAYS = () -> true;
   private final Screen parent;
   private final List<FLPVControlsScreen.Row> rows = new ArrayList<>();
   private final List<FLPVControlsScreen.Row> sections = new ArrayList<>();
   private final Map<KeyMapping, String> clashes = new IdentityHashMap<>();
   private final Deque<float[]> trail = new ArrayDeque<>();
   private int tab;
   private int keyTab;
   private KeyMapping waiting;
   private FLPVControlsScreen.Row dragging;
   private FLPVControlsScreen.Row hover;
   private float scroll;
   private float shown;
   private float total;
   private long openedAt;
   private long pageAt;
   private long hoverAt;
   private long armedAt;
   private long frameAt;
   private int pageDir;
   private boolean barDrag;
   private float barGrab;
   private int jump = -1;
   private int focus = -1;
   private boolean keyboard;
   private boolean typing;
   private String query = "";
   private float[] chipX = new float[0];
   private float[] chipW = new float[0];
   private float[] search;
   private float hotDone;
   private float hotStandard;
   private final int mipStart;
   private boolean modeChanged;

   public FLPVControlsScreen(Screen var1) {
      this(var1, 7);
   }

   public FLPVControlsScreen(Screen var1, int var2) {
      super(Component.literal("Настройки"));
      this.parent = var1;
      this.tab = Math.max(0, Math.min(TITLES.length - 1, var2));
      this.mipStart = (Integer)Minecraft.getInstance().options.mipmapLevels().get();
   }

   public static Screen vanilla(Screen var0) {
      Minecraft var1 = Minecraft.getInstance();
      return new KeyBindsScreen(var0, var1.options);
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();

         while (OPEN.consumeClick()) {
            if (var1.player != null && var1.screen == null) {
               var1.setScreen(new FLPVControlsScreen(null));
            }
         }
      }
   }

   private FLPVControlsScreen.Row add(FLPVControlsScreen.Row var1) {
      this.rows.add(var1);
      return var1;
   }

   private FLPVControlsScreen.Row head(String var1) {
      return this.add(new FLPVControlsScreen.Row(0, var1)).gap(this.rows.size() > 1 ? 6.0F : 0.0F);
   }

   private void section(String var1, String var2) {
      FLPVControlsScreen.Row var3 = this.head(var2);
      var3.chip = var1;
      this.sections.add(var3);
   }

   private FLPVControlsScreen.Row toggle(String var1, BooleanSupplier var2, Runnable var3) {
      FLPVControlsScreen.Row var4 = new FLPVControlsScreen.Row(1, var1);
      var4.on = var2;
      var4.value = () -> var2.getAsBoolean() ? "Вкл" : "Выкл";
      var4.step = var1x -> var3.run();
      return this.add(var4);
   }

   private FLPVControlsScreen.Row toggle(String var1, OptionInstance<Boolean> var2) {
      return this.toggle(var1, var2::get, () -> setOpt(var2, !(Boolean)var2.get()));
   }

   private FLPVControlsScreen.Row cycle(String var1, Supplier<String> var2, IntConsumer var3) {
      FLPVControlsScreen.Row var4 = new FLPVControlsScreen.Row(1, var1);
      var4.value = var2;
      var4.step = var3;
      return this.add(var4);
   }

   private FLPVControlsScreen.Row slider(
      String var1, DoubleSupplier var2, DoubleConsumer var3, double var4, double var6, double var8, DoubleFunction<String> var10
   ) {
      FLPVControlsScreen.Row var11 = new FLPVControlsScreen.Row(2, var1);
      var11.get = var2;
      var11.set = var7 -> var3.accept(Math.max(var4, Math.min(var6, var8 > 0.0 ? Math.round(var7 / var8) * var8 : var7)));
      var11.min = var4;
      var11.max = var6;
      var11.value = () -> (String)var10.apply(var2.getAsDouble());
      var11.step = var8x -> var11.set.accept(var2.getAsDouble() + var8x * (var8 > 0.0 ? var8 : (var6 - var4) / 20.0));
      return this.add(var11);
   }

   private FLPVControlsScreen.Row share(String var1, OptionInstance<Double> var2, double var3) {
      return this.slider(var1, var2::get, var1x -> setOpt(var2, var1x), 0.0, 1.0, 0.05, FLPVControlsScreen::pct).reset(() -> setOpt(var2, var3));
   }

   private FLPVControlsScreen.Row button(String var1, Runnable var2) {
      FLPVControlsScreen.Row var3 = new FLPVControlsScreen.Row(3, var1);
      var3.run = var2;
      return this.add(var3);
   }

   private FLPVControlsScreen.Row link(String var1, int var2) {
      return this.button(var1, () -> this.go(var2, null));
   }

   private static String action(KeyMapping var0) {
      return var0.getName().equals("key.push_to_talk") ? "Голос рядом (удерживать)" : I18n.get(var0.getName(), new Object[0]);
   }

   private FLPVControlsScreen.Row keyRow(KeyMapping var1) {
      FLPVControlsScreen.Row var2 = this.add(new FLPVControlsScreen.Row(4, action(var1)));
      var2.key = var1;
      if (var1 == OpZoom.KEY) {
         var2.desc = "Только для операторов и одиночного мира: держи клавишу, колесо меняет приближение от 1,5 до 50 раз.";
      }

      return var2;
   }

   private static String pct(double var0) {
      return Math.round(var0 * 100.0) + " %";
   }

   private static <T> void setOpt(OptionInstance<T> var0, T var1) {
      var0.set(var1);
   }

   private static int clampI(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private void mainPage() {
      this.fovRow();
      this.sensitivityRow();
      this.link("Настройка скина…", 9).gap(6.0F);
      this.link("Музыка и звуки…", 1);
      this.link("Настройки графики…", 0);
      this.link("Управление…", 2);
      LanguageManager var1 = this.minecraft.getLanguageManager();
      LanguageInfo var2 = var1.getLanguage(var1.getSelected());
      this.button("Язык…", () -> this.minecraft.setScreen(new LanguageSelectScreen(this, this.minecraft.options, var1)))
         .desc("Сейчас: " + (var2 != null ? var2.name() : var1.getSelected()) + ". Там же юникод-шрифт. Тексты FrontPole остаются на русском.");
      this.link("Настройки чата…", 5);
      this.link("Настройки модов…", 11).desc("Собственные настройки остальных модов сборки: оружие, голосовой чат, рюкзаки и другие.");
      this.link("Спец. возможности…", 10);
      this.farAndShaders();
      this.link("Настройки FrontPole…", 4).wide().gap(6.0F).note("HUD, шейдеры, оптимизация, техника, рация, клавиши");
   }

   private void farAndShaders() {
      boolean var1 = PerfModsOptions.voxy();
      if (var1) {
         this.toggle("Voxy", PerfModsOptions::voxyFar, () -> PerfModsOptions.setVoxyFar(!PerfModsOptions.voxyFar()))
            .gap(6.0F)
            .desc(
               "Дальняя прогрузка: за обычной дальностью рисуются упрощённые чанки на километры. Занимает память видеокарты: если игра вылетает или лагает, выключи."
            );
         this.slider(
               "Дальность Voxy",
               () -> PerfModsOptions.voxyDistance(),
               var0 -> PerfModsOptions.setVoxyDistance((int)var0),
               1.0,
               64.0,
               1.0,
               var0 -> (int)var0 * 32 + " чанков"
            )
            .reset(() -> PerfModsOptions.setVoxyDistance(16))
            .when(PerfModsOptions::voxyFar, "Voxy выключен")
            .desc("Как далеко рисуются дальние чанки. Меньше значит больше кадров.");
      }

      FLPVControlsScreen.Row var2 = this.toggle("Шейдеры FP", FLPVShaderPack::on, FLPVShaders::toggle)
         .when(FLPVShaderPack::oculusLoaded, "нужен мод Oculus")
         .desc("Пак шейдеров сервера: свет, тени, снег и туман бури. Нагружает видеокарту сильнее всего.");
      if (!var1) {
         var2.gap(6.0F);
      }

      this.cycle("Картинка", FLPVControlsScreen::pictureName, var0 -> {
            for (int var1x = 0; var1x < Math.floorMod(var0, 4); var1x++) {
               FLPVShaders.cycleQuality();
            }
         })
         .when(() -> !FLPVShaders.packMode(), "у шейдеров своя обработка")
         .desc("Лёгкая обработка без шейдеров: резкость, цвет и дымка. При включённых шейдерах не действует.");
   }

   private static String pictureName() {
      String var0 = FLPVShaders.qualityName();
      return var0.isEmpty() ? var0 : var0.charAt(0) + var0.substring(1).toLowerCase(Locale.ROOT);
   }

   private void fovRow() {
      Options var1 = this.minecraft.options;
      this.slider(
            "Поле зрения",
            () -> ((Integer)var1.fov().get()).intValue(),
            var1x -> setOpt(var1.fov(), (int)var1x),
            30.0,
            110.0,
            1.0,
            var0 -> String.valueOf((int)var0)
         )
         .reset(() -> setOpt(var1.fov(), 70))
         .desc("Угол обзора от первого лица в градусах (FOV). 70 по умолчанию, 90 видит больше по краям.");
   }

   private void sensitivityRow() {
      Options var1 = this.minecraft.options;
      this.slider(
            "Чувствительность",
            () -> (Double)var1.sensitivity().get(),
            var1x -> setOpt(var1.sensitivity(), var1x),
            0.0,
            1.0,
            0.005,
            var0 -> Math.round(var0 * 200.0) + " %"
         )
         .reset(() -> setOpt(var1.sensitivity(), 0.5))
         .desc("Скорость поворота камеры мышью. 100 % обычная скорость игры.");
   }

   private void graphics() {
      Options var1 = this.minecraft.options;
      this.resolutionRow();
      this.fovRow();
      this.cycle(
            "Графика",
            () -> var1.graphicsMode().get() == GraphicsStatus.FAST ? "Быстро" : "Детально",
            var1x -> setOpt(var1.graphicsMode(), var1.graphicsMode().get() == GraphicsStatus.FAST ? GraphicsStatus.FANCY : GraphicsStatus.FAST)
         )
         .reset(() -> setOpt(var1.graphicsMode(), GraphicsStatus.FANCY))
         .desc("Детально: прозрачная листва и тени облаков. Быстро: больше кадров на слабом компьютере.");
      this.slider(
            "Дальность прорисовки",
            () -> ((Integer)var1.renderDistance().get()).intValue(),
            var1x -> setOpt(var1.renderDistance(), (int)var1x),
            6.0,
            32.0,
            1.0,
            var0 -> (int)var0 + " чанков"
         )
         .reset(() -> setOpt(var1.renderDistance(), 12))
         .desc("Сколько чанков вокруг видно. Сервер может ограничить дальность своим значением. Сильнее всего влияет на кадры.");
      this.cycle(
            "Обновление чанков",
            () -> {
               return switch ((PrioritizeChunkUpdates)var1.prioritizeChunkUpdates().get()) {
                  case NONE -> "В потоках";
                  case PLAYER_AFFECTED -> "От действий";
                  default -> "Ближние сразу";
               };
            },
            var1x -> setOpt(
               var1.prioritizeChunkUpdates(),
               PrioritizeChunkUpdates.values()[Math.floorMod(
                  ((PrioritizeChunkUpdates)var1.prioritizeChunkUpdates().get()).ordinal() + var1x, PrioritizeChunkUpdates.values().length
               )]
            )
         )
         .reset(() -> setOpt(var1.prioritizeChunkUpdates(), PrioritizeChunkUpdates.NONE))
         .desc("В потоках: быстрее всего, сломанный блок может мигнуть. От действий: сразу строится то, что меняет игрок. Ближние сразу: кадров меньше.");
      this.slider(
            "Дальность симуляции",
            () -> ((Integer)var1.simulationDistance().get()).intValue(),
            var1x -> setOpt(var1.simulationDistance(), (int)var1x),
            5.0,
            32.0,
            1.0,
            var0 -> (int)var0 + " чанков"
         )
         .reset(() -> setOpt(var1.simulationDistance(), 12))
         .desc("Сколько чанков вокруг живёт (мобы, механизмы). Действует только в одиночной игре: на сервере её задаёт сервер.");
      this.toggle("Мягкое освещение", var1.ambientOcclusion()).standard(true).desc("Мягкие тени в углах и под блоками. Без него немного больше кадров.");
      this.slider(
            "Частота кадров",
            () -> ((Integer)var1.framerateLimit().get()).intValue(),
            var1x -> setOpt(var1.framerateLimit(), (int)var1x),
            10.0,
            260.0,
            10.0,
            var0 -> var0 >= 260.0 ? "Без предела" : (int)var0 + " FPS"
         )
         .reset(() -> setOpt(var1.framerateLimit(), 120))
         .desc("Наибольшее число кадров в секунду. Меньше значит тише и холоднее видеокарта.");
      this.toggle("V-Sync", var1.enableVsync())
         .standard(true)
         .desc("Вертикальная синхронизация: убирает разрывы картинки, но кадры не выше частоты монитора и чуть больше задержка мыши.");
      this.toggle("Покачивание камеры", var1.bobView()).standard(true).desc("Камера качается при ходьбе и беге.");
      this.guiScaleRow();
      this.cycle(
            "Индикатор атаки",
            () -> {
               return switch ((AttackIndicatorStatus)var1.attackIndicator().get()) {
                  case OFF -> "Выкл";
                  case CROSSHAIR -> "У прицела";
                  default -> "У хотбара";
               };
            },
            var1x -> setOpt(
               var1.attackIndicator(), AttackIndicatorStatus.values()[Math.floorMod(((AttackIndicatorStatus)var1.attackIndicator().get()).ordinal() + var1x, 3)]
            )
         )
         .reset(() -> setOpt(var1.attackIndicator(), AttackIndicatorStatus.CROSSHAIR))
         .desc("Шкала готовности удара рукой или оружием ближнего боя.");
      this.share("Яркость", var1.gamma(), 0.5).desc("Яркость тёмных мест. Ночь и бурю она светлее не сделает, у них своё освещение.");
      this.cycle(
            "Облака",
            () -> {
               return switch ((CloudStatus)var1.cloudStatus().get()) {
                  case OFF -> "Выкл";
                  case FAST -> "Быстрые";
                  default -> "Объёмные";
               };
            },
            var1x -> setOpt(
               var1.cloudStatus(),
               CloudStatus.values()[Math.floorMod(((CloudStatus)var1.cloudStatus().get()).ordinal() + var1x, CloudStatus.values().length)]
            )
         )
         .reset(() -> setOpt(var1.cloudStatus(), CloudStatus.FANCY))
         .desc("Облака над картой. Без них немного больше кадров.");
      this.toggle("Полный экран", var1.fullscreen()).desc("Игра на весь монитор без рамки окна.");
      this.cycle("Частицы", () -> {
            return switch ((ParticleStatus)var1.particles().get()) {
               case ALL -> "Все";
               case DECREASED -> "Меньше";
               default -> "Минимум";
            };
         }, var1x -> setOpt(var1.particles(), ParticleStatus.values()[Math.floorMod(((ParticleStatus)var1.particles().get()).ordinal() + var1x, 3)]))
         .reset(() -> setOpt(var1.particles(), ParticleStatus.ALL))
         .desc("Сколько частиц от обычных эффектов игры. Дым, взрывы и трассеры техники идут своим бюджетом.");
      this.slider(
            "MIP-текстуры",
            () -> ((Integer)var1.mipmapLevels().get()).intValue(),
            var1x -> setOpt(var1.mipmapLevels(), (int)var1x),
            0.0,
            4.0,
            1.0,
            var0 -> var0 < 0.5 ? "Выкл" : "ур. " + (int)var0
         )
         .reset(() -> setOpt(var1.mipmapLevels(), 4))
         .desc("Сглаживание текстур вдали. Применяется при закрытии настроек (текстуры перезагрузятся).");
      this.toggle("Тени сущностей", var1.entityShadows()).standard(true).desc("Круглые тени под игроками, мобами и предметами.");
      this.share("Искажения экрана", var1.screenEffectScale(), 1.0).desc("Сила искажения картинки от тошноты и портала.");
      this.slider(
            "Дальность сущностей",
            () -> (Double)var1.entityDistanceScaling().get(),
            var1x -> setOpt(var1.entityDistanceScaling(), var1x),
            1.0,
            5.0,
            0.25,
            FLPVControlsScreen::pct
         )
         .reset(() -> setOpt(var1.entityDistanceScaling(), 1.0))
         .desc("На каком расстоянии рисуются игроки, техника и предметы. Не меняет, кого видит сервер.");
      this.share("Эффекты поля зрения", var1.fovEffectScale(), 1.0).desc("Насколько меняется угол обзора от бега и эффектов скорости.");
      this.toggle("Значок сохранения", var1.showAutosaveIndicator()).standard(true).desc("Значок в углу, пока одиночный мир сохраняется.");
      this.slider(
            "Граница биомов",
            () -> ((Integer)var1.biomeBlendRadius().get()).intValue(),
            var1x -> setOpt(var1.biomeBlendRadius(), (int)var1x),
            0.0,
            7.0,
            1.0,
            var0 -> var0 < 0.5 ? "Выкл" : 2 * (int)var0 + 1 + "×" + (2 * (int)var0 + 1)
         )
         .reset(() -> setOpt(var1.biomeBlendRadius(), 2))
         .desc("Плавный переход цвета травы, листвы и воды между биомами. Больше значит дольше строятся чанки.");
      this.share("Скорость блеска чар", var1.glintSpeed(), 0.5).desc("Скорость переливов на зачарованных предметах.");
      this.share("Яркость блеска чар", var1.glintStrength(), 0.75).desc("Яркость переливов на зачарованных предметах.");
      this.button("Шейдеры, Voxy и оптимизация…", () -> this.go(4, "Шейдеры"))
         .wide()
         .desc("Раздел «Настройки FrontPole»: шейдеры сервера, дальняя прогрузка, Embeddium, следы на снегу.");
   }

   private void guiScaleRow() {
      this.cycle("Масштаб интерфейса", () -> {
            int var1 = GuiScaleRule.chosen(this.minecraft);
            int var2 = GuiScaleRule.fits(this.minecraft);
            return var1 > var2 ? "x" + var1 + " (сейчас x" + var2 + ")" : "x" + var1;
         }, var1 -> GuiScaleRule.set(this.minecraft, Math.floorMod(GuiScaleRule.chosen(this.minecraft) - 1 + var1, 4) + 1))
         .reset(() -> GuiScaleRule.set(this.minecraft, 3))
         .desc(
            "Размер всего интерфейса игры от x1 до x4: HUD, меню паузы, инвентарь, чат, эти настройки. По умолчанию x3. Если окно мало, крупный масштаб включится, когда окно станет больше."
         );
   }

   private void resolutionRow() {
      Window var1 = this.minecraft.getWindow();
      Monitor var2 = var1.findBestMonitor();
      if (var2 != null && var2.getModeCount() > 0) {
         this.cycle("Разрешение полного экрана", () -> var1.getPreferredFullscreenVideoMode().map(FLPVControlsScreen::modeName).orElse("Текущее"), var3 -> {
            int var4 = var1.getPreferredFullscreenVideoMode().<Integer>map(var2::getVideoModeIndex).orElse(-1);
            var4 = Math.floorMod(var4 + 1 + var3, var2.getModeCount() + 1) - 1;
            var1.setPreferredFullscreenVideoMode(var4 < 0 ? Optional.empty() : Optional.of(var2.getMode(var4)));
            this.modeChanged = true;
         }).wide().desc("Разрешение и частота монитора в полноэкранном режиме. Текущее: как у рабочего стола. Применяется при закрытии настроек.");
      }
   }

   private static String modeName(VideoMode var0) {
      return var0.getWidth() + "×" + var0.getHeight() + " " + var0.getRefreshRate() + " Гц";
   }

   private void sound() {
      Options var1 = this.minecraft.options;
      this.volume("Общая громкость", SoundSource.MASTER, "Громкость всей игры.").wide();
      this.volume("Музыка", SoundSource.MUSIC, "Музыка меню и игры.");
      this.volume("Музыкальные блоки", SoundSource.RECORDS, "Проигрыватели и радио в мире.");
      this.volume("Погода", SoundSource.WEATHER, "Ветер бури, дождь и гром.");
      this.volume("Блоки", SoundSource.BLOCKS, "Двери, станки, взрывы блоков.");
      this.volume("Враждебные мобы", SoundSource.HOSTILE, "Боты, налётчики и мобы.");
      this.volume("Мирные мобы", SoundSource.NEUTRAL, "Животные и мирные существа.");
      this.volume("Игроки", SoundSource.PLAYERS, "Шаги, выстрелы и действия игроков.");
      this.volume("Окружение", SoundSource.AMBIENT, "Звуки местности.");
      this.volume("Голос и речь", SoundSource.VOICE, "Голосовые реплики и речь.");
      this.cycle("Устройство", () -> {
         String var1x = (String)var1.soundDevice().get();
         return var1x != null && !var1x.isEmpty() ? var1x.replace("OpenAL Soft on ", "") : "Системное";
      }, var2 -> {
         ArrayList var3 = new ArrayList();
         var3.add("");
         var3.addAll(this.minecraft.getSoundManager().getAvailableSoundDevices());
         int var4 = Math.max(0, var3.indexOf(var1.soundDevice().get()));
         setOpt(var1.soundDevice(), (String)var3.get(Math.floorMod(var4 + var2, var3.size())));
      }).wide().desc("Колонки или наушники. Системное: то, что выбрано в Windows. Звук на миг перезапустится.");
      this.toggle("Субтитры", var1.showSubtitles()).standard(false).desc("Подписи к звукам справа снизу: что звучит и с какой стороны.");
      this.toggle("Объёмный звук", var1.directionalAudio())
         .standard(false)
         .desc("Звук с направлением для наушников (HRTF): лучше слышно, откуда стреляют. Звук на миг перезапустится.");
      this.button("Двигатели, оружие техники, рация и голос…", () -> this.go(4, "Звук"))
         .wide()
         .desc("Раздел «Настройки FrontPole»: громкость техники и рации, микрофон, клавиша голоса.");
   }

   private FLPVControlsScreen.Row volume(String var1, SoundSource var2, String var3) {
      OptionInstance<Double> var4 = this.minecraft.options.getSoundSourceOptionInstance(var2);
      return this.slider(var1, var4::get, var1x -> setOpt(var4, var1x), 0.0, 1.0, 0.01, FLPVControlsScreen::pct)
         .reset(() -> setOpt(var4, 1.0))
         .desc(var3);
   }

   private void controls() {
      Options var1 = this.minecraft.options;
      this.link("Настройки мыши…", 8);
      this.link("Привязка клавиш…", 3);
      this.cycle(
            "Присесть",
            () -> var1.toggleCrouch().get() ? "Переключение" : "Удержание",
            var1x -> setOpt(var1.toggleCrouch(), !(Boolean)var1.toggleCrouch().get())
         )
         .desc("Удержание: сидишь, пока держишь клавишу. Переключение: нажал и сидишь.");
      this.cycle(
            "Бег", () -> var1.toggleSprint().get() ? "Переключение" : "Удержание", var1x -> setOpt(var1.toggleSprint(), !(Boolean)var1.toggleSprint().get())
         )
         .desc("Удержание: бежишь, пока держишь клавишу. Переключение: нажал и бежишь.");
      this.toggle("Автопрыжок", var1.autoJump()).desc("Сам запрыгивает на блок высотой в один, когда идёшь в него.");
      this.toggle("Вкладка оператора", var1.operatorItemsTab()).desc("Вкладка служебных предметов в творческом инвентаре. Видна только операторам.");
      if (IvfClientOptions.available()) {
         this.button("Камера и управление техникой…", () -> this.go(4, "Техника"))
            .wide()
            .desc("Раздел «Настройки FrontPole»: камера за машиной, наклон головы, приборы и подсказки.");
      }
   }

   private void mouse() {
      Options var1 = this.minecraft.options;
      this.sensitivityRow();
      DoubleValue var2 = taczZoom();
      if (var2 != null) {
         this.slider("Чувствительность в прицеле", var2::get, var2::set, 0.0, 2.0, 0.01, FLPVControlsScreen::pct)
            .reset(() -> var2.set(1.0))
            .desc("Множитель скорости мыши, пока целишься через прицел или оптику. Меньше 100 % спокойнее наводка на дальних целях.");
      }

      this.toggle("Инверсия мыши", var1.invertYMouse()).standard(false).desc("Мышь вперёд опускает взгляд вниз, как в самолёте.");
      this.slider(
            "Скорость прокрутки",
            () -> (Double)var1.mouseWheelSensitivity().get(),
            var1x -> setOpt(var1.mouseWheelSensitivity(), var1x),
            0.01,
            10.0,
            0.01,
            var0 -> String.format(Locale.ROOT, "x%.2f", var0)
         )
         .reset(() -> setOpt(var1.mouseWheelSensitivity(), 1.0))
         .desc("Скорость прокрутки колёсиком (хотбар, списки).");
      this.toggle("Дискретная прокрутка", var1.discreteMouseScroll()).standard(false).desc("Один щелчок колеса всегда один шаг, даже на тачпаде и плавных колёсах.");
      this.toggle("Прямой ввод мыши", var1.rawMouseInput()).standard(true).desc("Движение мыши без ускорения Windows. Обычно включено.");
      this.toggle("Сенсорный режим", var1.touchscreen()).standard(false).desc("Управление касаниями для планшетов с Windows.");
   }

   private void skin() {
      Options var1 = this.minecraft.options;

      for (PlayerModelPart var5 : PlayerModelPart.values()) {
         this.toggle(var5.getName().getString(), () -> var1.isModelPartEnabled(var5), () -> var1.toggleModelPart(var5, !var1.isModelPartEnabled(var5)))
            .desc("Слой скина. Видно всем игрокам рядом.");
      }

      this.cycle(
            "Ведущая рука",
            () -> var1.mainHand().get() == HumanoidArm.LEFT ? "Левая" : "Правая",
            var1x -> setOpt(var1.mainHand(), var1.mainHand().get() == HumanoidArm.LEFT ? HumanoidArm.RIGHT : HumanoidArm.LEFT)
         )
         .desc("В какой руке держишь предмет.");
   }

   private void chatTab() {
      Options var1 = this.minecraft.options;
      this.cycle("Чат", () -> {
            return switch ((ChatVisiblity)var1.chatVisibility().get()) {
               case FULL -> "Показан";
               case SYSTEM -> "Только команды";
               default -> "Скрыт";
            };
         }, var1x -> setOpt(var1.chatVisibility(), ChatVisiblity.values()[Math.floorMod(((ChatVisiblity)var1.chatVisibility().get()).ordinal() + var1x, 3)]))
         .reset(() -> setOpt(var1.chatVisibility(), ChatVisiblity.FULL))
         .desc("Что показывает чат.");
      this.toggle("Цвета", var1.chatColors()).standard(true).desc("Цветные ники и сообщения. Без них весь чат белый.");
      this.toggle("Ссылки", var1.chatLinks()).standard(true).desc("Ссылки в сообщениях можно открыть кликом.");
      this.toggle("Спрашивать о ссылке", var1.chatLinksPrompt()).standard(true).desc("Перед открытием ссылки игра спросит подтверждение.");
      this.share("Непрозрачность текста", var1.chatOpacity(), 1.0).desc("Насколько плотный текст чата.");
      this.share("Фон текста", var1.textBackgroundOpacity(), 0.5).desc("Тёмная подложка под строками чата.");
      this.share("Размер текста", var1.chatScale(), 1.0).desc("Размер букв чата.");
      this.share("Межстрочный интервал", var1.chatLineSpacing(), 0.0).desc("Расстояние между строками чата.");
      this.slider(
            "Задержка чата",
            () -> (Double)var1.chatDelay().get(),
            var1x -> setOpt(var1.chatDelay(), var1x),
            0.0,
            6.0,
            0.1,
            var0 -> var0 < 0.05 ? "Выкл" : String.format(Locale.ROOT, "%.1f с", var0)
         )
         .reset(() -> setOpt(var1.chatDelay(), 0.0))
         .desc("Пауза между появлением сообщений, чтобы успевать читать поток.");
      this.slider(
            "Ширина",
            () -> (Double)var1.chatWidth().get(),
            var1x -> setOpt(var1.chatWidth(), var1x),
            0.0,
            1.0,
            0.01,
            var0 -> (int)Math.floor(var0 * 280.0 + 40.0) + " пикс."
         )
         .reset(() -> setOpt(var1.chatWidth(), 1.0))
         .desc("Ширина окна чата.");
      this.slider(
            "Высота открытого",
            () -> (Double)var1.chatHeightFocused().get(),
            var1x -> setOpt(var1.chatHeightFocused(), var1x),
            0.0,
            1.0,
            0.01,
            var0 -> (int)Math.floor(var0 * 160.0 + 20.0) + " пикс."
         )
         .reset(() -> setOpt(var1.chatHeightFocused(), 1.0))
         .desc("Высота чата, пока он открыт клавишей.");
      this.slider(
            "Высота закрытого",
            () -> (Double)var1.chatHeightUnfocused().get(),
            var1x -> setOpt(var1.chatHeightUnfocused(), var1x),
            0.0,
            1.0,
            0.01,
            var0 -> (int)Math.floor(var0 * 160.0 + 20.0) + " пикс."
         )
         .reset(() -> setOpt(var1.chatHeightUnfocused(), 0.4375))
         .desc("Высота новых сообщений поверх игры.");
      this.toggle("Подсказки команд", var1.autoSuggestions()).standard(true).desc("Список подсказок при наборе команды через /.");
      this.toggle("Скрывать совпавшие ники", var1.hideMatchedNames())
         .standard(true)
         .desc("Скрывает сообщения игроков, которых ты добавил в скрытые, даже если сервер пишет их по-своему.");
      this.toggle("Малый экран отладки", var1.reducedDebugInfo()).standard(false).desc("Экран F3 без координат и подробностей.");
      this.toggle("Защищённый чат", var1.onlyShowSecureChat())
         .standard(false)
         .desc("Показывать только сообщения с подписью Mojang. На сервере FrontPole лучше выключить.");
      this.toggle("Ник в списке сервера", var1.allowServerListing()).standard(true).desc("Твой ник виден в списке игроков при наведении на сервер в меню.");
   }

   private void access() {
      Options var1 = this.minecraft.options;
      this.cycle(
            "Диктор",
            () -> {
               return switch ((NarratorStatus)var1.narrator().get()) {
                  case OFF -> "Выкл";
                  case ALL -> "Озвучивает всё";
                  case CHAT -> "Только чат";
                  default -> "Только система";
               };
            },
            var1x -> setOpt(
               var1.narrator(),
               NarratorStatus.values()[Math.floorMod(((NarratorStatus)var1.narrator().get()).ordinal() + var1x, NarratorStatus.values().length)]
            )
         )
         .reset(() -> setOpt(var1.narrator(), NarratorStatus.OFF))
         .desc("Озвучка текста системным голосом Windows.");
      this.toggle("Контрастный режим", var1.highContrast()).standard(false).desc("Контрастные кнопки и окна игры. Ресурсы перезагрузятся.");
      this.cycle(
            "Подложка текста", () -> var1.backgroundForChatOnly().get() ? "Чат" : "Везде", var1x -> setOpt(var1.backgroundForChatOnly(), !(Boolean)var1.backgroundForChatOnly().get())
         )
         .reset(() -> setOpt(var1.backgroundForChatOnly(), true))
         .desc("Тёмная подложка только под чатом или под всеми надписями игры.");
      this.slider(
            "Время уведомлений",
            () -> (Double)var1.notificationDisplayTime().get(),
            var1x -> setOpt(var1.notificationDisplayTime(), var1x),
            0.5,
            10.0,
            0.1,
            var0 -> String.format(Locale.ROOT, "x%.1f", var0)
         )
         .reset(() -> setOpt(var1.notificationDisplayTime(), 1.0))
         .desc("Сколько держатся всплывающие уведомления игры.");
      this.share("Пульсация темноты", var1.darknessEffectScale(), 1.0).desc("Насколько пульсирует экран от эффекта темноты.");
      this.share("Наклон при уроне", var1.damageTiltStrength(), 1.0).desc("Как сильно дёргает камеру при попадании.");
      this.toggle("Скрыть вспышки молний", var1.hideLightningFlash()).standard(false).desc("Небо не вспыхивает при молнии (сама молния видна).");
      this.toggle("Тёмный экран загрузки", var1.darkMojangStudiosBackground()).standard(false).desc("Чёрный фон вместо красного при загрузке ресурсов.");
      this.slider(
            "Вращение фона меню",
            () -> (Double)var1.panoramaSpeed().get(),
            var1x -> setOpt(var1.panoramaSpeed(), var1x),
            0.01,
            1.0,
            0.01,
            FLPVControlsScreen::pct
         )
         .reset(() -> setOpt(var1.panoramaSpeed(), 1.0))
         .desc("Как быстро крутится фон главного меню.");
   }

   private void mods() {
      ArrayList<IModInfo> var1 = new ArrayList<>(ModList.get().getMods());
      var1.sort(Comparator.comparing(var0 -> var0.getDisplayName().toLowerCase(Locale.ROOT)));

      for (IModInfo var3 : var1) {
         String var4 = var3.getModId();
         if (!var4.equals("minecraft")
            && !var4.equals("forge")
            && !var4.equals("flpv")
            && !var4.equals("fpsvo")
            && (!var4.equals("oculus") && !var4.equals("iris") || FLPVSettingsHide.allowed())) {
            Optional var5 = ConfigScreenHandler.getScreenFactoryFor(var3);
            if (!var5.isEmpty()) {
               BiFunction var6 = (BiFunction)var5.get();
               this.button(var3.getDisplayName(), () -> {
                  try {
                     this.minecraft.setScreen((Screen)var6.apply(this.minecraft, this));
                  } catch (Throwable var4x) {
                     FLPV.LOGGER.warn("[FLPV] config screen of {}: {}", var4, var4x.toString());
                  }
               }).desc("Собственные настройки мода «" + var3.getDisplayName() + "».");
            }
         }
      }

      this.button("Экран клавиш Minecraft…", () -> this.minecraft.setScreen(vanilla(this)))
         .wide()
         .desc("Обычный экран клавиш игры. Всё то же самое есть в «Управление» › «Привязка клавиш».");
      if (FLPVSettingsHide.allowed()) {
         this.button("Наборы ресурсов и экран Minecraft…", () -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options)))
            .wide()
            .desc("Обычный экран настроек игры: наборы ресурсов, шейдеры и всё остальное.");
      }
   }

   private void frontPole() {
      this.section("Интерфейс", "Интерфейс и HUD");
      this.toggle("Векторный шрифт", UiFont::wanted, () -> UiFont.set(!UiFont.wanted()))
         .standard(true)
         .when(UiFont::available, "нет шрифта Bahnschrift")
         .desc("Гладкий шрифт интерфейса: при маленьком окне буквы просто уменьшаются, а не рассыпаются на пиксели. Выключи, чтобы вернуть пиксельный.");
      this.cycle("Миникарта", () -> MinimapHud.enabled() ? (int)MinimapHud.view() + " блоков" : "Выкл", MinimapHud::step)
         .desc("Миникарта в углу и сколько блоков она показывает. В игре то же самое клавишей миникарты.");
      this.toggle("Плашка захвата", FLPVHudPrefs::capturePlate, FLPVHudPrefs::toggleCapturePlate).standard(true).desc("Полоса захвата квадрата сверху экрана.");
      this.toggle("Таймер вайпа", FLPVHudPrefs::wipeBar, FLPVHudPrefs::toggleWipeBar)
         .standard(true)
         .desc("Сколько осталось до конца вайпа и до следующей фазы.");
      this.toggle("Скорборд справа", FLPVScoreboardRenderer::isVisible, () -> FLPVScoreboardRenderer.setVisible(!FLPVScoreboardRenderer.isVisible()))
         .standard(true)
         .desc("Таблица справа: сторона, деньги, очки.");
      this.toggle("Задания слева сверху", () -> !FLPVRecruitPathHud.hidden(), () -> FLPVRecruitPathHud.setHidden(!FLPVRecruitPathHud.hidden()))
         .standard(true)
         .desc("Путь новобранца и текущее задание.");
      this.toggle("Чистый экран в технике", FLPVHudPrefs::cleanCockpit, FLPVHudPrefs::toggleCleanCockpit)
         .standard(true)
         .desc(
            "За рулём, у орудия и в кабине самолёта скорборд, таймер вайпа и текст задания убираются и появляются снова, когда выйдешь. Скорость и топливо на приборах, на экране их показывает Tab."
         );
      this.toggle("Подсказки при посадке", FLPVVehicleHintsHud::enabled, FLPVVehicleHintsHud::toggle)
         .standard(true)
         .desc(
            "В первый раз на каждом месте каждого типа техники (машина, гусеничная, вертолёт, самолёт, орудие; водитель, стрелок, пассажир) справа внизу показываются его клавиши."
         );
      long[] var1 = new long[]{0L};
      this.button("Показать подсказки снова", () -> {
         FLPVVehicleHintsHud.resetSeen();
         var1[0] = System.currentTimeMillis();
      }).desc("Подсказки по клавишам техники снова покажутся при следующей посадке на каждое место.").value = () -> System.currentTimeMillis() - var1[0]
            < 2500L
         ? "готово"
         : "";
      this.section("Шейдеры", "Шейдеры и эффекты");
      this.toggle("Шейдеры FP", FLPVShaderPack::on, FLPVShaders::toggle)
         .when(FLPVShaderPack::oculusLoaded, "нужен мод Oculus")
         .desc("Пак шейдеров сервера: свет, тени, снег и туман бури. Нагружает видеокарту сильнее всего.");
      this.cycle("Улучшение картинки", FLPVControlsScreen::pictureName, var0 -> {
            for (int var1x = 0; var1x < Math.floorMod(var0, 4); var1x++) {
               FLPVShaders.cycleQuality();
            }
         })
         .when(() -> !FLPVShaders.packMode(), "у шейдеров своя обработка")
         .desc("Лёгкая обработка без шейдеров: резкость, цвет и дымка. При включённых шейдерах не действует.");
      this.toggle("Следы на снегу и земле", Footprints::enabled, () -> Footprints.setEnabled(!Footprints.enabled()))
         .standard(true)
         .desc("Лёгкие следы ног на снегу, земле и дёрне. Плавно исчезают за 30 минут, пропадают, если их замело. Без них немного больше кадров в толпе.");
      this.ivfNumber("Марево от жара", "HEAT_HAZE", 0.1, 0.0, 2.0, "Дрожание воздуха за выхлопом, двигателями и пожарами. 0 выключает и даёт кадры.");
      this.section("Оптимизация", "Оптимизация");
      this.link("Дальность, частота кадров, частицы: настройки графики…", 0)
         .wide()
         .desc("Эти строки есть у самой игры и стоят на её странице. Сильнее всего на кадры влияют дальность прорисовки и шейдеры.");
      this.optimization();
      if (IvfClientOptions.available()) {
         this.vehicles();
      }

      this.section("Звук", "Звук, голос и рация");
      this.ivfNumber("Двигатели", "ENGINE_VOLUME", 0.05, 0.0, 2.0, "Громкость моторов машин, танков и вертолётов.");
      this.ivfNumber("Оружие техники", "WEAPON_VOLUME", 0.05, 0.0, 2.0, "Громкость пушек и пулемётов техники.");
      this.ivfToggle("Задержка звука вдали", "SOUND_DELAY", "Далёкий выстрел слышно позже вспышки, как в жизни.");
      this.ivfToggle("Глухой звук вдали", "DISTANT_SOUND_FILTER", "Далёкие звуки глуше и без высоких частот.");
      this.slider(
            "Уведомления и рация", () -> FLPVHudPrefs.alertVolume(), var0 -> FLPVHudPrefs.setAlertVolume((float)var0), 0.0, 1.0, 0.1, FLPVControlsScreen::pct
         )
         .reset(() -> FLPVHudPrefs.setAlertVolume(0.7F))
         .desc("Сигналы рации, мессенджера и уведомлений планшета.");
      this.toggle("Писк при оглушении", FLPVHudPrefs::stunRing, FLPVHudPrefs::toggleStunRing)
         .standard(true)
         .desc("Звон в ушах после близкого взрыва. Проходит за 10 секунд.");
      this.button("Микрофон и голосовой чат: быстрая настройка…", FirstSetup::open)
         .wide()
         .when(() -> this.minecraft.level != null, "только на сервере или в мире")
         .desc("Микрофон, динамики, клавиша рации, готовые наборы графики и поле зрения на одном экране.");

      for (String var5 : new String[]{"key.push_to_talk", "key.flpv.squad_radio", "key.flpv.commander_radio"}) {
         for (KeyMapping var9 : this.minecraft.options.keyMappings) {
            if (var5.equals(var9.getName())) {
               this.keyRow(var9);
            }
         }
      }

      this.section("Клавиши", "Клавиши");
      this.button("Клавиши FrontPole…", () -> this.keys(2)).desc("Планшет, рация, голосовой чат, метки, миникарта, фонарь и другие наши клавиши.");
      this.button("Клавиши техники…", () -> this.keys(3)).desc("Машины, танки, самолёты и вертолёты.");
      this.findClashes();
   }

   private void optimization() {
      if (PerfModsOptions.voxy()) {
         this.head("Voxy: дальние чанки");
         this.toggle("Дальняя прогрузка", PerfModsOptions::voxyFar, () -> PerfModsOptions.setVoxyFar(!PerfModsOptions.voxyFar()))
            .desc(
               "За обычной дальностью рисуются упрощённые дальние чанки (LOD) на километры. Шейдеры не включает и не выключает. Нагружает видеокарту, память и диск; без неё больше кадров."
            );
         this.toggle("Voxy целиком", PerfModsOptions::voxyEnabled, () -> PerfModsOptions.setVoxyEnabled(!PerfModsOptions.voxyEnabled()))
            .desc("Выключает Voxy полностью: не строит дальние чанки, не читает их с диска и не держит память. Включение запускает его снова в этом мире.");
         this.slider(
               "Дальность Voxy",
               () -> PerfModsOptions.voxyDistance(),
               var0 -> PerfModsOptions.setVoxyDistance((int)var0),
               1.0,
               64.0,
               1.0,
               var0 -> (int)var0 * 32 + " чанков"
            )
            .reset(() -> PerfModsOptions.setVoxyDistance(16))
            .when(PerfModsOptions::voxyFar, "дальняя прогрузка выключена")
            .desc("Как далеко рисуются дальние чанки. Меньше значит больше кадров и меньше памяти видеокарты.");
         this.slider("Детальность вдали", PerfModsOptions::voxyDetail, PerfModsOptions::setVoxyDetail, 0.0, 1.0, 0.01, FLPVControlsScreen::pct)
            .reset(() -> PerfModsOptions.setVoxyDetail(1.0 - Math.log(2.2857142857142856) / Math.log(9.142857142857142)))
            .when(PerfModsOptions::voxyFar, "дальняя прогрузка выключена")
            .desc("Насколько подробно рисуются дальние чанки. Меньше значит грубее вдали, но больше кадров.");
         this.toggle("Строить дальние чанки", PerfModsOptions::voxyIngest, () -> PerfModsOptions.setVoxyIngest(!PerfModsOptions.voxyIngest()))
            .desc("Новые загруженные чанки превращаются в дальние. Выключи, чтобы снять нагрузку с процессора: вдали останется то, что уже построено.");
         int var1 = Math.max(1, Runtime.getRuntime().availableProcessors());
         this.slider(
               "Потоки Voxy",
               () -> PerfModsOptions.voxyThreads(),
               var0 -> PerfModsOptions.setVoxyThreads((int)var0),
               1.0,
               var1 * 2,
               1.0,
               var0 -> String.valueOf((int)var0)
            )
            .reset(() -> PerfModsOptions.setVoxyThreads(Math.max(1, var1 / 2)))
            .desc("Сколько потоков процессора строят дальние чанки. Меньше значит меньше подлагиваний в бою, но дальние чанки строятся дольше.");
      }

      if (PerfModsOptions.hasEmbeddium()) {
         this.head("Embeddium");
         this.embToggle(
            "Отсечение скрытых сущностей",
            "performance",
            "useEntityCulling",
            false,
            "Не рисует мобов и игроков за стенами, которых всё равно не видно. Даёт кадры в городе."
         );
         this.embToggle("Отсечение чанков в тумане", "performance", "useFogOcclusion", true, "Не строит чанки, целиком скрытые туманом. Сам туман остаётся.");
         this.embToggle("Отсечение невидимых граней", "performance", "useBlockFaceCulling", true, "Не рисует грани блоков, повёрнутые от камеры.");
         this.embToggle(
            "Анимировать только видимое",
            "performance",
            "animateOnlyVisibleTextures",
            false,
            "Анимированные текстуры (вода, огонь) обновляются только на экране."
         );
         this.embToggle(
            "Откладывать обновления",
            "performance",
            "alwaysDeferChunkUpdates",
            true,
            "Изменения блоков строятся в фоне: меньше просадок кадров, но сломанный блок может мигнуть."
         );
         this.embToggle(
            "Сортировка прозрачного",
            "performance",
            "useTranslucentFaceSorting",
            true,
            "Правильный порядок стекла и воды. Без неё немного больше кадров, прозрачное может мерцать."
         );
         int var2 = Math.max(1, Runtime.getRuntime().availableProcessors());
         this.slider(
               "Потоки сборки чанков",
               () -> PerfModsOptions.embInt("performance", "chunkBuilderThreads"),
               var0 -> PerfModsOptions.setEmbInt("performance", "chunkBuilderThreads", (int)var0, false),
               0.0,
               var2,
               1.0,
               var0 -> var0 < 0.5 ? "Авто" : String.valueOf((int)var0)
            )
            .reset(() -> PerfModsOptions.setEmbInt("performance", "chunkBuilderThreads", 0, false))
            .desc("Сколько потоков строят чанки. Авто подбирает само. Действует после перезапуска игры.");
         this.slider(
               "Кадры наперёд",
               () -> PerfModsOptions.embInt("advanced", "cpuRenderAheadLimit"),
               var0 -> PerfModsOptions.setEmbInt("advanced", "cpuRenderAheadLimit", (int)var0, false),
               0.0,
               9.0,
               1.0,
               var0 -> String.valueOf((int)var0)
            )
            .reset(() -> PerfModsOptions.setEmbInt("advanced", "cpuRenderAheadLimit", 3, false))
            .desc("Сколько кадров процессор готовит заранее. Меньше значит меньше задержка мыши, больше значит ровнее кадры.");
         this.embQualityRow("Качество погоды", "weatherQuality", false, "Детальный дождь и снег ванильной погоды.");
         this.embQualityRow("Качество листвы", "leavesQuality", true, "Прозрачная листва. Быстро: листва сплошная, кадров больше.");
         this.button("Экран видео Embeddium…", () -> this.minecraft.setScreen(new VideoSettingsScreen(this, this.minecraft.options)))
            .wide()
            .desc("Собственный экран Embeddium и его дополнений со всеми их параметрами.");
      }

      if (PerfModsOptions.hasExtra()) {
         this.head("Sodium Extra");
         this.extraToggle(
            "Анимации текстур", "animationSettings", "animation", "Все анимированные текстуры (вода, лава, огонь). Без них немного больше кадров."
         );
         this.extraToggle("Брызги дождя", "particleSettings", "rainSplash", "Частицы капель на земле в дождь.");
         this.extraToggle("Частицы разрушения", "particleSettings", "blockBreak", "Осколки при сломанном блоке и взрыве.");
         this.extraToggle("Частицы трещин блока", "particleSettings", "blockBreaking", "Крошки, пока ломаешь блок.");
      }

      if (PerfModsOptions.hasDynFps()) {
         this.head("Кадры в фоне (Dynamic FPS)");
         this.toggle("Снижать кадры в фоне", PerfModsOptions::dynFpsEnabled, () -> PerfModsOptions.setDynFpsEnabled(!PerfModsOptions.dynFpsEnabled()))
            .desc("Когда окно игры неактивно или свёрнуто, кадров меньше: компьютер не греется зря.");
         this.dynFpsRow("В неактивном окне", "UNFOCUSED", "Сколько кадров, пока ты в другом окне.");
         this.dynFpsRow("В свёрнутом окне", "INVISIBLE", "Сколько кадров, пока игра свёрнута.");
         this.dynFpsRow("При бездействии", "ABANDONED", "Сколько кадров, если долго не трогаешь мышь и клавиатуру.");
         this.slider(
               "Бездействие через",
               () -> PerfModsOptions.dynFpsIdle() / 60.0,
               var0 -> PerfModsOptions.setDynFpsIdle((int)Math.round(var0 * 60.0)),
               0.0,
               30.0,
               1.0,
               var0 -> var0 < 0.5 ? "Никогда" : (int)var0 + " мин"
            )
            .when(PerfModsOptions::dynFpsEnabled, "снижение кадров выключено")
            .desc("Через сколько минут без движения игра считается брошенной.");
      }
   }

   private void vehicles() {
      this.section("Техника", "Техника: камера и кабина");
      this.ivfNumber("Дистанция камеры", "CHASE_DISTANCE", 0.1, 0.5, 2.5, "Как далеко камера за техникой от третьего лица.");
      this.ivfToggle("Возврат камеры за технику", "CHASE_RECENTER", "Камера сама встаёт за корму, когда не крутишь мышью.");
      DoubleValue var1 = IvfClientOptions.number("CHASE_RECENTER_DELAY");
      if (var1 != null) {
         this.slider("Задержка возврата", var1::get, var1x -> var1.set(var1x), 0.3, 10.0, 0.1, var0 -> String.format(Locale.ROOT, "%.1f с", var0))
            .reset(() -> var1.set((Double)var1.getDefault()))
            .desc("Через сколько секунд без движения мыши камера встаёт за технику.");
      }

      this.ivfToggle("Обзор шире на скорости", "CHASE_FOV_KICK", "На большой скорости угол обзора растёт.");
      this.ivfNumber("Тряска от орудия", "WEAPON_SHAKE", 0.1, 0.0, 2.0, "Как сильно трясёт камеру при выстреле пушки.");
      this.ivfNumber("Наклон головы на разгоне", "BODY_INERTIA", 0.1, 0.0, 2.0, "Голова подаётся назад на разгоне и вперёд на торможении. Ноль выключает.");
      this.ivfToggle("Блок лишних клавиш", "COCKPIT_KEY_GUARD", "В технике не срабатывают клавиши, мешающие вождению (инвентарь, эмоции).");
      this.ivfNumber("Яркость фар", "HEADLIGHT_STRENGTH", 0.1, 0.2, 2.0, "Насколько ярко светят фары машин IVF.");
      this.head("Техника: приборы и подсказки");
      if (IvfHitPanelSwitch.available()) {
         this.toggle("Панель попаданий", IvfHitPanelSwitch::visible, IvfHitPanelSwitch::toggle)
            .desc("Схема техники с попаданиями по ней. Выключение убирает и повтор на экране.");
      } else {
         this.ivfToggle("Панель попаданий", "HIT_PANEL_VISIBLE", "Схема техники с попаданиями по ней.");
      }

      this.ivfToggle("Подсказки при наведении", "HOVER_HINTS", "Подсказка, когда смотришь на технику или место в ней.");
      this.ivfToggle("Подсказки пилоту", "FLIGHT_HINTS", "Строка над компасом в кабине самолёта: что делать дальше и какой клавишей.");
      this.ivfToggle("Приборная панель", "DASHBOARD_VISIBLE", "Скорость, обороты, топливо и состояние в углу экрана.");
      IntValue var2 = IvfClientOptions.integer("DASHBOARD_SCALE");
      if (var2 != null) {
         this.cycle("Размер приборов", () -> "x" + var2.get(), var1x -> {
            var2.set(clampI((Integer)var2.get() + var1x, 1, 4));
            IvfClientOptions.save();
         }).reset(() -> var2.set((Integer)var2.getDefault())).desc("Во сколько раз увеличена приборная панель, от x1 до x4. Правая кнопка мыши уменьшает.");
      }

      EnumValue var3 = IvfClientOptions.choice("DASHBOARD_CORNER");
      if (var3 != null) {
         this.cycle("Угол приборов", () -> cornerName((Enum<?>)var3.get()), var1x -> {
            IvfClientOptions.cycle(var3, var1x);
            IvfClientOptions.save();
         }).desc("В каком углу экрана стоит приборная панель.");
      }
   }

   private void embToggle(String var1, String var2, String var3, boolean var4, String var5) {
      this.toggle(var1, () -> PerfModsOptions.embBool(var2, var3), () -> PerfModsOptions.setEmbBool(var2, var3, !PerfModsOptions.embBool(var2, var3), var4))
         .desc(var5);
   }

   private void embQualityRow(String var1, String var2, boolean var3, String var4) {
      this.cycle(var1, () -> {
         String var1x = PerfModsOptions.embQuality(var2);

         return switch (var1x) {
            case "FANCY" -> "Детально";
            case "FAST" -> "Быстро";
            default -> "Как в графике";
         };
      }, var2x -> PerfModsOptions.cycleEmbQuality(var2, var2x, var3)).desc(var4);
   }

   private void extraToggle(String var1, String var2, String var3, String var4) {
      this.toggle(var1, () -> PerfModsOptions.extraBool(var2, var3), () -> PerfModsOptions.setExtraBool(var2, var3, !PerfModsOptions.extraBool(var2, var3)))
         .desc(var4);
   }

   private void dynFpsRow(String var1, String var2, String var3) {
      this.slider(
            var1,
            () -> PerfModsOptions.dynFpsTarget(var2),
            var1x -> PerfModsOptions.setDynFpsTarget(var2, (int)var1x),
            -1.0,
            60.0,
            1.0,
            var0 -> var0 < -0.5 ? "Без предела" : (var0 < 0.5 ? "Не рисовать" : (int)var0 + " FPS")
         )
         .when(PerfModsOptions::dynFpsEnabled, "снижение кадров выключено")
         .desc(var3);
   }

   private static DoubleValue taczZoom() {
      try {
         return Class.forName("com.tacz.guns.config.client.ZoomConfig").getField("ZOOM_SENSITIVITY_BASE_MULTIPLIER").get(null) instanceof DoubleValue var1
            ? var1
            : null;
      } catch (Throwable var2) {
         return null;
      }
   }

   private void ivfToggle(String var1, String var2, String var3) {
      BooleanValue var4 = IvfClientOptions.bool(var2);
      if (var4 != null) {
         this.toggle(var1, var4::get, () -> {
            var4.set(!(Boolean)var4.get());
            IvfClientOptions.save();
         }).standard((Boolean)var4.getDefault()).desc(var3);
      }
   }

   private void ivfNumber(String var1, String var2, double var3, double var5, double var7, String var9) {
      DoubleValue var10 = IvfClientOptions.number(var2);
      if (var10 != null) {
         this.slider(var1, var10::get, var1x -> var10.set(var1x), var5, var7, var3, FLPVControlsScreen::pct)
            .reset(() -> var10.set((Double)var10.getDefault()))
            .desc(var9);
      }
   }

   private static String cornerName(Enum<?> var0) {
      String var1 = var0.name();

      return switch (var1) {
         case "BOTTOM_LEFT" -> "Слева снизу";
         case "BOTTOM_RIGHT" -> "Справа снизу";
         case "TOP_LEFT" -> "Слева сверху";
         case "TOP_RIGHT" -> "Справа сверху";
         default -> var0.name();
      };
   }

   private static int group(String var0) {
      return GAME_KEYS.contains(var0) ? 1 : (OUR_KEYS.contains(var0) ? 2 : (var0.startsWith("key.categories.ivf") ? 3 : 4));
   }

   private static String categoryName(String var0) {
      return switch (var0) {
         case "key.categories.flpv" -> "FrontPole";
         case "key.categories.inbound" -> "FrontPole: пульт запуска";
         case "key.categories.ivf" -> "Техника";
         default -> I18n.get(var0, new Object[0]);
      };
   }

   private static boolean hidden(KeyMapping var0) {
      return var0 == OpZoom.KEY && !OpZoom.allowed();
   }

   private static String keyName(KeyMapping var0) {
      return var0.isUnbound() ? "—" : var0.getTranslatedKeyMessage().getString();
   }

   private void keysTab() {
      String var1 = this.query.trim().toLowerCase(Locale.ROOT);
      LinkedHashMap var2 = new LinkedHashMap();

      for (KeyMapping var6 : this.minecraft.options.keyMappings) {
         if (!hidden(var6)
            && (this.keyTab == 0 || group(var6.getCategory()) == this.keyTab)
            && (
               var1.isEmpty()
                  || action(var6).toLowerCase(Locale.ROOT).contains(var1)
                  || categoryName(var6.getCategory()).toLowerCase(Locale.ROOT).contains(var1)
                  || keyName(var6).toLowerCase(Locale.ROOT).equals(var1)
            )) {
            ((Map<String, List<KeyMapping>>)var2).computeIfAbsent(var6.getCategory(), var0 -> new ArrayList<>()).add(var6);
         }
      }

      ArrayList<String> var9 = new ArrayList<>(var2.keySet());
      var9.sort(
         Comparator.comparingInt(FLPVControlsScreen::group)
            .thenComparingInt(var0 -> var0.equals("key.categories.ivf") ? -2 : Math.max(GAME_KEYS.indexOf(var0), OUR_KEYS.indexOf(var0)))
            .thenComparing(var0 -> categoryName(var0).toLowerCase(Locale.ROOT))
      );

      for (String var11 : var9) {
         this.head(categoryName(var11));
         List<KeyMapping> var12 = (List<KeyMapping>)var2.get(var11);
         var12.sort(Comparator.comparing(var0 -> action(var0).toLowerCase(Locale.ROOT)));

         for (KeyMapping var8 : var12) {
            this.keyRow(var8);
         }
      }

      this.findClashes();
   }

   private void findClashes() {
      this.clashes.clear();
      KeyMapping[] var1 = this.minecraft.options.keyMappings;

      for (KeyMapping var5 : var1) {
         if (!var5.isUnbound() && !hidden(var5)) {
            StringBuilder var6 = new StringBuilder();
            int var7 = 0;

            for (KeyMapping var11 : var1) {
               if (var11 != var5 && !hidden(var11) && var11.same(var5) && var5.getKeyConflictContext().conflicts(var11.getKeyConflictContext())) {
                  if (++var7 <= 4) {
                     var6.append(var7 > 1 ? ", " : "").append(action(var11));
                  }
               }
            }

            if (var7 > 4) {
               var6.append(" и ещё ").append(var7 - 4);
            }

            if (var7 > 0) {
               this.clashes.put(var5, var6.toString());
            }
         }
      }
   }

   private void keys(int var1) {
      this.go(3, null);
      if (this.tab == 3 && this.keyTab != var1) {
         this.keyTab = var1;
         this.build();
      }
   }

   private void build() {
      this.rows.clear();
      this.sections.clear();
      this.dragging = this.hover = null;
      this.focus = this.jump = -1;
      this.armedAt = 0L;
      this.chipX = this.chipW = new float[0];
      this.search = null;
      switch (this.tab) {
         case 0:
            this.graphics();
            break;
         case 1:
            this.sound();
            break;
         case 2:
            this.controls();
            break;
         case 3:
            this.keysTab();
            break;
         case 4:
         case 6:
         default:
            this.frontPole();
            break;
         case 5:
            this.chatTab();
            break;
         case 7:
            this.mainPage();
            break;
         case 8:
            this.mouse();
            break;
         case 9:
            this.skin();
            break;
         case 10:
            this.access();
            break;
         case 11:
            this.mods();
      }

      this.layout();
      this.scroll = 0.0F;
      if (this.tab == 6) {
         this.toSection("Оптимизация");
      }

      this.shown = this.scroll;
   }

   private void layout() {
      float var1 = 0.0F;
      float var2 = 0.0F;
      boolean var3 = false;

      for (FLPVControlsScreen.Row var5 : this.rows) {
         boolean var6 = var5.wide || var5.kind == 0 || var5.kind == 4;
         var5.h = var5.kind == 0 ? 13.0F : (var5.kind == 4 ? 18.0F : (var5.note.isEmpty() ? 20.0F : 27.0F));
         if (var3 && !var6) {
            var5.y = var2;
            var5.col = 1;
            var3 = false;
         } else {
            var2 = var1 + var5.gap;
            var5.y = var2;
            var5.col = var6 ? 2 : 0;
            var1 = var2 + var5.h + (var5.kind == 4 ? 2.0F : 4.0F);
            var3 = !var6;
         }
      }

      this.total = var1 - 4.0F;
   }

   private void toSection(String var1) {
      for (int var2 = 0; var2 < this.sections.size(); var2++) {
         if (this.sections.get(var2).chip.equals(var1)) {
            this.scroll = Math.max(0.0F, this.sections.get(var2).y - 2.0F);
            this.jump = var2;
         }
      }
   }

   private static int page(int var0) {
      return var0 == 6 ? 4 : var0;
   }

   private void go(int var1, String var2) {
      if (!this.trail.isEmpty() && page((int)this.trail.peek()[0]) == page(var1)) {
         this.back();
      } else {
         this.trail.push(new float[]{this.tab, this.keyTab, this.scroll});
         this.tab = var1;
         this.keyTab = 0;
         this.query = "";
         this.typing = false;
         this.build();
         this.pageDir = 1;
         this.pageAt = System.currentTimeMillis();
      }

      if (var2 != null) {
         this.toSection(var2);
         this.shown = this.scroll;
      }
   }

   private void back() {
      if (this.trail.isEmpty()) {
         this.onClose();
      } else {
         float[] var1 = this.trail.pop();
         this.tab = (int)var1[0];
         this.keyTab = (int)var1[1];
         this.query = "";
         this.typing = false;
         this.build();
         this.scroll = this.shown = var1[2];
         this.jump = -1;
         this.pageDir = -1;
         this.pageAt = System.currentTimeMillis();
      }
   }

   protected void init() {
      float var1 = this.scroll;
      int var2 = this.focus;
      boolean var3 = this.openedAt == 0L;
      this.build();
      if (var3) {
         this.openedAt = System.currentTimeMillis();
      } else {
         this.scroll = this.shown = var1;
         this.focus = var2 < this.rows.size() + 2 ? var2 : -1;
      }
   }

   private void keysChanged() {
      KeyMapping.resetMapping();
      this.minecraft.options.save();
      this.findClashes();
   }

   private void saveAll() {
      this.minecraft.options.save();
      IvfClientOptions.save();
      PerfModsOptions.saveAll();
      DoubleValue var1 = taczZoom();
      if (var1 != null) {
         try {
            var1.save();
         } catch (Throwable var3) {
         }
      }
   }

   private FLPVPixelCanvas canvas(GuiGraphics var1) {
      Window var2 = this.minecraft.getWindow();
      double var3 = Math.floor(Math.min(var2.getWidth() / 320.0, var2.getHeight() / 240.0) * 2.0) / 2.0;
      float var5 = (float)Math.max(1.0, Math.min(var3, Math.max(2.0, var2.getGuiScale())));
      return FLPVPixelCanvas.anchored(var1, 0, 0, (int)(var2.getWidth() / var5), (int)(var2.getHeight() / var5), var5);
   }

   private FLPVControlsScreen.Geo geo(FLPVPixelCanvas var1) {
      boolean var2 = this.tab == 7 || this.tab == 2 || this.tab == 9;
      float var3 = Math.min(var2 ? 150.0F : 190.0F, (float)Math.floor((var1.designW - (var2 ? 30 : 46)) / 2.0F));
      float var4 = this.tab == 3 ? Math.min(360, var1.designW - 36) : var3 * 2.0F + 10.0F;
      float var5 = (float)Math.floor((var1.designW - var4) / 2.0F);
      float var6 = var1.designH - 28;
      if (var2) {
         float var7 = Math.max(32, var1.designH / 6 - 12);
         float var8 = var7 + this.total;
         return var8 + 12.0F <= var6
            ? new FLPVControlsScreen.Geo(var5, var3, var4, var7, var8, var8 + 12.0F, false)
            : new FLPVControlsScreen.Geo(var5, var3, var4, var7, var6 - 8.0F, var6, true);
      } else {
         return new FLPVControlsScreen.Geo(var5, var3, var4, this.tab != 3 && this.sections.isEmpty() ? 32.0F : 52.0F, var6 - 8.0F, var6, true);
      }
   }

   private float rowX(FLPVControlsScreen.Geo var1, FLPVControlsScreen.Row var2) {
      return var2.col == 1 ? var1.x + var1.colW + 10.0F : var1.x;
   }

   private float rowW(FLPVControlsScreen.Geo var1, FLPVControlsScreen.Row var2) {
      return var2.col == 2 ? var1.w : var1.colW;
   }

   private float rowY(FLPVControlsScreen.Geo var1, FLPVControlsScreen.Row var2) {
      return var1.top + var1.pad() + var2.y - this.shown;
   }

   private void clampScroll(FLPVControlsScreen.Geo var1) {
      this.scroll = Math.max(0.0F, Math.min(this.scroll, Math.max(0.0F, this.total - var1.view())));
   }

   private boolean canReset() {
      if (this.tab != 7 && this.tab != 2 && this.tab != 9) {
         for (FLPVControlsScreen.Row var2 : this.rows) {
            if (var2.reset != null || var2.key != null && this.tab == 3) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private float[] foot(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, int var3) {
      if (!this.canReset()) {
         return new float[]{(var1.designW - Math.min(200.0F, var2.w)) / 2.0F, Math.min(200.0F, var2.w)};
      } else {
         float var4 = Math.min(150.0F, (var2.w - 10.0F) / 2.0F);
         float var5 = (var1.designW - 2.0F * var4 - 10.0F) / 2.0F;
         return new float[]{var3 == 0 ? var5 + var4 + 10.0F : var5, var4};
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      UiFont.enterCaps();

      try {
         this.renderBody(var1, var2, var3);
      } finally {
         UiFont.exitCaps();
      }
   }

   private static float ease(float var0, boolean var1, float var2) {
      return var0 + ((var1 ? 1 : 0) - var0) * var2;
   }

   private void renderBody(GuiGraphics var1, int var2, int var3) {
      long var4 = System.currentTimeMillis();
      long var6 = System.nanoTime();
      float var8 = this.frameAt == 0L ? 0.016F : Math.min(0.1F, (float)(var6 - this.frameAt) / 1.0E9F);
      float var9 = 1.0F - (float)Math.exp(-var8 * 16.0F);
      this.frameAt = var6;
      float var10 = Math.min(1.0F, (float)(var4 - this.openedAt) / 180.0F);
      float var11 = Math.min(1.0F, (float)(var4 - this.pageAt) / 160.0F);
      float var12 = this.pageDir * 12 * (1.0F - var11) * (1.0F - var11);
      var1.fill(0, 0, this.width, this.height, Math.round((this.parent == null && this.minecraft.level != null ? 216 : 244) * var10) << 24 | 920586);
      FLPVPixelCanvas var13 = this.canvas(var1);
      FLPVControlsScreen.Geo var14 = this.geo(var13);
      this.clampScroll(var14);
      this.shown = !(Math.abs(this.scroll - this.shown) < 0.3F) && !this.barDrag
         ? this.shown + (this.scroll - this.shown) * (1.0F - (float)Math.exp(-var8 * 20.0F))
         : this.scroll;
      var13.begin();

      try {
         if (var14.band) {
            var13.alpha = var10;
            var13.rect(0.0F, var14.top, var13.designW + 1, var14.bottom - var14.top, 1879048192);
            var13.hLine(0.0F, var14.top, var13.designW + 1, -13423838);
            var13.hLine(0.0F, var14.bottom, var13.designW + 1, -13423838);
         }

         var13.alpha = var10 * var11;
         var13.text(
            TITLES[this.tab], var12, var14.band ? 9.0F : Math.max(10.0F, var14.top - 26.0F), var13.designW, 14.0F, FLPVPixelCanvas.Align.CENTER, 9.0F, -1055018
         );
         this.chips(var13, var14, var12, var2, var3);
         FLPVControlsScreen.Row var15 = this.list(var13, var14, var12, var2, var3, var9);
         this.bar(var13, var14, var2, var3);
         var13.alpha = var10;
         this.footer(var13, var14, var2, var3, var9, var4);
         if (var15 != this.hover) {
            this.hover = var15;
            this.hoverAt = var4;
         }

         FLPVControlsScreen.Row var16 = var15 != null
            ? var15
            : (this.keyboard && this.focus >= 0 && this.focus < this.rows.size() ? this.rows.get(this.focus) : null);

         for (FLPVControlsScreen.Row var18 : this.rows) {
            if (var18.key != null && var18.key == this.waiting) {
               var16 = var18;
            }
         }

         float var22 = var16 != null && var16.key != null && var16.key == this.waiting ? 1.0F : (float)(var4 - this.hoverAt - 350L) / 120.0F;
         if (var16 != null && this.dragging == null && var22 > 0.0F) {
            var13.alpha = var10 * Math.min(1.0F, var22);
            this.tip(var13, var14, var16);
         }
      } finally {
         var13.end();
      }
   }

   private static void clip(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4) {
      int var5 = Math.max(0, Math.round(var1 * var0.k));
      int var6 = Math.max(0, Math.round(var2 * var0.k));
      int var7 = Math.min(var0.fbW, Math.round(var3 * var0.k));
      int var8 = Math.min(var0.fbH, Math.round(var4 * var0.k));
      RenderSystem.enableScissor(var5, var0.fbH - var8, Math.max(0, var7 - var5), Math.max(0, var8 - var6));
   }

   private static void box(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5, boolean var6) {
      var0.rect(var1, var2, var3, var4, var6 ? FLPVPixelCanvas.mix(-15001837, -13884132, var5) : -15593459);
      var0.outlineThin(var1, var2, var3, var4, var6 ? FLPVPixelCanvas.mix(-12634581, -2307672, var5) : -13423838);
   }

   private void chips(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, float var3, int var4, int var5) {
      boolean var6 = this.tab == 3;
      int var7 = var6 ? KEY_CHIPS.length : this.sections.size();
      int var8 = var6 ? this.keyTab : this.jump;
      this.search = null;
      if (this.chipX.length != var7) {
         this.chipX = new float[var7];
         this.chipW = new float[var7];
      }

      if (var7 != 0) {
         if (!var6 && var8 < 0) {
            var8 = 0;

            for (int var9 = 0; var9 < var7; var9++) {
               if (this.sections.get(var9).y <= this.scroll + 12.0F) {
                  var8 = var9;
               }
            }

            if (this.scroll > 0.0F && this.scroll >= this.total - var2.view() - 1.0F) {
               var8 = var7 - 1;
            }
         }

         float var18 = var6 ? var2.w - 80.0F : var2.w;
         float var10 = 9.0F;
         float var11 = 4.0F;

         float var12;
         do {
            var10--;
            var12 = -var11;

            for (int var13 = 0; var13 < var7; var13++) {
               var12 += var1.textWidth(var6 ? KEY_CHIPS[var13] : this.sections.get(var13).chip, 5.6F) + var10 * 2.0F + var11;
            }
         } while (var12 > var18 && var10 > 2.0F);

         float var19 = var6 ? var2.x : var2.x + (var2.w - var12) / 2.0F;

         for (int var14 = 0; var14 < var7; var14++) {
            String var15 = var6 ? KEY_CHIPS[var14] : this.sections.get(var14).chip;
            this.chipX[var14] = var19;
            this.chipW[var14] = var1.textWidth(var15, 5.6F) + var10 * 2.0F;
            boolean var16 = var1.hit(var4, var5, var19, 31.0F, this.chipW[var14], 15.0F);
            var1.rect(var19 + var3, 31.0F, this.chipW[var14], 15.0F, var14 == var8 ? -13884132 : (var16 ? -13884132 : -15001837));
            var1.outlineThin(var19 + var3, 31.0F, this.chipW[var14], 15.0F, var14 == var8 ? -2307672 : (var16 ? -4478840 : -12634581));
            var1.text(
               var15,
               var19 + var3,
               31.0F,
               this.chipW[var14],
               15.0F,
               FLPVPixelCanvas.Align.CENTER,
               5.6F,
               var14 == var8 ? -990520 : (var16 ? -1055018 : -6056318)
            );
            var19 += this.chipW[var14] + var11;
         }

         if (var6) {
            float var20 = Math.min(130.0F, var2.x + var2.w - var19 - 4.0F);
            float var21 = var2.x + var2.w - var20;
            this.search = new float[]{var21, var20};
            boolean var22 = var1.hit(var4, var5, var21, 31.0F, var20, 15.0F);
            var1.rect(var21 + var3, 31.0F, var20, 15.0F, -15593459);
            var1.outlineThin(var21 + var3, 31.0F, var20, 15.0F, this.typing ? -2307672 : (var22 ? -4478840 : -12634581));
            String var17 = this.query;

            while (var17.length() > 1 && var1.textWidth(var17, 5.6F) > var20 - 14.0F) {
               var17 = var17.substring(1);
            }

            var1.text(
               this.query.isEmpty() && !this.typing ? "Поиск" : var17 + (this.typing && System.currentTimeMillis() / 500L % 2L == 0L ? "|" : ""),
               var21 + 6.0F + var3,
               31.0F,
               15.0F,
               5.6F,
               this.query.isEmpty() && !this.typing ? -9082020 : -1055018
            );
         }
      }
   }

   private FLPVControlsScreen.Row list(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, float var3, int var4, int var5, float var6) {
      FLPVControlsScreen.Row var7 = null;
      boolean var8 = var5 >= 0 && var1.hit(var4, var5, 0.0F, var2.top, var1.designW + 1, var2.bottom - var2.top);
      if (var2.band) {
         clip(var1, 0.0F, var2.top + 1.0F, var1.designW + 1, var2.bottom);
      }

      try {
         for (int var9 = 0; var9 < this.rows.size(); var9++) {
            FLPVControlsScreen.Row var10 = this.rows.get(var9);
            float var11 = this.rowX(var2, var10);
            float var12 = this.rowY(var2, var10);
            float var13 = this.rowW(var2, var10);
            if (!var2.band || !(var12 + var10.h <= var2.top) && !(var12 >= var2.bottom)) {
               boolean var14 = var10.kind != 0 && var8 && this.dragging == null && !this.barDrag && var1.hit(var4, var5, var11, var12, var13, var10.h);
               if (var14) {
                  var7 = var10;
               }

               this.row(var1, var2, var10, var11 + var3, var12, var13, var14 || var10 == this.dragging, this.keyboard && var9 == this.focus, var4, var5, var6);
            } else {
               var10.hot = var10.hotReset = 0.0F;
            }
         }

         if (this.rows.isEmpty()) {
            var1.text("Ничего не найдено", var3, var2.top + 20.0F, var1.designW, 14.0F, FLPVPixelCanvas.Align.CENTER, SIZES[0], -6056318);
         }
      } finally {
         if (var2.band) {
            RenderSystem.disableScissor();
         }
      }

      return var7;
   }

   private static String trim(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      if (var0.textWidth(var1, var2) <= var3) {
         return var1;
      } else {
         while (var1.length() > 1 && var0.textWidth(var1 + "…", var2) > var3) {
            var1 = var1.substring(0, var1.length() - 1);
         }

         return var1.stripTrailing() + "…";
      }
   }

   private static FLPVControlsScreen.Fit fit(FLPVPixelCanvas var0, FLPVControlsScreen.Row var1, String var2, float var3) {
      FLPVControlsScreen.Fit var4 = var1.fit;
      if (var4 != null && var4.room == var3 && var4.k == var0.k && var4.face == UiFont.generation() && var4.of.equals(var2)) {
         return var4;
      } else {
         String var5 = var2.isEmpty() ? var1.label : var1.label + ": ";
         float var6 = var3 - 8.0F;
         float var7 = SIZES[0];

         for (float var11 : SIZES) {
            if (var11 * var0.k < 8.5F) {
               break;
            }

            var7 = var11;
            if (var0.textWidth(var5 + var2, var11) <= var6) {
               break;
            }
         }

         String var12 = trim(var0, var2, var7, var6 * 0.7F);
         float var13 = var0.textWidth(var12, var7);
         boolean var14 = !var12.equals(var2);
         if (var0.textWidth(var5, var7) + var13 > var6) {
            var14 = true;
            var5 = trim(var0, var1.label, var7, var6 - var13 - (var2.isEmpty() ? 0.0F : var0.textWidth(": ", var7))) + (var2.isEmpty() ? "" : ": ");
         }

         float var15 = var0.textWidth(var5, var7);
         return var1.fit = new FLPVControlsScreen.Fit(var5, var12, var7, var15, var15 + var13, var14, var2, var3, var0.k, UiFont.generation());
      }
   }

   private static void line(FLPVPixelCanvas var0, FLPVControlsScreen.Fit var1, float var2, float var3, float var4, int var5, int var6) {
      var0.text(var1.name, var2, var3, var4, var1.size, var5);
      var0.text(var1.value, var2 + var1.nameW, var3, var4, var1.size, var6);
   }

   private void row(
      FLPVPixelCanvas var1,
      FLPVControlsScreen.Geo var2,
      FLPVControlsScreen.Row var3,
      float var4,
      float var5,
      float var6,
      boolean var7,
      boolean var8,
      int var9,
      int var10,
      float var11
   ) {
      if (var3.kind == 0) {
         float var21 = (var6 - var1.textWidth(var3.label, 6.6F)) / 2.0F - 8.0F;
         var1.text(var3.label, var4, var5, var6, var3.h, FLPVPixelCanvas.Align.CENTER, 6.6F, -2307672);
         if (var21 > 6.0F) {
            var1.hLine(var4, var5 + var3.h / 2.0F, var21, -13423838);
            var1.hLine(var4 + var6 - var21, var5 + var3.h / 2.0F, var21, -13423838);
         }
      } else if (var3.kind == 4) {
         this.keyRow(var1, var3, var4, var5, var6, var8, var9, var10, var11);
      } else {
         boolean var12 = var3.active.getAsBoolean();
         var3.hot = ease(var3.hot, var12 && (var7 || var8), var11);
         String var13 = var3.value.get();
         FLPVControlsScreen.Fit var14 = fit(var1, var3, var13, var6);
         float var15 = var4 + (var6 - var14.w) / 2.0F;
         float var16 = var3.note.isEmpty() ? var3.h : 16.0F;
         int var17 = !var12
            ? -9082020
            : (var13.isEmpty() ? FLPVPixelCanvas.mix(-1055018, -990520, var3.hot) : FLPVPixelCanvas.mix(-3292755, -1055018, var3.hot));
         int var18 = !var12 ? -9082020 : ("Выкл".equals(var13) ? -6056318 : -990520);
         if (var3.kind == 2) {
            float var19 = (float)Math.max(0.0, Math.min(1.0, (var3.get.getAsDouble() - var3.min) / (var3.max - var3.min)));
            float var20 = var4 + 1.0F + (var6 - 2.0F - 4.0F) * var19;
            var1.rect(var4, var5, var6, var3.h, -15593459);
            if (var12) {
               var1.rect(var4, var5, var20 - var4, var3.h, FLPVPixelCanvas.mix(-13686754, -12897754, var3.hot));
            }

            var1.outlineThin(var4, var5, var6, var3.h, var12 ? FLPVPixelCanvas.mix(-12634581, -2307672, var3.hot) : -13423838);
            var1.rect(var20, var5 + 1.0F, 4.0F, var3.h - 2.0F, var12 ? FLPVPixelCanvas.mix(-4478840, -990520, var3.hot) : -12634581);
            line(var1, var14, var15, var5, var3.h, var17, var18);
            if (var12 && var20 + 4.0F > var15 && var20 < var15 + var14.w) {
               clip(
                  var1,
                  var20,
                  var2.band ? Math.max(var5, var2.top + 1.0F) : var5,
                  var20 + 4.0F,
                  var2.band ? Math.min(var5 + var3.h, var2.bottom) : var5 + var3.h
               );
               line(var1, var14, var15, var5, var3.h, -15068147, -15068147);
               if (var2.band) {
                  clip(var1, 0.0F, var2.top + 1.0F, var1.designW + 1, var2.bottom);
               } else {
                  RenderSystem.disableScissor();
               }
            }
         } else {
            box(var1, var4, var5, var6, var3.h, var3.hot, var12);
            if (!var3.note.isEmpty()) {
               var1.outlineThin(var4, var5, var6, var3.h, FLPVPixelCanvas.mix(-4478840, -990520, var3.hot));
               var1.text(var3.note, var4, var5 + 14.0F, var6, 9.0F, FLPVPixelCanvas.Align.CENTER, 4.6F, -6056318);
            }

            line(var1, var14, var15, var5, var16, var17, var18);
         }
      }
   }

   private void keyRow(FLPVPixelCanvas var1, FLPVControlsScreen.Row var2, float var3, float var4, float var5, boolean var6, int var7, int var8, float var9) {
      KeyMapping var10 = var2.key;
      float var11 = var3 + var5 - 48.0F;
      float var12 = var11 - 5.0F - 92.0F;
      boolean var13 = var10 == this.waiting;
      boolean var14 = this.clashes.containsKey(var10);
      boolean var15 = !var10.isDefault();
      var2.hot = ease(var2.hot, var6 || var1.hit(var7, var8, var12, var4, 92.0F, var2.h), var9);
      var2.hotReset = ease(var2.hotReset, var15 && var1.hit(var7, var8, var11, var4, 48.0F, var2.h), var9);
      FLPVControlsScreen.Fit var16 = fit(var1, var2, "", var12 - var3 - 4.0F);
      line(var1, var16, var3 + 2.0F, var4, var2.h, FLPVPixelCanvas.mix(-3292755, -1055018, var2.hot), -1055018);
      var1.rect(var12, var4, 92.0F, var2.h, var13 ? -2307672 : (var14 ? -13297905 : FLPVPixelCanvas.mix(-15001837, -13884132, var2.hot)));
      var1.outlineThin(var12, var4, 92.0F, var2.h, var13 ? -990520 : (var14 ? -1552326 : FLPVPixelCanvas.mix(-12634581, -2307672, var2.hot)));
      String var17 = keyName(var10);
      var1.text(
         trim(var1, var13 ? "> " + var17 + " <" : var17, 6.0F, 84.0F),
         var12,
         var4,
         92.0F,
         var2.h,
         FLPVPixelCanvas.Align.CENTER,
         6.0F,
         var13 ? -15068147 : (var14 ? -19290 : (var10.isUnbound() ? -9082020 : -1055018))
      );
      box(var1, var11, var4, 48.0F, var2.h, var2.hotReset, var15);
      var1.text("Сброс", var11, var4, 48.0F, var2.h, FLPVPixelCanvas.Align.CENTER, 5.6F, var15 ? -1055018 : -9082020);
   }

   private float[] handle(FLPVControlsScreen.Geo var1) {
      float var2 = var1.view();
      float var3 = var1.bottom - var1.top - 4.0F;
      if (var1.band && !(this.total <= var2)) {
         float var4 = Math.max(16.0F, var3 * var2 / this.total);
         return new float[]{var1.top + 2.0F + (var3 - var4) * (this.shown / (this.total - var2)), var4};
      } else {
         return null;
      }
   }

   private void bar(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, int var3, int var4) {
      float[] var5 = this.handle(var2);
      if (var5 != null) {
         float var6 = var2.x + var2.w + 6.0F;
         var1.rect(var6, var2.top + 2.0F, 4.0F, var2.bottom - var2.top - 4.0F, -15001837);
         var1.rect(var6, var5[0], 4.0F, var5[1], !this.barDrag && !var1.hit(var3, var4, var6 - 3.0F, var5[0], 10.0F, var5[1]) ? -4478840 : -990520);
      }
   }

   private void footer(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, int var3, int var4, float var5, long var6) {
      float[] var8 = this.foot(var1, var2, 0);
      this.hotDone = ease(this.hotDone, this.keyboard && this.focus == this.rows.size() + 1 || var1.hit(var3, var4, var8[0], var2.foot, var8[1], 20.0F), var5);
      var1.rect(var8[0], var2.foot, var8[1], 20.0F, FLPVPixelCanvas.mix(-2307672, -990520, this.hotDone));
      var1.text("Готово", var8[0], var2.foot, var8[1], 20.0F, FLPVPixelCanvas.Align.CENTER, SIZES[0], -15068147);
      if (this.canReset()) {
         float[] var9 = this.foot(var1, var2, 1);
         boolean var10 = var6 - this.armedAt < 3000L;
         this.hotStandard = ease(
            this.hotStandard, var10 || this.keyboard && this.focus == this.rows.size() || var1.hit(var3, var4, var9[0], var2.foot, var9[1], 20.0F), var5
         );
         box(var1, var9[0], var2.foot, var9[1], 20.0F, this.hotStandard, true);
         String var11 = var10
            ? "Точно? Нажми ещё раз"
            : (this.tab != 3 ? "По умолчанию" : (this.keyTab == 0 && this.query.isEmpty() ? "Сбросить всё" : "Сбросить эти клавиши"));
         var1.text(
            trim(var1, var11, SIZES[1], var9[1] - 8.0F), var9[0], var2.foot, var9[1], 20.0F, FLPVPixelCanvas.Align.CENTER, SIZES[1], var10 ? -990520 : -1055018
         );
      }
   }

   private void tip(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, FLPVControlsScreen.Row var3) {
      ArrayList var4 = new ArrayList();
      ArrayList var5 = new ArrayList();
      float var6 = Math.min(210, var1.designW - 30) * var1.k;
      FLPVFont var7 = var1.font(5.2F);
      if (var3.fit != null && var3.fit.cut) {
         var4.addAll(var7.wrap(var3.fit.of.isEmpty() ? var3.label : var3.label + ": " + var3.fit.of, var6));
      }

      if (!var3.active.getAsBoolean() && !var3.why.isEmpty()) {
         var4.addAll(var7.wrap("Сейчас недоступно: " + var3.why, var6));
      }

      if (var3.key != null && var3.key == this.waiting) {
         var4.addAll(var7.wrap("Нажми клавишу или кнопку мыши. Esc: оставить без клавиши.", var6));
      } else if (var3.key != null && this.clashes.containsKey(var3.key)) {
         var4.addAll(var7.wrap("Эта же клавиша: " + this.clashes.get(var3.key), var6));
      }

      var5.addAll(var7.wrap(var3.desc, var6));
      int var8 = var4.size() + var5.size();
      if (var8 != 0) {
         float var9 = 0.0F;
         float var10 = var8 * 9 + 8;

         for (String var12 : (List<String>)var4) {
            var9 = Math.max(var9, var1.textWidth(var12, 5.2F));
         }

         for (String var18 : (List<String>)var5) {
            var9 = Math.max(var9, var1.textWidth(var18, 5.2F));
         }

         var9 += 14.0F;
         float var17 = Math.max(4.0F, Math.min(this.rowX(var2, var3), var1.designW - var9 - 4.0F));
         float var19 = this.rowY(var2, var3) + var3.h + 4.0F;
         if (var19 + var10 > var1.designH - 4) {
            var19 = Math.max(4.0F, this.rowY(var2, var3) - var10 - 4.0F);
         }

         var1.rect(var17, var19, var9, var10, -99874296);
         var1.outlineThin(var17, var19, var9, var10, -4478840);
         var19 += 4.0F;

         for (String var14 : (List<String>)var4) {
            var1.text(var14, var17 + 7.0F, var19, 9.0F, 5.2F, -2307672);
            var19 += 9.0F;
         }

         for (String var22 : (List<String>)var5) {
            var1.text(var22, var17 + 7.0F, var19, 9.0F, 5.2F, -3292755);
            var19 += 9.0F;
         }
      }
   }

   private FLPVControlsScreen.Row rowAt(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, double var3, double var5) {
      if (var2.band && !var1.hit(var3, var5, 0.0F, var2.top, var1.designW + 1, var2.bottom - var2.top)) {
         return null;
      } else {
         for (FLPVControlsScreen.Row var8 : this.rows) {
            if (var8.kind != 0 && var1.hit(var3, var5, this.rowX(var2, var8), this.rowY(var2, var8), this.rowW(var2, var8), var8.h)) {
               return var8;
            }
         }

         return null;
      }
   }

   private void dragTo(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, FLPVControlsScreen.Row var3, double var4) {
      double var6 = (var1.toDesignX(var4) - this.rowX(var2, var3) - 1.0 - 2.0) / (this.rowW(var2, var3) - 2.0F - 4.0F);
      var3.set.accept(var3.min + Math.max(0.0, Math.min(1.0, var6)) * (var3.max - var3.min));
   }

   private void dragBar(FLPVPixelCanvas var1, FLPVControlsScreen.Geo var2, double var3) {
      float[] var5 = this.handle(var2);
      if (var5 != null) {
         this.scroll = (float)(var1.toDesignY(var3) - this.barGrab - var2.top - 2.0) / (var2.bottom - var2.top - 4.0F - var5[1]) * (this.total - var2.view());
         this.jump = -1;
         this.clampScroll(var2);
         this.shown = this.scroll;
      }
   }

   private void press(FLPVControlsScreen.Row var1, int var2) {
      if (var1.active.getAsBoolean()) {
         switch (var1.kind) {
            case 1:
               FLPVMenusDesign.playClickSound();
               var1.step.accept(var2);
               this.saveAll();
            case 2:
            default:
               break;
            case 3:
               FLPVMenusDesign.playClickSound();
               var1.run.run();
               break;
            case 4:
               this.waiting = var1.key;
         }
      }
   }

   private void standard() {
      FLPVMenusDesign.playClickSound();
      long var1 = System.currentTimeMillis();
      if (var1 - this.armedAt >= 3000L) {
         this.armedAt = var1;
      } else {
         this.armedAt = 0L;

         for (FLPVControlsScreen.Row var4 : this.rows) {
            if (var4.key != null && this.tab == 3) {
               var4.key.setToDefault();
            } else if (var4.reset != null && var4.active.getAsBoolean()) {
               var4.reset.run();
            }
         }

         if (this.tab == 3) {
            this.keysChanged();
         }

         this.saveAll();
      }
   }

   private void bind(Key var1, boolean var2) {
      this.waiting.setKeyModifierAndCode(null, var1);
      this.minecraft.options.setKey(this.waiting, var1);
      if (var2 || !KeyModifier.isKeyCodeModifier(this.waiting.getKey())) {
         this.waiting = null;
      }

      this.keysChanged();
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      this.keyboard = false;
      if (this.waiting != null) {
         this.bind(Type.MOUSE.getOrCreate(var5), true);
         return true;
      } else {
         FLPVPixelCanvas var6 = this.canvas(null);
         FLPVControlsScreen.Geo var7 = this.geo(var6);
         this.typing = false;
         if (var5 == 0) {
            for (int var8 = 0; var8 < this.chipX.length; var8++) {
               if (var6.hit(var1, var3, this.chipX[var8], 31.0F, this.chipW[var8], 15.0F)) {
                  FLPVMenusDesign.playClickSound();
                  if (this.tab == 3) {
                     this.keyTab = var8;
                     this.build();
                  } else {
                     this.toSection(this.sections.get(var8).chip);
                  }

                  return true;
               }
            }

            if (this.search != null && var6.hit(var1, var3, this.search[0], 31.0F, this.search[1], 15.0F)) {
               this.typing = true;
               return true;
            }

            float[] var13 = this.foot(var6, var7, 0);
            float[] var9 = this.foot(var6, var7, 1);
            float[] var10 = this.handle(var7);
            if (var6.hit(var1, var3, var13[0], var7.foot, var13[1], 20.0F)) {
               FLPVMenusDesign.playClickSound();
               this.back();
               return true;
            }

            if (this.canReset() && var6.hit(var1, var3, var9[0], var7.foot, var9[1], 20.0F)) {
               this.standard();
               return true;
            }

            if (var10 != null && var6.hit(var1, var3, var7.x + var7.w + 3.0F, var7.top, 11.0F, var7.bottom - var7.top)) {
               double var11 = var6.toDesignY(var3);
               this.barGrab = var11 >= var10[0] && var11 < var10[0] + var10[1] ? (float)(var11 - var10[0]) : var10[1] / 2.0F;
               this.barDrag = true;
               this.dragBar(var6, var7, var3);
               return true;
            }
         }

         FLPVControlsScreen.Row var14 = this.rowAt(var6, var7, var1, var3);
         if (var14 == null) {
            return super.mouseClicked(var1, var3, var5);
         } else {
            this.focus = this.rows.indexOf(var14);
            if (var14.kind == 4) {
               float var15 = this.rowX(var7, var14) + this.rowW(var7, var14) - 48.0F;
               float var16 = this.rowY(var7, var14);
               if (var5 == 0 && !var14.key.isDefault() && var6.hit(var1, var3, var15, var16, 48.0F, var14.h)) {
                  FLPVMenusDesign.playClickSound();
                  var14.key.setToDefault();
                  this.keysChanged();
               } else if (var5 == 0 && var6.hit(var1, var3, var15 - 5.0F - 92.0F, var16, 92.0F, var14.h)) {
                  FLPVMenusDesign.playClickSound();
                  this.waiting = var14.key;
               }

               return true;
            } else if (var14.kind == 2) {
               if (var5 == 0 && var14.active.getAsBoolean()) {
                  this.dragging = var14;
                  this.dragTo(var6, var7, var14, var1);
               }

               return true;
            } else {
               if (var5 == 0 || var5 == 1 && var14.kind == 1) {
                  this.press(var14, var5 == 1 ? -1 : 1);
               }

               return true;
            }
         }
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.dragging == null && !this.barDrag) {
         return super.mouseDragged(var1, var3, var5, var6, var8);
      } else {
         FLPVPixelCanvas var10 = this.canvas(null);
         if (this.barDrag) {
            this.dragBar(var10, this.geo(var10), var3);
         } else {
            this.dragTo(var10, this.geo(var10), this.dragging, var1);
         }

         return true;
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      this.barDrag = false;
      if (this.dragging != null) {
         this.dragging = null;
         this.saveAll();
         return true;
      } else {
         return super.mouseReleased(var1, var3, var5);
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      this.scroll -= (float)(var5 * 24.0 * 1.5);
      this.jump = -1;
      this.clampScroll(this.geo(this.canvas(null)));
      return true;
   }

   private boolean stop(int var1) {
      return var1 < this.rows.size() ? this.rows.get(var1).kind != 0 && this.rows.get(var1).active.getAsBoolean() : var1 > this.rows.size() || this.canReset();
   }

   private void move(int var1, boolean var2) {
      this.keyboard = true;
      int var3 = this.rows.size() + 2;
      int var4 = -1;
      if (var2 && this.focus >= 0 && this.focus < this.rows.size()) {
         FLPVControlsScreen.Row var5 = this.rows.get(this.focus);
         float var6 = Float.MAX_VALUE;

         for (int var7 = 0; var7 < this.rows.size(); var7++) {
            FLPVControlsScreen.Row var8 = this.rows.get(var7);
            float var9 = (var8.y - var5.y) * var1 + (var8.col != var5.col && var8.col != 2 && var5.col != 2 ? 3 : 0);
            if (!((var8.y - var5.y) * var1 <= 1.0F) && !(var9 >= var6) && this.stop(var7)) {
               var6 = var9;
               var4 = var7;
            }
         }

         if (var4 < 0) {
            var4 = var1 > 0 ? var3 - 1 : this.focus;
         }
      } else {
         var4 = this.focus < 0 && var1 < 0 ? 0 : this.focus;

         do {
            var4 = Math.floorMod(var4 + var1, var3);
         } while (!this.stop(var4));
      }

      this.focus = var4;
      this.hoverAt = System.currentTimeMillis();
      if (var4 < this.rows.size()) {
         FLPVControlsScreen.Row var10 = this.rows.get(var4);
         FLPVControlsScreen.Geo var11 = this.geo(this.canvas(null));
         this.scroll = Math.max(Math.min(this.scroll, var10.y - 4.0F), var10.y + var10.h + 4.0F - var11.view());
         this.jump = -1;
         this.clampScroll(var11);
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      boolean var4 = var1 == 256;
      if (this.waiting != null) {
         this.bind(var4 ? InputConstants.UNKNOWN : InputConstants.getKey(var1, var2), var4);
         return true;
      } else if (OPEN.matches(var1, var2)) {
         this.onClose();
         return true;
      } else if (this.typing) {
         if (var4 || var1 == 257) {
            this.typing = false;
         }

         if (var4 && !this.query.isEmpty() || var1 == 259 && !this.query.isEmpty()) {
            this.query = var4 ? "" : this.query.substring(0, this.query.length() - 1);
            this.build();
         }

         return true;
      } else {
         FLPVControlsScreen.Row var5 = this.keyboard && this.focus >= 0 && this.focus < this.rows.size() ? this.rows.get(this.focus) : null;
         switch (var1) {
            case 32:
            case 257:
            case 335:
               if (var5 != null) {
                  this.press(var5, 1);
               } else if (this.keyboard && this.focus == this.rows.size()) {
                  this.standard();
               } else if (this.keyboard && this.focus == this.rows.size() + 1) {
                  FLPVMenusDesign.playClickSound();
                  this.back();
               }
               break;
            case 256:
               this.back();
               break;
            case 258:
               this.move(hasShiftDown() ? -1 : 1, false);
               break;
            case 262:
            case 263:
               int var7 = var1 == 263 ? -1 : 1;
               if (var5 != null && (var5.kind == 2 || var5.kind == 1) && var5.active.getAsBoolean()) {
                  var5.step.accept(var7);
                  this.saveAll();
               } else {
                  this.move(var7, false);
               }
               break;
            case 264:
               this.move(1, true);
               break;
            case 265:
               this.move(-1, true);
               break;
            case 266:
            case 267:
            case 268:
            case 269:
               FLPVControlsScreen.Geo var6 = this.geo(this.canvas(null));
               this.scroll = var1 == 268 ? 0.0F : (var1 == 269 ? this.total : this.scroll + (var1 == 267 ? 1 : -1) * var6.view());
               this.jump = -1;
               this.clampScroll(var6);
               break;
            default:
               return super.keyPressed(var1, var2, var3);
         }

         return true;
      }
   }

   public boolean keyReleased(int var1, int var2, int var3) {
      if (this.waiting != null && this.waiting.getKey().equals(InputConstants.getKey(var1, var2)) && KeyModifier.isKeyCodeModifier(this.waiting.getKey())) {
         this.waiting = null;
         return true;
      } else {
         return super.keyReleased(var1, var2, var3);
      }
   }

   public boolean charTyped(char var1, int var2) {
      if (this.typing && this.waiting == null && this.query.length() < 24 && SharedConstants.isAllowedChatCharacter(var1)) {
         this.query = this.query + var1;
         this.build();
         return true;
      } else {
         return super.charTyped(var1, var2);
      }
   }

   public void onClose() {
      this.saveAll();
      int var1 = (Integer)this.minecraft.options.mipmapLevels().get();
      if (var1 != this.mipStart) {
         this.minecraft.updateMaxMipLevel(var1);
         this.minecraft.delayTextureReload();
      }

      if (this.modeChanged) {
         this.minecraft.getWindow().changeFullscreenVideoMode();
      }

      this.minecraft.setScreen(this.parent);
   }

   public boolean isPauseScreen() {
      return this.parent != null;
   }

   private record Fit(String name, String value, float size, float nameW, float w, boolean cut, String of, float room, float k, int face) {
   }

   private record Geo(float x, float colW, float w, float top, float bottom, float foot, boolean band) {
      float pad() {
         return this.band ? 5.0F : 0.0F;
      }

      float view() {
         return this.bottom - this.top - this.pad() * 2.0F;
      }
   }

   private static final class Row {
      final int kind;
      final String label;
      String desc = "";
      String note = "";
      String chip;
      Supplier<String> value = () -> "";
      IntConsumer step = var0 -> {};
      BooleanSupplier on;
      BooleanSupplier active = FLPVControlsScreen.ALWAYS;
      String why = "";
      DoubleSupplier get;
      DoubleConsumer set;
      double min;
      double max;
      Runnable run;
      Runnable reset;
      KeyMapping key;
      boolean wide;
      int col;
      float gap;
      float y;
      float h;
      float hot;
      float hotReset;
      FLPVControlsScreen.Fit fit;

      Row(int var1, String var2) {
         this.kind = var1;
         this.label = var2;
      }

      FLPVControlsScreen.Row desc(String var1) {
         this.desc = var1;
         return this;
      }

      FLPVControlsScreen.Row reset(Runnable var1) {
         this.reset = var1;
         return this;
      }

      FLPVControlsScreen.Row standard(boolean var1) {
         this.reset = () -> {
            if (this.on.getAsBoolean() != var1) {
               this.step.accept(1);
            }
         };
         return this;
      }

      FLPVControlsScreen.Row when(BooleanSupplier var1, String var2) {
         this.active = var1;
         this.why = var2;
         return this;
      }

      FLPVControlsScreen.Row wide() {
         this.wide = true;
         return this;
      }

      FLPVControlsScreen.Row gap(float var1) {
         this.gap = var1;
         return this;
      }

      FLPVControlsScreen.Row note(String var1) {
         this.note = var1;
         return this;
      }
   }
}
