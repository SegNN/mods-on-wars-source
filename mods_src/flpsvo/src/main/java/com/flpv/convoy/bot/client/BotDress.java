package com.flpv.convoy.bot.client;

import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.diag.ClientFaults;
import com.flpv.client.gunpose.GunPoses;
import com.flpv.client.look.SideBand;
import com.flpv.client.render.FLPVPlainModels;
import com.flpv.convoy.bot.BotLook;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.kit.FLPVKit;
import com.flpv.kit.KitAnchor;
import com.flpv.kit.KitCamo;
import com.flpv.kit.KitData;
import com.flpv.kit.KitModelItem;
import com.flpv.kit.KitPiece;
import com.flpv.kit.KitSlot;
import com.flpv.kit.client.KitArmorRenderer;
import com.flpv.kit.client.KitAttachmentLayer;
import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BotDress {
   public static boolean on = !"false".equals(System.getProperty("flpv.botDress"));
   private static final float NEAR = 64.0F;
   private static final float FAR = 110.0F;
   private static final int KEPT = 192;
   private static final Int2ObjectLinkedOpenHashMap<BotDress> DRESSES = new Int2ObjectLinkedOpenHashMap();
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private final ResourceLocation skin;
   private final int side;
   private ItemStack helmet = ItemStack.EMPTY;
   private ItemStack vest = ItemStack.EMPTY;
   private ItemStack pants = ItemStack.EMPTY;
   private ItemStack boots = ItemStack.EMPTY;
   private final Map<String, ItemStack> worn = new HashMap<>();
   private final KitAttachmentLayer.OnBody all = new KitAttachmentLayer.OnBody();
   private final KitAttachmentLayer.OnBody big = new KitAttachmentLayer.OnBody();
   private float seen = -1.0F;
   private float distance;
   private boolean far;
   private int drawn;
   private static BotDress now;
   private static final long EVERY = 35L;
   private static long next;
   private static final int TORSO = BonePart.TORSO.index();
   private static final Vector3f[] AT = new Vector3f[BonePart.values().length];
   private static final Vector3f[] OFF = new Vector3f[AT.length];
   private static final Quaternionf[] ROT = new Quaternionf[AT.length];
   private static final Quaternionf BACK = new Quaternionf();
   private static final Quaternionf TURN = new Quaternionf();
   private static final Vector3f JOINT = new Vector3f();
   private static final Vector3f ANGLES = new Vector3f();
   private static PlayerModel<AbstractClientPlayer> lying;

   private BotDress(BotLook var1, int var2) {
      this.skin = new ResourceLocation("flpv", "textures/entity/" + var1.uniform() + ".png");
      this.side = var1.uniform().startsWith("igil") ? 13116458 : (var1.uniform().startsWith("pendos") ? 2777820 : 0);
      new BotDress.Tailor(var1).dress(this);
      if ((var2 & 1) != 0) {
         this.helmet = ItemStack.EMPTY;
      }

      if ((var2 & 2) != 0) {
         this.vest = ItemStack.EMPTY;
         this.worn.remove(KitSlot.BACKPACK.curio);
         this.worn.remove(KitSlot.BELT.curio);
      }

      if ((var2 & 4) != 0) {
         this.pants = ItemStack.EMPTY;
      }

      if ((var2 & 8) != 0) {
         this.boots = ItemStack.EMPTY;
      }

      this.all.look(this.helmet, this.vest, this.pants, this.worn, false);
      this.all.armor(this.helmet, this.vest, this.pants, this.boots);
      this.big.look(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, Map.of(KitSlot.JACKET.curio, this.worn.get(KitSlot.JACKET.curio)), false);
      this.big.armor(this.helmet, this.vest, ItemStack.EMPTY, ItemStack.EMPTY);
   }

   private static BotDress of(BotLook var0, int var1, boolean var2) {
      int var3 = var0.kind().ordinal() << 28 | var1 << 24 | var0.variant() & 16777215;
      BotDress var4 = (BotDress)DRESSES.getAndMoveToFirst(var3);
      if (var4 == null) {
         long var5 = Util.getMillis();
         if (var2 && var5 < next) {
            return null;
         }

         next = var5 + 35L;
         if (DRESSES.size() >= 192) {
            DRESSES.removeLast();
         }

         DRESSES.putAndMoveToFirst(var3, var4 = new BotDress(var0, var1));
      }

      return var4;
   }

   private boolean away(float var1) {
      if (this.seen < 0.0F || Math.abs(var1 - this.seen) > 1.5F) {
         this.seen = var1;
      }

      boolean var2 = FLPVShaderPack.shadows();
      this.distance = var2 ? this.seen * 2.5F : this.seen;
      this.far = this.distance > 64.0F || var2 && FLPVShaderPack.thinShadows();
      return this.distance <= 110.0F;
   }

   private void cover(PlayerModel<?> var1) {
      var1.jacket.visible = var1.leftSleeve.visible = var1.rightSleeve.visible = false;
      if (!this.helmet.isEmpty()) {
         var1.hat.visible = false;
      }

      if (!this.far && (!this.pants.isEmpty() || !this.boots.isEmpty())) {
         var1.leftPants.visible = var1.rightPants.visible = false;
      }
   }

   private void draw(PoseStack var1, MultiBufferSource var2, int var3, LivingEntity var4, PlayerModel<?> var5) {
      this.drawn = (this.far ? this.big : this.all).draw(var1, var2, var3, var4, var5, this.distance, false);
      if (this.side != 0) {
         SideBand.onBody(var1, var2, var3, var5, FLPVShaderPack.shadows() ? 0 : this.side, this.vest, false, this.distance, true, true);
      } else if (!this.far) {
         VertexConsumer var6 = var2.getBuffer(RenderType.entityCutoutNoCull(this.skin));
         band(var5.leftSleeve, var5.leftArm, var1, var6, var3);
         band(var5.rightSleeve, var5.rightArm, var1, var6, var3);
      }
   }

   private static void band(ModelPart var0, ModelPart var1, PoseStack var2, VertexConsumer var3, int var4) {
      boolean var5 = var0.visible;
      var0.copyFrom(var1);
      var0.xScale = var0.zScale = 1.09F;
      var0.visible = true;
      var0.render(var2, var3, var4, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      var0.xScale = var0.zScale = 1.0F;
      var0.visible = var5;
   }

   public static void begin(ConvoyBotEntity var0, PlayerModel<?> var1, boolean var2) {
      now = null;
      if (on && !var0.isInvisible()) {
         try {
            int var3 = 0;
            if (var2) {
               for (int var4 = 0; var4 < ARMOR.length; var4++) {
                  if (!var0.getItemBySlot(ARMOR[var4]).isEmpty()) {
                     var3 |= 1 << var4;
                  }
               }
            }

            float var7 = GunPoses.distance(var0);
            BotDress var5 = var7 > 118.0F ? null : of(BotLook.of(var0), var3, true);
            if (var5 == null || !var5.away(var7)) {
               return;
            }

            var5.cover(var1);
            now = var5;
         } catch (Throwable var6) {
            ClientFaults.caught("bot.dress", var6);
         }
      }
   }

   public static void end(PlayerModel<?> var0) {
      now = null;
      var0.hat.visible = var0.jacket.visible = var0.leftSleeve.visible = var0.rightSleeve.visible = var0.leftPants.visible = var0.rightPants.visible = true;
   }

   public static BotDress onBody(RagdollEntity var0) {
      if (!on) {
         return null;
      } else {
         try {
            BotLook var1 = BotLook.of(var0.ownerProfile());
            float var2 = GunPoses.distance(var0);
            BotDress var3 = var1 != null && !(var2 > 118.0F) ? of(var1, 0, true) : null;
            return var3 != null && var3.away(var2) ? var3 : null;
         } catch (Throwable var4) {
            ClientFaults.caught("bot.body", var4);
            return null;
         }
      }
   }

   public ResourceLocation skin() {
      return this.skin;
   }

   public boolean bare(BonePart var1) {
      return var1 == BonePart.HEAD
         ? this.helmet.isEmpty()
         : (var1 == BonePart.LEG_LEFT || var1 == BonePart.LEG_RIGHT) && (this.far || this.pants.isEmpty() && this.boots.isEmpty());
   }

   public static void bone(BonePart var0, double var1, double var3, double var5, Quaternionf var7, Vec3 var8) {
      int var9 = var0.index();
      AT[var9].set(var1, var3, var5);
      ROT[var9].set(var7);
      OFF[var9].set(var8.x, var8.y, var8.z);
   }

   public void drawBody(PoseStack var1, MultiBufferSource var2, int var3, LivingEntity var4, float var5) {
      Pose var6 = var1.last();
      KitArmorRenderer.lying(1);

      try {
         if (lying == null) {
            lying = new PlayerModel(FLPVPlainModels.player(false), false);
            lying.young = false;
         }

         ROT[TORSO].conjugate(BACK);
         lay(lying.head, BonePart.HEAD, var5);
         lay(lying.body, BonePart.TORSO, var5);
         lay(lying.leftArm, BonePart.ARM_LEFT, var5);
         lay(lying.rightArm, BonePart.ARM_RIGHT, var5);
         lay(lying.leftLeg, BonePart.LEG_LEFT, var5);
         lay(lying.rightLeg, BonePart.LEG_RIGHT, var5);
         var1.pushPose();
         var1.translate(AT[TORSO].x, AT[TORSO].y, AT[TORSO].z);
         var1.mulPose(ROT[TORSO]);
         var1.translate(OFF[TORSO].x, OFF[TORSO].y, OFF[TORSO].z);
         var1.scale(var5, var5, var5);
         this.draw(var1, var2, var3, var4, lying);
         var1.popPose();
      } catch (Throwable var12) {
         ClientFaults.caught("bot.body", var12);

         for (int var8 = 0; var8 < 64 && var1.last() != var6 && !var1.clear(); var8++) {
            var1.popPose();
         }
      } finally {
         KitArmorRenderer.lying(0);
      }
   }

   private static void lay(ModelPart var0, BonePart var1, float var2) {
      int var3 = var1.index();
      if (var3 == TORSO) {
         var0.setPos(0.0F, 0.0F, 0.0F);
         var0.setRotation(0.0F, 0.0F, 0.0F);
      } else {
         BACK.transform(ROT[var3].transform(JOINT.set(OFF[var3])).add(AT[var3]).sub(AT[TORSO])).sub(OFF[TORSO]).mul(16.0F / var2);
         var0.setPos(JOINT.x, JOINT.y, JOINT.z);
         BACK.mul(ROT[var3], TURN).getEulerAnglesZYX(ANGLES);
         var0.setRotation(ANGLES.x, ANGLES.y, ANGLES.z);
      }
   }

   public static int[] told(BotLook var0) {
      BotDress var1 = (BotDress)DRESSES.get(var0.kind().ordinal() << 28 | var0.variant() & 16777215);
      return var1 == null ? null : new int[]{var1.drawn, var1.all.size(), var1.big.size()};
   }

   public static String list(BotLook var0) {
      BotDress var1 = of(var0, 0, false);
      StringBuilder var2 = new StringBuilder();

      for (ItemStack var6 : new ItemStack[]{var1.helmet, var1.vest, var1.worn.get(KitSlot.JACKET.curio), var1.pants, var1.boots}) {
         say(var2, var6);
      }

      var1.worn.forEach((var1x, var2x) -> {
         if (!var1x.equals(KitSlot.JACKET.curio)) {
            say(var2, var2x);
         }
      });
      return var2.append("+ ").append(KitData.attachments(var1.vest).size()).append(" on the vest").toString();
   }

   private static void say(StringBuilder var0, ItemStack var1) {
      if (var1.isEmpty()) {
         var0.append("- ");
      } else {
         KitCamo var2 = KitData.camo(var1);
         var0.append(ForgeRegistries.ITEMS.getKey(var1.getItem()).getPath().replace("kit_", ""));
         if (var2 != null) {
            var0.append('/').append(var2.id);
         }

         var0.append(' ');
      }
   }

   static {
      for (int var0 = 0; var0 < AT.length; var0++) {
         AT[var0] = new Vector3f();
         OFF[var0] = new Vector3f();
         ROT[var0] = new Quaternionf();
      }
   }

   public static final class DressLayer extends RenderLayer<ConvoyBotEntity, ConvoyBotModel> {
      public DressLayer(RenderLayerParent<ConvoyBotEntity, ConvoyBotModel> var1) {
         super(var1);
      }

      public void render(
         PoseStack var1, MultiBufferSource var2, int var3, ConvoyBotEntity var4, float var5, float var6, float var7, float var8, float var9, float var10
      ) {
         if (BotDress.now != null) {
            BotDress.now.draw(var1, var2, var3, var4, this.getParentModel());
         }
      }
   }

   private static final class Tailor {
      private static final KitCamo[] NATO = new KitCamo[]{
         KitCamo.ALPINE,
         KitCamo.ALPINE,
         KitCamo.ALPINE,
         KitCamo.WHITE,
         KitCamo.WHITE,
         KitCamo.SNOW,
         KitCamo.MULTICAM,
         KitCamo.MULTICAM,
         KitCamo.MULTICAM,
         KitCamo.MM14,
         KitCamo.MM14,
         KitCamo.WOODLAND,
         KitCamo.WOODLAND,
         KitCamo.COYOTE,
         KitCamo.RANGER_GREEN,
         KitCamo.BLACK
      };
      private static final KitCamo[] RF = new KitCamo[]{
         KitCamo.WHITE,
         KitCamo.WHITE,
         KitCamo.SNOW,
         KitCamo.SNOW,
         KitCamo.ALPINE,
         KitCamo.EMR,
         KitCamo.EMR,
         KitCamo.EMR,
         KitCamo.EMR,
         KitCamo.MOSS,
         KitCamo.MOSS,
         KitCamo.OLIVE,
         KitCamo.OLIVE,
         KitCamo.COYOTE,
         KitCamo.RANGER_GREEN,
         KitCamo.BLACK
      };
      private static final KitCamo[] ODD = new KitCamo[]{
         KitCamo.BLACK,
         KitCamo.BLACK,
         KitCamo.OLIVE,
         KitCamo.OLIVE,
         KitCamo.COYOTE,
         KitCamo.COYOTE,
         KitCamo.RANGER_GREEN,
         KitCamo.WOODLAND,
         KitCamo.MOSS,
         KitCamo.WHITE,
         KitCamo.MULTICAM,
         KitCamo.EMR
      };
      private final BotLook look;
      private final boolean nato;
      private final boolean raider;
      private KitCamo camo;
      private KitCamo vestCamo;

      Tailor(BotLook var1) {
         this.look = var1;
         this.nato = var1.kind() == BotLook.Kind.NATO;
         this.raider = var1.kind() == BotLook.Kind.RAIDER;
      }

      void dress(BotDress var1) {
         KitCamo[] var2 = this.raider ? ODD : (this.nato ? NATO : RF);
         this.camo = var2[this.look.pick(1, var2.length)];
         this.clothes(var1);
         this.vest(var1);
         boolean var3 = this.helmet(var1);
         this.face(var1, var3);
      }

      private void clothes(BotDress var1) {
         KitCamo var2 = this.camo;
         if (this.raider) {
            wear(
               var1,
               KitSlot.JACKET,
               this.one(
                  2,
                  null,
                  FLPVKit.JACKET_HOODIE,
                  FLPVKit.JACKET_HOODIE,
                  FLPVKit.JACKET_HOODIE,
                  FLPVKit.JACKET_FLEECE,
                  FLPVKit.JACKET_FLEECE,
                  FLPVKit.JACKET_M65,
                  FLPVKit.JACKET_M65,
                  FLPVKit.JACKET_M65,
                  FLPVKit.JACKET_SOFTSHELL,
                  FLPVKit.JACKET_FIELD,
                  FLPVKit.JACKET_ROLLED,
                  FLPVKit.JACKET_TSHIRT
               ),
               this.any(3)
            );
            var2 = this.any(5);
            var1.pants = stack(
               this.one(
                  4,
                  null,
                  FLPVKit.PANTS_JEANS,
                  FLPVKit.PANTS_JEANS,
                  FLPVKit.PANTS_JEANS,
                  FLPVKit.PANTS_TRACKS,
                  FLPVKit.PANTS_TRACKS,
                  FLPVKit.PANTS_CARGO,
                  FLPVKit.PANTS_CARGO,
                  FLPVKit.PANTS_CARGO,
                  FLPVKit.PANTS_GORKA,
                  FLPVKit.PANTS_FIELD
               ),
               var2
            );
            var1.boots = stack(
               this.one(6, null, FLPVKit.BOOTS_TRAIL, FLPVKit.BOOTS_TRAIL, FLPVKit.BOOTS_LOW, FLPVKit.BOOTS_LOW, FLPVKit.BOOTS_COMBAT, FLPVKit.BOOTS_KIRZA),
               this.any(7)
            );
            if (this.look.pick(8, 2) == 0) {
               wear(var1, KitSlot.GLOVES, this.one(9, null, FLPVKit.GLOVES, FLPVKit.GLOVES_THIN, FLPVKit.GLOVES_ASSAULT), this.any(10));
            }
         } else {
            KitCamo var3 = white(this.camo) && this.look.pick(12, 3) == 0 ? KitCamo.WHITE : this.camo;
            if (this.nato) {
               wear(
                  var1,
                  KitSlot.JACKET,
                  this.one(
                     2,
                     var3,
                     FLPVKit.JACKET_UBACS,
                     FLPVKit.JACKET_UBACS,
                     FLPVKit.JACKET_FIELD,
                     FLPVKit.JACKET_SOFTSHELL,
                     FLPVKit.JACKET_M65,
                     FLPVKit.JACKET_ROLLED,
                     FLPVKit.JACKET_SNOW
                  ),
                  var3
               );
               var1.pants = stack(this.one(4, this.camo, FLPVKit.PANTS_G3, FLPVKit.PANTS_ACU, FLPVKit.PANTS_CARGO, FLPVKit.PANTS_SNOW), var2);
            } else {
               boolean var4 = !white(this.camo) && this.look.pick(3, 12) == 0;
               wear(
                  var1,
                  KitSlot.JACKET,
                  var4
                     ? FLPVKit.JACKET_TELNYASHKA
                     : this.one(
                        2,
                        var3,
                        FLPVKit.JACKET_GORKA,
                        FLPVKit.JACKET_GORKA,
                        FLPVKit.JACKET_VKPO,
                        FLPVKit.JACKET_FIELD,
                        FLPVKit.JACKET_SOFTSHELL,
                        FLPVKit.JACKET_SNOW
                     ),
                  var3
               );
               var1.pants = stack(
                  this.one(4, this.camo, FLPVKit.PANTS_GORKA, FLPVKit.PANTS_FIELD, FLPVKit.PANTS_VKPO, FLPVKit.PANTS_CARGO, FLPVKit.PANTS_SNOW), var2
               );
            }

            boolean var7 = !this.nato && this.look.pick(6, 2) == 0;
            KitCamo var5 = white(this.camo) && this.look.pick(7, 2) == 0
               ? KitCamo.WHITE
               : (
                  this.camo != KitCamo.COYOTE && this.camo != KitCamo.MULTICAM && this.camo != KitCamo.MM14
                     ? (this.look.pick(7, 3) == 0 ? KitCamo.RANGER_GREEN : KitCamo.BLACK)
                     : KitCamo.COYOTE
               );
            var1.boots = stack(
               var7
                  ? FLPVKit.BOOTS_KIRZA
                  : (this.nato ? this.one(6, null, FLPVKit.BOOTS_COMBAT, FLPVKit.BOOTS_COMBAT, FLPVKit.BOOTS_TRAIL) : FLPVKit.BOOTS_COMBAT),
               var5
            );
            if (this.look.pick(8, 6) != 0) {
               wear(
                  var1,
                  KitSlot.GLOVES,
                  this.one(9, null, FLPVKit.GLOVES, FLPVKit.GLOVES_THIN, this.nato ? FLPVKit.GLOVES_ASSAULT : FLPVKit.GLOVES),
                  this.look.pick(10, 2) == 0 ? this.camo : this.plain(this.camo, 11)
               );
            }
         }
      }

      private void vest(BotDress var1) {
         RegistryObject var2 = this.raider
            ? this.one(20, null, FLPVKit.VEST_6B23, FLPVKit.VEST_6B23, FLPVKit.VEST_CARRIER, FLPVKit.VEST_CARRIER, FLPVKit.VEST_JPC, FLPVKit.VEST_KORSAR)
            : (
               this.nato
                  ? this.one(20, null, FLPVKit.VEST_JPC, FLPVKit.VEST_JPC, FLPVKit.VEST_AVS, FLPVKit.VEST_AVS, FLPVKit.VEST_IOTV, FLPVKit.VEST_CARRIER)
                  : this.one(20, null, FLPVKit.VEST_6B45, FLPVKit.VEST_6B45, FLPVKit.VEST_6B23, FLPVKit.VEST_6B23, FLPVKit.VEST_KORSAR, FLPVKit.VEST_CARRIER)
            );
         this.vestCamo = own(var2, this.raider ? this.any(21) : (this.look.pick(21, 3) == 0 ? this.plain(this.camo, 22) : this.camo));
         var1.vest = stack(var2, this.vestCamo);
         KitCamo var3 = this.look.pick(23, 4) == 0 ? this.plain(this.vestCamo, 24) : this.vestCamo;
         if (!this.raider || this.look.pick(25, 4) != 0) {
            hang(
               var1,
               KitAnchor.PLACARD,
               this.one(
                  26,
                  var3,
                  FLPVKit.POUCH_MAG3,
                  FLPVKit.POUCH_MAG2,
                  FLPVKit.POUCH_ADMIN,
                  FLPVKit.POUCH_FLAP3,
                  FLPVKit.POUCH_MAG3_BUNGEE,
                  FLPVKit.POUCH_MAG4,
                  FLPVKit.POUCH_SLICK,
                  FLPVKit.POUCH_MAG3_FLAP
               ),
               var3
            );
         }

         if (this.look.pick(27, 2) == 0) {
            hang(var1, KitAnchor.BELLY, this.one(28, var3, FLPVKit.POUCH_DUMP, FLPVKit.POUCH_DANGLER, FLPVKit.POUCH_DANGLER_BAG), var3);
         }

         if (this.look.pick(29, 2) == 0) {
            hang(var1, KitAnchor.R_FRONT, this.one(30, var3, FLPVKit.POUCH_SIDE, FLPVKit.POUCH_GRENADE, FLPVKit.POUCH_MAG1, FLPVKit.POUCH_TQ), var3);
         }

         if (this.look.pick(31, 2) == 0) {
            hang(var1, KitAnchor.L_FRONT, this.one(32, var3, FLPVKit.POUCH_SIDE, FLPVKit.POUCH_GRENADE, FLPVKit.POUCH_MAG1, FLPVKit.POUCH_IFAK), var3);
         }

         if (this.look.pick(33, 2) == 0) {
            hang(var1, KitAnchor.R_REAR, this.one(34, var3, FLPVKit.POUCH_IFAK, FLPVKit.POUCH_REAR, FLPVKit.POUCH_NVG), var3);
         }

         if (this.look.pick(35, 3) != 0) {
            hang(
               var1,
               KitAnchor.L_REAR,
               this.one(36, var3, FLPVKit.POUCH_RADIO, this.nato ? FLPVKit.RADIO_PRC152 : FLPVKit.RADIO_AZART, FLPVKit.POUCH_REAR),
               var3
            );
         }

         int var4 = this.look.pick(37, 9);
         if (var4 < 4) {
            hang(
               var1,
               var4 < 2 ? KitAnchor.HANG_R : KitAnchor.HANG_L,
               this.one(38, null, FLPVKit.TAPE_ROLL, FLPVKit.GLOVES_HANG, this.nato ? FLPVKit.CHEM_GREEN : FLPVKit.CHEM_RED),
               var3
            );
         }

         if (this.raider) {
            if (this.look.pick(39, 5) == 0) {
               hang(var1, KitAnchor.PATCH_CHEST, FLPVKit.PATCH_IR, null);
            }
         } else if (this.nato) {
            hang(var1, KitAnchor.PATCH_CHEST, this.one(40, null, FLPVKit.PATCH_FLAG_UA, FLPVKit.PATCH_FLAG_UA, FLPVKit.PATCH_FLAG_US, FLPVKit.PATCH_IR), null);
         } else {
            hang(var1, KitAnchor.PATCH_CHEST, this.one(40, null, FLPVKit.PATCH_FLAG_RU, FLPVKit.PATCH_FLAG_RU, FLPVKit.PATCH_FLAG_RU, FLPVKit.PATCH_IR), null);
         }

         if (this.look.pick(41, 3) == 0) {
            wear(
               var1,
               KitSlot.BACKPACK,
               this.raider
                  ? this.one(42, null, FLPVKit.PACK_SIDOR, FLPVKit.PACK_SIDOR, FLPVKit.PACK_RD54, FLPVKit.PACK_6SH118, FLPVKit.PACK_ASSAULT)
                  : (
                     this.nato
                        ? this.one(42, null, FLPVKit.PACK_ASSAULT, FLPVKit.PACK_ASSAULT, FLPVKit.PACK_RUCK)
                        : this.one(42, null, FLPVKit.PACK_RD54, FLPVKit.PACK_RD54, FLPVKit.PACK_6SH118, FLPVKit.PACK_SIDOR)
                  ),
               this.raider ? this.any(43) : this.vestCamo
            );
         } else if (this.look.pick(44, 2) == 0) {
            hang(
               var1,
               KitAnchor.BACK,
               this.one(
                  45,
                  var3,
                  FLPVKit.POUCH_HYDRO,
                  FLPVKit.PANEL_ASSAULT,
                  FLPVKit.PANEL_MED,
                  this.nato ? FLPVKit.PANEL_FLARES : FLPVKit.POUCH_HYDRO,
                  this.nato ? FLPVKit.PANEL_LASER : FLPVKit.PANEL_ASSAULT
               ),
               var3
            );
         }

         if (var2 != FLPVKit.VEST_IOTV && var2 != FLPVKit.VEST_6B45 && this.look.pick(46, 2) == 0) {
            wear(
               var1,
               KitSlot.BELT,
               this.raider
                  ? this.one(47, null, FLPVKit.BELT_LIGHT, FLPVKit.BELT_LIGHT, FLPVKit.BELT_RF)
                  : (
                     this.nato
                        ? this.one(47, null, FLPVKit.BELT_BATTLE, FLPVKit.BELT_BATTLE, FLPVKit.BELT_LIGHT)
                        : this.one(47, null, FLPVKit.BELT_RF, FLPVKit.BELT_RF, FLPVKit.BELT_LIGHT)
                  ),
               this.vestCamo
            );
         }
      }

      private boolean helmet(BotDress var1) {
         RegistryObject var2;
         if (this.raider) {
            if (this.look.pick(60, 16) < 7) {
               return false;
            }

            var2 = this.one(61, null, FLPVKit.HELMET_SSH68, FLPVKit.HELMET_SSH68, FLPVKit.HELMET_6B7, FLPVKit.HELMET_6B7, FLPVKit.HELMET_FAST_BARE);
         } else if (this.nato) {
            var2 = this.one(
               61,
               null,
               FLPVKit.HELMET_FAST,
               FLPVKit.HELMET_MICH,
               FLPVKit.HELMET_MICH,
               FLPVKit.HELMET_AIRFRAME,
               FLPVKit.HELMET_AIRFRAME,
               FLPVKit.HELMET_FAST_COVER
            );
         } else {
            var2 = this.one(
               61,
               null,
               FLPVKit.HELMET_6B47,
               FLPVKit.HELMET_6B47,
               FLPVKit.HELMET_6B47,
               FLPVKit.HELMET_6B7,
               FLPVKit.HELMET_6B7,
               FLPVKit.HELMET_SSH68,
               FLPVKit.HELMET_FAST_COVER
            );
         }

         KitCamo var3 = own(var2, this.raider ? this.any(62) : (this.look.pick(62, 4) == 0 ? this.vestCamo : this.camo));
         var1.helmet = stack(var2, var3);
         boolean var4 = var2 == FLPVKit.HELMET_SSH68;
         boolean var5 = var4 || var2 == FLPVKit.HELMET_6B7;
         boolean var6 = var2 == FLPVKit.HELMET_FAST || var2 == FLPVKit.HELMET_FAST_BARE || var2 == FLPVKit.HELMET_AIRFRAME || var2 == FLPVKit.HELMET_FAST_COVER;
         if (this.raider) {
            if (this.look.pick(63, 4) == 0) {
               put(var1, KitAnchor.BAND, this.one(64, null, FLPVKit.BAND_WHITE, FLPVKit.BAND_YELLOW, FLPVKit.BAND_GREEN), null);
            }
         } else {
            put(var1, KitAnchor.BAND, this.nato ? FLPVKit.BAND_BLUE : FLPVKit.BAND_RED, null);
         }

         if (!var4 && this.look.pick(65, var5 ? 4 : 3) < (var5 ? 1 : 2)) {
            put(
               var1,
               KitAnchor.EARS,
               this.nato
                  ? this.one(66, null, FLPVKit.HEADSET_COMTAC, FLPVKit.HEADSET_COMTAC, FLPVKit.HEADSET_BLACK)
                  : this.one(66, null, FLPVKit.HEADSET_GSSH, FLPVKit.HEADSET_GSSH, FLPVKit.HEADSET_BLACK),
               null
            );
         }

         if (var6 && this.look.pick(67, 3) == 0) {
            put(var1, this.look.pick(68, 2) == 0 ? KitAnchor.RAIL_R : KitAnchor.RAIL_L, this.one(69, null, FLPVKit.LIGHT_RAIL, FLPVKit.LIGHT_RAIL_TAN), null);
         }

         if (!var4 && this.look.pick(70, this.nato ? 3 : 5) == 0) {
            put(var1, KitAnchor.HSTROBE, this.one(71, null, FLPVKit.STROBE_ROUND, FLPVKit.STROBE_BOX), null);
         }

         if (!var5 && this.look.pick(72, this.raider ? 9 : (this.nato ? 3 : 5)) == 0) {
            put(
               var1,
               KitAnchor.NVG,
               this.nato
                  ? this.one(73, null, FLPVKit.NVG_PVS14, FLPVKit.NVG_PVS14, FLPVKit.NVG_PVS14, FLPVKit.NVG_PVS31, FLPVKit.NVG_PVS31, FLPVKit.NVG_GPNVG)
                  : FLPVKit.NVG_PVS14,
               white(var3) ? KitCamo.WHITE : KitCamo.BLACK
            );
            if (this.look.pick(74, 3) != 0) {
               put(var1, KitAnchor.HREAR, this.nato ? this.one(75, null, FLPVKit.CW_BATTERY, FLPVKit.CW_POUCH_US) : FLPVKit.CW_POUCH_RU, null);
            }

            return true;
         } else if (this.look.pick(76, 3) != 0) {
            return false;
         } else {
            put(var1, KitAnchor.HTOP, FLPVKit.GOGGLES_TOP, null);
            return true;
         }
      }

      private void face(BotDress var1, boolean var2) {
         KitCamo var3 = this.raider
            ? new KitCamo[]{KitCamo.BLACK, KitCamo.BLACK, KitCamo.OLIVE, KitCamo.COYOTE, KitCamo.WHITE}[this.look.pick(80, 5)]
            : new KitCamo[]{KitCamo.BLACK, this.camo, this.camo, KitCamo.OLIVE, KitCamo.COYOTE}[this.look.pick(80, 5)];
         int var4 = this.look.pick(81, 9);
         Object var5 = null;
         if (this.raider && var1.helmet.isEmpty()) {
            var5 = var4 < 6 ? FLPVKit.BALACLAVA : FLPVKit.SHEMAGH;
         } else if (this.raider) {
            var5 = var4 < 3 ? FLPVKit.BALACLAVA : (var4 == 3 ? FLPVKit.SHEMAGH : (var4 == 4 ? FLPVKit.GAITER_SKULL : (var4 == 5 ? FLPVKit.GAITER_KNIT : null)));
         } else if (this.nato) {
            var5 = var4 < 2 ? FLPVKit.BALACLAVA : (var4 < 4 ? FLPVKit.GAITER : (var4 == 4 ? FLPVKit.SHEMAGH : (var4 == 5 ? FLPVKit.GAITER_KNIT : null)));
         } else {
            var5 = var4 < 3 ? FLPVKit.BALACLAVA : (var4 == 3 ? FLPVKit.GAITER : (var4 == 4 ? FLPVKit.GAITER_KNIT : null));
         }

         if (var5 != null) {
            wear(var1, KitSlot.FACE, (RegistryObject<? extends Item>)var5, var3);
         }

         if (!var2 && this.look.pick(82, this.nato ? 5 : 3) <= (this.nato ? 2 : 0)) {
            wear(
               var1,
               KitSlot.EYES,
               this.nato
                  ? this.one(83, null, FLPVKit.GLASSES, FLPVKit.GLASSES_CLEAR, FLPVKit.GLASSES_AMBER, FLPVKit.GLASSES_SPORT, FLPVKit.GOGGLES)
                  : (
                     this.raider
                        ? this.one(83, null, FLPVKit.GLASSES_SPORT, FLPVKit.GLASSES_MIRROR, FLPVKit.GLASSES_AMBER, FLPVKit.GLASSES)
                        : this.one(83, null, FLPVKit.GLASSES, FLPVKit.GLASSES_CLEAR, FLPVKit.GOGGLES)
                  ),
               null
            );
         }
      }

      private KitCamo any(int var1) {
         return ODD[this.look.pick(var1, ODD.length)];
      }

      private static boolean white(KitCamo var0) {
         return var0 == KitCamo.WHITE || var0 == KitCamo.SNOW || var0 == KitCamo.ALPINE;
      }

      private KitCamo plain(KitCamo var1, int var2) {
         KitCamo[] var3 = kin(var1);
         return var3[this.look.pick(var2, Math.min(3, var3.length))];
      }

      private static KitCamo[] kin(KitCamo var0) {
         return switch (var0) {
            case WHITE, SNOW, ALPINE -> new KitCamo[]{KitCamo.RANGER_GREEN, KitCamo.COYOTE, KitCamo.BLACK, KitCamo.OLIVE, KitCamo.WHITE};
            case MULTICAM -> new KitCamo[]{KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.BLACK, KitCamo.OLIVE};
            case MM14 -> new KitCamo[]{KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.OLIVE, KitCamo.BLACK};
            case WOODLAND, EMR -> new KitCamo[]{KitCamo.OLIVE, KitCamo.RANGER_GREEN, KitCamo.BLACK, KitCamo.MOSS};
            case MOSS -> new KitCamo[]{KitCamo.OLIVE, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.BLACK};
            case OLIVE -> new KitCamo[]{KitCamo.MOSS, KitCamo.RANGER_GREEN, KitCamo.COYOTE, KitCamo.BLACK};
            case COYOTE -> new KitCamo[]{KitCamo.MULTICAM, KitCamo.OLIVE, KitCamo.RANGER_GREEN, KitCamo.BLACK};
            case RANGER_GREEN -> new KitCamo[]{KitCamo.OLIVE, KitCamo.BLACK, KitCamo.COYOTE};
            case BLACK -> new KitCamo[]{KitCamo.RANGER_GREEN, KitCamo.COYOTE, KitCamo.OLIVE};
         };
      }

      private static KitCamo own(RegistryObject<? extends Item> var0, KitCamo var1) {
         KitPiece var2 = ((KitModelItem)var0.get()).piece();
         if (var1 != null && !var2.camos().isEmpty() && !var2.camos().contains(var1)) {
            if (white(var1)) {
               for (KitCamo var6 : new KitCamo[]{KitCamo.WHITE, KitCamo.SNOW, KitCamo.ALPINE}) {
                  if (var2.camos().contains(var6)) {
                     return var6;
                  }
               }
            }

            for (KitCamo var10 : kin(var1)) {
               if (var2.camos().contains(var10)) {
                  return var10;
               }
            }

            return var2.defaultCamo();
         } else {
            return var1;
         }
      }

      @SafeVarargs
      private RegistryObject<? extends Item> one(int var1, KitCamo var2, RegistryObject<? extends Item>... var3) {
         if (var2 == null) {
            return var3[this.look.pick(var1, var3.length)];
         } else {
            int var4 = 0;

            for (RegistryObject var8 : var3) {
               if (has(var8, var2)) {
                  var4++;
               }
            }

            if (var4 == 0) {
               return var3[this.look.pick(var1, var3.length)];
            } else {
               int var10 = this.look.pick(var1, var4);

               for (RegistryObject var9 : var3) {
                  if (has(var9, var2) && var10-- == 0) {
                     return var9;
                  }
               }

               return var3[0];
            }
         }
      }

      private static boolean has(RegistryObject<? extends Item> var0, KitCamo var1) {
         KitPiece var2 = ((KitModelItem)var0.get()).piece();
         return var2.camos().isEmpty() ? var1 == KitCamo.WHITE || var1 == KitCamo.SNOW : var2.camos().contains(var1);
      }

      private static ItemStack stack(RegistryObject<? extends Item> var0, KitCamo var1) {
         ItemStack var2 = new ItemStack((ItemLike)var0.get());
         if (var1 != null && !((KitModelItem)var0.get()).piece().camos().isEmpty()) {
            KitData.setCamo(var2, own(var0, var1));
         }

         return var2;
      }

      private static void wear(BotDress var0, KitSlot var1, RegistryObject<? extends Item> var2, KitCamo var3) {
         var0.worn.put(var1.curio, stack(var2, var3));
      }

      private static void hang(BotDress var0, KitAnchor var1, RegistryObject<? extends Item> var2, KitCamo var3) {
         KitData.setAttachment(var0.vest, var1, new KitData.Part((Item)var2.get(), colour(var2, var3)));
      }

      private static void put(BotDress var0, KitAnchor var1, RegistryObject<? extends Item> var2, KitCamo var3) {
         KitData.setHelmetPart(var0.helmet, var1, new KitData.Part((Item)var2.get(), colour(var2, var3)));
      }

      private static KitCamo colour(RegistryObject<? extends Item> var0, KitCamo var1) {
         return ((KitModelItem)var0.get()).piece().camos().isEmpty() ? null : own(var0, var1);
      }
   }
}
