package ivf.forge.client.launcher;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.client.GunScope;
import ivf.forge.client.VehicleZoom;
import ivf.forge.client.audio.AcousticScene;
import ivf.forge.client.sight.GuiSightPen;
import ivf.forge.launcher.DistantTarget;
import ivf.forge.launcher.LauncherItem;
import ivf.forge.launcher.LauncherNetwork;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.LauncherServer;
import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.LockTargets;
import ivf.forge.launcher.RocketEntity;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class LauncherClient {
   public static final KeyMapping RELOAD = new KeyMapping("key.ivf.launcher_reload", KeyConflictContext.IN_GAME, Type.KEYSYM, 82, "key.categories.ivf");
   public static final KeyMapping CLU_FIELD = new KeyMapping("key.ivf.launcher_field", KeyConflictContext.IN_GAME, Type.KEYSYM, 90, "key.categories.ivf");
   private static int aimTicks;
   private static int aimPrev;
   private static Entity candidate;
   private static int lockTicks;
   private static int shotAge = -1;
   private static LauncherSpec.Kick shotKick;
   private static int shotEject = 5;
   static double worldFov = 70.0;
   static int javelinMode = 0;
   private static final Map<Integer, Long> OTHERS = new HashMap<>();
   private static boolean zuTrigger;
   private static boolean towedUse;
   static final int RAISE_TICKS = 6;
   static final int BREATH_MAX = 60;
   static final int WINDED_TICKS = 60;
   static int breath = 60;
   static int winded;
   static boolean holding;
   private static double swayYaw;
   private static double swayPitch;
   private static double swayTime;
   private static double swaySize;
   static int pgoRange = 200;
   static double cluPower = 6.0;
   private static double cluShown = 6.0;
   static boolean seeking;
   private static int lost;
   static String note = "";
   static long noteUntil;
   static int cone;
   private static final Map<Integer, Long> FLARED = new HashMap<>();
   private static long rolledFor = Long.MIN_VALUE;
   static int flareBlink;
   private static int ignoreId = -1;
   private static long ignoreUntil;
   static float flareBreaks = 0.7F;
   private static int blowTicks;
   private static Consumer<AircraftWeaponNetwork.Flares> prevFlares = f -> {};
   private static final Consumer<AircraftWeaponNetwork.Flares> FLARE_HOOK = f -> {
      prevFlares.accept(f);
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (FLARED.size() > 64) {
            FLARED.clear();
         }

         FLARED.put(f.entity(), mc.level.getGameTime());
      }
   };
   private static int kickSide = 1;

   static void note(String text) {
      note = text;
      noteUntil = System.nanoTime() + 1800000000L;
   }

   private LauncherClient() {
   }

   public static float aim(float partial) {
      float raw = Mth.clamp(Mth.lerp(partial, aimPrev, aimTicks) / 6.0F, 0.0F, 1.0F);
      return raw * raw * (3.0F - 2.0F * raw);
   }

   static float kickCurve(LauncherSpec.Kick k, float t) {
      if (k != null && !(t < 0.0F)) {
         float curve;
         if (t < k.rise()) {
            curve = Mth.sin(t / k.rise() * (float) (Math.PI / 2));
         } else if (t < k.rise() + k.settle()) {
            curve = 0.5F + 0.5F * Mth.cos((t - k.rise()) / k.settle() * (float) Math.PI);
         } else {
            curve = 0.0F;
         }

         if (k.soft()) {
            float m = t - shotEject - 1.0F;
            if (m >= 0.0F && m < 6.0F) {
               curve += 0.35F * Mth.sin(m / 6.0F * (float) Math.PI);
            }
         }

         return curve;
      } else {
         return 0.0F;
      }
   }

   public static float recoil(float partial) {
      return shotAge < 0 ? 0.0F : kickCurve(shotKick, shotAge + partial);
   }

   public static float shotTicks(Entity shooter, float partial) {
      if (shooter == null) {
         return -1.0F;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (shooter == mc.player) {
            return shotAge < 0 ? -1.0F : shotAge + partial;
         } else {
            Long at = OTHERS.get(shooter.getId());
            return at != null && mc.level != null ? (float)(mc.level.getGameTime() - at) + partial : -1.0F;
         }
      }
   }

   public static void rocketSeen(RocketEntity rocket) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && rocket.tickCount <= 2) {
         Vec3 at = new Vec3(rocket.xo, rocket.yo, rocket.zo);
         Player best = null;
         double bestD = 9.0;

         for (Player p : mc.level.players()) {
            double d = p.getEyePosition().distanceToSqr(at);
            if (d < bestD) {
               bestD = d;
               best = p;
            }
         }

         if (best != null && best != mc.player) {
            if (OTHERS.size() > 64) {
               OTHERS.clear();
            }

            OTHERS.putIfAbsent(best.getId(), mc.level.getGameTime());
            if (mc.level.getGameTime() - OTHERS.get(best.getId()) > 2L) {
               OTHERS.put(best.getId(), mc.level.getGameTime());
            }
         }
      }
   }

   static double power(LauncherSpec spec) {
      return switch (spec.sight()) {
         case PGO -> spec == LauncherSpec.MK153 ? 3.8 : 3.5;
         case CLU -> cluShown;
         case FRAME -> 1.8;
         case STINGER, IGLA -> 1.3;
      };
   }

   private static double seen(double fov, double power, float aim) {
      return Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(fov) / 2.0) / (1.0 + (power - 1.0) * aim)));
   }

   public static double mouseScale() {
      Minecraft mc = Minecraft.getInstance();
      LauncherSpec spec = mc.player == null ? null : held(mc.player);
      return spec != null && mc.options.getCameraType().isFirstPerson() ? 1.0 / (1.0 + (power(spec) - 1.0) * aim(mc.getFrameTime())) : 1.0;
   }

   static LauncherSpec held(Player player) {
      ItemStack stack = player.getMainHandItem();
      return stack.getItem() instanceof LauncherItem item ? item.spec : null;
   }

   static boolean aiming(Player player) {
      return player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND && player.getUseItem().getItem() instanceof LauncherItem;
   }

   static boolean locked(LauncherSpec spec) {
      return candidate != null && lockTicks >= spec.lockTicks;
   }

   static Entity candidate() {
      return candidate;
   }

   static double lockProgress(LauncherSpec spec) {
      return spec.lockTicks <= 0 ? 0.0 : Math.min(1.0, (double)lockTicks / spec.lockTicks);
   }

   static boolean raisedFully() {
      return aimTicks >= 6;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         Player player = mc.player;
         if (!mc.isPaused()) {
            if (mc.level == null) {
               OTHERS.clear();
               FLARED.clear();
               shotAge = -1;
               shotKick = null;
            }

            if (mc.level != null && mc.level.getGameTime() % 40L == 0L) {
               OTHERS.entrySet().removeIf(e -> mc.level.getGameTime() - e.getValue() > 40L);
            }

            if (AircraftWeaponNetwork.flareReceiver != FLARE_HOOK) {
               prevFlares = AircraftWeaponNetwork.flareReceiver;
               AircraftWeaponNetwork.flareReceiver = FLARE_HOOK;
            }

            if (blowTicks > 0) {
               blowTicks--;
            }

            if (flareBlink > 0) {
               flareBlink--;
            }

            if (shotAge >= 0 && ++shotAge > 40) {
               shotAge = -1;
            }

            boolean use = player != null && player.getVehicle() instanceof TowedGunEntity && mc.screen == null && mc.options.keyUse.isDown();
            if (use && !towedUse) {
               GunScope.nextPower(mc);
            }

            towedUse = use;
            if (player == null || !(player.getVehicle() instanceof Zu23Entity) && !(player.getVehicle() instanceof TowedGunEntity)) {
               if (zuTrigger) {
                  zuTrigger = false;
                  LauncherNetwork.CHANNEL.sendToServer(new LauncherNetwork.Trigger(false));
               }

               LauncherSpec spec = player == null ? null : held(player);
               if (spec == null) {
                  aimPrev = 0;
                  aimTicks = 0;
                  candidate = null;
                  lockTicks = 0;
                  holding = false;
                  seeking = false;
                  breathe(false);

                  while (RELOAD.consumeClick()) {
                  }

                  while (CLU_FIELD.consumeClick()) {
                  }
               } else {
                  ItemStack stack = player.getMainHandItem();
                  int battery = LauncherItem.battery(stack);

                  while (RELOAD.consumeClick()) {
                     if (mc.screen == null && !spec.disposable) {
                        boolean loaded = LauncherItem.loaded(stack) != null;
                        if (spec.guidance == LauncherSpec.Guidance.TOP_ATTACK && loaded && battery > 0) {
                           javelinMode = javelinMode == 0 ? 1 : 0;
                           mc.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.4F));
                           if (!aiming(player)) {
                              player.displayClientMessage(Component.literal(javelinMode == 0 ? "§aJavelin: атака сверху" : "§eJavelin: прямая атака"), true);
                           }
                        } else {
                           LauncherNetwork.CHANNEL.sendToServer(new LauncherNetwork.Reload());
                        }
                     }
                  }

                  while (CLU_FIELD.consumeClick()) {
                     if (mc.screen == null && spec.sight() == LauncherSpec.Sight.CLU) {
                        cluPower = cluPower > 6.0 ? 4.0 : 10.0;
                        mc.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.9F, 0.3F));
                     }
                  }

                  boolean aiming = aiming(player);
                  int was = aimTicks;
                  if (aiming) {
                     aimPrev = was;
                     aimTicks = Math.min(was + 1, 1000);
                  } else {
                     aimPrev = Math.min(was, 6);
                     aimTicks = Math.max(0, aimPrev - 2);
                  }

                  breathe(aiming && aimTicks >= 6 && mc.screen == null && mc.options.keySprint.isDown());
                  if (aiming && aimTicks % 2 == 0) {
                     cone = LauncherServer.cone(mc.level, player, spec);
                  }

                  if (!aiming) {
                     cone = 0;
                  }

                  seeking = spec.guidance != LauncherSpec.Guidance.NONE && aiming && aimTicks >= 6 && battery > 0 && LauncherItem.ready(stack);
                  if (!seeking) {
                     candidate = null;
                     lost = 0;
                     lockTicks = 0;
                  } else {
                     long now = mc.level.getGameTime();
                     LockTargets.distant.get();
                     boolean gone = candidate != null && (!candidate.isAlive() || candidate.isRemoved() || IvfFleetApi.isWreck(candidate));
                     if (candidate == null || gone || LockTargets.inSeeker(spec, player, candidate) || ++lost > 8) {
                        Entity found = candidate != null && !gone && lost <= 8 ? candidate : LockTargets.find(spec, player);
                        if (found != null || !(candidate instanceof DistantTarget) || candidate.isAlive() || ++lost > 8) {
                           lost = 0;
                           if (found != null && IvfFleetApi.isWreck(found)) {
                              found = null;
                           }

                           if (found != null && found.getId() == ignoreId && now < ignoreUntil) {
                              found = null;
                           }

                           if (found != null && candidate != null && found.getId() == candidate.getId()) {
                              candidate = found;
                              lockTicks++;
                           } else {
                              candidate = found;
                              lockTicks = found == null ? 0 : 1;
                           }

                           if (candidate != null && spec.guidance == LauncherSpec.Guidance.AIR) {
                              Long at = FLARED.get(candidate.getId());
                              if (at != null && now - at <= 20L && at != rolledFor) {
                                 rolledFor = at;
                                 if (player.getRandom().nextFloat() < flareBreaks) {
                                    flareBlink = 24;
                                    ignoreId = candidate.getId();
                                    ignoreUntil = now + 30L;
                                    candidate = null;
                                    lockTicks = 0;
                                 }
                              }
                           }

                           if (candidate != null && flareBlink == 0) {
                              boolean locked = locked(spec);
                              if (aimTicks % (locked ? 3 : 9) == 0) {
                                 mc.getSoundManager()
                                    .play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), locked ? 1.9F : 0.75F, 0.35F));
                              }
                           }
                        }
                     }
                  }
               }
            } else {
               boolean down = mc.screen == null && mc.options.keyAttack.isDown();
               if (down != zuTrigger) {
                  zuTrigger = down;
                  LauncherNetwork.CHANNEL.sendToServer(new LauncherNetwork.Trigger(down));
               }

               while (RELOAD.consumeClick()) {
                  if (mc.screen == null) {
                     LauncherNetwork.CHANNEL.sendToServer(new LauncherNetwork.Reload());
                  }
               }

               aimPrev = 0;
               aimTicks = 0;
               candidate = null;
            }
         }
      }
   }

   private static void breathe(boolean want) {
      if (want && winded == 0 && breath > 0) {
         holding = true;
         if (--breath == 0) {
            holding = false;
            winded = 60;
         }
      } else {
         holding = false;
         if (winded > 0) {
            winded--;
         } else if (breath < 60) {
            breath = Math.min(60, breath + 2);
         }
      }
   }

   static double swayAmplitude(LauncherSpec spec, Player p) {
      double a = switch (spec.sight()) {
         case PGO -> 0.3;
         case CLU -> 0.2;
         case FRAME -> 0.38;
         case STINGER, IGLA -> 0.28;
      };
      if (p.getPose() == Pose.SWIMMING && !p.isInWater()) {
         a *= 0.35;
      } else if (p.isCrouching()) {
         a *= 0.6;
      }

      if (p.getDeltaMovement().horizontalDistanceSqr() > 9.0E-4) {
         a *= 1.7;
      }

      if (holding) {
         a *= 0.15;
      } else if (winded > 0) {
         a *= 2.0;
      }

      return a;
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         Player p = mc.player;
         LauncherSpec spec = p == null ? null : held(p);
         if (spec != null && mc.level != null && mc.screen == null && !mc.isPaused() && aiming(p) && mc.options.getCameraType().isFirstPerson()) {
            double dt = Math.min(2.0, (double)mc.getDeltaFrameTime());
            swayTime += dt / 20.0;
            swaySize = swaySize + (swayAmplitude(spec, p) - swaySize) * (1.0 - Math.exp(-dt * 0.25));
            double amp = swaySize * aim(event.renderTickTime);
            cluShown = cluShown + (cluPower - cluShown) * (1.0 - Math.exp(-mc.getDeltaFrameTime() * 0.35));
            double t = swayTime;
            double yaw = amp * (Math.sin(t * 0.9) + 0.5 * Math.sin(t * 2.3 + 1.0));
            double pitch = amp * 0.7 * (Math.sin(t * 1.3 + 2.0) + 0.4 * Math.sin(t * 2.9));
            double dy = yaw - swayYaw;
            double dp = pitch - swayPitch;
            swayYaw = yaw;
            swayPitch = pitch;
            double k = 0.15 * VehicleZoom.mouseScale();
            if (Math.abs(dy) + Math.abs(dp) > 1.0E-6) {
               p.turn(dy / k, dp / k);
            }
         } else {
            swaySize = 0.0;
            swayPitch = 0.0;
            swayYaw = 0.0;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void wheel(MouseScrollingEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.screen == null) {
         LauncherSpec spec = held(mc.player);
         if (spec != null && aiming(mc.player)) {
            int step = event.getScrollDelta() > 0.0 ? 1 : -1;
            if (spec.sight() == LauncherSpec.Sight.PGO) {
               pgoRange = Mth.clamp(pgoRange + step * 100, 100, Math.max(100, spec.sightRange()));
            } else if (spec.sight() == LauncherSpec.Sight.CLU) {
               cluPower = Mth.clamp(cluPower * (step > 0 ? 1.2 : 0.8333333333333334), 3.0, 12.0);
            } else if (LauncherIrons.drum(spec)) {
               LauncherIrons.wheel(spec, step);
            }

            event.setCanceled(true);
         }
      }
   }

   static void blowback(LauncherNetwork.Blowback b) {
      AcousticScene.expose(b.kind() == 1 ? 0.9 : 0.6);
      blowTicks = b.kind() == 1 ? 30 : 16;
      Minecraft mc = Minecraft.getInstance();
      note(b.kind() == 1 ? "ВЫХЛОП ОТРАЗИЛСЯ ОТ СТЕНЫ" : "ВЫСТРЕЛ В ПОМЕЩЕНИИ");
   }

   @SubscribeEvent
   public static void mouse(Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.screen == null && mc.options.keyAttack.matchesMouse(event.getButton())) {
         LauncherSpec spec = held(mc.player);
         if (spec != null) {
            if (event.getAction() == 1 || event.getAction() == 0) {
               event.setCanceled(true);
               if (event.getAction() == 1) {
                  if (!aiming(mc.player)) {
                     mc.player.displayClientMessage(Component.literal("§7Сначала прицельтесь: зажмите ПКМ"), true);
                  } else {
                     shoot(mc, spec);
                  }
               }
            }
         }
      }
   }

   private static void shoot(Minecraft mc, LauncherSpec spec) {
      if (aimTicks >= 7) {
         ItemStack stack = mc.player.getMainHandItem();
         if (mc.level.getGameTime() >= LauncherServer.next(stack)) {
            if (!LauncherItem.ready(stack)) {
               LauncherNetwork.CHANNEL.sendToServer(new LauncherNetwork.Fire(-1));
            } else if (spec.guidance != LauncherSpec.Guidance.NONE && !locked(spec)) {
               mc.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)LauncherRegistry.CLICK.get(), 1.0F, 0.6F));
               if (LauncherItem.battery(stack) > 0) {
                  note(candidate == null ? "НЕТ ЦЕЛИ В ПРИЦЕЛЕ" : "ЗАХВАТ ЕЩЁ НЕ ВЗЯТ");
               }
            } else {
               LauncherNetwork.CHANNEL.sendToServer(new LauncherNetwork.Fire(candidate == null ? -1 : candidate.getId(), javelinMode));
               shotKick = spec.kick();
               shotEject = spec.ejectTicks();
               shotAge = 0;
               kickSide = mc.player.getRandom().nextBoolean() ? 1 : -1;
               candidate = null;
               lockTicks = 0;
            }
         }
      }
   }

   @SubscribeEvent
   public static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson()) {
         if (blowTicks > 0) {
            float k = (blowTicks - (float)event.getPartialTick()) / 30.0F;
            float t = (mc.player.tickCount + (float)event.getPartialTick()) * 2.1F;
            event.setPitch(event.getPitch() + Mth.sin(t) * 1.2F * k);
            event.setRoll(event.getRoll() + Mth.sin(t * 1.3F + 1.0F) * 1.6F * k);
         }

         if (shotAge >= 0 && shotKick != null) {
            float c = kickCurve(shotKick, shotAge + (float)event.getPartialTick()) * ((Double)IvfClientConfig.WEAPON_SHAKE.get()).floatValue();
            if (!(c <= 0.0F)) {
               event.setPitch(event.getPitch() - shotKick.pitch() * c * 0.22F);
               event.setYaw(event.getYaw() + kickSide * shotKick.yaw() * c * 0.25F);
               event.setRoll(event.getRoll() + kickSide * shotKick.roll() * c * 0.25F);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void finalFov(ComputeFov event) {
      Minecraft mc = Minecraft.getInstance();
      LauncherSpec spec = mc.player == null ? null : held(mc.player);
      if (!event.usedConfiguredFov()) {
         if (spec != null && LauncherIrons.eye(spec) != null && mc.options.getCameraType().isFirstPerson()) {
            event.setFOV(Mth.lerp(aim((float)event.getPartialTick()), event.getFOV(), worldFov));
         }
      } else {
         if (spec != null && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson()) {
            event.setFOV(seen(event.getFOV(), power(spec), aim((float)event.getPartialTick())));
         }

         worldFov = event.getFOV();
      }
   }

   @SubscribeEvent
   public static void attack(InteractionKeyMappingTriggered event) {
      Minecraft mc = Minecraft.getInstance();
      if (event.isAttack()
         && mc.player != null
         && (held(mc.player) != null || mc.player.getVehicle() instanceof Zu23Entity || mc.player.getVehicle() instanceof TowedGunEntity)) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }

      if (event.isUseItem() && mc.player != null && mc.player.getVehicle() instanceof TowedGunEntity) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   @SubscribeEvent
   public static void crosshair(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()) && mc.player != null && held(mc.player) != null && aiming(mc.player)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hud(net.minecraftforge.client.event.RenderGuiEvent.Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.screen == null && !mc.options.hideGui && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson()) {
         if (mc.player.getVehicle() instanceof Zu23Entity gun) {
            LauncherSights.zap23(event.getGuiGraphics(), gun, event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
            event.setCanceled(true);
         } else if (mc.player.getVehicle() instanceof TowedGunEntity gun) {
            LauncherSights.towed(event.getGuiGraphics(), gun, event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
            event.setCanceled(true);
         } else {
            LauncherSpec spec = held(mc.player);
            float raised = aim(event.getPartialTick());
            if (spec != null && raised > 0.3F) {
               GuiGraphics g = event.getGuiGraphics();
               ItemStack stack = mc.player.getMainHandItem();
               int w = event.getWindow().getWidth();
               int h = event.getWindow().getHeight();
               LauncherSights.draw(
                  g,
                  spec,
                  candidate,
                  lockProgress(spec),
                  locked(spec),
                  event.getWindow().getGuiScaledWidth(),
                  event.getWindow().getGuiScaledHeight(),
                  Math.min(1.0F, raised),
                  mc.player.tickCount + event.getPartialTick(),
                  javelinMode
               );
               GuiSightPen p = GuiSightPen.begin(g);

               try {
                  if (spec == LauncherSpec.JAVELIN && raised > 0.85F) {
                     JavelinHud.draw(
                        p,
                        w,
                        h,
                        candidate,
                        lockProgress(spec),
                        locked(spec),
                        LauncherItem.ready(stack),
                        Math.max(0L, LauncherServer.next(stack) - mc.level.getGameTime()),
                        javelinMode,
                        event.getPartialTick()
                     );
                  }

                  LauncherHud.draw(p, w, h, spec, stack);
               } finally {
                  p.end();
               }

               event.setCanceled(true);
            }
         }
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      private Setup() {
      }

      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent event) {
         event.register(LauncherClient.RELOAD);
         event.register(LauncherClient.CLU_FIELD);
         LauncherNetwork.clientBlowback = LauncherClient::blowback;
      }

      @SubscribeEvent
      public static void renderers(RegisterRenderers event) {
         event.registerEntityRenderer((EntityType)LauncherRegistry.ROCKET.get(), RocketRenderer::new);
         event.registerEntityRenderer((EntityType)LauncherRegistry.ZU23_ENTITY.get(), Zu23Renderer::new);
         event.registerEntityRenderer((EntityType)LauncherRegistry.TOW_M220_ENTITY.get(), TowedGunRenderer::new);
         event.registerEntityRenderer((EntityType)LauncherRegistry.MORTAR_2B14_ENTITY.get(), TowedGunRenderer::new);
         event.registerEntityRenderer((EntityType)LauncherRegistry.MORTAR_2B11_ENTITY.get(), TowedGunRenderer::new);
         event.registerEntityRenderer((EntityType)LauncherRegistry.SHELL.get(), ShellRenderer::new);
      }
   }
}
