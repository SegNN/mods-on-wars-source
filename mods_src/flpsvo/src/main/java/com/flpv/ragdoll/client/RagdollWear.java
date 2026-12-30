package com.flpv.ragdoll.client;

import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.diag.ClientFaults;
import com.flpv.client.gunpose.GunPoses;
import com.flpv.client.kpz.FLPVCuffsLayer;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.look.ClientLook;
import com.flpv.client.look.HairStore;
import com.flpv.client.look.LookLayer;
import com.flpv.client.look.SideBand;
import com.flpv.client.patch.DrawnPatchLayer;
import com.flpv.client.patch.FLPVPatchLayer;
import com.flpv.kit.KitArmorItem;
import com.flpv.kit.KitSlot;
import com.flpv.kit.KitWearItem;
import com.flpv.kit.client.KitArmorRenderer;
import com.flpv.kit.client.KitAttachmentLayer;
import com.flpv.look.LookData;
import com.flpv.look.LookFaceMasks;
import com.flpv.look.LookSlot;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollified.client.ClientRagdoll;
import com.raiiiden.ragdollified.client.compat.CuriosRenderCompat;
import com.raiiiden.ragdollified.client.compat.GeckoLibArmorHelper;
import com.raiiiden.ragdollified.compat.CuriosCompat.WornCurio;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.vecmath.Quat4f;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

public final class RagdollWear {
   public static boolean on = !"false".equals(System.getProperty("flpv.ragdollWear"));
   private static final long EVERY = 450L;
   private static final Map<Object, RagdollWear.Body> BODIES = new HashMap<>();
   private static final Map<UUID, Long> CUFFED = new HashMap<>();
   private static ModelPart ring;
   private static RagdollWear.Body now;
   private static PlayerModel<AbstractClientPlayer> wide;
   private static PlayerModel<AbstractClientPlayer> thin;
   private static final float PI = (float) Math.PI;
   private static final Quaternionf ROOT = new Quaternionf();
   private static final Quaternionf BACK = new Quaternionf();
   private static final Quaternionf PART = new Quaternionf();
   private static final Quaternionf TURN = new Quaternionf();
   private static final Vector3f ORIGIN = new Vector3f();
   private static final Vector3f PIVOT = new Vector3f();
   private static final Vector3f ANGLES = new Vector3f();

   private RagdollWear() {
   }

   public static void open(ClientRagdoll var0) {
      now = null;
      if (on && var0.getPlayerUUID() != null) {
         try {
            RagdollWear.Body var1 = body(var0.getOriginalEntityId(), var0.getPlayerUUID());
            if (due(var1)) {
               boolean var2 = FLPVKpzClient.isCuffed(var1.owner);
               if (var2 || ClientDownedState.isDowned(var0.getOriginalEntityId())) {
                  var1.cuffed = var2;
               }

               if (var1.cuffed) {
                  CUFFED.put(var1.owner, Util.getMillis());
               } else {
                  CUFFED.remove(var1.owner);
               }

               Map var3 = worn(CuriosRenderCompat.wornFor(var0.getOriginalEntityId()));
               if (var3.isEmpty()) {
                  var3 = worn(Minecraft.getInstance().level.getPlayerByUUID(var1.owner));
               }

               look(var1, var0.getPlayerName(), var0.getHelmet(), var0.getChestplate(), var0.getLeggings(), var0.getBoots(), var3);
            }

            now = var1;
         } catch (Throwable var4) {
            ClientFaults.caught("ragdoll.look", var4);
         }
      }
   }

   public static void open(Object var0, UUID var1, ItemStack var2, ItemStack var3, ItemStack var4, ItemStack var5, List<?> var6) {
      now = null;
      if (on && var1 != null) {
         try {
            RagdollWear.Body var7 = body(var0 == null ? var1 : var0, var1);
            if (!var7.asked) {
               var7.asked = true;
               Long var8 = CUFFED.remove(var1);
               var7.cuffed = var8 != null && Util.getMillis() - var8 < 60000L;
            }

            if (due(var7)) {
               look(var7, null, var2, var3, var4, var5, worn(var6));
            }

            now = var7;
         } catch (Throwable var9) {
            ClientFaults.caught("ragdoll.look", var9);
         }
      }
   }

   public static void close() {
      now = null;
   }

   private static RagdollWear.Body body(Object var0, UUID var1) {
      RagdollWear.Body var2 = BODIES.get(var0);
      if (var2 == null || !var1.equals(var2.owner)) {
         if (BODIES.size() > 200) {
            BODIES.clear();
         }

         BODIES.put(var0, var2 = new RagdollWear.Body());
         var2.owner = var1;
      }

      return var2;
   }

   private static boolean due(RagdollWear.Body var0) {
      long var1 = Util.getMillis();
      if (var1 < var0.next) {
         return false;
      } else {
         var0.next = var1 + 450L + (var0.owner.hashCode() & 63);
         return true;
      }
   }

   private static Map<String, ItemStack> worn(List<?> var0) {
      HashMap var1 = new HashMap();
      if (var0 != null) {
         for (Object var4 : var0) {
            if (var4 instanceof WornCurio var2 && var2.index() == 0) {
               var1.putIfAbsent(var2.slotId(), var2.stack());
            }
         }
      }

      return var1;
   }

   private static Map<String, ItemStack> worn(Player var0) {
      HashMap var1 = new HashMap();
      ICuriosItemHandler var2 = var0 == null ? null : (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);
      if (var2 != null) {
         var2.getCurios().forEach((var1x, var2x) -> {
            if (var2x.getSlots() > 0 && !var2x.getStacks().getStackInSlot(0).isEmpty()) {
               var1.put(var1x, var2x.getStacks().getStackInSlot(0));
            }
         });
      }

      return var1;
   }

   private static ItemStack at(Map<String, ItemStack> var0, KitSlot var1) {
      return var0.getOrDefault(var1.curio, ItemStack.EMPTY);
   }

   private static void look(RagdollWear.Body var0, String var1, ItemStack var2, ItemStack var3, ItemStack var4, ItemStack var5, Map<String, ItemStack> var6) {
      var0.look = ClientLook.lookFor(var0.owner);
      int var7 = SideBand.colour(var0.owner);
      if (var7 != 0) {
         var0.band = var7;
      }

      var0.helmet = var2;
      var0.chest = var3;
      var0.face = at(var6, KitSlot.FACE);
      var0.jacket = at(var6, KitSlot.JACKET).getItem() instanceof KitWearItem;
      var0.trousers = var4.getItem() instanceof KitArmorItem || var5.getItem() instanceof KitArmorItem;
      HairStore.body(HairStore.wornBy(var2, var3, var0.face, at(var6, KitSlot.EYES), at(var6, KitSlot.BACKPACK), var0.look));

      try {
         var0.skin = RagdollSkinHelper.getSkin(var0.owner, var1);
      } finally {
         HairStore.body(-1);
      }

      var0.slim = RagdollSkinHelper.isSlim(var0.owner, var1);
      var0.kit.look(var2, var3, var4, var6, var0.look != null && LookFaceMasks.ofAccessory(var0.look.accessory(LookSlot.FACE)) != null);
   }

   public static ResourceLocation skin() {
      return now == null ? null : now.skin;
   }

   public static ResourceLocation skinOf(UUID var0) {
      if (!RenderSystem.isOnRenderThread()) {
         return null;
      } else {
         RagdollWear.Body var1 = now;
         return var1 != null && var0.equals(var1.owner) ? var1.skin : null;
      }
   }

   public static boolean slim(boolean var0) {
      return now == null ? var0 : now.slim;
   }

   public static void begin(PlayerModel<?> var0, PlayerModel<?> var1) {
      RagdollWear.Body var2 = now;
      if (var2 != null) {
         KitArmorRenderer.lying(var2.slim ? 2 : 1);
         layers(var2.slim ? var1 : var0, !var2.jacket, !var2.trousers);
      }
   }

   private static void layers(PlayerModel<?> var0, boolean var1, boolean var2) {
      if (var0 != null) {
         var0.jacket.visible = var0.leftSleeve.visible = var0.rightSleeve.visible = var1;
         var0.leftPants.visible = var0.rightPants.visible = var2;
      }
   }

   public static void end(
      PlayerModel<?> var0,
      PlayerModel<?> var1,
      PoseStack var2,
      MultiBufferSource var3,
      int var4,
      RagdollTransform var5,
      RagdollTransform var6,
      RagdollTransform var7,
      RagdollTransform var8,
      RagdollTransform var9,
      RagdollTransform var10,
      float var11
   ) {
      RagdollWear.Body var12 = now;
      if (var12 != null) {
         Pose var13 = var2.last();

         try {
            if (var5 != null) {
               draw(var12, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11);
            }
         } catch (Throwable var19) {
            ClientFaults.caught("ragdoll.wear", var19);

            for (int var15 = 0; var15 < 64 && var2.last() != var13 && !var2.clear(); var15++) {
               var2.popPose();
            }
         } finally {
            KitArmorRenderer.lying(0);
            layers(var12.slim ? var1 : var0, true, true);
         }
      }
   }

   private static void draw(
      RagdollWear.Body var0,
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      RagdollTransform var4,
      RagdollTransform var5,
      RagdollTransform var6,
      RagdollTransform var7,
      RagdollTransform var8,
      RagdollTransform var9,
      float var10
   ) {
      boolean var11 = FLPVShaderPack.shadows();
      if (!var11) {
         float var12 = distance(var1, var4) / GunPoses.zoom();
         if (var0.seen < 0.0F || Math.abs(var12 - var0.seen) > 1.5F) {
            var0.seen = var12;
         }
      } else if (var0.seen < 0.0F) {
         return;
      }

      float var15 = var11 ? var0.seen * 2.5F : var0.seen;
      LivingEntity var13 = GeckoLibArmorHelper.getProxyEntity();
      PlayerModel var14 = model(var0.slim);
      root(var4);
      lay(var14.head, var5, 0.0F, 4.0F);
      lay(var14.body, var4, 0.0F, -6.0F);
      lay(var14.leftArm, var6, -1.0F, -4.0F);
      lay(var14.rightArm, var7, 1.0F, -4.0F);
      lay(var14.leftLeg, var8, 0.0F, -6.0F);
      lay(var14.rightLeg, var9, 0.0F, -6.0F);
      var1.pushPose();
      var1.translate(var4.position.x, var4.position.y + var10, var4.position.z);
      var1.mulPose(ROOT);
      var1.translate(0.0F, -0.375F, 0.0F);
      if (var13 != null) {
         var0.drawn = var0.kit.draw(var1, var2, var3, var13, var14, var15, var5 == null);
      }

      if (!var11) {
         var0.head = var5 != null;
         var0.extras = var0.look != null && !(var15 > 64.0F)
            ? LookLayer.onBody(var1, var2, var3, var0.look, var5 == null ? null : var14.head, var14.body, var0.helmet, var0.face)
            : 0;
         if (var15 < 64.0F) {
            FLPVPatchLayer.onBody(var1, var2, var3, var14, var0.chest, var0.slim);
         }

         if (var15 < 48.0F) {
            DrawnPatchLayer.put(var1, var2, var3, null, var0.owner, var14, var0.chest, var0.slim);
         }

         SideBand.onBody(var1, var2, var3, var14, var0.band, var0.chest, var0.slim, var15, var7 != null, var6 != null);
         if (var0.cuffed && var15 < 64.0F) {
            if (ring == null) {
               ring = FLPVCuffsLayer.ring();
            }

            if (var7 != null) {
               FLPVCuffsLayer.onArm(var1, var2, var3, ring, var14.rightArm, true, var0.slim);
            }

            if (var6 != null) {
               FLPVCuffsLayer.onArm(var1, var2, var3, ring, var14.leftArm, false, var0.slim);
            }
         }
      }

      var1.popPose();
   }

   private static float distance(PoseStack var0, RagdollTransform var1) {
      Matrix4f var2 = var0.last().pose();
      float var3 = var1.position.x;
      float var4 = var1.position.y;
      float var5 = var1.position.z;
      float var6 = var2.m00() * var3 + var2.m10() * var4 + var2.m20() * var5 + var2.m30();
      float var7 = var2.m01() * var3 + var2.m11() * var4 + var2.m21() * var5 + var2.m31();
      float var8 = var2.m02() * var3 + var2.m12() * var4 + var2.m22() * var5 + var2.m32();
      return (float)Math.sqrt(var6 * var6 + var7 * var7 + var8 * var8);
   }

   private static void root(RagdollTransform var0) {
      ROOT.set(var0.rotation.x, var0.rotation.y, var0.rotation.z, var0.rotation.w).rotateZ((float) Math.PI);
      ROOT.conjugate(BACK);
      ROOT.transform(ORIGIN.set(0.0F, -0.375F, 0.0F)).add(var0.position.x, var0.position.y, var0.position.z);
   }

   private static void lay(ModelPart var0, RagdollTransform var1, float var2, float var3) {
      if (var1 == null) {
         var0.setPos(0.0F, 0.0F, 0.0F);
         var0.setRotation(0.0F, 0.0F, 0.0F);
      } else {
         PART.set(var1.rotation.x, var1.rotation.y, var1.rotation.z, var1.rotation.w).rotateZ((float) Math.PI);
         PART.transform(PIVOT.set(var2 / 16.0F, var3 / 16.0F, 0.0F)).add(var1.position.x, var1.position.y, var1.position.z).sub(ORIGIN);
         BACK.transform(PIVOT);
         var0.setPos(PIVOT.x * 16.0F, PIVOT.y * 16.0F, PIVOT.z * 16.0F);
         BACK.mul(PART, TURN).getEulerAnglesZYX(ANGLES);
         var0.setRotation(ANGLES.x, ANGLES.y, ANGLES.z);
      }
   }

   public static RagdollTransform arm(RagdollTransform var0, RagdollTransform var1, boolean var2) {
      RagdollWear.Body var3 = now;
      if (var3 != null && var3.cuffed && var0 != null && var1 != null) {
         root(var1);
         float var4 = ROOT.transform(PIVOT.set(0.0F, 0.0F, -1.0F)).y;
         if (var3.faceUp ? var4 < -0.25F : var4 > 0.25F) {
            var3.faceUp = !var3.faceUp;
         }

         ROOT.mul(TURN.rotationZYX(var2 ? -0.5F : 0.5F, 0.0F, var3.faceUp ? (var2 ? -0.62F : -0.74F) : (var2 ? 0.42F : 0.52F)), PART);
         Vector3f var5 = ROOT.transform(new Vector3f((var2 ? -5.0F : 5.0F) / 16.0F, (var3.slim ? 2.5F : 2.0F) / 16.0F, 0.0F)).add(ORIGIN);
         var5.sub(PART.transform(PIVOT.set((var2 ? 1.0F : -1.0F) / 16.0F, -0.25F, 0.0F)));
         PART.rotateZ((float) -Math.PI);
         return new RagdollTransform(var0.partId, new javax.vecmath.Vector3f(var5.x, var5.y, var5.z), new Quat4f(PART.x, PART.y, PART.z, PART.w));
      } else {
         return var0;
      }
   }

   private static PlayerModel<AbstractClientPlayer> model(boolean var0) {
      PlayerModel var1 = var0 ? thin : wide;
      if (var1 == null) {
         var1 = new PlayerModel(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, var0), 64, 64).bakeRoot(), var0);
         var1.young = false;
         if (var0) {
            thin = var1;
         } else {
            wide = var1;
         }
      }

      return var1;
   }

   public static int[] told(Object var0) {
      RagdollWear.Body var1 = BODIES.get(var0);
      return var1 == null ? null : new int[]{var1.drawn, var1.kit.size(), var1.extras, var1.head ? 1 : 0};
   }

   public static ResourceLocation toldSkin(Object var0) {
      RagdollWear.Body var1 = BODIES.get(var0);
      return var1 == null ? null : var1.skin;
   }

   private static final class Body {
      UUID owner;
      long next;
      ResourceLocation skin;
      boolean slim;
      boolean jacket;
      boolean trousers;
      LookData look;
      ItemStack helmet = ItemStack.EMPTY;
      ItemStack chest = ItemStack.EMPTY;
      ItemStack face = ItemStack.EMPTY;
      float seen = -1.0F;
      int drawn;
      int extras;
      int band;
      boolean head;
      boolean cuffed;
      boolean asked;
      boolean faceUp;
      final KitAttachmentLayer.OnBody kit = new KitAttachmentLayer.OnBody();
   }
}
