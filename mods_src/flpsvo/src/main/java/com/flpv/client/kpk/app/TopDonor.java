package com.flpv.client.kpk.app;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.gunpose.GunPoses;
import com.flpv.client.look.ClientLook;
import com.flpv.look.LookData;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurio.DropRule;
import top.theillusivec4.curios.common.inventory.CurioStacksHandler;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class TopDonor {
   static final int W = 460;
   static final int H = 560;
   private static final UUID ID = new UUID(593L, 63952L);
   private static byte[] last = new byte[0];
   private static boolean known;
   private static boolean failed;
   private static String name = "";
   private static String uniform = "";
   private static long amount;
   private static long asked;
   private static long wanted;
   private static long shot;
   private static LookData face;
   private static CompoundTag gear = new CompoundTag();
   private static RemotePlayer man;
   private static TextureTarget target;
   private static boolean ready;
   private static final float[] TURNED = new float[]{8.0F, -24.0F, 38.0F, 16.0F};
   private static final float[] LOOKS = new float[]{-5.0F, 4.0F, 38.0F, -3.0F};
   private static final float HOLDS = 5.2F;
   private static final float CHANGES = 1.1F;
   private static int testStance = -1;

   private TopDonor() {
   }

   static boolean due() {
      long var0 = System.currentTimeMillis();
      if (var0 - asked < 45000L) {
         return false;
      } else {
         asked = var0;
         return true;
      }
   }

   static void receive(FriendlyByteBuf var0) {
      byte[] var1 = new byte[var0.readableBytes()];
      var0.readBytes(var1);
      if (!Arrays.equals(var1, last)) {
         last = var1;
         FriendlyByteBuf var2 = new FriendlyByteBuf(Unpooled.wrappedBuffer(var1));
         if (!var2.readBoolean()) {
            known = false;
         } else {
            name = var2.readUtf(32);
            amount = var2.readVarLong() - 1L;
            uniform = var2.readUtf(64);
            face = var2.readBoolean() ? LookData.read(var2) : null;
            CompoundTag var3 = var2.readNbt();
            gear = var3 == null ? new CompoundTag() : var3;
            if (face != null) {
               face.readHair(var2);
            }

            man = null;
            failed = false;
            known = true;
         }
      }
   }

   public static boolean known() {
      return known;
   }

   public static String name() {
      return name;
   }

   public static long amount() {
      return amount;
   }

   static void want() {
      wanted = System.currentTimeMillis();
   }

   public static int texture() {
      return ready && target != null ? target.getColorTextureId() : 0;
   }

   @SubscribeEvent
   public static void onLeave(LoggingOut var0) {
      last = new byte[0];
      known = false;
      asked = 0L;
      man = null;
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent var0) {
      if (var0.phase == Phase.START && (target != null || known)) {
         long var1 = System.currentTimeMillis();
         if (var1 - wanted > 5000L) {
            if (target != null) {
               target.destroyBuffers();
            }

            target = null;
            man = null;
            ready = false;
         } else if (!failed && known && var1 - wanted <= 400L && var1 - shot >= 24L) {
            shot = var1;
            Minecraft var3 = Minecraft.getInstance();
            if (var3.level != null && var3.player != null) {
               try {
                  if (man == null || man.level() != var3.level) {
                     man = dress(var3);
                  }

                  shoot(var3, man, var1);
                  ready = true;
               } catch (Throwable var5) {
                  failed = true;
                  ready = false;
                  FLPV.LOGGER.warn("The first donor could not be drawn: {}", var5.toString());
                  var3.getMainRenderTarget().bindWrite(true);
               }
            }
         }
      }
   }

   public static void testStance(int var0) {
      testStance = var0;
   }

   private static RemotePlayer dress(Minecraft var0) {
      RemotePlayer var1 = new RemotePlayer(var0.level, new GameProfile(ID, name));
      var1.moveTo(var0.player.getX(), var0.player.getY(), var0.player.getZ(), 0.0F, 0.0F);
      var1.setOnGround(true);
      FLPVClientData.setUniform(ID, uniform);
      ClientLook.set(ID, face);
      ListTag var2 = gear.getList("armour", 10);

      for (int var3 = 0; var3 < Math.min(4, var2.size()); var3++) {
         var1.getInventory().armor.set(var3, ItemStack.of(var2.getCompound(var3)));
      }

      var1.getInventory().selected = 0;
      ItemStack var5 = ItemStack.of(gear.getCompound("gun"));
      if (var5.isEmpty()) {
         var5 = GunItemBuilder.create().setId(new ResourceLocation("tacz", uniform.startsWith("pendos") ? "m4a1" : "ak47")).setAmmoCount(30).forceBuild();
      }

      var1.getInventory().items.set(0, var5);
      CompoundTag var4 = gear.getCompound("curios");
      CuriosApi.getCuriosInventory(var1).resolve().ifPresent(var1x -> {
         LinkedHashMap var2x = new LinkedHashMap();

         for (String var4x : var4.getAllKeys()) {
            ListTag var5x = var4.getList(var4x, 10);
            CurioStacksHandler var6 = new CurioStacksHandler(var1x, var4x, var5x.size(), true, false, false, DropRule.DEFAULT);

            for (int var7 = 0; var7 < var5x.size(); var7++) {
               var6.getStacks().setStackInSlot(var7, ItemStack.of(var5x.getCompound(var7)));
            }

            var2x.put(var4x, var6);
         }

         var1x.setCurios(var2x);
      });
      return var1;
   }

   private static void shoot(Minecraft var0, RemotePlayer var1, long var2) {
      if (FLPVClientData.getUniform(ID) == null && !uniform.isEmpty()) {
         FLPVClientData.setUniform(ID, uniform);
      }

      if (target == null) {
         target = new TextureTarget(460, 560, true, Minecraft.ON_OSX);
         target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      }

      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      Matrix4f var4 = RenderSystem.getProjectionMatrix();
      VertexSorting var5 = RenderSystem.getVertexSorting();
      PoseStack var6 = RenderSystem.getModelViewStack();
      boolean var7 = var0.options.hideGui;
      float var8 = (float)(var2 % 3600000L) / 1000.0F;
      var1.tickCount = (int)(var2 % 3600000L / 50L);
      float var9 = var8 / 6.2999997F;
      int var10 = testStance >= 0 ? testStance : (int)var9 % TURNED.length;
      int var11 = testStance >= 0 ? var10 : (var10 + 1) % TURNED.length;
      float var12 = testStance >= 0 ? 0.0F : Math.max(0.0F, (var9 - (int)var9) * 6.2999997F - 5.2F) / 1.1F;
      float var13 = var12 * var12 * (3.0F - 2.0F * var12);
      float var14 = 5.0F * (float)Math.sin(var8 * 0.55F);
      float var15 = 6.0F * (float)Math.sin(var8 * 0.37F + 1.0F) * (float)Math.sin(var8 * 0.21F);
      float var16 = 180.0F + LOOKS[var10] + (LOOKS[var11] - LOOKS[var10]) * var13 + var14 + (var10 == 2 ? 1.0F - var13 : (var11 == 2 ? var13 : 1.0F)) * var15;
      GunPoses.stage(var1, var10, var11, var12, var8, 180.0F + TURNED[var10] + var14, 180.0F + TURNED[var11] + var14, var16);
      float var17 = GunPoses.stagedYaw(154.0F + 2.6F * var14);
      var1.yBodyRot = var1.yBodyRotO = var17;
      var1.setYRot(var17);
      var1.yRotO = var17;
      var1.yHeadRot = var1.yHeadRotO = var16;
      var1.setXRot(1.0F);
      var1.xRotO = 1.0F;
      var6.pushPose();

      try {
         RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, 460.0F, 560.0F, 0.0F, -3000.0F, 3000.0F), VertexSorting.ORTHOGRAPHIC_Z);
         var6.setIdentity();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.enableDepthTest();
         RenderSystem.depthFunc(515);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         FogRenderer.setupNoFog();
         var0.options.hideGui = true;
         float var18 = 256.88074F;
         PoseStack var19 = new PoseStack();
         var19.translate(230.0F, 560.0F - 0.07F * var18, 0.0F);
         var19.mulPoseMatrix(new Matrix4f().scaling(var18, var18, -var18));
         var19.mulPose(new Quaternionf().rotateZ((float) Math.PI).rotateX((float)Math.toRadians(-4.0)));
         Lighting.setupForEntityInInventory();
         EntityRenderDispatcher var20 = var0.getEntityRenderDispatcher();
         var20.overrideCameraOrientation(new Quaternionf());
         var20.setRenderShadow(false);
         BufferSource var21 = var0.renderBuffers().bufferSource();
         RenderSystem.runAsFancy(() -> var20.render(var1, 0.0, 0.0, 0.0, 0.0F, 1.0F, var19, var21, 15728880));
         var21.endBatch();
         var20.setRenderShadow(true);
      } finally {
         GunPoses.unstage();
         var0.options.hideGui = var7;
         Lighting.setupFor3DItems();
         var6.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setProjectionMatrix(var4, var5);
         var0.getMainRenderTarget().bindWrite(true);
      }

      target.setFilterMode(9729);
   }
}
