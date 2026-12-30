package com.flpv.inbound.client.cam;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.Keys;
import com.flpv.inbound.client.hud.ClientFlights;
import com.flpv.inbound.client.hud.HudDraw;
import com.flpv.inbound.client.render.ScreenProjection;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.target.TargetPicker;
import com.flpv.inbound.util.Local;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.event.level.LevelEvent.Unload;
import org.jetbrains.annotations.Nullable;

public final class ProjectileCamera {
   private static final int LOST_TICKS = 30;
   private static final int IMPACT_STATIC = 8;
   private static final int IMPACT_TICKS = 110;
   private static final double IMPACT_RANGE = 40.0;
   private static final RandomSource NOISE = RandomSource.create();
   @Nullable
   private static UUID following;
   private static boolean active;
   private static int lostTicks;
   private static float savedYaw;
   private static float savedPitch;
   private static CameraType savedCamera = CameraType.FIRST_PERSON;
   private static boolean shiftWasDown;
   @Nullable
   private static Vec3 newTarget;
   private static int newTargetTicks;
   private static ProjectileCamera.Shot shot = ProjectileCamera.Shot.WAIT;
   @Nullable
   private static Marker rig;
   @Nullable
   private static Vec3 pad;
   private static float padYaw;
   @Nullable
   private static Vec3 lastPos;
   @Nullable
   private static Vec3 lastDir;
   private static boolean lastTerminal;
   private static int impactTick;
   @Nullable
   private static Vec3 impactAt;
   private static float orbit;
   @Nullable
   private static ClientFlights.Tracked mapped;
   private static final Set<UUID> SEEN = new HashSet<>();
   private static boolean nuclearFeed;

   private ProjectileCamera() {
   }

   public static boolean isActive() {
      return active;
   }

   public static boolean hasNuclearFeed() {
      return active && nuclearFeed;
   }

   public static boolean isViewing() {
      Minecraft var0 = Minecraft.getInstance();
      return active && var0.getCameraEntity() instanceof StrikeProjectile;
   }

   public static boolean isFilming() {
      return active && (shot == ProjectileCamera.Shot.LAUNCH || shot == ProjectileCamera.Shot.IMPACT && impactTick >= 8);
   }

   public static void cycle() {
      Minecraft var0 = Minecraft.getInstance();
      LocalPlayer var1 = var0.player;
      if (var1 != null) {
         List var2 = ClientFlights.all();
         if (var2.isEmpty()) {
            if (active) {
               exit();
            } else {
               var1.displayClientMessage(Component.translatable("inbound.camera.none").withStyle(ChatFormatting.GRAY), true);
            }
         } else {
            int var3 = -1;
            if (active && following != null) {
               for (int var4 = 0; var4 < var2.size(); var4++) {
                  if (((ClientFlights.Tracked)var2.get(var4)).id.equals(following)) {
                     var3 = var4;
                  }
               }

               if (var3 == var2.size() - 1) {
                  exit();
                  return;
               }
            }

            follow((ClientFlights.Tracked)var2.get(var3 + 1));
         }
      }
   }

   private static void follow(ClientFlights.Tracked var0) {
      Minecraft var1 = Minecraft.getInstance();
      LocalPlayer var2 = var1.player;
      if (var2 != null) {
         if (!active) {
            savedYaw = var2.getYRot();
            savedPitch = var2.getXRot();
            savedCamera = var1.options.getCameraType();
            var1.options.setCameraType(CameraType.FIRST_PERSON);
            shiftWasDown = var1.options.keyShift.isDown();
         }

         active = true;
         following = var0.id;
         nuclearFeed = var0.nuclear();
         lostTicks = 0;
         newTarget = null;
         shot = ProjectileCamera.Shot.WAIT;
         pad = null;
         lastDir = null;
         lastPos = null;
         lastTerminal = false;
         mapped = null;
         TacticalMap.reset();
         StrikeProjectile var3 = var0.entity();
         if (var3 != null) {
            aimAlong(var2, var3);
         }

         var1.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.4F));
      }
   }

   private static void aimAlong(LocalPlayer var0, StrikeProjectile var1) {
      var0.setYRot(var1.getYRot());
      var0.setXRot(Mth.clamp(var1.getXRot() + 8.0F, -89.0F, 89.0F));
      var0.yRotO = var0.getYRot();
      var0.xRotO = var0.getXRot();
   }

   public static void exit() {
      Minecraft var0 = Minecraft.getInstance();
      if (active) {
         active = false;
         following = null;
         mapped = null;
         lostTicks = 0;
         shot = ProjectileCamera.Shot.WAIT;
         rig = null;
         if (var0.player != null) {
            var0.setCameraEntity(var0.player);
            var0.player.setYRot(savedYaw);
            var0.player.setXRot(savedPitch);
         }

         var0.options.setCameraType(savedCamera);
      }
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      autoFollow(var0);
      if (active) {
         if (var0.player != null && var0.level != null) {
            boolean var1 = var0.options.keyShift.isDown();
            if (var1 && !shiftWasDown) {
               shiftWasDown = true;
               exit();
            } else {
               shiftWasDown = var1;
               if (newTargetTicks > 0) {
                  newTargetTicks--;
               }

               if (shot == ProjectileCamera.Shot.IMPACT) {
                  impactTick++;
                  if (impactTick == 8) {
                     film(var0, impactAt, 0.0F);
                  }

                  if (impactTick >= 8) {
                     orbitImpact(var0);
                  }

                  if (impactTick >= 118) {
                     next(var0);
                  }
               } else {
                  ClientFlights.Tracked var2 = following == null ? null : ClientFlights.find(following);
                  StrikeProjectile var3 = var2 == null ? null : var2.entity();
                  if (var3 != null || lastPos == null || !lastTerminal && var2 != null && !(lastPos.distanceTo(var2.target()) < 40.0)) {
                     if (var2 == null) {
                        if (lostTicks == 0) {
                           var0.setCameraEntity(var0.player);
                        }

                        shot = ProjectileCamera.Shot.WAIT;
                        if (++lostTicks >= 30) {
                           next(var0);
                        }
                     } else if (var3 != null && (var3.isActive() || var3.flightPhase().onLauncher())) {
                        mapped = null;
                        if (var3.isActive()) {
                           lastPos = var3.position();
                           Vec3 var4 = var3.position().subtract(var3.xo, var3.yo, var3.zo);
                           if (var4.lengthSqr() > 1.0E-4) {
                              lastDir = var4.normalize();
                           }

                           lastTerminal = var3.flightPhase() == FlightPhase.TERMINAL || var3.flightPhase() == FlightPhase.DRILL;
                        }

                        if (pad == null && var3.flightPhase().onLauncher()) {
                           pad = var3.position();
                           padYaw = var3.getYRot();
                        }

                        boolean var5 = pad != null && (var3.flightPhase().launching() || var3.flightPhase() == FlightPhase.CLIMB && var3.phaseAge() < 25);
                        if (var5) {
                           if (shot != ProjectileCamera.Shot.LAUNCH) {
                              shot = ProjectileCamera.Shot.LAUNCH;
                              film(var0, Local.at(pad, padYaw, 0.0F, 24.0, 5.0, 2.0), 0.0F);
                              lookAt(pad, 1.0F);
                           }

                           trackRig(var3.getPosition(1.0F));
                        } else {
                           if (shot != ProjectileCamera.Shot.ONBOARD) {
                              if (shot == ProjectileCamera.Shot.LAUNCH) {
                                 aimAlong(var0.player, var3);
                              }

                              shot = ProjectileCamera.Shot.ONBOARD;
                           }

                           if (var0.getCameraEntity() != var3) {
                              var0.setCameraEntity(var3);
                           }

                           InboundNetwork.sendToServer(new C2S.CameraView(var3.getUUID(), var0.player.getYRot(), var0.player.getXRot()));
                        }
                     } else {
                        shot = ProjectileCamera.Shot.WAIT;
                        lastPos = null;
                        if (var0.getCameraEntity() != var0.player) {
                           var0.setCameraEntity(var0.player);
                        }

                        mapped = var2;
                        TacticalMap.tick(var2);
                     }
                  } else {
                     startImpact(var0, var2 == null ? lastPos : nearer(lastPos, var2.target()));
                  }
               }
            }
         } else {
            active = false;
            following = null;
         }
      }
   }

   private static void autoFollow(Minecraft var0) {
      List<ClientFlights.Tracked> var1 = ClientFlights.all();
      if (var1.isEmpty()) {
         SEEN.clear();
      } else {
         ClientFlights.Tracked var2 = null;

         for (ClientFlights.Tracked var4 : var1) {
            if (SEEN.add(var4.id) && var2 == null) {
               var2 = var4;
            }
         }

         if (var2 != null && !active && var0.screen == null && var0.player != null && (Boolean)InboundConfig.CLIENT.autoCamera.get()) {
            follow(var2);
         }
      }
   }

   private static void next(Minecraft var0) {
      List<ClientFlights.Tracked> var1 = ClientFlights.all();
      if (var1.isEmpty()) {
         exit();
      } else {
         follow((ClientFlights.Tracked)var1.get(0));
         if (var0.player != null && var0.getCameraEntity() != var0.player) {
            var0.setCameraEntity(var0.player);
         }
      }
   }

   private static Vec3 nearer(Vec3 var0, Vec3 var1) {
      return var0.distanceTo(var1) < 40.0 ? var0.lerp(var1, 0.5) : var0;
   }

   private static void startImpact(Minecraft var0, Vec3 var1) {
      shot = ProjectileCamera.Shot.IMPACT;
      impactTick = 0;
      impactAt = var1;
      Vec3 var2 = lastDir == null ? new Vec3(0.0, 0.0, 1.0) : lastDir;
      orbit = (float)Math.toDegrees(Math.atan2(-var2.x, var2.z));
      if (var0.player != null) {
         var0.setCameraEntity(var0.player);
      }
   }

   private static void orbitImpact(Minecraft var0) {
      if (rig != null && impactAt != null && var0.level != null) {
         float var1 = (impactTick - 8) / 110.0F;
         orbit += 0.35F;
         double var2 = 42.0F - 10.0F * var1;
         double var4 = Math.toRadians(orbit);
         Vec3 var6 = new Vec3(Math.sin(var4) * var2, 0.0, -Math.cos(var4) * var2);
         Vec3 var7 = impactAt.add(var6).add(0.0, 14.0F + 4.0F * var1, 0.0);
         int var8 = Mth.floor(var7.x);
         int var9 = Mth.floor(var7.z);
         if (var0.level.hasChunk(var8 >> 4, var9 >> 4)) {
            double var10 = var0.level.getHeight(Types.MOTION_BLOCKING, var8, var9);
            var7 = new Vec3(var7.x, Math.max(var7.y, var10 + 4.0), var7.z);
         }

         moveRig(var7);
         lookAt(impactAt.add(0.0, 6.0, 0.0), 0.5F);
      }
   }

   private static void film(Minecraft var0, @Nullable Vec3 var1, float var2) {
      if (var0.level != null && var0.player != null && var1 != null) {
         if (rig == null || rig.level() != var0.level) {
            rig = (Marker)EntityType.MARKER.create(var0.level);
         }

         if (rig != null) {
            rig.moveTo(var1.x, var1.y, var1.z, var2, 0.0F);
            rig.setOldPosAndRot();
            var0.setCameraEntity(rig);
         }
      }
   }

   private static void moveRig(Vec3 var0) {
      if (rig != null) {
         rig.setOldPosAndRot();
         rig.setPos(var0);
      }
   }

   private static void trackRig(Vec3 var0) {
      if (rig != null) {
         rig.setOldPosAndRot();
         lookAt(var0, 0.8F);
      }
   }

   private static void lookAt(Vec3 var0, float var1) {
      if (rig != null) {
         Vec3 var2 = var0.subtract(rig.position());
         float var3 = (float)Math.toDegrees(Math.atan2(-var2.x, var2.z));
         float var4 = (float)(-Math.toDegrees(Math.atan2(var2.y, Math.sqrt(var2.x * var2.x + var2.z * var2.z))));
         rig.setYRot(rig.getYRot() + Mth.wrapDegrees(var3 - rig.getYRot()) * var1);
         rig.setXRot(Mth.lerp(var1, rig.getXRot(), var4));
      }
   }

   public static void angles(ComputeCameraAngles var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (active && var1.player != null) {
         if (rig != null && var1.getCameraEntity() == rig) {
            float var5 = (float)var0.getPartialTick();
            var0.setYaw(rig.getViewYRot(var5));
            var0.setPitch(rig.getViewXRot(var5));
            var0.setRoll(0.0F);
         } else if (var1.getCameraEntity() instanceof StrikeProjectile var3) {
            float var4 = (float)var0.getPartialTick();
            var0.setYaw(var1.player.getViewYRot(var4));
            var0.setPitch(var1.player.getViewXRot(var4));
            var0.setRoll(var3.roll() * 0.5F);
         }
      }
   }

   public static void fov(ComputeFov var0) {
      if (isViewing()) {
         var0.setFOV(var0.getFOV() * 0.75);
      } else if (active && shot == ProjectileCamera.Shot.LAUNCH) {
         var0.setFOV(var0.getFOV() * 0.7);
      } else if (isFilming()) {
         var0.setFOV(var0.getFOV() * (0.8 - 0.15 * Math.min(1.0, (impactTick - 8) / 110.0)));
      }
   }

   public static void movement(MovementInputUpdateEvent var0) {
      if (active) {
         Input var1 = var0.getInput();
         var1.forwardImpulse = 0.0F;
         var1.leftImpulse = 0.0F;
         var1.up = var1.down = var1.left = var1.right = var1.jumping = var1.shiftKeyDown = false;
      }
   }

   public static void hideHand(RenderHandEvent var0) {
      if (active) {
         var0.setCanceled(true);
      }
   }

   public static void click(InteractionKeyMappingTriggered var0) {
      if (active) {
         var0.setCanceled(true);
         var0.setSwingHand(false);
         if (var0.isAttack()) {
            retarget();
         }
      }
   }

   private static void retarget() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.getCameraEntity() instanceof StrikeProjectile var2 && var0.level != null && var0.player != null) {
         Vec3 var3 = var0.gameRenderer.getMainCamera().getPosition();
         Vec3 var4 = Vec3.directionFromRotation(var0.player.getXRot(), var0.player.getYRot());
         TargetPicker.Pick var5 = TargetPicker.pick(var0.level, var2, var3, var4, 1024.0);
         if (var5 == null) {
            var0.player.displayClientMessage(Component.translatable("inbound.target_not_found").withStyle(ChatFormatting.RED), true);
         } else {
            C2S.AimHint var6;
            if (var5.entity() != null) {
               var6 = new C2S.AimHint(1, var5.point(), var5.entity().getId(), Vec3.ZERO);
            } else if (var5.target() instanceof Target.OfSubLevel var8) {
               var6 = new C2S.AimHint(2, var5.point(), 0, var8.plotPos());
            } else {
               var6 = new C2S.AimHint(0, var5.point(), 0, Vec3.ZERO);
            }

            InboundNetwork.sendToServer(new C2S.Retarget(var2.getUUID(), var6));
            newTarget = var5.point();
            newTargetTicks = 40;
            var0.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)ModSounds.DESIGNATOR_LOCK.get(), 1.0F, 0.8F));
         }
      }
   }

   public static void onLevelUnload(Unload var0) {
      if (rig != null && rig.level() == var0.getLevel()) {
         rig = null;
      }
   }

   public static void reset() {
      close();
      SEEN.clear();
   }

   public static void cancelled(Collection<UUID> var0) {
      if (following != null && var0.contains(following)) {
         close();
      }
   }

   private static void close() {
      if (active) {
         exit();
      }

      active = false;
      following = null;
      mapped = null;
      rig = null;
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (active && var2.player != null && !hasNuclearFeed()) {
         int var3 = var0.guiWidth();
         int var4 = var0.guiHeight();
         int var5 = var3 / 2;
         int var6 = var4 / 2;
         Font var7 = var2.font;
         float var8 = var1.getGameTimeDeltaPartialTick(false);
         ClientFlights.Tracked var9 = following == null ? null : ClientFlights.find(following);
         if (shot == ProjectileCamera.Shot.IMPACT) {
            if (impactTick < 8) {
               var0.fill(0, 0, var3, var4, -16777216);
               staticNoise(var0, var3, var4, 1.0F);
               big(
                  var0,
                  var7,
                  Component.translatable("inbound.camera.lost").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}),
                  var5,
                  var6 - 6,
                  2.0F
               );
            } else {
               letterbox(var0, var3, var4);
               caption(
                  var0, var7, Component.translatable("inbound.camera.impact").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}), var3, var4
               );
            }
         } else if (shot == ProjectileCamera.Shot.LAUNCH && var9 != null) {
            letterbox(var0, var3, var4);
            caption(
               var0,
               var7,
               Component.translatable("inbound.camera.launch", new Object[]{var9.displayName(), var9.number, var9.phase().displayName()})
                  .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}),
               var3,
               var4
            );
            hint(var0, var7, var3, var4);
         } else if (var9 == null && mapped != null) {
            TacticalMap.render(var0, var7, mapped, var8);
            boolean var26 = mapped.phase() == FlightPhase.TERMINAL
               || mapped.phase() == FlightPhase.DRILL
               || mapped.position(var8).distanceTo(mapped.target()) < 40.0;
            MutableComponent var27 = Component.translatable(var26 ? "inbound.map.hit" : "inbound.camera.lost")
               .withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
            big(var0, var7, var27, var5, var6 - 30, 2.0F);
         } else if (var9 == null) {
            var0.fill(0, 0, var3, var4, -16777216);
            staticNoise(var0, var3, var4, 1.0F);
            MutableComponent var10 = Component.translatable("inbound.camera.lost").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
            big(var0, var7, var10, var5, var6 - 6, 2.0F);
         } else if (!(var2.getCameraEntity() instanceof StrikeProjectile var11)) {
            TacticalMap.render(var0, var7, var9, var8);
            hint(var0, var7, var3, var4);
         } else {
            int var12 = -521606936;
            byte var13 = 16;
            byte var14 = 18;
            boolean var15 = var2.options.getCameraType().isFirstPerson();
            if (var15) {
               staticNoise(var0, var3, var4, 0.05F);

               for (byte var16 = 0; var16 < var4; var16 += 3) {
                  var0.fill(0, var16, var3, var16 + 1, 335544320);
               }
            }

            var0.fill(var13, var13, var13 + var14, var13 + 1, var12);
            var0.fill(var13, var13, var13 + 1, var13 + var14, var12);
            var0.fill(var3 - var13 - var14, var13, var3 - var13, var13 + 1, var12);
            var0.fill(var3 - var13 - 1, var13, var3 - var13, var13 + var14, var12);
            var0.fill(var13, var4 - var13 - 1, var13 + var14, var4 - var13, var12);
            var0.fill(var13, var4 - var13 - var14, var13 + 1, var4 - var13, var12);
            var0.fill(var3 - var13 - var14, var4 - var13 - 1, var3 - var13, var4 - var13, var12);
            var0.fill(var3 - var13 - 1, var4 - var13 - var14, var3 - var13, var4 - var13, var12);
            var0.fill(var5 - 22, var6, var5 - 5, var6 + 1, var12);
            var0.fill(var5 + 5, var6, var5 + 22, var6 + 1, var12);
            var0.fill(var5, var6 - 22, var5 + 1, var6 - 5, var12);
            var0.fill(var5, var6 + 5, var5 + 1, var6 + 22, var12);
            var0.fill(var5 - 1, var6 - 1, var5 + 2, var6 + 2, -49104);
            double var28 = var11.getY() - StrikeProjectile.surfaceY(var2.level, var11.getX(), var11.getZ());
            double var18 = ClientFlights.kmh(var11.speed());
            boolean var20 = var2.level.getGameTime() / 10L % 2L == 0L;
            String var21 = (var20 ? "● " : "  ")
               + Component.translatable("inbound.camera.rec").getString()
               + "  "
               + Component.translatable("inbound.hud.flight", new Object[]{var9.displayName().getString().toUpperCase(Locale.ROOT), var9.number}).getString();
            var0.drawString(var7, var21, var13 + 6, var13 + 6, var20 ? -49088 : -1513240);
            var0.drawString(
               var7,
               var9.phase().displayName().getString().toUpperCase(Locale.ROOT),
               var13 + 6,
               var13 + 18,
               var9.phase() == FlightPhase.TERMINAL ? -49088 : -1513240
            );
            Component[] var22 = new Component[]{
               Component.translatable("inbound.camera.alt", new Object[]{String.format(Locale.ROOT, "%.0f", var28)}),
               Component.translatable("inbound.camera.speed", new Object[]{String.format(Locale.ROOT, "%.0f", var18)})
            };

            for (int var23 = 0; var23 < var22.length; var23++) {
               var0.drawString(var7, var22[var23], var3 - var13 - 6 - var7.width(var22[var23]), var13 + 6 + 12 * var23, var23 == 3 ? -16320 : -1513240);
            }

            if (var9.nuclear()) {
               var0.drawString(var7, "☢", var5 - var7.width("☢") / 2, var13 + 6, -12256);
            }

            if (var11.pursuit() != StrikeProjectile.Pursuit.NONE) {
               boolean var29 = var11.pursuit() == StrikeProjectile.Pursuit.HELD;
               MutableComponent var24 = Component.translatable(var29 ? "inbound.camera.pursuit.held" : "inbound.camera.pursuit.waiting")
                  .withStyle(new ChatFormatting[]{var29 ? ChatFormatting.GREEN : ChatFormatting.GOLD, ChatFormatting.BOLD});
               var0.drawString(var7, var24, var5 - var7.width(var24) / 2, var4 - 60, -1);
            }

            if (var9.phase() == FlightPhase.LOITER && var20) {
               MutableComponent var30 = Component.translatable("inbound.camera.loiter")
                  .withStyle(new ChatFormatting[]{ChatFormatting.YELLOW, ChatFormatting.BOLD});
               var0.drawString(var7, var30, var5 - var7.width(var30) / 2, var4 - 48, -1);
            }

            hint(var0, var7, var3, var4);
         }
      }
   }

   private static void letterbox(GuiGraphics var0, int var1, int var2) {
      int var3 = Math.max(0, (var2 - (int)(var1 / 2.39)) / 2);
      var0.fill(0, 0, var1, var3, -16777216);
      var0.fill(0, var2 - var3, var1, var2, -16777216);
   }

   private static void caption(GuiGraphics var0, Font var1, Component var2, int var3, int var4) {
      int var5 = Math.max(0, (var4 - (int)(var3 / 2.39)) / 2);
      var0.drawString(var1, var2, 20, Math.max(6, var5 / 2 - 4), -1);
   }

   private static void hint(GuiGraphics var0, Font var1, int var2, int var3) {
      MutableComponent var4 = Component.translatable("inbound.camera.hint", new Object[]{Keys.CAMERA.getTranslatedKeyMessage()}).withStyle(ChatFormatting.GRAY);
      var0.drawString(var1, var4, var2 / 2 - var1.width(var4) / 2, var3 - 34, -1);
   }

   private static void target(GuiGraphics var0, Vec3 var1, int var2, int var3, int var4) {
      float[] var5 = ScreenProjection.project(var1);
      if (var5 != null) {
         int var6 = (int)(var5[0] * var2);
         int var7 = (int)(var5[1] * var3);
         if (var6 >= 0 && var6 <= var2 && var7 >= 0 && var7 <= var3) {
            HudDraw.box(var0, var6, var7, 7, var4);
         }
      }
   }

   private static void big(GuiGraphics var0, Font var1, Component var2, int var3, int var4, float var5) {
      var0.pose().pushPose();
      var0.pose().translate(var3, var4, 0.0F);
      var0.pose().scale(var5, var5, 1.0F);
      var0.drawString(var1, var2, -var1.width(var2) / 2, 0, -1);
      var0.pose().popPose();
   }

   private static void staticNoise(GuiGraphics var0, int var1, int var2, float var3) {
      int var4 = (int)(var1 * var2 / 40 * var3);

      for (int var5 = 0; var5 < var4; var5++) {
         int var6 = NOISE.nextInt(var1);
         int var7 = NOISE.nextInt(var2);
         int var8 = NOISE.nextInt(200) + 55;
         int var9 = 1 + NOISE.nextInt(6);
         var0.fill(var6, var7, var6 + var9, var7 + 1, 0xFF000000 | var8 << 16 | var8 << 8 | var8);
      }
   }

   private static enum Shot {
      ONBOARD,
      LAUNCH,
      IMPACT,
      WAIT;
   }
}
