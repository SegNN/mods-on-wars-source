package com.flpv.client.sound;

import com.flpv.network.FLPVGunFarShotS2CPacket;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.pojo.display.SoundData;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.network.message.ServerMessageSound;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.sound.SoundManager;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class GunSounds {
   private static final double SOUND_SPEED = 17.0;
   private static final int VOICES_OWN = 12;
   private static final int VOICES_OTHER = 6;
   private static final int VOICES_ALL = 120;
   private static final RandomSource RANDOM = RandomSource.create();
   private static final Map<ResourceLocation, GunSounds.Voice> VOICES = new HashMap<>();
   private static final GunSounds.Voice NONE = new GunSounds.Voice("", 1.0F, false, false, "");
   private static final Map<String, SoundEvent> EVENTS = new HashMap<>();
   private static final List<GunSounds.Late> LATE = new ArrayList<>();
   private static final Int2ObjectOpenHashMap<ArrayDeque<GunSounds.Shot>> PLAYING = new Int2ObjectOpenHashMap();
   private static int tick;
   private static int playing;
   private static boolean passing;
   private static Object level;

   private GunSounds() {
   }

   public static boolean own(LivingEntity var0, boolean var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var0 != var2.player) {
         return false;
      } else {
         ItemStack var3 = var0.getMainHandItem();
         IGun var4 = IGun.getIGunOrNull(var3);
         GunSounds.Voice var5 = var4 == null ? null : voice(var4.getGunId(var3));
         if (var5 == null) {
            return false;
         } else {
            boolean var6 = var1 || var5.silenced;
            play(event(var5, var1, "near"), var6 ? 0.85F : 1.0F, var5.pitch * jitter(), null, var0.getId(), 12);
            if (!var6 && !var5.gfo.isEmpty()) {
               play("gfo.close_" + var5.gfo, 0.7F, var5.pitch * jitter(), null, var0.getId(), 12);
            }

            return var6 || !var5.machine;
         }
      }
   }

   public static boolean other(ServerMessageSound var0) {
      if (passing) {
         return false;
      } else {
         int var1 = var0.getEntityId();
         ResourceLocation var2 = var0.getGunId();
         String var3 = var0.getSoundName();
         boolean var4 = SoundManager.SILENCE_3P_SOUND.equals(var3);
         if (!var4 && !SoundManager.SHOOT_3P_SOUND.equals(var3)) {
            return false;
         } else {
            Minecraft var5 = Minecraft.getInstance();
            Entity var6 = var5.level == null ? null : var5.level.getEntity(var1);
            GunSounds.Voice var7 = voice(var2);
            if (var6 != null && var7 != null) {
               if (!var6.isSilent()) {
                  hear(var7, var4, var6.getEyePosition(), var0.getDistance(), var1, var0);
               }

               return true;
            } else {
               return false;
            }
         }
      }
   }

   public static void far(FLPVGunFarShotS2CPacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null && var1.level.getEntity(var0.shooter()) == null) {
         GunSounds.Voice var2 = voice(var0.gun());
         if (var2 != null) {
            hear(var2, var0.silenced(), new Vec3(var0.x(), var0.y(), var0.z()), var0.range(), var0.shooter(), null);
         }
      }
   }

   private static void hear(GunSounds.Voice var0, boolean var1, Vec3 var2, float var3, int var4, ServerMessageSound var5) {
      double var6 = ear().distanceTo(var2);
      if (!(var6 >= var3)) {
         int var8 = (int)(var6 / 17.0);
         if (var8 <= 0) {
            sound(var0, var1, var2, var3, var4, var5);
         } else if (LATE.size() < 400) {
            LATE.add(new GunSounds.Late(tick + var8, var0, var1, var2, var3, var4, var5));
         }
      }
   }

   private static void sound(GunSounds.Voice var0, boolean var1, Vec3 var2, float var3, int var4, ServerMessageSound var5) {
      float var6 = (float)ear().distanceTo(var2);
      float var7 = 1.0F - var6 / var3;
      if (!(var7 <= 0.0F)) {
         float var8 = var0.pitch * jitter();
         if (var1 || var0.silenced) {
            play(event(var0, var1, "near"), 0.8F * var7 * var7, var8, var2, var4, 6);
         } else {
            if (var5 != null && var6 < 55.0F && var0.machine) {
               passing = true;

               try {
                  SoundPlayManager.playMessageSound(var5);
               } finally {
                  passing = false;
               }
            }

            var7 = Math.min(1.0F, 1.35F * (float)Math.pow(var7, 1.05));
            if (!var0.gfo.isEmpty()) {
               float var16 = 1.0F - smooth(25.0F, 55.0F, var6);
               float var17 = smooth(240.0F, 320.0F, var6);
               float var18 = smooth(110.0F, 170.0F, var6) - var17;
               float var12 = 1.0F - var16 - var18 - var17;
               if (var16 > 0.05F) {
                  play(event(var0, false, "near"), var7 * var16, var8, var2, var4, 6);
                  play("gfo.close_" + var0.gfo, 0.75F * var7 * var16, var8, var2, var4, 6);
               }

               if (var12 > 0.05F) {
                  play("gfo.medium_" + var0.gfo, var7 * var12, var8, var2, var4, 6);
               }

               if (var18 > 0.05F) {
                  play("gfo.far_" + var0.gfo, var7 * var18, var8, var2, var4, 6);
               }

               if (var17 > 0.05F) {
                  play("gfo.superfar_" + var0.gfo, Math.max(var7, 0.25F) * var17, var8, var2, var4, 6);
               }
            } else {
               float var9 = 1.0F - smooth(20.0F, 60.0F, var6);
               float var10 = smooth(90.0F, 170.0F, var6);
               float var11 = 1.0F - var9 - var10;
               if (var9 > 0.05F) {
                  play(event(var0, false, "near"), var7 * var9, var8, var2, var4, 6);
               }

               if (var11 > 0.05F) {
                  play(event(var0, false, "mid"), var7 * var11, var8, var2, var4, 6);
               }

               if (var10 > 0.05F) {
                  play(event(var0, false, "far"), var7 * var10, var8, var2, var4, 6);
               }
            }
         }
      }
   }

   private static String event(GunSounds.Voice var0, boolean var1, String var2) {
      return !var1 && !var0.silenced ? "gun." + var0.family + "." + var2 : "gun." + var0.family + ".sil";
   }

   static void play(String var0, float var1, float var2, Vec3 var3, int var4, int var5) {
      if (!(var1 < 0.004F)) {
         ArrayDeque var6 = (ArrayDeque)PLAYING.computeIfAbsent(var4, var0x -> new ArrayDeque());
         if (playing < 120 || var3 == null) {
            net.minecraft.client.sounds.SoundManager var7;
            for (var7 = Minecraft.getInstance().getSoundManager(); var6.size() >= var5; playing--) {
               var7.stop((SoundInstance)var6.pollFirst());
            }

            GunSounds.Shot var8 = new GunSounds.Shot(
               EVENTS.computeIfAbsent(var0, var0x -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", var0x))), Math.min(1.0F, var1), var2, var3
            );
            var7.play(var8);
            var6.addLast(var8);
            playing++;
         }
      }
   }

   static Vec3 ear() {
      return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
   }

   private static float jitter() {
      return 0.975F + RANDOM.nextFloat() * 0.05F;
   }

   private static float smooth(float var0, float var1, float var2) {
      float var3 = Mth.clamp((var2 - var0) / (var1 - var0), 0.0F, 1.0F);
      return var3 * var3 * (3.0F - 2.0F * var3);
   }

   private static GunSounds.Voice voice(ResourceLocation var0) {
      if (var0 == null) {
         return null;
      } else {
         GunSounds.Voice var1 = VOICES.computeIfAbsent(var0, GunSounds::find);
         return var1 == NONE ? null : var1;
      }
   }

   private static GunSounds.Voice find(ResourceLocation var0) {
      CommonGunIndex var1 = (CommonGunIndex)TimelessAPI.getCommonGunIndex(var0).orElse(null);
      if (var1 != null && var1.getGunData() != null && var1.getGunData().getAmmoId() != null) {
         String var2 = String.valueOf(var1.getType());
         String var3 = var1.getGunData().getAmmoId().getPath();
         String var4 = var0.getPath();
         boolean var5 = var2.equals("mg");
         String var10000;
         if (var2.equals("rpg")) {
            var10000 = "";
         } else {
            switch (var3) {
               case "545x39":
                  var10000 = "ak74";
                  break;
               case "762x39":
               case "9x39":
                  var10000 = "ak";
                  break;
               case "556x45":
               case "58x42":
               case "6x35mm":
               case "300blk":
               case "602x41":
               case "6.8tvcm":
               case "65creedmoor":
                  var10000 = var5 ? "mg" : "ar";
                  break;
               case "762x54":
                  var10000 = var5 ? "pkm" : "battle";
                  break;
               case "308":
               case "30_06":
               case "792x57":
               case "300winmag":
               case "12.7x55":
               case "50beowulf":
                  var10000 = var5 ? "mg" : "battle";
                  break;
               case "338":
               case ".408ct":
               case "416barrett":
                  var10000 = "sniper";
                  break;
               case "50bmg":
               case "ht127x108mm":
                  var10000 = "heavy";
                  break;
               case "9mm":
               case "45acp":
               case "acp45":
               case "762x25":
               case "57x28":
               case "46x30":
               case "22lr":
               case "22wmr":
               case ".22wmr":
               case "7.65x20mm":
               case "75fk":
                  var10000 = "pistol";
                  break;
               case "357mag":
               case "50ae":
               case "500mag":
               case "500":
               case "45_70":
               case "boomstickshot":
                  var10000 = "magnum";
                  break;
               case "12g":
               case "12g_db":
               case "12g_fl":
               case "23mm":
               case "23mmbuckshot":
                  var10000 = "shotgun";
                  break;
               default:
                  var10000 = "";
            }
         }

         String var6 = var10000;
         if (var6.isEmpty() && !var2.equals("rpg")) {
            var6 = switch (var2) {
               case "pistol", "smg" -> "pistol";
               case "shotgun" -> "shotgun";
               case "sniper" -> "sniper";
               case "mg" -> "mg";
               default -> "ar";
            };
         }

         if (var6.isEmpty()) {
            return NONE;
         } else {
            float var7 = 0.965F + Math.floorMod(var0.toString().hashCode(), 64) / 63.0F * 0.07F;
            if (var4.contains("74u") || var4.contains("pdw") || var4.contains("mk18") || var4.contains("sbr") || var4.contains("short")) {
               var7 += 0.035F;
            }

            if (var6.equals("pistol")) {
               var7 += switch (var3) {
                  case "45acp", "acp45" -> -0.08F;
                  case "22lr", "22wmr", ".22wmr", "7.65x20mm" -> 0.12F;
                  case "57x28", "46x30" -> 0.06F;
                  case "762x25" -> 0.04F;
                  default -> 0.0F;
               };
            }

            if (var5 && var6.startsWith("ak") || var4.contains("dmr") || var2.equals("sniper") && var6.equals("battle")) {
               var7 -= 0.03F;
            }

            boolean var11 = TimelessAPI.getGunDisplay(new ResourceLocation("tacz", "default"), var0).map(var0x -> {
               SoundData var1x = var0x.getSounds(SoundManager.SHOOT_SOUND);
               String var2x = var1x != null && var1x.getSound() != null ? var1x.getSound().getPath() : "";
               return var2x.contains("silence") || var2x.endsWith("_sup");
            }).orElse(false) || var4.contains("mp5sd") || var4.contains("welrod");
            return new GunSounds.Voice(var6, var7, var11, var5 || var6.equals("pkm") || var6.equals("mg") || var6.equals("heavy"), gfo(var3, var2));
         }
      } else {
         return NONE;
      }
   }

   private static String gfo(String var0, String var1) {
      return switch (var0) {
         case "545x39", "556x45", "6x35mm", "300blk", "602x41", "65creedmoor" -> "5_56x45";
         case "58x42" -> "58x42";
         case "6.8tvcm" -> "68x51fury";
         case "762x39", "9x39" -> "7_62x39";
         case "762x54" -> "762x54";
         case "308", "792x57", "300winmag", "12.7x55", "50beowulf" -> "308";
         case "30_06" -> "30_06";
         case "338", ".408ct", "416barrett" -> "338";
         case "50bmg", "ht127x108mm" -> "50_bmg";
         case "9mm", "22lr", "22wmr", ".22wmr", "7.65x20mm" -> "9mm";
         case "45acp", "acp45" -> "45_acp";
         case "762x25" -> "762x25";
         case "57x28" -> "57x28";
         case "46x30" -> "46x30";
         case "357mag", "500mag", "500" -> "357_mag";
         case "50ae" -> "50_ae";
         case "45_70" -> "45_70";
         case "12g", "12g_db", "12g_fl", "boomstickshot" -> "12g";
         default -> switch (var1) {
            case "rpg" -> "";
            case "pistol", "smg" -> "9mm";
            case "shotgun" -> "12g";
            case "sniper" -> "338";
            default -> "5_56x45";
         };
      };
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != level) {
            level = var1.level;
            LATE.clear();
            PLAYING.clear();
            VOICES.clear();
            playing = 0;
         }

         if (var1.level != null && !var1.isPaused()) {
            tick++;
            Iterator var2 = LATE.iterator();

            while (var2.hasNext()) {
               GunSounds.Late var3 = (GunSounds.Late)var2.next();
               if (var3.tick <= tick) {
                  var2.remove();
                  sound(var3.voice, var3.silenced, var3.at, var3.range, var3.shooter, var3.told);
               }
            }

            if (tick % 5 == 0 && !PLAYING.isEmpty()) {
               net.minecraft.client.sounds.SoundManager var5 = var1.getSoundManager();
               playing = 0;
               ObjectIterator var6 = PLAYING.values().iterator();

               while (var6.hasNext()) {
                  ArrayDeque<SoundInstance> var4 = (ArrayDeque<SoundInstance>)var6.next();
                  var4.removeIf(var1x -> !var5.isActive(var1x));
                  playing = playing + var4.size();
                  if (var4.isEmpty()) {
                     var6.remove();
                  }
               }
            }
         }
      }
   }

   private record Late(int tick, GunSounds.Voice voice, boolean silenced, Vec3 at, float range, int shooter, ServerMessageSound told) {
   }

   private static final class Shot extends AbstractSoundInstance {
      private Shot(SoundEvent var1, float var2, float var3, Vec3 var4) {
         super(var1, SoundSource.PLAYERS, RandomSource.create());
         this.attenuation = Attenuation.NONE;
         this.volume = var2;
         this.pitch = var3;
         this.relative = var4 == null;
         if (var4 != null) {
            this.x = var4.x;
            this.y = var4.y;
            this.z = var4.z;
         }
      }
   }

   private record Voice(String family, float pitch, boolean silenced, boolean machine, String gfo) {
   }
}
