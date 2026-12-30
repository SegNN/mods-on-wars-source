package com.flpv.client.kpz;

import com.flpv.FLPV;
import com.flpv.breach.ClientBloodHitFxHandler;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.kpz.ExecutionScript;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollified.client.ClientRagdoll;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHighlightEvent.Block;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVExecutionClient {
   private static final float FADE_OUT = 0.25F;
   private static final int CUE_GRAB = 1;
   private static final int CUE_KNIFE = 2;
   private static final int CUE_CUT = 4;
   private static final int CUE_GURGLE = 8;
   private static final int CUE_B1 = 16;
   private static final int CUE_B2 = 32;
   private static final int CUE_B3 = 64;
   private static final int CUE_B4 = 128;
   private static final int CUE_KNEES = 256;
   private static final int CUE_FALL = 512;
   private static final int CUE_OUT = 1024;
   private static final int CUE_STOOP = 2048;
   private static final int CUE_PAIN = 4096;
   private static final int CUE_DROPS = 8192;
   private static final float[] DRAW = new float[]{0.42F, 0.5F, 1.45F};
   private static final float[] HURT = new float[]{1.15F, 1.42F, 2.32F};
   private static final float[] OUT = new float[]{1.75F, 2.0F, 5.08F};
   private static final float[] KNEES_AT = new float[]{2.45F, 2.65F, 1.0F};
   private static final float[] FALL_AT = new float[]{3.3F, 3.45F, 3.52F};
   private static final SoundEvent GRAB = sound("execution_grab");
   private static final SoundEvent KNIFE = sound("execution_knife");
   private static final SoundEvent CUT = sound("execution_cut");
   private static final SoundEvent STAB = sound("execution_stab");
   private static final SoundEvent PULLED = sound("execution_out");
   private static final SoundEvent GURGLE = sound("execution_gurgle");
   private static final SoundEvent PAIN = sound("execution_pain");
   private static final SoundEvent SCREAM = sound("execution_scream");
   private static final SoundEvent KNEES = sound("execution_knees");
   private static final SoundEvent FALL = sound("execution_fall");
   private static final SoundEvent CLOTH = sound("execution_cloth");
   private static final SoundEvent DROPS = sound("execution_drops");
   private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.55F, 0.02F, 0.02F), 0.85F);
   private static final Map<Integer, FLPVExecutionClient.Exec> BY_ENTITY = new ConcurrentHashMap<>();
   private static final Map<Integer, float[]> SAVED_YAW = new HashMap<>();
   private static FLPVExecutionClient.Exec cinematic;
   private static final float SIDE = 112.0F;
   private static final float ABOVE = 13.0F;
   private static CameraType cameraBefore;
   private static float yawBefore;
   private static float pitchBefore;
   private static boolean sceneAsked;
   private static boolean sceneGiven;

   private static SoundEvent sound(String var0) {
      return SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", var0));
   }

   private FLPVExecutionClient() {
   }

   public static void receive(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = var0.readVarInt();
      if (var0.readBoolean()) {
         float var3 = var0.readFloat();
         int var4 = var0.readVarInt();
         int var5 = var0.readVarInt();
         boolean var6 = var0.readableBytes() >= 25;
         byte var7 = var6 ? var0.readByte() : 0;
         Vec3 var8 = var6 ? new Vec3(var0.readDouble(), var0.readDouble(), var0.readDouble()) : null;
         begin(var1, var2, var3, var4 / 20.0F, var5 / 20.0F, var7, var8);
      } else {
         end(var1, var2, var0.readBoolean());
      }
   }

   public static void begin(int var0, int var1, float var2, float var3, float var4, int var5, Vec3 var6) {
      registerScene();
      drop(BY_ENTITY.get(var0));
      drop(BY_ENTITY.get(var1));
      Minecraft var7 = Minecraft.getInstance();
      Entity var8 = var7.level == null ? null : var7.level.getEntity(var1);
      if (var6 == null && var8 != null) {
         var6 = var8.position();
      }

      if (var6 != null) {
         FLPVExecutionClient.Exec var9 = new FLPVExecutionClient.Exec(var0, var1, var2, var3, System.nanoTime() - (long)(var4 * 1.0E9F), var5, var6);
         BY_ENTITY.put(var0, var9);
         BY_ENTITY.put(var1, var9);
         if (var7.player != null && (var7.player.getId() == var0 || var7.player.getId() == var1)) {
            startCinematic(var7, var9);
         }
      }
   }

   public static void end(int var0, int var1, boolean var2) {
      FLPVExecutionClient.Exec var3 = BY_ENTITY.get(var1);
      if (var3 != null && var3.executionerId == var0 && var3.endNanos < 0L) {
         var3.endNanos = System.nanoTime();
         var3.killed = var2;
         if (cinematic == var3) {
            endCinematic(Minecraft.getInstance());
         }
      }
   }

   private static void drop(FLPVExecutionClient.Exec var0) {
      if (var0 != null) {
         BY_ENTITY.remove(var0.executionerId, var0);
         BY_ENTITY.remove(var0.victimId, var0);
         if (cinematic == var0) {
            endCinematic(Minecraft.getInstance());
         }
      }
   }

   public static boolean posing(int var0) {
      if (BY_ENTITY.isEmpty()) {
         return false;
      } else {
         FLPVExecutionClient.Exec var1 = BY_ENTITY.get(var0);
         return var1 != null && var1.weight(var0) > 0.0F;
      }
   }

   public static boolean drawsKnife(int var0) {
      if (BY_ENTITY.isEmpty()) {
         return false;
      } else {
         FLPVExecutionClient.Exec var1 = BY_ENTITY.get(var0);
         return var1 != null && var1.executionerId == var0 && var1.weight(var0) > 0.0F;
      }
   }

   public static boolean cinematic() {
      return cinematic != null;
   }

   private static boolean selfHeld(Minecraft var0) {
      FLPVExecutionClient.Exec var1 = var0.player == null ? null : BY_ENTITY.get(var0.player.getId());
      return var1 != null && var1.victimId == var0.player.getId() && var1.endNanos < 0L;
   }

   public static boolean dying(int var0) {
      FLPVExecutionClient.Exec var1 = BY_ENTITY.isEmpty() ? null : BY_ENTITY.get(var0);
      return var1 != null && var1.victimId == var0 && var1.seconds() > HURT[var1.variant];
   }

   private static void startCinematic(Minecraft var0, FLPVExecutionClient.Exec var1) {
      if (cinematic == null) {
         cameraBefore = var0.options.getCameraType();
         yawBefore = var0.player.getYRot();
         pitchBefore = var0.player.getXRot();
      }

      cinematic = var1;
      var0.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      float var2 = var1.yaw + 112.0F;
      var0.player.setYRot(var2);
      var0.player.yRotO = var2;
      var0.player.setXRot(13.0F);
      var0.player.xRotO = 13.0F;
   }

   private static void endCinematic(Minecraft var0) {
      FLPVExecutionClient.Exec var1 = cinematic;
      cinematic = null;
      if (cameraBefore != null) {
         var0.options.setCameraType(cameraBefore);
      }

      cameraBefore = null;
      if (var1 != null && var0.player != null && var0.player.getId() == var1.executionerId) {
         var0.player.setYRot(yawBefore);
         var0.player.yRotO = yawBefore;
         var0.player.setXRot(pitchBefore);
         var0.player.xRotO = pitchBefore;
      }
   }

   static ExecutionScript.Frame frame(FLPVExecutionClient.Exec var0, float var1, double var2) {
      double[] var4 = offset(var0, Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(var0.executionerId), var1);
      return ExecutionScript.frame(var0.variant, var0.seconds(), var2, var4[0], var4[2]);
   }

   public static boolean bentForTests() {
      return sceneGiven;
   }

   static FLPVExecutionClient.Exec of(int var0) {
      return BY_ENTITY.isEmpty() ? null : BY_ENTITY.get(var0);
   }

   private static double[] offset(FLPVExecutionClient.Exec var0, Entity var1, float var2) {
      if (var1 == null) {
         return new double[]{0.0, 0.0, 8.5};
      } else {
         double var3 = Math.toRadians(var0.yaw);
         double var5 = 0.05859375;
         double var7 = Mth.lerp(var2, var1.xOld, var1.getX()) - var0.anchor.x;
         double var9 = Mth.lerp(var2, var1.yOld, var1.getY()) - var0.anchor.y;
         double var11 = Mth.lerp(var2, var1.zOld, var1.getZ()) - var0.anchor.z;
         return new double[]{(var7 * Math.cos(var3) + var11 * Math.sin(var3)) / var5, -var9 / var5, (var7 * Math.sin(var3) - var11 * Math.cos(var3)) / var5};
      }
   }

   static double[] shift(FLPVExecutionClient.Exec var0, Entity var1, ExecutionScript.Body var2, float var3) {
      double[] var4 = offset(var0, var1, var3);
      double[] var5 = ExecutionScript.turnY(new double[]{var2.x - var4[0], -var4[1], var2.z - var4[2]}, -var2.turn);
      if (var1.isCrouching()) {
         var5[1] -= 2.1333333333333333;
      }

      return var5;
   }

   private static void registerScene() {
      if (!sceneAsked) {
         sceneAsked = true;

         try {
            sceneGiven = BodyScenes.register();
         } catch (Throwable var1) {
            FLPV.LOGGER.info("FrontPunch: this IVF does not bend the limbs of an execution, straight ones are drawn");
         }
      }
   }

   public static double[] numbers(Entity var0, Float var1) {
      FLPVExecutionClient.Exec var2 = of(var0.getId());
      float var3 = var2 == null ? 0.0F : var2.weight(var0.getId());
      if (var3 <= 0.0F) {
         return null;
      } else {
         ExecutionScript.Frame var4 = frame(var2, var1, FLPVExecutionKnifeLayer.reach(var2));
         double[] var5 = numbers(var2, var0, var4, var1);
         if (var3 >= 1.0F) {
            return var5;
         } else {
            double[] var6 = numbers(var2, var0, standing(var2, var0, var1), var1);
            double var7 = ExecutionScript.ease(var3);

            for (int var9 = 1; var9 < var5.length; var9++) {
               var5[var9] = var6[var9] + (var5[var9] - var6[var9]) * var7;
            }

            return var5;
         }
      }
   }

   private static ExecutionScript.Frame standing(FLPVExecutionClient.Exec var0, Entity var1, float var2) {
      double[] var3 = offset(var0, var1, var2);
      ExecutionScript.Frame var4 = ExecutionScript.frame(var0.variant, 0.0, 8.4, var3[0], var3[2]);
      ExecutionScript.Body var5 = var1.getId() == var0.executionerId ? frame(var0, var2, 8.4).killer : var4.victim;
      if (var1.getId() == var0.executionerId) {
         var4.killer.turn = var5.turn;
      } else {
         var4.victim.x = var3[0];
         var4.victim.z = var3[2];
      }

      return var4;
   }

   private static double[] numbers(FLPVExecutionClient.Exec var0, Entity var1, ExecutionScript.Frame var2, float var3) {
      ExecutionScript.Body var4 = var1.getId() == var0.executionerId ? var2.killer : var2.victim;
      double[] var5 = shift(var0, var1, var4, var3);
      double[] var6 = var4.neck();
      double[] var7 = new double[47];
      var7[0] = var0.yaw + Math.toDegrees(var4.turn);

      for (int var8 = 0; var8 < 3; var8++) {
         var7[1 + var8] = var6[var8] + var5[var8];
      }

      var7[4] = var4.pitch;
      var7[5] = var4.roll;
      var7[6] = 1.0;
      var7[7] = var4.headPitch;
      var7[8] = var4.headYaw;
      var7[9] = var4.headRoll;
      var7[10] = var4.headUp;
      double var11 = var1 instanceof AbstractClientPlayer var10 && "slim".equals(var10.getModelName()) ? 5.5 : 6.0;
      limb(var7, 0, var4.back(-var11, 0.0, 0.0), var4.rightHand, var4.rightElbow, var5);
      limb(var7, 1, var4.back(var11, 0.0, 0.0), var4.leftHand, var4.leftElbow, var5);
      limb(var7, 2, var4.back(-2.1, 12.0, 0.0), var4.rightFoot, var4.rightKnee, var5);
      limb(var7, 3, var4.back(2.1, 12.0, 0.0), var4.leftFoot, var4.leftKnee, var5);
      return var7;
   }

   private static void limb(double[] var0, int var1, double[] var2, double[] var3, double[] var4, double[] var5) {
      for (int var6 = 0; var6 < 3; var6++) {
         var0[11 + 9 * var1 + var6] = var2[var6] + var5[var6];
         var0[14 + 9 * var1 + var6] = var3[var6] + var5[var6];
         var0[17 + 9 * var1 + var6] = var4[var6];
      }
   }

   public static void pose(LivingEntity var0, PlayerModel<?> var1) {
      if (!BY_ENTITY.isEmpty() && !sceneGiven) {
         Minecraft var2 = Minecraft.getInstance();
         if (var0 != var2.player || !var2.options.getCameraType().isFirstPerson()) {
            double[] var3 = numbers(var0, var2.getFrameTime());
            if (var3 != null) {
               var1.body.setPos((float)var3[1], (float)var3[2], (float)var3[3]);
               var1.body.setRotation((float)var3[4], 0.0F, (float)var3[5]);
               var1.head.setPos((float)var3[1], (float)(var3[2] - var3[10]), (float)var3[3]);
               var1.head.setRotation((float)var3[7], (float)var3[8], (float)var3[9]);
               straight(var1.rightArm, var3, 0, 2.0);
               straight(var1.leftArm, var3, 1, 2.0);
               straight(var1.rightLeg, var3, 2, 0.0);
               straight(var1.leftLeg, var3, 3, 0.0);
               var1.hat.copyFrom(var1.head);
               var1.jacket.copyFrom(var1.body);
               var1.leftSleeve.copyFrom(var1.leftArm);
               var1.rightSleeve.copyFrom(var1.rightArm);
               var1.leftPants.copyFrom(var1.leftLeg);
               var1.rightPants.copyFrom(var1.rightLeg);
            }
         }
      }
   }

   private static void straight(ModelPart var0, double[] var1, int var2, double var3) {
      int var5 = 11 + 9 * var2;
      double var6 = var1[var5 + 3] - var1[var5];
      double var8 = var1[var5 + 4] - var1[var5 + 1];
      double var10 = var1[var5 + 5] - var1[var5 + 2];
      double var12 = Math.max(0.001, Math.sqrt(var6 * var6 + var8 * var8 + var10 * var10));
      var0.setPos((float)(var1[var5] + var6 / var12 * var3), (float)(var1[var5 + 1] + var8 / var12 * var3), (float)(var1[var5 + 2] + var10 / var12 * var3));
      var0.setRotation((float)Math.asin(Mth.clamp(var10 / var12, -1.0, 1.0)), 0.0F, (float)Math.atan2(-var6, var8));
   }

   @SubscribeEvent
   public static void onRenderPre(Pre var0) {
      if (!BY_ENTITY.isEmpty() && !sceneGiven) {
         Player var1 = var0.getEntity();
         double[] var2 = numbers(var1, var0.getPartialTick());
         if (var2 != null) {
            SAVED_YAW.put(var1.getId(), new float[]{var1.yBodyRot, var1.yBodyRotO, var1.yHeadRot, var1.yHeadRotO});
            float var3 = (float)var2[0];
            var1.yBodyRot = var3;
            var1.yBodyRotO = var3;
            var1.yHeadRot = var3;
            var1.yHeadRotO = var3;
         }
      }
   }

   @SubscribeEvent
   public static void onRenderPost(Post var0) {
      if (!SAVED_YAW.isEmpty()) {
         Player var1 = var0.getEntity();
         float[] var2 = SAVED_YAW.remove(var1.getId());
         if (var2 != null) {
            var1.yBodyRot = var2[0];
            var1.yBodyRotO = var2[1];
            var1.yHeadRot = var2[2];
            var1.yHeadRotO = var2[3];
         }
      }
   }

   public static void corpse(Object var0) {
      if (!BY_ENTITY.isEmpty()) {
         try {
            FLPVExecutionClient.Corpse.lay((ClientRagdoll)var0);
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("FrontPunch: the corpse of an execution keeps the usual pose: {}", var2.toString());
         }
      }
   }

   private static Vec3 world(FLPVExecutionClient.Exec var0, double[] var1) {
      return var0.anchor.add(direction(var0, var1[0] * 0.05859375, (var1[1] - 24.016) * 0.05859375, var1[2] * 0.05859375));
   }

   private static Vec3 direction(FLPVExecutionClient.Exec var0, double var1, double var3, double var5) {
      double var7 = Math.toRadians(var0.yaw);
      return new Vec3(var1 * Math.cos(var7) + var5 * Math.sin(var7), -var3, var1 * Math.sin(var7) - var5 * Math.cos(var7));
   }

   @SubscribeEvent
   public static void onInput(MovementInputUpdateEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (!BY_ENTITY.isEmpty() && selfHeld(var1)) {
         Input var2 = var0.getInput();
         var2.up = var2.down = var2.left = var2.right = false;
         var2.jumping = false;
         var2.shiftKeyDown = false;
         var2.forwardImpulse = 0.0F;
         var2.leftImpulse = 0.0F;
      }
   }

   @SubscribeEvent
   public static void onFov(ComputeFovModifierEvent var0) {
      if (cinematic != null) {
         var0.setNewFovModifier(1.0F);
      }
   }

   @SubscribeEvent
   public static void onGui(net.minecraftforge.client.event.RenderGuiEvent.Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (!BY_ENTITY.isEmpty() && var1.player != null) {
         FLPVExecutionClient.Exec var2 = BY_ENTITY.get(var1.player.getId());
         if (var2 != null && var2.victimId == var1.player.getId() && (var2.endNanos < 0L || var2.killed)) {
            float var3 = var2.seconds();
            float var4 = HURT[var2.variant];
            if (!(var3 < var4)) {
               float var5 = Mth.clamp((var3 - var4) / 0.4F, 0.0F, 1.0F) * 0.35F;
               float var6 = Mth.clamp((var3 - var4 - 0.6F) / (var2.length - var4 - 0.6F), 0.0F, 1.0F) * 0.55F;
               GuiGraphics var7 = var0.getGuiGraphics();
               int var8 = var7.guiWidth();
               int var9 = var7.guiHeight();
               var7.fill(0, 0, var8, var9, (int)(var5 * 255.0F) << 24 | 7995392);
               if (var6 > 0.0F) {
                  var7.fill(0, 0, var8, var9, (int)(var6 * 255.0F) << 24);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !BY_ENTITY.isEmpty()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            HashSet<FLPVExecutionClient.Exec> var2 = new HashSet<>(BY_ENTITY.values());
            long var3 = System.nanoTime();

            for (FLPVExecutionClient.Exec var6 : var2) {
               float var7 = (float)(var3 - var6.startNanos) / 1.0E9F;
               boolean var8 = var6.endNanos >= 0L && (float)(var3 - var6.endNanos) / 1.0E9F > (var6.killed ? 2.0F : 0.25F);
               if (!var8 && !(var7 > var6.length + 3.0F)) {
                  if (cinematic == var6 && var1.options.getCameraType() == CameraType.FIRST_PERSON) {
                     var1.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                  }

                  if (var6.endNanos < 0L || var6.killed) {
                     Entity var9 = var1.level.getEntity(var6.victimId);
                     if (var9 != null && !(var1.player.distanceToSqr(var9) > 4096.0)) {
                        cues(var1, var6, var9, var6.seconds());
                     }
                  }
               } else {
                  drop(var6);
               }
            }
         } else {
            BY_ENTITY.clear();
            if (cinematic != null) {
               endCinematic(var1);
            }
         }
      }
   }

   private static void cues(Minecraft var0, FLPVExecutionClient.Exec var1, Entity var2, float var3) {
      int var4 = var1.variant;
      ExecutionScript.Frame var5 = frame(var1, 1.0F, 8.4);
      ExecutionScript.Body var6 = var5.victim;
      boolean var7 = var4 == 0;
      Vec3 var8 = world(var1, var6.out(var7 ? var6.back(0.0, -0.6, -2.4) : var6.head(-2.0, -4.4, -4.4)));
      double[] var9 = ExecutionScript.turnY(var7 ? new double[]{0.0, 0.1, -1.0} : var6.headTurn(-0.2, 0.0, -1.0), var6.turn);
      Vec3 var10 = direction(var1, var9[0], var9[1], var9[2]);
      Vec3 var11 = direction(var1, 1.0, 0.0, 0.0);
      Vec3 var12 = world(var1, var6.out(new double[]{0.0, 23.0, 0.0}));
      RandomSource var13 = var0.level.random;
      float var14 = HURT[var4];
      if (cue(var1, 1, var3 >= 0.05F)) {
         play(var0, GRAB, var8, 0.9F, 1.0F);
      }

      if (cue(var1, 4096, var3 >= 0.24F)) {
         play(var0, PAIN, var8, 0.8F, voice(var1));
      }

      if (cue(var1, 2, var3 >= DRAW[var4])) {
         play(var0, KNIFE, var8, 0.8F, 1.0F);
      }

      if (cue(var1, 4, var3 >= var14)) {
         play(var0, var7 ? CUT : STAB, var8, 1.0F, 1.0F);
         if (!var7) {
            play(var0, SCREAM, var8, 0.9F, voice(var1));
            spurt(var13, var8, var10, 9, 0.1);
         }
      }

      if (var7 && cue(var1, 8, var3 >= var14 + 0.3F)) {
         play(var0, GURGLE, var8, 1.0F, voice(var1));
      }

      if (cue(var1, 256, var3 >= KNEES_AT[var4])) {
         play(var0, KNEES, var12, 0.9F, 1.0F);
      }

      if (cue(var1, 512, var3 >= FALL_AT[var4])) {
         play(var0, FALL, var12, 1.0F, 1.0F);
      }

      if (cue(var1, 8192, var3 >= var14 + 0.55F)) {
         play(var0, DROPS, var12, 0.7F, 1.0F);
      }

      if (var4 == 2 && cue(var1, 2048, var3 >= 4.35F)) {
         play(var0, CLOTH, var8, 0.8F, 1.0F);
      }

      if (var7) {
         if (var3 >= var14 && var3 <= OUT[var4] + 0.05F) {
            double var15 = ExecutionScript.ease((var3 - var14) / (OUT[var4] - var14));
            Vec3 var17 = var8.add(var11.scale(Mth.lerp(var15, 0.13, -0.13)));

            for (int var18 = 0; var18 < 3; var18++) {
               var0.level
                  .addParticle(
                     BLOOD,
                     var17.x + (var13.nextDouble() - 0.5) * 0.05,
                     var17.y + (var13.nextDouble() - 0.5) * 0.05,
                     var17.z + (var13.nextDouble() - 0.5) * 0.05,
                     var10.x * 0.05,
                     -0.02,
                     var10.z * 0.05
                  );
            }

            if (cue(var1, 16, var3 >= var14 + 0.12F)) {
               spurt(var13, var17, var10.add(var11.scale(0.4)), 9, 0.13);
            }

            if (cue(var1, 32, var3 >= var14 + 0.32F)) {
               spurt(var13, var17, var10, 11, 0.15);
            }

            if (cue(var1, 64, var3 >= var14 + 0.52F)) {
               spurt(var13, var17, var10.add(var11.scale(-0.4)), 9, 0.12);
            }
         }

         if (cue(var1, 128, var3 >= 2.1F)) {
            spurt(var13, var8, var10.scale(0.3).add(0.0, -1.0, 0.0), 6, 0.05);
         }
      } else if (cue(var1, 1024, var3 >= OUT[var4])) {
         play(var0, PULLED, var8, 0.9F, 1.0F);
         spurt(var13, var8, var10, 8, 0.07);
      }

      if (!var7 && cue(var1, 128, var3 >= FALL_AT[var4] + 0.15F)) {
         spurt(var13, var8, new Vec3(0.0, -1.0, 0.0).add(var10.scale(0.2)), 5, 0.04);
      }

      if (var3 > (var7 ? OUT[var4] : var14 + 0.1F) && var3 - var1.lastDrip > (var4 == 2 && var3 > FALL_AT[var4] && var3 < OUT[var4] ? 0.4F : 0.12F)) {
         var1.lastDrip = var3;
         var0.level
            .addParticle(
               BLOOD,
               var8.x + var10.x * 0.04 + (var13.nextDouble() - 0.5) * 0.1,
               var8.y + var10.y * 0.04,
               var8.z + var10.z * 0.04 + (var13.nextDouble() - 0.5) * 0.1,
               0.0,
               -0.08,
               0.0
            );
      }
   }

   private static boolean cue(FLPVExecutionClient.Exec var0, int var1, boolean var2) {
      if (var2 && (var0.cues & var1) == 0) {
         var0.cues |= var1;
         return true;
      } else {
         return false;
      }
   }

   private static float voice(FLPVExecutionClient.Exec var0) {
      return 0.95F + 0.1F * ((var0.victimId * 31 & 15) / 15.0F);
   }

   private static void play(Minecraft var0, SoundEvent var1, Vec3 var2, float var3, float var4) {
      var0.getSoundManager()
         .play(new SimpleSoundInstance(var1, SoundSource.PLAYERS, var3, var4, var0.level.random, var2.x, var2.y, var2.z));
   }

   private static void spurt(RandomSource var0, Vec3 var1, Vec3 var2, int var3, double var4) {
      try {
         Vec3 var6 = var2.normalize();

         for (int var7 = 0; var7 < var3; var7++) {
            double var8 = var4 * (0.35 + 0.65 * var0.nextDouble());
            double var10 = var4 * 0.45;
            ClientBloodHitFxHandler.bleed(
               var1.x + var6.x * 0.03,
               var1.y + var6.y * 0.03,
               var1.z + var6.z * 0.03,
               var6.x * var8 + (var0.nextDouble() - 0.5) * var10,
               var6.y * var8 + (var0.nextDouble() - 0.35) * var10,
               var6.z * var8 + (var0.nextDouble() - 0.5) * var10,
               0.009 + var0.nextDouble() * 0.011
            );
         }
      } catch (Throwable var12) {
      }
   }

   @SubscribeEvent
   public static void onOutline(Block var0) {
      if (cinematic != null) {
         var0.setCanceled(true);
      }
   }

   public static void clearForTests() {
      BY_ENTITY.clear();
      SAVED_YAW.clear();
      if (cinematic != null) {
         endCinematic(Minecraft.getInstance());
      }
   }

   private static final class Corpse {
      static void lay(ClientRagdoll var0) {
         FLPVExecutionClient.Exec var1 = FLPVExecutionClient.of(var0.getOriginalEntityId());
         if (var1 != null && var1.killed && var1.victimId == var0.getOriginalEntityId() && System.nanoTime() - var1.endNanos <= 1500000000L) {
            ExecutionScript.Body var2 = FLPVExecutionClient.frame(var1, 1.0F, 8.4).victim;
            RagdollTransform[] var3 = new RagdollTransform[6];
            Quaternionf var4 = new Quaternionf().rotationZYX((float)var2.roll, 0.0F, (float)var2.pitch);
            Quaternionf var5 = new Quaternionf().rotationZYX((float)var2.headRoll, (float)var2.headYaw, (float)var2.headPitch);
            var3[0] = part(var1, var2, 0, var2.back(0.0, 6.0, 0.0), var4);
            var3[1] = part(var1, var2, 1, var2.head(0.0, -4.0, 0.0), var5);
            var3[2] = limb(var1, var2, 2, var2.back(2.1, 12.0, 0.0), var2.leftFoot);
            var3[3] = limb(var1, var2, 3, var2.back(-2.1, 12.0, 0.0), var2.rightFoot);
            var3[4] = limb(var1, var2, 4, var2.back(6.0, 0.0, 0.0), var2.leftHand);
            var3[5] = limb(var1, var2, 5, var2.back(-6.0, 0.0, 0.0), var2.rightHand);
            var0.applyOwnerHandoffPose(var3);
         }
      }

      private static RagdollTransform limb(FLPVExecutionClient.Exec var0, ExecutionScript.Body var1, int var2, double[] var3, double[] var4) {
         Vector3f var5 = new Vector3f((float)(var4[0] - var3[0]), (float)(var4[1] - var3[1]), (float)(var4[2] - var3[2]));
         if (var5.lengthSquared() < 1.0E-4F) {
            var5.set(0.0F, 1.0F, 0.0F);
         }

         var5.normalize();
         return part(
            var0,
            var1,
            var2,
            new double[]{var3[0] + var5.x * 6.0, var3[1] + var5.y * 6.0, var3[2] + var5.z * 6.0},
            new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), var5)
         );
      }

      private static RagdollTransform part(FLPVExecutionClient.Exec var0, ExecutionScript.Body var1, int var2, double[] var3, Quaternionf var4) {
         Vec3 var5 = FLPVExecutionClient.world(var0, var1.out(var3));
         Quaternionf var6 = new Quaternionf().rotationZ((float) Math.PI);
         Quaternionf var7 = new Quaternionf()
            .rotationY((float)Math.toRadians(180.0 - var0.yaw) - (float)var1.turn)
            .mul(var6)
            .mul(var4)
            .mul(var6.conjugate(new Quaternionf()));
         return new RagdollTransform(var2, (float)var5.x, (float)var5.y, (float)var5.z, var7.x, var7.y, var7.z, var7.w);
      }
   }

   static final class Exec {
      final int executionerId;
      final int victimId;
      final float yaw;
      final float length;
      final long startNanos;
      long endNanos = -1L;
      boolean killed;
      int cues;
      float lastDrip;
      final int variant;
      final Vec3 anchor;

      Exec(int var1, int var2, float var3, float var4, long var5, int var7, Vec3 var8) {
         this.variant = ExecutionScript.clamp(var7);
         this.anchor = var8;
         this.executionerId = var1;
         this.victimId = var2;
         this.yaw = var3;
         this.length = var4;
         this.startNanos = var5;
      }

      float seconds() {
         return (float)((this.endNanos >= 0L ? this.endNanos : System.nanoTime()) - this.startNanos) / 1.0E9F;
      }

      float weight(int var1) {
         return this.endNanos >= 0L && (!this.killed || var1 != this.victimId)
            ? 1.0F - Mth.clamp((float)(System.nanoTime() - this.endNanos) / 1.0E9F / 0.25F, 0.0F, 1.0F)
            : 1.0F;
      }
   }
}
