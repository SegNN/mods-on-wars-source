package com.flpv.client.gunpose;

import com.flpv.FLPV;
import com.flpv.client.face.Smoking;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.view.FpBody;
import com.flpv.compat.FLPVEmoteGuard;
import com.flpv.compat.emf.EmfPronePose;
import com.flpv.guncarry.GunCarry;
import com.flpv.kit.KitSlot;
import com.flpv.knock.KnockLookup;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.resource.pojo.model.BonesItem;
import com.tacz.guns.client.resource.pojo.model.CubesItem;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class GunPoses {
   private static final float FAR = 72.0F;
   private static final float PIXEL = 0.05859375F;
   static boolean off = "false".equals(System.getProperty("flpv.gunPose"));
   private static final Map<Integer, GunPoses.Man> MEN = new HashMap<>();
   private static final Map<Integer, List<ItemStack>> CARRIED = new HashMap<>();
   private static final Map<ResourceLocation, GunBody.Shape> SHAPES = new HashMap<>();
   private static long frame;
   private static long frameAt;
   private static float dt;
   private static float partial;
   private static boolean gui;
   private static GunPoses.Man staged;
   private static GunPoses.Man model;
   private static Object modelGun;
   private static final GunBody.Still ONE = new GunBody.Still();
   private static final GunBody.Still OTHER = new GunBody.Still();
   private static float zoom = 1.0F;
   private static Method reach;
   private static boolean lookedForReach;

   private GunPoses() {
   }

   @SubscribeEvent
   public static void frameBegins(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         gui = false;
         long var1 = System.nanoTime();
         dt = frameAt == 0L ? 0.0F : Math.min(0.1F, (float)(var1 - frameAt) / 1.0E9F);
         frameAt = var1;
         Minecraft var3 = Minecraft.getInstance();
         if (var3.isPaused()) {
            dt = 0.0F;
         }

         partial = var0.renderTickTime;
         frame++;
         if (var3.level == null) {
            MEN.clear();
            CARRIED.clear();
         } else if ((frame & 63L) == 0L) {
            MEN.values().removeIf(var0x -> frame - var0x.frame > 40L);
            CARRIED.keySet().removeIf(var1x -> var3.level.getEntity(var1x) == null);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void guiBegins(Pre var0) {
      gui = true;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void windowBegins(net.minecraftforge.client.event.ScreenEvent.Render.Pre var0) {
      gui = true;
   }

   public static boolean gui() {
      return gui;
   }

   @SubscribeEvent
   public static void left(LoggingOut var0) {
      MEN.clear();
      CARRIED.clear();
      SHAPES.clear();
   }

   private static boolean can(AbstractClientPlayer var0) {
      if (!var0.isPassenger()
         && var0.isAlive()
         && !var0.isSpectator()
         && !var0.isInvisible()
         && !var0.isSleeping()
         && !var0.isFallFlying()
         && !var0.isAutoSpinAttack()
         && !var0.isSwimming()
         && !var0.onClimbable()) {
         Pose var1 = var0.getPose();
         return (var1 == Pose.STANDING || var1 == Pose.CROUCHING)
            && !KnockLookup.knocked(var0)
            && !FLPVKpzClient.isCuffed(var0.getUUID())
            && !FLPVEmoteGuard.playing(var0)
            && !EmfPronePose.proneActive(var0);
      } else {
         return false;
      }
   }

   static boolean isGun(ItemStack var0) {
      return !var0.isEmpty() && var0.getItem() instanceof IGun;
   }

   static GunPoses.Man of(Entity var0) {
      if (staged != null && staged.id == var0.getId()) {
         return off ? null : staged;
      } else if (!gui && !off && !FpBody.drawing() && var0 instanceof AbstractClientPlayer var1) {
         GunPoses.Man var2 = MEN.get(var1.getId());
         if (var2 != null && var2.frame == frame) {
            return var2.numbers == null ? null : var2;
         } else {
            boolean var3 = isGun(var1.getMainHandItem());
            if (var2 == null && !var3) {
               return null;
            } else if (can(var1) && BodyScenes.register() && !far(var1)) {
               if (var2 == null) {
                  MEN.put(var1.getId(), var2 = new GunPoses.Man(var1.getId()));
                  var2.gun = var1.getMainHandItem();
                  var2.body.hold(id(var2.gun), shape(var2.gun));
                  var2.body.now.place = place(var1, var2.body.now.gun);
               } else if (frame - var2.frame > 20L) {
                  var2.gun = var1.getMainHandItem();
                  var2.body.hold(var3 ? id(var2.gun) : null, shape(var2.gun));
                  var2.was = null;
               }

               var2.frame = frame;
               next(var2, var1, var3);
               var2.numbers = var2.body.idle() && !var3 ? null : numbers(var2, var1);
               return var2.numbers == null ? null : var2;
            } else {
               if (var2 != null) {
                  MEN.remove(var1.getId());
               }

               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static void stage(AbstractClientPlayer var0, int var1, int var2, float var3, float var4, float var5, float var6, float var7) {
      if (!off && isGun(var0.getMainHandItem()) && BodyScenes.register()) {
         ItemStack var8 = var0.getMainHandItem();
         if (model == null || model.id != var0.getId() || modelGun != id(var8)) {
            model = new GunPoses.Man(var0.getId());
            model.body.hold(modelGun = id(var8), shape(var8));
         }

         GunPoses.Man var9 = model;
         var9.gun = var8;
         if (var9.pushed == 0.0F) {
            wears(var9, var0);
         }

         float var10 = Math.min(1.0F, 17.0F / var9.body.now.shape.muzzle);
         if (var1 == 2) {
            var5 = 180.0F + (var5 - 180.0F) * var10;
         }

         if (var2 == 2) {
            var6 = 180.0F + (var6 - 180.0F) * var10;
         }

         var9.body.stand(var1, var4, var5, var7, ONE);
         if (var3 > 0.0F) {
            var9.body.stand(var2, var4, var6, var7, OTHER);
            var9.body.between(ONE, OTHER, var3);
         } else {
            var9.body.between(ONE, ONE, 0.0F);
         }

         var9.numbers = var9.body.numbers;
         var9.frame = frame;
         staged = var9;
      }
   }

   public static void unstage() {
      staged = null;
   }

   public static float stagedYaw(float var0) {
      return staged == null ? var0 : (float)staged.numbers[0];
   }

   @SubscribeEvent
   public static void sky(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_SKY) {
         zoom = Math.max(
            1.0F,
            var0.getProjectionMatrix().m11()
               * (float)Math.tan(Math.toRadians(((Integer)Minecraft.getInstance().options.fov().get()).intValue()) / 2.0)
         );
      }
   }

   public static float zoom() {
      return zoom;
   }

   public static float distance(Entity var0) {
      return (float)Math.sqrt(var0.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition())) / zoom;
   }

   private static boolean far(AbstractClientPlayer var0) {
      return distance(var0) > 72.0F;
   }

   static double[] numbers(Entity var0) {
      GunPoses.Man var1 = of(var0);
      return var1 == null ? null : var1.numbers;
   }

   public static boolean drives(Entity var0) {
      return of(var0) != null;
   }

   static float aiming(GunPoses.Man var0) {
      return var0.body.aiming();
   }

   public static Vec3 muzzle(Entity var0) {
      GunPoses.Man var1 = MEN.get(var0.getId());
      if (!off && var1 != null && var1.numbers != null && frame - var1.frame <= 2L && var0 instanceof Player var2) {
         GunBody var3 = var1.body;
         Vector3f var4 = var3.turn.transform(new Vector3f(0.0F, var3.now.shape.barrel, -var3.now.shape.muzzle)).add(var3.grip);
         Vector3f var5 = new Quaternionf()
            .rotationY((180.0F - var2.yBodyRot) * (float) (Math.PI / 180.0))
            .transform(new Vector3f(-0.05859375F * var4.x, -0.05859375F * (var4.y - 24.016F), 0.05859375F * var4.z));
         return var2.position().add(var5.x, var5.y - (var2.isCrouching() ? 0.125 : 0.0), var5.z);
      } else {
         return null;
      }
   }

   static Object id(ItemStack var0) {
      return var0.getItem() instanceof IGun var1 ? var1.getGunId(var0).toString().intern() : null;
   }

   private static GunData data(ItemStack var0) {
      return var0.getItem() instanceof IGun var1 ? TimelessAPI.getCommonGunIndex(var1.getGunId(var0)).map(var0x -> var0x.getGunData()).orElse(null) : null;
   }

   private static void next(GunPoses.Man var0, AbstractClientPlayer var1, boolean var2) {
      GunBody var3 = var0.body;
      GunBody.Want var4 = var0.want;
      ItemStack var5 = var1.getMainHandItem();
      Object var6 = var2 ? id(var5) : null;
      if (var6 == var3.now.gun && !var3.idle()) {
         var0.looked = 0;
      } else {
         if (var3.now.gun != null && !carries(var1, var3.now.gun) && ++var0.looked > 8) {
            var3.lose();
         }

         GunData var7 = var3.now.gun == null ? null : data(var0.gun);
         GunData var8 = var2 ? data(var5) : null;
         GunBody.Shape var9 = var2 ? shape(var5) : null;
         var3.take(
            var6,
            var9,
            !var2 && !var5.isEmpty() ? 0.2F : (var7 == null ? 0.65F : 0.18F + 1.1F * var7.getPutAwayTime()),
            var8 == null ? 0.85F : (var9 != null && var9.kind == 1 ? 0.22F : 0.32F) + 1.1F * var8.getDrawTime()
         );
      }

      Vec3 var18 = new Vec3(Mth.lerp(partial, var1.xo, var1.getX()), 0.0, Mth.lerp(partial, var1.zo, var1.getZ()));
      var4.yaw = Mth.rotLerp(partial, var1.yHeadRotO, var1.yHeadRot);
      var4.pitch = Mth.lerp(partial, var1.xRotO, var1.getXRot());
      var4.bodyYaw = Mth.rotLerp(partial, var1.yBodyRotO, var1.yBodyRot);
      var4.dx = var4.dz = 0.0F;
      if (var0.was != null && dt > 0.0F) {
         double var19 = var18.x - var0.was.x;
         double var10 = var18.z - var0.was.z;
         if (var19 * var19 + var10 * var10 < 4.0) {
            double var12 = Math.toRadians(var0.numbers == null ? var4.yaw : var0.numbers[0]);
            double var14 = Math.sin(var12);
            double var16 = Math.cos(var12);
            var4.dx = (float)((var19 * var16 + var10 * var14) / 0.05859375);
            var4.dz = (float)((-var19 * var14 + var10 * var16) / 0.05859375);
         }
      }

      if (dt > 0.0F || var0.was == null) {
         var0.was = var18;
      }

      var4.swing = var1.walkAnimation.position(partial);
      var4.swingAmount = Math.min(1.0F, var1.walkAnimation.speed(partial));
      var4.crouch = var1.isCrouching();
      var4.ground = var1.onGround() || var1.isInWater();
      var4.run = var1.isSprinting();
      var0.shotAgo = var0.shotAgo + dt;
      var4.raise = var0.shotAgo < 1.5F;
      var4.aim = false;
      float var20 = -1.0F;
      float var21 = -1.0F;
      if (var2) {
         IGunOperator var22 = IGunOperator.fromLivingEntity(var1);
         var4.aim = var22.getSynIsAiming() || var22.getSynAimingProgress() > 0.6F;
         GunData var11 = data(var5);
         ReloadState var25 = var22.getSynReloadState();
         if (var25 != null && var25.getStateType().isReloading() && var11 != null) {
            GunBody.Shape var13 = var3.now.shape;
            var4.emptyReload = var25.getStateType().isReloadingEmpty();
            if (var0.reloadTime < 0.0F) {
               var0.reloadTime = 0.0F;
               float var27 = var11.getReloadData() != null && var11.getReloadData().getCooldown() != null
                  ? (var4.emptyReload ? var11.getReloadData().getCooldown().getEmptyTime() : var11.getReloadData().getCooldown().getTacticalTime())
                  : 0.0F;
               var0.reloadAll = var13.shells ? 3.4F : Math.max(1.2F, Math.max(var27, (float)var25.getCountDown() / 1000.0F));
            }

            var0.reloadTime = var0.reloadTime + dt;
            var20 = var13.shells ? var0.reloadTime / var0.reloadAll % 1.0F : Math.min(0.97F, var0.reloadTime / var0.reloadAll);
         } else {
            var0.reloadTime = -1.0F;
         }

         if (!var22.getSynIsBolting()) {
            if (var3.now.shape.pump && var0.shotAgo > 0.08F && var0.shotAgo < 0.62F) {
               var21 = (var0.shotAgo - 0.08F) / 0.54F;
            } else {
               var0.boltTime = 0.0F;
            }
         } else {
            var0.boltTime = var0.boltTime + dt;
            var21 = Math.min(1.0F, var0.boltTime / Math.max(0.35F, var11 != null && !(var11.getBoltActionTime() <= 0.0F) ? var11.getBoltActionTime() : 0.75F));
         }

         boolean var26 = var22.getSynMeleeCoolDown() > 0L;
         if (var26 && !var0.melee) {
            var3.strike();
         }

         var0.melee = var26;
      }

      var4.reload = var20;
      var4.bolt = var21;
      if ((frame + var0.id) % 40L == 0L || var0.pushed == 0.0F) {
         wears(var0, var1);
      }

      float var23 = (float)Math.hypot(var4.dx, var4.dz);
      if (dt > 0.0F && var23 < 40.0F) {
         var3.speed(var23 / dt / 20.0F, dt);
      }

      if (dt > 0.0F) {
         Object var24 = var3.now.gun;
         var3.step(dt, var4);
         if (var3.now.gun != var24) {
            var3.now.place = place(var1, var3.now.gun);
         }
      }

      if (var3.now.gun == var6 && var6 != null) {
         var0.gun = var5;
      }
   }

   private static int place(Player var0, Object var1) {
      int var2 = 0;
      int var3 = 0;

      for (ItemStack var5 : carried(var0)) {
         boolean var6 = shape(var5).kind == 1;
         int var7 = var6 ? var3++ : var2++;
         if (id(var5) == var1) {
            return Math.min(1, var7);
         }
      }

      return 0;
   }

   private static void wears(GunPoses.Man var0, AbstractClientPlayer var1) {
      var0.pushed = 1.0F;
      var0.want.vest = vest(var1);
      var0.want.pack = pack(var1);
   }

   static float vest(Player var0) {
      return var0.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0.0F : 1.3F;
   }

   static float pack(Player var0) {
      try {
         return CuriosApi.getCuriosInventory(var0)
               .resolve()
               .flatMap(var0x -> var0x.getStacksHandler(KitSlot.BACKPACK.curio))
               .filter(var0x -> var0x.getSlots() > 0 && !var0x.getStacks().getStackInSlot(0).isEmpty())
               .isPresent()
            ? 5.0F
            : 0.0F;
      } catch (Throwable var2) {
         return 0.0F;
      }
   }

   private static void door(GunPoses.Man var0, AbstractClientPlayer var1) {
      var0.want.reach = 0.0F;
      if (!lookedForReach) {
         lookedForReach = true;

         try {
            reach = Class.forName("ivf.forge.client.HandGestures").getMethod("reach", Entity.class, float.class, double.class);
         } catch (Throwable var4) {
         }
      }

      if (reach != null) {
         try {
            if (!(reach.invoke(null, var1, partial, var0.numbers == null ? var0.want.yaw : var0.numbers[0]) instanceof double[] var2 && !(var2[0] < 0.5))) {
               return;
            }

            var0.want.handle.set((float)var2[1], (float)var2[2] + (var1.isCrouching() ? 2.1333334F : 0.0F), (float)var2[3]);
            var0.want.reach = (float)var2[4];
         } catch (RuntimeException | ReflectiveOperationException var5) {
            reach = null;
         }
      }
   }

   private static double[] numbers(GunPoses.Man var0, AbstractClientPlayer var1) {
      door(var0, var1);
      var0.want.smoke = Smoking.withGun(var1.getId(), dt);
      var0.body.pose(var0.want);
      double[] var2 = var0.body.numbers;
      if (var1.isCrouching()) {
         double var3 = 2.1333333333333333;
         var2[2] -= var3;

         for (int var5 = 0; var5 < 4; var5++) {
            var2[12 + 9 * var5] = var2[12 + 9 * var5] - var3;
            var2[15 + 9 * var5] = var2[15 + 9 * var5] - var3;
         }

         var0.body.neck.y -= (float)var3;
         var0.body.grip.y -= (float)var3;
         var0.body.palmLeft.y -= (float)var3;
      }

      return var2;
   }

   @SubscribeEvent
   public static void shot(GunShootEvent var0) {
      if (var0.getLogicalSide() == LogicalSide.CLIENT && var0.getShooter() != Minecraft.getInstance().player) {
         kick(var0.getShooter(), var0.getGunItemStack());
      }
   }

   @SubscribeEvent
   public static void ownShot(GunFireEvent var0) {
      if (var0.getLogicalSide() == LogicalSide.CLIENT && var0.getShooter() == Minecraft.getInstance().player) {
         kick(var0.getShooter(), var0.getGunItemStack());
      }
   }

   private static void kick(Entity var0, ItemStack var1) {
      GunPoses.Man var2 = var0 != null && !MEN.isEmpty() ? MEN.get(var0.getId()) : null;
      if (var2 != null) {
         var2.shotAgo = 0.0F;
         var2.boltTime = 0.0F;
         GunBody.Shape var3 = var2.body.now.shape;
         float var4 = var3.kind == 2 ? 2.2F : (!var3.bolt && !var3.pump && !var3.shells ? 0.75F : 1.7F);
         var2.body.shot(var4, var0.level().random.nextFloat() * 2.0F - 1.0F);
      }
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readVarInt();
         byte var3 = var1.readByte();
         ArrayList var4 = new ArrayList(var3);

         for (int var5 = 0; var5 < var3; var5++) {
            var4.add(var1.readItem());
         }

         if (var4.isEmpty()) {
            CARRIED.remove(var2);
         } else {
            CARRIED.put(var2, var4);
         }
      }
   }

   static List<ItemStack> carried(Player var0) {
      return var0 == Minecraft.getInstance().player ? GunCarry.carried(var0) : CARRIED.getOrDefault(var0.getId(), List.of());
   }

   private static boolean carries(Player var0, Object var1) {
      for (ItemStack var3 : carried(var0)) {
         if (id(var3) == var1) {
            return true;
         }
      }

      return false;
   }

   static GunBody.Shape shape(ItemStack var0) {
      if (var0.getItem() instanceof IGun var1) {
         ResourceLocation var7 = var1.getGunId(var0);
         GunBody.Shape var3 = SHAPES.get(var7);
         if (var3 == null) {
            Optional var4 = TimelessAPI.getGunDisplay(var0);
            if (var4.isEmpty()) {
               return new GunBody.Shape();
            }

            try {
               var3 = measure((GunDisplayInstance)var4.get(), var7);
            } catch (Throwable var6) {
               FLPV.LOGGER.warn("[GunPose] {} could not be measured: {}", var7, var6.toString());
               var3 = new GunBody.Shape();
            }

            SHAPES.put(var7, var3);
         }

         return var3;
      } else {
         return new GunBody.Shape();
      }
   }

   private static float at(BonesItem var0, int var1) {
      return var0.getPivot() != null && var0.getPivot().size() >= 3 ? (Float)var0.getPivot().get(var1) : 0.0F;
   }

   private static float[] ends(BedrockGunModel var0, BonesItem var1, CubesItem var2) {
      float[] var3 = new float[]{Float.MAX_VALUE, -Float.MAX_VALUE};

      for (int var4 = 0; var4 < 8; var4++) {
         Vector3f var5 = new Vector3f();

         for (int var6 = 0; var6 < 3; var6++) {
            var5.setComponent(var6, (Float)var2.getOrigin().get(var6) + ((var4 >> var6 & 1) == 0 ? 0.0F : (Float)var2.getSize().get(var6)));
         }

         turn(var5, var2.getPivot(), var2.getRotation());
         BonesItem var8 = var1;

         for (int var7 = 0; var8 != null && var7 < 24; var7++) {
            turn(var5, var8.getPivot(), var8.getRotation());
            var8 = var8.getParent() == null ? null : var0.getBone(var8.getParent());
         }

         var3[0] = Math.min(var3[0], var5.z);
         var3[1] = Math.max(var3[1], var5.z);
      }

      return var3;
   }

   private static void turn(Vector3f var0, List<Float> var1, List<Float> var2) {
      if (var2 != null && var2.size() >= 3 && var1 != null && var1.size() >= 3) {
         var0.sub((Float)var1.get(0), (Float)var1.get(1), (Float)var1.get(2))
            .rotateX(-(Float)var2.get(0) * (float) (Math.PI / 180.0))
            .rotateY(-(Float)var2.get(1) * (float) (Math.PI / 180.0))
            .rotateZ((Float)var2.get(2) * (float) (Math.PI / 180.0))
            .add((Float)var1.get(0), (Float)var1.get(1), (Float)var1.get(2));
      }
   }

   private static GunBody.Shape measure(GunDisplayInstance var0, ResourceLocation var1) {
      GunBody.Shape var2 = new GunBody.Shape();
      String var3 = TimelessAPI.getCommonGunIndex(var1).map(var0x -> var0x.getType()).orElse("rifle");
      GunData var4 = TimelessAPI.getCommonGunIndex(var1).map(var0x -> var0x.getGunData()).orElse(null);
      var2.kind = "pistol".equals(var3) ? 1 : 0;
      if (var2.kind == 1) {
         var2.muzzle = 4.2F;
         var2.butt = 2.6F;
         var2.barrel = 0.7F;
         var2.sight = 1.2F;
      }

      boolean var5 = var4 != null && var4.getBolt() == Bolt.MANUAL_ACTION;
      boolean var6 = "shotgun".equals(var3);
      var2.pump = var5 && var6;
      var2.bolt = var5 && !var6;
      var2.shells = var6
         && var4 != null
         && var4.getReloadData() != null
         && var4.getReloadData().getCooldown() != null
         && var4.getReloadData().getCooldown().getTacticalTime() < 1.0F;
      BedrockGunModel var7 = var0.getGunModel();
      BonesItem var8 = var7 == null ? null : var7.getBone("thirdperson_hand");
      if (var8 == null) {
         return var2;
      } else {
         float var9 = 0.6F;

         try {
            var9 = var0.getTransform().getScale().getThirdPerson().x();
         } catch (RuntimeException var24) {
         }

         float var10 = at(var8, 1);
         float var11 = at(var8, 2);
         float var12 = var11 + 1.0F;
         float var13 = var11;
         float var14 = 0.0F;
         ArrayList var15 = new ArrayList();
         int var16 = 0;

         for (BonesItem var18 : var7.getIndexBones().values()) {
            String var19 = var18.getName() == null ? "" : var18.getName().toLowerCase(Locale.ROOT);
            if (var18.getCubes() != null
               && !var19.contains("hand")
               && !var19.contains("arm")
               && !var19.contains("muzzle")
               && !var19.contains("shell")
               && !var19.contains("bullet")) {
               for (CubesItem var21 : var18.getCubes()) {
                  if (var21.getOrigin() != null && var21.getSize() != null && var21.getOrigin().size() >= 3 && var21.getSize().size() >= 3) {
                     float var22 = (Float)var21.getOrigin().get(2);
                     float var23 = (Float)var21.getSize().get(2);
                     var13 = Math.min(var13, var22);
                     var15.add(ends(var7, var18, var21));
                     if (var19.contains("mag") && !var19.contains("extend")) {
                        var14 += var22 + var23 / 2.0F;
                        var16++;
                     }
                  }
               }
            }
         }

         ((List<float[]>)var15).sort((var0x, var1x) -> Float.compare(var0x[0], var1x[0]));

         for (float[] var27 : (List<float[]>)var15) {
            if (var27[0] <= var12 + 1.0F / var9) {
               var12 = Math.max(var12, var27[1]);
            }
         }

         BonesItem var26 = var7.getBone("muzzle_flash");
         BonesItem var28 = var7.getBone("iron_view");
         var2.muzzle = Mth.clamp((var11 - (var26 == null ? var13 : at(var26, 2))) * var9, 2.5F, 34.0F);
         var2.butt = Mth.clamp((var12 - var11) * var9, 1.5F, "rpg".equals(var3) ? 30.0F : 13.0F);
         var2.barrel = var26 == null ? var2.barrel : Mth.clamp((at(var26, 1) - var10) * var9, 0.2F, 4.0F);
         var2.sight = Mth.clamp(var28 == null ? var2.barrel + 1.2F : (at(var28, 1) - var10) * var9, var2.barrel, 5.5F);
         var2.fore = Mth.clamp(var2.muzzle * 0.52F, 3.2F, 9.5F);
         var2.mag = var16 == 0 ? var2.fore * 0.35F : Mth.clamp((var11 - var14 / var16) * var9, -1.0F, var2.fore);
         if ("rpg".equals(var3) && var2.muzzle + var2.butt > 30.0F) {
            var2.kind = 2;
            var2.butt = Math.min(var2.butt, 14.0F);
         }

         return var2;
      }
   }

   public static void testOff(boolean var0) {
      off = var0;
   }

   public static String testState(int var0) {
      GunPoses.Man var1 = MEN.get(var0);
      return var1 == null
         ? "none"
         : String.format(
            Locale.ROOT,
            "gun %s out %.2f aim %.2f posed %s sling carried %d",
            var1.body.now.gun,
            var1.body.now.out,
            var1.body.aiming(),
            var1.numbers != null,
            CARRIED.getOrDefault(var0, List.of()).size()
         );
   }

   static final class Man {
      final int id;
      final GunBody body = new GunBody();
      final GunBody.Want want = new GunBody.Want();
      private Vec3 was;
      private long frame = -1L;
      private double[] numbers;
      ItemStack gun = ItemStack.EMPTY;
      private float shotAgo = 9.0F;
      private float reloadTime = -1.0F;
      private float reloadAll = 2.0F;
      private float boltTime;
      private float pushed;
      private boolean melee;
      private int looked;

      Man(int var1) {
         this.id = var1;
      }

      boolean posed() {
         return this.numbers != null && this.frame == GunPoses.frame;
      }
   }
}
