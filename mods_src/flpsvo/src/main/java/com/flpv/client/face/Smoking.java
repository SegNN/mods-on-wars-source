package com.flpv.client.face;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.guitar.GuitarHands;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.client.kpk.TabletWorldLayer;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.face.SmokeKind;
import com.flpv.item.FLPVItems;
import com.flpv.item.VapeItem;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class Smoking {
   public static final KeyMapping KEY = new KeyMapping("key.flpv.smoke_drag", KeyConflictContext.IN_GAME, Type.KEYSYM, 59, "key.categories.flpv");
   private static final Map<Integer, Smoking.Smoker> SMOKERS = new HashMap<>();
   private static final float LONGEST = 5.0F;
   static final float FULL = 1.923077F;
   static int forced = -1;
   private static final Map<String, SoundEvent> SOUNDS = new HashMap<>();
   private static final Map<Integer, Smoking.Seat> SEATS = new HashMap<>();
   private static Method handOff;
   private static int pressed;
   private static boolean used;
   private static long frameAt;
   static double worldFov = 70.0;
   static double handFov = 70.0;
   static final Matrix4f VIEW = new Matrix4f();
   static Vec3 camera = Vec3.ZERO;
   static boolean inWorld;
   static boolean ledHands;
   private static boolean testHold;

   private Smoking() {
   }

   static void spring(float[] var0, float var1, float var2, float var3) {
      float var4 = var0[0] - var1;
      float var5 = var0[1] + var3 * var4;
      float var6 = (float)Math.exp(-var3 * var2);
      var0[0] = var1 + (var4 + var5 * var2) * var6;
      var0[1] = (var0[1] - var3 * var5 * var2) * var6;
   }

   public static void coldBreath(ClientLevel var0, Player var1, Vec3 var2) {
      if (!(FLPVFaceClient.burn(var1.getId(), 0.0F) > 0.0F)) {
         Vec3 var3 = var1.getViewVector(1.0F);
         Vec3 var4 = SmokeHands.headPoint(var1, 1.0F, 0.0F, -1.4F, -4.6F);

         for (int var5 = 0; var5 < 4; var5++) {
            Vec3 var6 = var3.scale(0.022 + 0.03 * var0.random.nextFloat())
               .add(var2.scale(0.2))
               .add((var0.random.nextFloat() - 0.5) * 0.008, 0.0, (var0.random.nextFloat() - 0.5) * 0.008);
            SmokeFx.puff(var0, var4.add(var6), var6, 0.02F, 0.15F + 0.04F * var5, 26, 0.15F, 0.93F, 6.0E-4F, null);
         }
      }
   }

   static void breathe(Player var0, String var1, float var2, float var3, BooleanSupplier var4, float var5) {
      Minecraft.getInstance().getSoundManager().play(new Smoking.Breath(var0, var1, var2, var3, var4, var5));
   }

   static SoundEvent sound(String var0) {
      return SOUNDS.computeIfAbsent(var0, var0x -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", var0x)));
   }

   static boolean isMine(int var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.player != null && var1.player.getId() == var0;
   }

   static boolean ownView(int var0) {
      Minecraft var1 = Minecraft.getInstance();
      return isMine(var0) && var1.options.getCameraType().isFirstPerson() && var1.getCameraEntity() == var1.player;
   }

   static Smoking.Smoker of(int var0) {
      return SMOKERS.get(var0);
   }

   static boolean any() {
      return !SMOKERS.isEmpty();
   }

   static float glow(int var0) {
      Smoking.Smoker var1 = SMOKERS.isEmpty() ? null : SMOKERS.get(var0);
      return var1 == null ? 0.0F : var1.glow[0];
   }

   static void kindle(int var0, float var1) {
      Smoking.Smoker var2 = SMOKERS.isEmpty() ? null : SMOKERS.get(var0);
      if (var2 != null) {
         var2.kindle = var1;
      }
   }

   static void firstSmoke(int var0, int var1) {
      Smoking.Smoker var2 = SMOKERS.get(var0);
      if (var2 != null && var2.phase == Smoking.Phase.IDLE) {
         var2.free = true;
         var2.full(1.25F, var1);
      }
   }

   public static float withGun(int var0, float var1) {
      Smoking.Smoker var2 = SMOKERS.isEmpty() ? null : SMOKERS.get(var0);
      if (var2 == null) {
         return 0.0F;
      } else {
         if (var1 > 0.0F) {
            spring(
               var2.gunHand,
               !var2.free || var2.phase != Smoking.Phase.RAISE && var2.phase != Smoking.Phase.DRAG && (var2.phase != Smoking.Phase.HOLD || !(var2.time < 0.2F))
                  ? 0.0F
                  : 1.0F,
               var1,
               8.5F
            );
         }

         return Mth.clamp(var2.gunHand[0], 0.0F, 1.0F);
      }
   }

   public static boolean handUp(int var0) {
      Smoking.Smoker var1 = SMOKERS.isEmpty() ? null : SMOKERS.get(var0);
      return var1 != null && var1.hand[0] > 0.004F
         || LighterClient.leads(var0)
         || DrinkClient.leads(var0)
         || MedClient.leads(var0)
         || tablet(var0)
         || CarryClient.leads(var0)
         || GuitarHands.leads(var0);
   }

   private static boolean tablet(int var0) {
      return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(var0) instanceof Player var1 && TabletWorldLayer.leads(var1);
   }

   public static boolean ownHand(Player var0, boolean var1) {
      if (var0 == null || !DrinkClient.busy(var0.getId()) && !MedClient.near(var0) && !GuitarHands.near(var0) && !TabletWorldLayer.leads(var0)) {
         Smoking.Smoker var2 = var0 != null && !SMOKERS.isEmpty() ? SMOKERS.get(var0.getId()) : null;
         return var2 != null && var2.hand[0] > 0.004F && var1 != left(var0) && !BodyScenes.on(var0);
      } else {
         return true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void drawing(Pre var0) {
      SmokeHands.drawing(var0.getEntity(), (PlayerModel<?>)var0.getRenderer().getModel());
   }

   @SubscribeEvent
   public static void drawn(Post var0) {
      SmokeHands.drawing(null, null);
   }

   static float handDown(int var0) {
      Smoking.Smoker var1 = SMOKERS.get(var0);
      if (var1 == null) {
         return 0.0F;
      } else {
         float var2 = Mth.clamp(var1.hand[0] * 2.2F, 0.0F, 1.0F);
         return var2 * var2 * (3.0F - 2.0F * var2);
      }
   }

   static boolean holdsVape(Player var0) {
      return var0 != null && var0.getMainHandItem().getItem() instanceof VapeItem;
   }

   static int seat(Player var0) {
      if (handOff != null && var0.getVehicle() != null) {
         long var1 = System.nanoTime();
         Smoking.Seat var3 = SEATS.get(var0.getId());
         if (var3 != null && var3.vehicle == var0.getVehicle().getId() && var1 < var3.until) {
            return var3.flags;
         } else {
            int var4 = 0;

            try {
               var4 = (Integer)handOff.invoke(null, var0);
            } catch (Throwable var6) {
               handOff = null;
            }

            if (SEATS.size() > 200) {
               SEATS.clear();
            }

            SEATS.put(var0.getId(), new Smoking.Seat(var0.getVehicle().getId(), var1 + 250000000L, var4));
            return var4;
         }
      } else {
         return 0;
      }
   }

   private static boolean handFree(Player var0) {
      ItemStack var1 = var0.getMainHandItem();
      int var2 = var0.getVehicle() == null ? 1 : seat(var0);
      return !DrinkClient.busy(var0.getId())
         && !MedClient.busy(var0.getId())
         && (var1.isEmpty() || holdsVape(var0) || (var2 & 2) != 0 || var1.is((Item)FLPVItems.LIGHTER.get()))
         && LighterClient.progress(var0.getId(), 0.0F) < 0.0F
         && (var2 & 1) != 0
         && !FLPVKpzClient.isCuffed(var0.getUUID())
         && (var0.getPose() == Pose.STANDING || var0.getPose() == Pose.CROUCHING)
         && !var0.isUsingItem();
   }

   static float extra(int var0) {
      Smoking.Smoker var1 = SMOKERS.isEmpty() ? null : SMOKERS.get(var0);
      return var1 == null ? 0.0F : var1.extra;
   }

   static void receive(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      boolean var2 = var0.readByte() == 1;
      if (!isMine(var1)) {
         Smoking.Smoker var3 = SMOKERS.computeIfAbsent(var1, Smoking.Smoker::new);
         if (var2) {
            var3.begin(var0.readBoolean());
         } else {
            byte var4 = var0.readByte();
            int var5 = var0.readVarInt();
            FLPVFaceClient.burnMore(var1, var4 * 2);
            var3.full(var4 / 20.0F, var5);
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == net.minecraftforge.event.TickEvent.Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            if (!var1.isPaused()) {
               FLPVFaceClient.burning(var0x -> SMOKERS.computeIfAbsent(var0x, Smoking.Smoker::new));
               input(var1, var1.player);
               if (!SMOKERS.isEmpty()) {
                  SMOKERS.values()
                     .removeIf(
                        var0x -> var0x.player() == null
                           || var0x.phase == Smoking.Phase.IDLE && var0x.hand[0] < 0.01F && var0x.exhale == null && FLPVFaceClient.burn(var0x.id, 0.0F) <= 0.0F
                     );

                  for (Smoking.Smoker var3 : SMOKERS.values()) {
                     var3.tick(var1.level);
                  }
               }
            }
         } else {
            if (!SMOKERS.isEmpty()) {
               SMOKERS.clear();
            }
         }
      }
   }

   private static void input(Minecraft var0, LocalPlayer var1) {
      Smoking.Smoker var2 = SMOKERS.get(var1.getId());
      boolean var3 = var2 != null
         && var0.screen == null
         && var1.isAlive()
         && !FLPVClientData.isKnocked(var1.getUUID())
         && FLPVFaceClient.burn(var1.getId(), 0.0F) > 0.0F;
      boolean var4 = !handFree(var1);
      boolean var5 = var3
         && !var4
         && var0.options.keyUse.isDown()
         && !(var0.hitResult instanceof EntityHitResult var6 && var6.getEntity().getRootVehicle() != var1.getRootVehicle())
         && LighterClient.progress(var1.getId(), 0.0F) < 0.0F;
      pressed = var5 ? pressed + 1 : 0;
      boolean var8 = testHold || var3 && (KEY.isDown() || pressed >= 4);
      if (!var8) {
         used = false;
      }

      if (var2 != null) {
         if (!var8 || used || !var2.ready() || var4 && var2.kind.vape()) {
            if (!var8 && var2.busy()) {
               var2.held = false;
            }
         } else {
            used = true;
            var2.begin(var4);
            AppsClient.send("face", 1, var1x -> var1x.writeBoolean(var4));
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void use(InteractionKeyMappingTriggered var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0.isUseItem() && var1.player != null) {
         Smoking.Smoker var2 = SMOKERS.get(var1.player.getId());
         if (var2 != null) {
            boolean var3 = var0.getHand() == InteractionHand.MAIN_HAND
               && var1.player.getMainHandItem().is((Item)FLPVItems.LIGHTER.get())
               && FLPVFaceClient.burn(var2.id, 0.0F) > 0.0F
               && !(var1.hitResult instanceof EntityHitResult);
            boolean var4 = var1.player.getVehicle() != null
               && var1.hitResult instanceof EntityHitResult var5
               && var5.getEntity().getRootVehicle() == var1.player.getRootVehicle()
               && FLPVFaceClient.burn(var2.id, 0.0F) > 0.0F
               && handFree(var1.player);
            if (pressed >= 3 || var3 || var4) {
               var0.setCanceled(true);
               var0.setSwingHand(false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      if (var0.phase == net.minecraftforge.event.TickEvent.Phase.START) {
         long var1 = System.nanoTime();
         float var3 = frameAt == 0L ? 0.0F : Math.min(0.1F, (float)(var1 - frameAt) / 1.0E9F);
         frameAt = var1;
         if (!SMOKERS.isEmpty() && !Minecraft.getInstance().isPaused()) {
            for (Smoking.Smoker var5 : SMOKERS.values()) {
               var5.frame(var3);
            }
         }
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      SMOKERS.clear();
      SmokeFx.reset();
   }

   private static float breath() {
      Minecraft var0 = Minecraft.getInstance();
      if (!SMOKERS.isEmpty() && var0.player != null && ownView(var0.player.getId())) {
         Smoking.Smoker var1 = SMOKERS.get(var0.player.getId());
         return var1 != null && FLPVFaceClient.showBeforeEyes(var0) ? var1.breath[0] : 0.0F;
      } else {
         return 0.0F;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fov(ComputeFov var0) {
      if (var0.usedConfiguredFov()) {
         float var1 = breath();
         if (var1 != 0.0F) {
            var0.setFOV(var0.getFOV() * (1.0 - 0.035 * var1));
         }

         worldFov = var0.getFOV();
      } else {
         handFov = var0.getFOV();
      }
   }

   @SubscribeEvent
   public static void angles(ComputeCameraAngles var0) {
      float var1 = breath();
      if (var1 != 0.0F) {
         var0.setPitch(var0.getPitch() - 0.9F * var1);
      }
   }

   @SubscribeEvent
   public static void stage(RenderLevelStageEvent var0) {
      if (SMOKERS.isEmpty()) {
         inWorld = false;
      } else {
         if (var0.getStage() == Stage.AFTER_SKY) {
            VIEW.set(var0.getPoseStack().last().pose()).invert();
            camera = var0.getCamera().getPosition();
            inWorld = true;
         } else if (var0.getStage() == Stage.AFTER_ENTITIES) {
            inWorld = false;
         }
      }
   }

   public static boolean handsAreLed() {
      return ledHands;
   }

   public static void ownArm(
      PoseStack var0, MultiBufferSource var1, int var2, LocalPlayer var3, Vector3f var4, Vector3f var5, Vector3f var6, boolean var7, float var8
   ) {
      SmokeHands.arm(var0, var1, var2, var3, var4, var5, var6, var7, var8);
   }

   private static double[] seatLead(Entity var0, float[] var1) {
      if (!SmokeHands.drawingOwn && !SMOKERS.isEmpty() && var0 instanceof Player var2) {
         Smoking.Smoker var3 = SMOKERS.get(var0.getId());
         if (var3 == null) {
            return null;
         } else {
            var3.seatYaw = var1[1];
            var3.seatAt = System.nanoTime();
            return var3.hand[0] < 0.004F ? null : SmokeHands.palm(var3, var2, var1[0]);
         }
      } else {
         return null;
      }
   }

   private static double[] lead(Entity var0, float var1) {
      if (!SmokeHands.drawingOwn && var0 instanceof Player var2) {
         double[] var3 = TabletWorldLayer.lead(var2);
         if (var3 != null) {
            return var3;
         } else {
            double[] var4 = CarryClient.lead(var2, var1);
            if (var4 != null) {
               return var4;
            } else {
               double[] var5 = DrinkClient.lead(var2, var1);
               if (var5 != null) {
                  return var5;
               } else {
                  double[] var6 = MedClient.lead(var2);
                  if (var6 != null) {
                     return var6;
                  } else {
                     double[] var7 = GuitarHands.lead(var2);
                     if (var7 != null) {
                        return var7;
                     } else {
                        Smoking.Smoker var8 = SMOKERS.isEmpty() ? null : SMOKERS.get(var0.getId());
                        double[] var9 = var8 != null && !(var8.hand[0] < 0.004F) ? SmokeHands.palm(var8, var2, var1) : null;
                        double[] var10 = LighterClient.lead(var2, var1);
                        return var9 == null ? var10 : (var10 == null ? var9 : both(var10, var9));
                     }
                  }
               }
            }
         }
      } else {
         return null;
      }
   }

   private static double[] both(double[] var0, double[] var1) {
      byte var2 = -1;

      for (byte var3 = 0; var3 < var0.length; var3 += 8) {
         if (var0[var3] == var1[0]) {
            var2 = var3;
         }
      }

      double[] var7 = Arrays.copyOf(var0, var2 < 0 ? var0.length + 8 : var0.length);
      if (var2 < 0) {
         System.arraycopy(var1, 0, var7, var0.length, 8);
         return var7;
      } else {
         double var4 = var1[4] / Math.max(1.0E-6, var1[4] + var0[var2 + 4]);

         for (int var6 = 1; var6 < 8; var6++) {
            if (var6 != 4) {
               var7[var2 + var6] = var7[var2 + var6] + (var1[var6] - var7[var2 + var6]) * var4;
            }
         }

         var7[var2 + 4] = Math.max(var1[4], var0[var2 + 4]);
         return var7;
      }
   }

   static boolean left(Player var0) {
      return var0.getMainArm() == HumanoidArm.LEFT;
   }

   public static void testHold(boolean var0) {
      testHold = var0;
   }

   public static void testWay(int var0) {
      forced = var0;
   }

   public static void testOther(int var0, boolean var1, int var2, int var3) {
      Smoking.Smoker var4 = SMOKERS.computeIfAbsent(var0, Smoking.Smoker::new);
      if (var1) {
         var4.begin(false);
      } else {
         var4.full(var2 / 20.0F, var3);
      }
   }

   public static String testState(int var0) {
      Smoking.Smoker var1 = SMOKERS.get(var0);
      return var1 == null
         ? "none"
         : var1.phase
            + " hand "
            + var1.hand[0]
            + " up "
            + var1.up[0]
            + " glow "
            + var1.glow[0]
            + " ash "
            + var1.ash
            + " way "
            + (var1.exhale == null ? -1 : var1.exhale.way)
            + " puffs "
            + SmokeFx.alive();
   }

   static {
      try {
         Class.forName("ivf.forge.client.HandGestures").getMethod("hands", BiFunction.class).invoke(null, (BiFunction<Entity, Float, double[]>)Smoking::lead);
         ledHands = true;
      } catch (Throwable var2) {
         FLPV.LOGGER.info("[Smoke] IVF has no led hands: others smoke without the hand");
      }

      try {
         Class var0 = Class.forName("ivf.forge.client.HandGestures");
         var0.getMethod("seatedHands", BiFunction.class).invoke(null, (BiFunction<Entity, float[], double[]>)Smoking::seatLead);
         handOff = var0.getMethod("handOff", Entity.class);
      } catch (Throwable var1) {
         FLPV.LOGGER.info("[Smoke] this IVF does not let a hand off the wheel: in a vehicle one smokes without it");
      }
   }

   private static final class Breath extends AbstractTickableSoundInstance {
      private final Player p;
      private final BooleanSupplier on;
      private final float full;
      private final float fade;

      Breath(Player var1, String var2, float var3, float var4, BooleanSupplier var5, float var6) {
         super(Smoking.sound(var2), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
         this.p = var1;
         this.on = var5;
         this.fade = var6;
         this.full = var3;
         this.volume = var3;
         this.pitch = var4;
         this.looping = var2.equals("smoke_burn");
         this.place();
      }

      private void place() {
         this.x = this.p.getX();
         this.y = this.p.getEyeY() - 0.1;
         this.z = this.p.getZ();
      }

      public void tick() {
         this.place();
         if (this.p.isRemoved() || !this.on.getAsBoolean()) {
            this.volume = this.volume - this.full * this.fade;
            if (this.volume <= 0.01F) {
               this.stop();
            }
         }
      }
   }

   static final class Exhale {
      static final int JET = 0;
      static final int CLOUD = 1;
      static final int NOSE = 2;
      static final int RINGS = 3;
      static final int UP = 4;
      static final int SIDE = 5;
      static final int FRENCH = 6;
      static final int WORDS = 7;
      static final int COUGH = 8;
      private static final float[] CHANCE = new float[]{1.5F, 1.2F, 1.0F, 0.8F, 0.8F, 0.8F, 0.7F, 0.45F};
      final int way;
      final int length;
      private final Smoking.Smoker s;
      private final RandomSource r;
      private final float strength;
      private final float yaw;
      private final float pitch;
      private final float speed;
      private final float spread;
      private int age;
      private int next;
      private int left;
      private Vec3 last;

      Exhale(Smoking.Smoker var1, int var2, float var3) {
         this.s = var1;
         this.strength = var3;
         this.r = RandomSource.create(var2 * -7046029254386353131L);
         float var4 = var3 < 0.85F ? 0.0F : (var1.kind == SmokeKind.JOINT ? 0.38F : (var1.kind == SmokeKind.CIGAR ? 0.25F : (var3 > 1.7F ? 0.22F : 0.05F)));
         float var5 = 0.0F;
         int var6 = Smoking.forced;
         if (var6 < 0) {
            if (this.r.nextFloat() < var4) {
               var6 = 8;
            } else {
               for (int var7 = 0; var7 < CHANCE.length; var7++) {
                  var5 += chance(var7, var3);
               }

               float var10 = this.r.nextFloat() * var5;
               var6 = 0;

               while (var6 < CHANCE.length - 1 && (var10 -= chance(var6, var3)) > 0.0F) {
                  var6++;
               }
            }
         }

         this.way = var6;
         float var11 = this.r.nextBoolean() ? 1.0F : -1.0F;
         float var8 = this.r.nextFloat();
         this.yaw = this.way == 5 ? var11 * (30.0F + 28.0F * var8) : (this.way != 0 && this.way != 7 ? var11 * 5.0F * var8 : var11 * 9.0F * var8);
         this.pitch = this.way == 4
            ? -(42.0F + 24.0F * this.r.nextFloat())
            : (this.way == 5 ? -6.0F + 18.0F * this.r.nextFloat() : (this.way == 1 ? 4.0F + 12.0F * this.r.nextFloat() : -9.0F + 16.0F * this.r.nextFloat()));

         this.speed = switch (this.way) {
            case 0 -> 0.155F;
            default -> 0.042F;
            case 2, 6 -> 0.062F;
            case 4 -> 0.115F;
            case 5 -> 0.135F;
            case 7 -> 0.085F;
            case 8 -> 0.12F;
         } * (0.82F + 0.4F * this.r.nextFloat()) * (0.75F + 0.35F * Math.min(1.3F, var3));
         this.spread = this.way == 1
            ? 0.3F
            : (this.way == 8 ? 0.42F : (this.way == 7 ? 0.16F : (this.way != 2 && this.way != 6 ? 0.055F + 0.05F * this.r.nextFloat() : 0.09F)));
         float var9 = Math.max(0.0F, var3 - 1.0F);
         this.length = Math.round(
            (this.way == 3 ? 30.0F + 26.0F * var9 : (this.way == 8 ? 22.0F + 10.0F * var9 : 13.0F + 24.0F * var3)) * (0.85F + 0.4F * this.r.nextFloat())
         );
         this.left = this.way == 3
            ? 2 + this.r.nextInt(3) + Math.round(3.0F * var9)
            : (this.way == 7 ? 3 + this.r.nextInt(3) + Math.round(3.0F * var9) : (this.way == 8 ? 2 + this.r.nextInt(2) + Math.round(var9) : 0));
         this.next = 1;
      }

      private static float chance(int var0, float var1) {
         return CHANCE[var0]
            * (var0 == 3 || var0 == 4 ? Mth.clamp((var1 - 0.35F) * 3.0F, 0.0F, 1.0F) : (var0 == 6 ? Mth.clamp((var1 - 0.25F) * 3.0F, 0.0F, 1.0F) : 1.0F));
      }

      boolean over() {
         return this.age >= this.length;
      }

      void voice() {
         if (this.way != 8) {
            float var1 = this.way != 2 && this.way != 3 && this.way != 6 ? (this.way != 0 && this.way != 4 ? 0.55F : 0.75F) : 0.35F;
            this.s
               .breathe(
                  "smoke_exhale",
                  var1 * (0.55F + 0.45F * Math.min(1.2F, this.strength)),
                  (this.way == 2 ? 0.85F : 0.95F) + 0.14F * this.r.nextFloat(),
                  () -> this.s.exhale == this && !this.over(),
                  0.12F
               );
         }
      }

      private Vec3 way(Vec3 var1, Vec3 var2, Vec3 var3, float var4, float var5, float var6) {
         float var7 = this.r.nextFloat() * (float) (Math.PI * 2);
         float var8 = var6 * Mth.sqrt(this.r.nextFloat());
         float var9 = var4 * (float) (Math.PI / 180.0) + var8 * Mth.cos(var7);
         float var10 = var5 * (float) (Math.PI / 180.0) + var8 * Mth.sin(var7);
         return var1.scale(Mth.cos(var9) * Mth.cos(var10))
            .add(var3.scale(Mth.sin(var9) * Mth.cos(var10)))
            .add(var2.scale(-Mth.sin(var10)));
      }

      void tick(ClientLevel var1, Player var2, double var3) {
         this.age++;
         Vec3 var5 = this.s.mouth(1.0F);
         if (var5 != null && !(var3 > 1936.0)) {
            if (this.last == null || this.last.distanceToSqr(var5) > 1.0) {
               this.last = var5;
            }

            Vec3 var6 = var2.getViewVector(1.0F);
            Vec3 var7 = new Vec3(
               -Mth.cos(var2.getViewYRot(1.0F) * (float) (Math.PI / 180.0)), 0.0, -Mth.sin(var2.getViewYRot(1.0F) * (float) (Math.PI / 180.0))
            );
            Vec3 var8 = var7.cross(var6);
            boolean var9 = Smoking.ownView(this.s.id);
            boolean var10 = var9 && !FLPVFaceClient.showBeforeEyes(Minecraft.getInstance()) && this.s.hand[0] < 0.05F;
            float var11 = (float)this.age / this.length;
            float var12 = Math.min(1.0F, this.age / 2.5F) * (var11 < 0.55F ? 1.0F : 1.0F - 0.8F * (var11 - 0.55F) / 0.45F);
            float var13 = var10 ? 0.35F : (var9 ? 0.75F : 0.8F);
            float var14 = this.s.joint() ? 1.25F : 1.0F;
            Vec3 var15 = this.s.carry();
            Entity var16 = this.s.seat();
            switch (this.way) {
               case 1:
                  this.blow(
                     var1,
                     var5,
                     var6,
                     var8,
                     var7,
                     var12 > 0.4F ? 2 + Math.round(1.5F * this.strength) : 1,
                     this.speed * (0.5F + 0.5F * var12),
                     this.spread,
                     0.028F,
                     0.3F + 0.12F * this.strength,
                     78,
                     0.27F * var13 * var14,
                     0.945F,
                     8.0E-4F,
                     var15,
                     var16
                  );
                  break;
               case 2:
               case 6:
                  if (this.way == 6 && this.age <= 13) {
                     this.blow(var1, var5, var6, var8, var7, 2, 0.007F, 0.9F, 0.018F, 0.075F, 15, 0.42F * var13 * var14, 0.92F, 0.0016F, var15, var16);
                     return;
                  }

                  Vec3 var23 = var5.add(var8.scale(0.055)).add(var6.scale(var9 ? 0.0 : 0.02));

                  for (byte var18 = -1; var18 <= 1; var18 += 2) {
                     for (int var19 = 0; var19 < (var12 > 0.5F ? (this.strength > 1.3F ? 3 : 2) : 1); var19++) {
                        Vec3 var20 = var6.scale(var9 ? 0.85 : 0.55)
                           .add(var8.scale(var9 ? -0.45 : -0.78))
                           .add(var7.scale(var18 * (0.24 + 0.1 * this.r.nextFloat())))
                           .add((this.r.nextFloat() - 0.5) * 0.14, (this.r.nextFloat() - 0.5) * 0.14, (this.r.nextFloat() - 0.5) * 0.14);
                        double var21 = this.speed * (0.8 + 0.4 * this.r.nextFloat()) * (0.45 + 0.55 * var12);
                        SmokeFx.puff(
                           var1,
                           var23.add(var7.scale(var18 * 0.022)).add(var20.scale(var21 * this.r.nextFloat())),
                           var20.scale(var21).add(var15),
                           0.012F,
                           0.13F + 0.05F * this.strength,
                           34,
                           0.26F * var13 * var14,
                           0.9F,
                           0.0011F,
                           var16
                        );
                     }
                  }
                  break;
               case 3:
                  if (this.left > 0 && this.age >= this.next) {
                     this.left--;
                     this.next = this.age + 6 + this.r.nextInt(4);
                     Vec3 var17 = this.way(var6, var8, var7, this.yaw, this.pitch, 0.02F);
                     SmokeFx.ring(
                        var1,
                        var5.add(var17.scale(0.04)),
                        var17.scale(0.05 + 0.018 * this.r.nextFloat()).add(var15),
                        0.02F + 0.007F * this.r.nextFloat(),
                        46 + this.r.nextInt(20),
                        var16
                     );
                     if (this.left == 0) {
                        this.next = this.age + 5;
                     }
                  } else if (this.left == 0 && this.age >= this.next) {
                     this.blow(var1, var5, var6, var8, var7, 2, 0.045F, 0.24F, 0.03F, 0.3F, 55, 0.2F * var13 * var14, 0.94F, 8.0E-4F, var15, var16);
                  }
                  break;
               case 4:
               case 5:
               default:
                  this.blow(
                     var1,
                     var5,
                     var6,
                     var8,
                     var7,
                     Math.max(1, Math.round((3.0F + 3.5F * this.strength) * var12)),
                     this.speed * (0.45F + 0.65F * var12),
                     this.spread * (1.0F + 0.9F * var11),
                     0.022F,
                     0.24F + 0.16F * this.strength,
                     50,
                     0.22F * var13 * var14,
                     0.905F,
                     this.way == 4 ? 4.0E-4F : 6.0E-4F,
                     var15,
                     var16
                  );
                  break;
               case 7:
               case 8:
                  if (this.left > 0 && this.age >= this.next) {
                     this.left--;
                     this.next = this.age + (this.way == 8 ? 6 : 4) + this.r.nextInt(4);
                     if (this.way == 8) {
                        var2.level()
                           .playLocalSound(
                              var5.x,
                              var5.y,
                              var5.z,
                              Smoking.sound("smoke_cough"),
                              SoundSource.PLAYERS,
                              0.7F,
                              0.94F + 0.12F * this.r.nextFloat(),
                              false
                           );
                     }

                     this.blow(
                        var1,
                        var5,
                        var6,
                        var8,
                        var7,
                        5 + Math.round(6.0F * this.strength),
                        this.speed,
                        this.spread,
                        0.02F,
                        0.24F,
                        42,
                        0.3F * var13 * var14,
                        0.89F,
                        7.0E-4F,
                        var15,
                        var16
                     );
                  } else if (this.r.nextInt(3) == 0) {
                     this.blow(var1, var5, var6, var8, var7, 1, this.speed * 0.3F, 0.3F, 0.02F, 0.16F, 36, 0.16F * var13 * var14, 0.93F, 9.0E-4F, var15, var16);
                  }
            }

            this.last = var5;
         }
      }

      private void blow(
         ClientLevel var1,
         Vec3 var2,
         Vec3 var3,
         Vec3 var4,
         Vec3 var5,
         int var6,
         float var7,
         float var8,
         float var9,
         float var10,
         int var11,
         float var12,
         float var13,
         float var14,
         Vec3 var15,
         Entity var16
      ) {
         for (int var17 = 0; var17 < var6; var17++) {
            float var18 = (var17 + this.r.nextFloat()) / var6;
            Vec3 var19 = this.way(var3, var4, var5, this.yaw, this.pitch, var8);
            double var20 = var7 * (var7 > 0.05F ? 0.3 + 0.85 * Math.sqrt(this.r.nextFloat()) : 0.85 + 0.3 * this.r.nextFloat());
            SmokeFx.puff(
               var1,
               this.last.lerp(var2, var18).add(var19.scale(var20 * var18)),
               var19.scale(var20).add(var15),
               var9,
               var10 * (0.7F + 0.6F * this.r.nextFloat()),
               var11,
               var12,
               var13,
               var14,
               var16
            );
         }
      }
   }

   static enum Phase {
      IDLE,
      RAISE,
      DRAG,
      HOLD,
      EXHALE,
      REST,
      BACK;
   }

   private record Seat(int vehicle, long until, int flags) {
   }

   static final class Smoker {
      final int id;
      final RandomSource random = RandomSource.create();
      SmokeKind kind = SmokeKind.CIGARETTE;
      Smoking.Phase phase = Smoking.Phase.IDLE;
      float time;
      float drawn;
      float strength;
      final float[] hand = new float[2];
      final float[] up = new float[]{1.0F, 0.0F};
      final float[] glow = new float[2];
      final float[] tap = new float[2];
      final float[] breath = new float[2];
      float ash;
      float heat;
      float hold;
      float rest;
      float extra;
      float kindle;
      boolean held;
      boolean free;
      boolean ended;
      float self;
      float idle = 3.0F;
      final float[] gunHand = new float[2];
      float seatYaw;
      long seatAt;
      Smoking.Exhale exhale;
      int seed;
      SmokeFx.Thread thread;
      Vec3 ember;
      Vec3 lips;
      Vec3 face;
      long drawnAt;
      long faceAt;
      private Vec3 own;

      Smoker(int var1) {
         this.id = var1;
         this.ash = this.random.nextFloat() * 0.3F;
      }

      Player player() {
         Minecraft var1 = Minecraft.getInstance();
         return var1.level != null && var1.level.getEntity(this.id) instanceof Player var2 ? var2 : null;
      }

      boolean seated() {
         return this.seatAt != 0L && System.nanoTime() - this.seatAt < 200000000L;
      }

      boolean joint() {
         return this.kind != SmokeKind.CIGARETTE;
      }

      Entity seat() {
         Player var1 = this.player();
         return var1 != null && var1.getVehicle() != null ? var1.getRootVehicle() : null;
      }

      Vec3 carry() {
         Player var1 = this.player();
         return var1 != null && var1.getVehicle() == null ? var1.getDeltaMovement().multiply(0.5, 0.0, 0.5) : Vec3.ZERO;
      }

      float threadStrength() {
         float var1 = (0.4F + 0.55F * this.heat) * (1.0F - 0.65F * this.glow[0]) * (this.kind.pipe ? 0.75F : (this.kind == SmokeKind.CIGARETTE ? 1.0F : 1.2F));
         return Mth.clamp(Smoking.ownView(this.id) ? var1 * (0.55F + 0.45F * (1.0F - this.up[0])) : var1, 0.0F, 1.0F);
      }

      boolean wantsThread() {
         Player var1 = this.player();
         return var1 != null && !this.kind.vape() && !var1.isInvisible() && !var1.isSpectator() && FLPVFaceClient.burn(this.id, 0.0F) > 0.0F;
      }

      Vec3 threadFrom(float var1) {
         Player var2 = this.player();
         if (var2 != null && this.wantsThread()) {
            Minecraft var3 = Minecraft.getInstance();
            if (Smoking.ownView(this.id)) {
               return !FLPVFaceClient.showBeforeEyes(var3) && this.hand[0] < 0.05F ? null : SmokeHands.emberInWorld(this, var1);
            } else {
               return this.ember != null && System.nanoTime() - this.drawnAt < 120000000L ? this.ember : SmokeHands.emberGuess(this, var2, var1);
            }
         } else {
            return null;
         }
      }

      Vec3 mouth(float var1) {
         Player var2 = this.player();
         if (var2 == null) {
            return null;
         } else if (Smoking.ownView(this.id)) {
            Camera var3 = Minecraft.getInstance().gameRenderer.getMainCamera();
            Vector3f var4 = var3.getLookVector();
            Vector3f var5 = var3.getUpVector();
            return var3.getPosition().add(var4.x() * 0.13 - var5.x() * 0.13, var4.y() * 0.13 - var5.y() * 0.13, var4.z() * 0.13 - var5.z() * 0.13);
         } else if (this.lips != null && System.nanoTime() - this.drawnAt < 120000000L && this.up[0] > 0.98F) {
            return this.lips;
         } else {
            return this.face != null && System.nanoTime() - this.faceAt < 120000000L && this.face.distanceToSqr(var2.getPosition(var1)) < 16.0
               ? this.face
               : SmokeHands.headPoint(var2, var1, 0.0F, -1.5F, -4.6F);
         }
      }

      private void go(Smoking.Phase var1) {
         this.phase = var1;
         this.time = 0.0F;
      }

      void begin(boolean var1) {
         this.held = true;
         this.ended = false;
         this.self = 0.0F;
         this.free = var1;
         this.drawn = 0.0F;
         this.go(Smoking.Phase.RAISE);
      }

      boolean ready() {
         return this.phase == Smoking.Phase.IDLE
            || this.phase == Smoking.Phase.REST
            || this.phase == Smoking.Phase.BACK
            || this.phase == Smoking.Phase.EXHALE && this.time > 0.7F;
      }

      boolean busy() {
         return this.phase == Smoking.Phase.RAISE || this.phase == Smoking.Phase.DRAG;
      }

      void letGo() {
         this.free = true;
         if (this.phase == Smoking.Phase.REST) {
            this.go(Smoking.Phase.BACK);
         }
      }

      void full(float var1, int var2) {
         this.strength = Mth.clamp(var1 / 2.6F, 0.08F, 1.923077F);
         this.seed = var2;
         this.held = false;
         this.hold = 0.18F + 0.55F * Math.min(1.2F, this.strength) * (0.6F + 0.8F * RandomSource.create(this.seed * 31L).nextFloat());
         this.extra = 0.0F;
         this.go(Smoking.Phase.HOLD);
      }

      void frame(float var1) {
         this.time += var1;
         boolean var2 = Smoking.isMine(this.id);
         boolean var3 = this.kind.vape();
         boolean var4 = var3 && Smoking.holdsVape(this.player());
         float var5 = 0.0F;
         float var6 = 1.0F;
         float var7 = 0.0F;
         float var8 = 0.0F;
         float var9 = 1.0F;
         switch (this.phase) {
            case IDLE:
               if (!Smoking.ownView(this.id)
                  && this.time > this.idle
                  && FLPVFaceClient.burn(this.id, 0.0F) > 0.0F
                  && this.player() != null
                  && !LighterClient.leads(this.id)
                  && (!var3 || Smoking.handFree(this.player()))) {
                  this.begin(!Smoking.handFree(this.player()));
                  this.self = 1.1F + 0.9F * this.random.nextFloat();
                  this.idle = 7.0F + 7.0F * this.random.nextFloat();
               }
               break;
            case RAISE:
               var5 = this.free ? 0.0F : 1.0F;
               if ((this.free || this.hand[0] > 0.94F) && this.up[0] > 0.975F) {
                  this.go(Smoking.Phase.DRAG);
                  this.breathe("smoke_inhale", 0.18F, 0.92F + 0.16F * this.random.nextFloat(), () -> this.phase == Smoking.Phase.DRAG, 0.14F);
                  this.breathe(
                     "smoke_burn",
                     var3 ? 0.06F : (this.kind.pipe ? 0.12F : 0.17F),
                     (var3 ? 1.4F : 0.95F) + 0.15F * this.random.nextFloat(),
                     () -> this.phase == Smoking.Phase.DRAG,
                     0.05F
                  );
               } else if (this.time > 2.5F) {
                  this.go(Smoking.Phase.BACK);
               }
               break;
            case DRAG:
               var5 = this.free ? 0.0F : 1.0F;
               var8 = 1.0F;
               var7 = 0.62F + 0.38F * Mth.clamp(this.time / 1.1F, 0.0F, 1.0F) + 0.05F * Mth.sin(this.time * 9.0F) * Mth.sin(this.time * 3.7F);
               this.drawn += var1;
               this.extra = this.self > 0.0F ? 0.0F : this.drawn * 20.0F * 2.0F;
               if (this.self > 0.0F) {
                  if (this.drawn > this.self) {
                     this.full(this.drawn, this.random.nextInt(1048576));
                  }
               } else if (!var2 || (this.held || !(this.drawn > 0.45F)) && !(this.drawn > 5.0F)) {
                  if (!var2 && this.drawn > 6.5F) {
                     this.full(5.0F, this.id * 77 + (int)this.time);
                  }
               } else {
                  this.end();
               }
               break;
            case HOLD:
               var5 = this.free ? 0.0F : 1.0F;
               var6 = !this.free && !(this.time < 0.1F) ? 0.0F : 1.0F;
               var8 = 0.8F;
               if (this.time > this.hold) {
                  this.go(Smoking.Phase.EXHALE);
                  this.exhale = new Smoking.Exhale(this, this.seed, this.strength);
                  this.exhale.voice();
               }
               break;
            case EXHALE:
               var5 = this.free ? 0.0F : 1.0F;
               var6 = this.free ? 1.0F : 0.0F;
               var8 = -0.55F * Math.min(1.0F, this.strength);
               if (this.exhale == null || this.exhale.over()) {
                  this.go(this.free ? Smoking.Phase.BACK : Smoking.Phase.REST);
                  this.rest = 3.2F + 3.5F * this.random.nextFloat();
               }
               break;
            case REST:
               var5 = 1.0F;
               var6 = 0.0F;
               var9 = 0.75F;
               if (this.time > this.rest) {
                  this.go(Smoking.Phase.BACK);
               }
               break;
            case BACK:
               var5 = !(this.up[0] > 0.97F) && !this.free ? 1.0F : 0.0F;
               var9 = 0.85F;
               if (var3 ? this.up[0] < 0.03F && (var4 || this.hand[0] < 0.02F) : this.up[0] > 0.97F && this.hand[0] < 0.02F) {
                  this.go(Smoking.Phase.IDLE);
               }
         }

         if (var3) {
            if (this.phase != Smoking.Phase.RAISE && this.phase != Smoking.Phase.DRAG && (this.phase != Smoking.Phase.HOLD || !(this.time < 0.1F))) {
               var6 = 0.0F;
            }

            if (this.phase == Smoking.Phase.IDLE || this.phase == Smoking.Phase.BACK) {
               var5 = var4 ? 1.0F : 0.0F;
            }
         }

         if (this.kindle > 0.0F) {
            var7 = Math.max(var7, this.kindle);
            if (this.phase == Smoking.Phase.IDLE) {
               var8 = 0.6F * this.kindle;
            }
         }

         Smoking.spring(this.hand, var5, var1, var5 > 0.0F ? 9.5F : 6.5F);
         Smoking.spring(this.up, var6, var1, (var6 > 0.0F ? (this.free ? 11.0F : 7.2F) : 4.6F) * var9);
         Smoking.spring(this.glow, var7, var1, var7 > this.glow[0] ? 7.0F : 3.6F);
         Smoking.spring(this.tap, 0.0F, var1, 26.0F);
         Smoking.spring(this.breath, var8, var1, 2.6F);
         this.heat = Math.max(this.glow[0], this.heat - var1 * 0.28F);
      }

      private void end() {
         int var1 = Mth.clamp(Math.round(this.drawn * 20.0F), 1, 100);
         int var2 = this.random.nextInt(1048576);
         FLPVFaceClient.burnMore(this.id, var1 * 2);
         this.full(this.drawn, var2);
         this.ended = true;
         AppsClient.send("face", 2, var2x -> {
            var2x.writeByte(var1);
            var2x.writeVarInt(var2);
         });
      }

      void tick(ClientLevel var1) {
         Player var2 = this.player();
         if (var2 != null) {
            boolean var3 = FLPVFaceClient.burn(this.id, 0.0F) > 0.0F;
            if (var3) {
               SmokeKind var4 = FLPVFaceClient.kind(this.id);
               if (var4 != this.kind && (var4.vape() || this.kind.vape()) && this.phase == Smoking.Phase.IDLE) {
                  this.up[0] = var4.vape() ? 0.0F : 1.0F;
                  this.hand[0] = var4.vape() && Smoking.holdsVape(var2) ? 1.0F : 0.0F;
                  this.up[1] = this.hand[1] = 0.0F;
               }

               this.kind = var4;
            }

            if (!var3 && this.phase != Smoking.Phase.IDLE && this.phase != Smoking.Phase.EXHALE && this.phase != Smoking.Phase.HOLD) {
               if (this.hand[0] > 0.5F) {
                  this.dropAsh(var1, 3, true);
               }

               this.free = true;
               this.held = false;
               this.go(Smoking.Phase.IDLE);
            }

            if (!Smoking.handFree(var2) && !this.free) {
               this.letGo();
            }

            Minecraft var7 = Minecraft.getInstance();
            double var5 = var2.distanceToSqr(var7.gameRenderer.getMainCamera().getPosition());
            if (var3 && !this.kind.pipe && !this.kind.vape()) {
               this.ash = this.ash + (this.phase == Smoking.Phase.DRAG ? 0.014F : 0.0028F);
               if (this.phase == Smoking.Phase.REST && !this.free && this.up[0] < 0.04F && this.ash > 0.4F && this.time > 0.7F && this.random.nextInt(9) == 0
                  )
                {
                  this.tap[1] = 9.0F;
                  this.dropAsh(var1, 3 + this.random.nextInt(4), this.random.nextInt(3) == 0);
               } else if (this.ash > 1.0F) {
                  this.dropAsh(var1, 2, false);
               }
            } else {
               this.ash = 0.0F;
            }

            if (this.exhale != null) {
               if (this.exhale.over()) {
                  this.exhale = null;
               } else {
                  this.exhale.tick(var1, var2, var5);
               }
            }

            if (var5 < 2304.0
               && this.wantsThread()
               && this.threadFrom(1.0F) != null
               && (this.thread == null || !this.thread.isAlive() || var1.getGameTime() - this.thread.ticked > 4L)) {
               this.thread = new SmokeFx.Thread(var1, this, this.threadFrom(1.0F));
               var7.particleEngine.add(this.thread);
            }
         }
      }

      private void dropAsh(ClientLevel var1, int var2, boolean var3) {
         this.ash = 0.0F;
         Vec3 var4 = this.threadFrom(1.0F);
         if (var4 != null) {
            for (int var5 = 0; var5 < var2; var5++) {
               SmokeFx.ash(
                  var1,
                  var4,
                  new Vec3((this.random.nextFloat() - 0.5) * 0.02, -0.01 - 0.02 * this.random.nextFloat(), (this.random.nextFloat() - 0.5) * 0.02)
                     .add(this.carry()),
                  false
               );
            }

            if (var3) {
               SmokeFx.ash(var1, var4, new Vec3((this.random.nextFloat() - 0.5) * 0.05, 0.01, (this.random.nextFloat() - 0.5) * 0.05), true);
            }
         }
      }

      void breathe(String var1, float var2, float var3, BooleanSupplier var4, float var5) {
         Player var6 = this.player();
         if (var6 != null) {
            Smoking.breathe(var6, var1, Smoking.isMine(this.id) ? var2 * 0.8F : var2, var3, var4, var5);
         }
      }
   }
}
