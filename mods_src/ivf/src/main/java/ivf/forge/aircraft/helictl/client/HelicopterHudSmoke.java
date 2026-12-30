package ivf.forge.aircraft.helictl.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import io.netty.buffer.Unpooled;
import ivf.aircraft.helictl.HelicopterCautions;
import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.helictl.HelicopterSpec;
import ivf.forge.aircraft.helictl.HelicopterNetwork;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Render.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class HelicopterHudSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.heliHudSmoke");
   private static final List<HelicopterHudSmoke.Scene> SCENES = new ArrayList<>();
   private static final List<String> notes = new ArrayList<>();
   private static int ticks;
   private static int scene;
   private static int frames;
   private static boolean opened;
   private static boolean done;
   private static CompletableFuture<Void> reload;
   private static final HelicopterSpec METRIC = new HelicopterSpec() {
      @Override
      public int engineCount() {
         return 2;
      }

      @Override
      public HelicopterSpec.Units units() {
         return HelicopterSpec.Units.METRIC;
      }
   };

   private HelicopterHudSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.heliHudReport", "build/reports/helicopter-hud"));
   }

   private static HelicopterControls controls(
      float collective, float pitch, float roll, float pedals, float trimPitch, float trimRoll, float trimPedals, int engines, int aids, boolean release
   ) {
      return new HelicopterControls(collective, pitch, roll, pedals, trimPitch, trimRoll, trimPedals, new float[]{1.0F, 1.0F}, engines, aids, false, release);
   }

   private static HelicopterInstruments stub(
      float nr,
      float[] np,
      float[] ng,
      float[] q,
      float[] tgt,
      int running,
      int fires,
      float ias,
      float radar,
      float baro,
      float vs,
      float hdg,
      float pitch,
      float roll,
      float ball,
      float gf,
      float gr,
      float fuel,
      float load,
      HelicopterControls c,
      int engaged
   ) {
      return new HelicopterInstruments(
         nr, np, ng, q, tgt, running, 0, fires, ias, radar, baro, vs, hdg, pitch, roll, ball, gf, gr, fuel, 1250.0F, load, c, engaged, false
      );
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;
         if (!opened && mc.getOverlay() == null && ticks > 40) {
            try {
               checkLang();
               checkKeys();
               checkCodec();
            } catch (Exception var3) {
               finish("FAIL: " + var3, mc);
               return;
            }

            mc.setScreen(new HelicopterHudSmoke.HudScreen());
            opened = true;
         }

         if (ticks > 4000) {
            finish("FAIL: the HUD smoke did not finish in 4000 ticks", mc);
         }
      }
   }

   @SubscribeEvent
   public static void rendered(Post event) {
      if (ENABLED && !done && event.getScreen() instanceof HelicopterHudSmoke.HudScreen) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (reload != null) {
               if (!reload.isDone()) {
                  return;
               }

               reload.join();
               reload = null;
               frames = 0;
            }

            HelicopterHudSmoke.Scene s = SCENES.get(scene);
            if (!mc.options.languageCode.equals(s.language())) {
               mc.options.languageCode = s.language();
               mc.getLanguageManager().setSelected(s.language());
               reload = mc.reloadResourcePacks();
               return;
            }

            if (++frames < 4) {
               return;
            }

            event.getGuiGraphics().flush();
            Files.createDirectories(output());
            int green = 0;
            int red = 0;
            NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget());

            try {
               for (int y = 0; y < shot.getHeight(); y++) {
                  for (int x = 0; x < shot.getWidth(); x++) {
                     int p = shot.getPixelRGBA(x, y);
                     int r = p & 0xFF;
                     int gr = p >>> 8 & 0xFF;
                     int b = p >>> 16 & 0xFF;
                     if (gr > 200 && r > 90 && r < 160 && b < 160) {
                        green++;
                     }

                     if (r > 140 && gr < 50 && b < 50) {
                        red++;
                     }
                  }
               }

               shot.writeToFile(output().resolve(s.name() + ".png"));
            } catch (Throwable var13) {
               if (shot != null) {
                  try {
                     shot.close();
                  } catch (Throwable var12) {
                     var13.addSuppressed(var12);
                  }
               }

               throw var13;
            }

            if (shot != null) {
               shot.close();
            }

            notes.add(
               String.format(
                  Locale.ROOT,
                  "%s: HUD green %d px, warning red %d px, cautions 0x%06x",
                  s.name(),
                  green,
                  red,
                  HelicopterCautions.evaluate(s.instruments(), s.spec().limits())
               )
            );
            if (green < 1500) {
               throw new IllegalStateException(s.name() + ": too little of the HUD drawn (" + green + " green pixels)");
            }

            if (s.warning() && red < 400) {
               throw new IllegalStateException(s.name() + ": no red warning lights (" + red + " red pixels)");
            }

            if (!s.warning() && red > 60) {
               throw new IllegalStateException(s.name() + ": red where nothing is wrong (" + red + " red pixels)");
            }

            if (s.warning() != HelicopterCautions.warning(HelicopterCautions.evaluate(s.instruments(), s.spec().limits()))) {
               throw new IllegalStateException(s.name() + ": the cautions disagree with the scene");
            }

            frames = 0;
            scene++;
            if (scene >= SCENES.size()) {
               mc.options.languageCode = "en_us";
               mc.getLanguageManager().setSelected("en_us");
               finish("PASS: " + SCENES.size() + " HUD pictures, lang and keys checked", mc);
            }
         } catch (Exception var14) {
            finish("FAIL: " + var14, mc);
         }
      }
   }

   private static JsonObject lang(String code) throws Exception {
      JsonObject var2;
      try (InputStream in = HelicopterHudSmoke.class.getResourceAsStream("/assets/ivf_helicopter/lang/" + code + ".json")) {
         if (in == null) {
            throw new IllegalStateException("no " + code + " lang file");
         }

         var2 = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
      }

      return var2;
   }

   private static void checkLang() throws Exception {
      JsonObject en = lang("en_us");
      JsonObject ru = lang("ru_ru");
      TreeSet<String> missing = new TreeSet<>(en.keySet());
      missing.removeAll(ru.keySet());
      TreeSet<String> extra = new TreeSet<>(ru.keySet());
      extra.removeAll(en.keySet());
      if (missing.isEmpty() && extra.isEmpty()) {
         ArrayList<String> needed = new ArrayList<>();
         needed.add("key.categories.ivf_helicopter");

         for (KeyMapping k : HelicopterClient.KEYS) {
            needed.add(k.getName());
         }

         for (String k : needed) {
            if (!en.has(k)) {
               throw new IllegalStateException("no name for " + k);
            }
         }

         notes.add("lang: " + en.size() + " keys in en_us and ru_ru, every binding named");
      } else {
         throw new IllegalStateException("lang keys differ: missing in ru " + missing + ", only in ru " + extra);
      }
   }

   private static void checkKeys() {
      HashMap<String, String> seen = new HashMap<>();

      for (KeyMapping k : HelicopterClient.KEYS) {
         String prior = seen.put(k.getDefaultKey().getName(), k.getName());
         if (prior != null) {
            throw new IllegalStateException(prior + " and " + k.getName() + " share " + k.getDefaultKey().getName());
         }
      }

      notes.add("keys: " + HelicopterClient.KEYS.size() + " bindings, no shared defaults");
   }

   private static void checkCodec() {
      Class<HelicopterNetwork> net = HelicopterNetwork.class;

      for (HelicopterHudSmoke.Scene s : SCENES) {
         FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
         HelicopterNetwork.Instruments p = new HelicopterNetwork.Instruments(7, s.instruments());
         HelicopterNetwork.encode(p, buf);
         HelicopterNetwork.Instruments back = HelicopterNetwork.decodeInstruments(buf);
         if (!back.equals(p) || buf.readableBytes() != 0) {
            throw new IllegalStateException(net.getSimpleName() + ": instruments changed in the codec (" + s.name() + ")");
         }

         HelicopterNetwork.Controls c = new HelicopterNetwork.Controls(7, 42L, false, s.instruments().controls());
         buf.clear();
         HelicopterNetwork.encode(c, buf);
         if (!HelicopterNetwork.decodeControls(buf).equals(c)) {
            throw new IllegalStateException("controls changed in the codec (" + s.name() + ")");
         }
      }

      FriendlyByteBuf bad = new FriendlyByteBuf(Unpooled.buffer());
      bad.writeVarInt(1);
      bad.writeVarLong(1L);
      bad.writeBoolean(false);

      for (int i = 0; i < 7; i++) {
         bad.writeFloat(0.0F);
      }

      bad.writeByte(5);

      try {
         HelicopterNetwork.decodeControls(bad);
         throw new IllegalStateException("five engines were let through");
      } catch (IllegalArgumentException var7) {
         notes.add("codec: controls and instruments round-trip, an over-budget packet refused");
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         ArrayList<String> all = new ArrayList<>(notes);
         all.add(result);
         Files.write(output().resolve("result.txt"), all, StandardCharsets.UTF_8);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF HELI HUD " + result);
      mc.stop();
   }

   static {
      int scas = 1;
      HelicopterControls hover = controls(0.58F, -0.05F, 0.04F, 0.12F, -0.03F, 0.02F, 0.1F, 3, scas | 8 | 4, false);
      SCENES.add(
         new HelicopterHudSmoke.Scene(
            "01-hover",
            stub(
               100.0F,
               new float[]{100.0F, 100.0F},
               new float[]{92.4F, 92.1F},
               new float[]{68.0F, 67.0F},
               new float[]{690.0F, 688.0F},
               3,
               0,
               3.0F,
               8.0F,
               120.0F,
               0.2F,
               275.0F,
               4.0F,
               -1.5F,
               0.02F,
               0.8F,
               -0.5F,
               900.0F,
               1.0F,
               hover,
               scas | 8 | 4
            ),
            new HelicopterHud.Display(hover, -0.02, 0.05, true, false),
            HelicopterSpec.DEFAULT,
            false,
            "en_us"
         )
      );
      HelicopterControls cruise = controls(0.66F, -0.32F, 0.25F, -0.05F, -0.2F, 0.0F, 0.0F, 3, scas | 2, false);
      HelicopterInstruments forward = stub(
         100.0F,
         new float[]{100.0F, 100.0F},
         new float[]{95.6F, 95.2F},
         new float[]{82.0F, 81.0F},
         new float[]{760.0F, 756.0F},
         3,
         0,
         70.0F,
         120.0F,
         450.0F,
         2.5F,
         32.0F,
         -3.0F,
         18.0F,
         -0.03F,
         70.0F,
         3.0F,
         700.0F,
         1.05F,
         cruise,
         scas
      );
      SCENES.add(
         new HelicopterHudSmoke.Scene(
            "02-forward-flight", forward, new HelicopterHud.Display(cruise, -0.3, 0.27, true, false), HelicopterSpec.DEFAULT, false, "en_us"
         )
      );
      HelicopterControls low = controls(0.95F, 0.1F, 0.0F, 0.3F, 0.0F, 0.0F, 0.0F, 3, scas, false);
      HelicopterInstruments lowRotor = stub(
         88.0F,
         new float[]{88.0F, 88.0F},
         new float[]{99.0F, 99.2F},
         new float[]{118.0F, 119.0F},
         new float[]{880.0F, 884.0F},
         3,
         0,
         8.0F,
         25.0F,
         140.0F,
         -6.0F,
         190.0F,
         6.0F,
         -4.0F,
         0.08F,
         4.0F,
         1.0F,
         600.0F,
         0.95F,
         low,
         scas
      );
      SCENES.add(
         new HelicopterHudSmoke.Scene(
            "03-low-rotor-vrs", lowRotor, new HelicopterHud.Display(low, 0.1, 0.0, true, false), HelicopterSpec.DEFAULT, true, "en_us"
         )
      );
      HelicopterControls out = controls(0.5F, -0.1F, -0.05F, 0.4F, -0.1F, 0.0F, 0.2F, 3, scas, true);
      SCENES.add(
         new HelicopterHudSmoke.Scene(
            "04-engine-out",
            stub(
               96.0F,
               new float[]{97.0F, 0.0F},
               new float[]{101.0F, 12.0F},
               new float[]{115.0F, 0.0F},
               new float[]{845.0F, 180.0F},
               1,
               2,
               40.0F,
               60.0F,
               300.0F,
               -1.5F,
               95.0F,
               1.0F,
               -6.0F,
               0.15F,
               40.0F,
               -1.0F,
               150.0F,
               1.0F,
               out,
               scas
            ),
            new HelicopterHud.Display(out, Double.NaN, Double.NaN, false, true),
            HelicopterSpec.DEFAULT,
            true,
            "en_us"
         )
      );
      SCENES.add(new HelicopterHudSmoke.Scene("05-forward-metric", forward, new HelicopterHud.Display(cruise, -0.3, 0.27, true, false), METRIC, false, "en_us"));
      SCENES.add(
         new HelicopterHudSmoke.Scene("06-low-rotor-ru", lowRotor, new HelicopterHud.Display(low, 0.1, 0.0, true, false), HelicopterSpec.DEFAULT, true, "ru_ru")
      );
   }

   static final class HudScreen extends Screen {
      HudScreen() {
         super(Component.literal("Helicopter HUD"));
      }

      public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
         g.fillGradient(0, 0, this.width, this.height / 2, -13412998, -7690044);
         g.fillGradient(0, this.height / 2, this.width, this.height, -11905744, -14275560);
         HelicopterHudSmoke.Scene s = HelicopterHudSmoke.SCENES.get(Math.min(HelicopterHudSmoke.scene, HelicopterHudSmoke.SCENES.size() - 1));
         HelicopterHud.render(g, s.instruments(), s.display(), s.spec(), HelicopterHudSmoke.ticks);
      }

      public boolean isPauseScreen() {
         return false;
      }

      public boolean shouldCloseOnEsc() {
         return false;
      }
   }

   private record Scene(String name, HelicopterInstruments instruments, HelicopterHud.Display display, HelicopterSpec spec, boolean warning, String language) {
   }
}
