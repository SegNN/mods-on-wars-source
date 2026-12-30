package com.flpv.weed.client;

import com.flpv.client.hud.BattleHud;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.face.SmokeKind;
import com.flpv.item.FLPVItems;
import com.flpv.weed.WeedGeoItem;
import com.flpv.weed.WeedSeedItem;
import com.flpv.weed.WeedTableBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WeedTableGame extends WeedPotGame {
   private static final int BAG = 0;
   private static final int FULL = 1;
   private static final int BUD = 2;
   private static final int BLACK = 3;
   private static final int ORANGE = 4;
   private static final int PRUNER = 5;
   private static final int PAPER = 6;
   private static final int LEAF = 7;
   private static final int BLANK = 8;
   private static final int BOTTLE = 9;
   private static final int PILES = 10;
   private static final int STASH = 10;
   private static final int MADE = 11;
   private static final float[][] PLACE = new float[][]{
      {-0.24F, 0.2F},
      {-0.24F, -0.02F},
      {0.24F, 0.2F},
      {0.24F, -0.02F},
      {0.24F, -0.24F},
      {0.0F, 0.24F},
      {-0.24F, -0.24F},
      {-0.08F, 0.235F},
      {0.0F, -0.27F},
      {0.09F, 0.235F}
   };
   private static final float WORK_R = 0.0F;
   private static final float WORK_F = -0.06F;
   private static final float TAKE = 0.1F;
   private static final float WORK_REACH = 0.13F;
   private static final float TOP = 0.978125F;
   private static final int ROLL_USES = 35;
   private static final int CRUSH_CLICKS = 3;
   private static final int ROLL_STROKES = 6;
   private static final float ROLL_REACH = 0.06F;
   private static final int HOVER = 16777215;
   private static final int HINT = 16762940;
   private static final int GOOD = 8191868;
   private static final int MARK = 16777215;
   private static final int DONE = 16762940;
   private static final int BAD = 16734794;
   private static final int TAPE_BLACK = -14935788;
   private static final int TAPE_ORANGE = -1542626;
   private static final float PATH_R = 0.1F;
   private static final float ROLL_SCALE = 0.3F;
   private static final float ROLL_R = 0.075F;
   private static final float ROLL_H = 0.056250002F;
   private static final float ROLL_LEAN = 20.0F;
   private static final float[] BLACK_BANDS = new float[]{-0.066F, -0.022F, 0.022F, 0.066F};
   private static final float BLACK_HALF = 0.082F;
   private static final float BLACK_W = 0.018F;
   private static final float[] ORANGE_BANDS = new float[]{-0.035F, 0.03F};
   private static final float ORANGE_HALF = 0.05F;
   private static final float ORANGE_W = 0.028F;
   private static final long FLY_MS = 450L;
   private int stage;
   private final int[] counts = new int[10];
   private boolean budOnCloth;
   private boolean paperOnCloth;
   private boolean budOnPaper;
   private boolean leafOnPaper;
   private boolean bottleOnCloth;
   private boolean blankOnCloth;
   private int leaves;
   private static int pipe;
   private boolean stroking;
   private ItemStack made = ItemStack.EMPTY;
   private int crush;
   private int held = -1;
   private int hovered = -1;
   private int winding = -1;
   private double wound;
   private double lastAngle;
   private int strokes;
   private int rollDir;
   private double rollFrom;
   private Vec3 point;
   private double pr;
   private double pf;
   private Vec3 hand;
   private int flyKind = -1;
   private long flyAt;

   private WeedTableGame(BlockPos var1) {
      super("Стол", var1);
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 14) {
         start(new WeedTableGame(var1.readBlockPos()));
      } else {
         byte var2 = var1.readByte();
         int[] var3 = new int[10];

         for (int var4 = 0; var4 < 10 && var1.isReadable(); var4++) {
            var3[var4] = var1.readVarInt();
         }

         if (active instanceof WeedTableGame var6) {
            if (var6.stage != var2) {
               var6.winding = -1;
            }

            if (var6.stage == 1 && var2 == 0) {
               var6.fly(1);
            }

            if (var6.stage == 3 && var2 == 0) {
               var6.fly(10);
            }

            var6.stage = var2;
            System.arraycopy(var3, 0, var6.counts, 0, 10);
            if (var2 != 0 || var3[2] <= 0) {
               var6.budOnCloth = var6.budOnPaper = false;
            }

            if (var2 != 0 || var3[6] <= 0) {
               var6.paperOnCloth = var6.budOnPaper = false;
            }

            if (var2 != 0 || var3[6] <= 0 || var3[7] <= 0) {
               var6.leafOnPaper = false;
            }

            if (var2 != 0 || var3[7] < var6.leaves) {
               var6.leaves = 0;
            }

            if (var2 != 0 || var3[9] <= 0) {
               var6.bottleOnCloth = false;
            }

            if (var2 != 0 || var3[8] <= 0) {
               var6.blankOnCloth = false;
            }

            if (!var6.rolling()) {
               var6.strokes = 0;
            }

            if (var6.held >= 0 && var6.shown(var6.held) < 0) {
               var6.held = -1;
            }
         }
      }
   }

   @Override
   protected boolean ready(LocalPlayer var1) {
      return true;
   }

   @Override
   protected boolean inPlace(Minecraft var1) {
      return var1.level.getBlockState(this.pos).getBlock() instanceof WeedTableBlock && var1.player.distanceToSqr(this.pos.getCenter()) <= 36.0;
   }

   @Override
   protected void sendCancel() {
      AppsClient.send("weed", 24, var0 -> {});
   }

   @Override
   protected void sendDone() {
      this.sendCancel();
   }

   @Override
   protected Vec3 target() {
      return new Vec3(this.pos.getX() + 0.5, this.pos.getY() + 0.978125F, this.pos.getZ() + 0.5);
   }

   @Override
   protected double viewHalf() {
      return 0.55;
   }

   private static Item item(int var0) {
      return switch (var0) {
         case 0 -> (Item)FLPVItems.WEED_ZIPBAG.get();
         case 1 -> (Item)FLPVItems.WEED_ZIPBAG_FULL.get();
         case 2 -> (Item)FLPVItems.WEED_BUD.get();
         case 3 -> (Item)FLPVItems.WEED_TAPE_BLACK.get();
         case 4 -> (Item)FLPVItems.WEED_TAPE_ORANGE.get();
         default -> (Item)FLPVItems.WEED_PRUNER.get();
         case 6 -> Items.PAPER;
         case 7 -> (Item)FLPVItems.TOBACCO_LEAF.get();
         case 8 -> (Item)FLPVItems.PIPE_BLANK.get();
         case 9 -> Items.GLASS_BOTTLE;
      };
   }

   private int shown(int var1) {
      int var2 = switch (var1) {
         case 3, 4 -> (this.counts[var1] + 35 - 1) / 35;
         case 5 -> 0;
         default -> this.counts[var1];
      };
      if (var1 == 0 && this.stage == 1) {
         var2--;
      }

      if (var1 == 2 && (this.budOnCloth || this.budOnPaper)) {
         var2--;
      }

      if (var1 == 6 && this.paperOnCloth) {
         var2--;
      }

      if (var1 == 7) {
         var2 -= this.leaves + (this.leafOnPaper ? 1 : 0);
      }

      if (var1 == 8 && this.blankOnCloth || var1 == 9 && this.bottleOnCloth) {
         var2--;
      }

      if (var1 == this.held) {
         var2--;
      }

      if (var1 == 1 && this.flying(1)) {
         var2--;
      }

      return var2;
   }

   private void fly(int var1) {
      this.flyKind = var1;
      this.flyAt = System.currentTimeMillis();
   }

   private boolean flying(int var1) {
      return this.flyKind == var1 && System.currentTimeMillis() - this.flyAt < 450L;
   }

   private int nextPile() {
      if (this.held < 0 && this.winding < 0) {
         return switch (this.stage) {
            case 1 -> 2;
            case 2 -> 3;
            case 3 -> 4;
            default -> this.paperOnCloth && !this.budOnPaper && !this.leafOnPaper
               ? (this.shown(2) > 0 ? 2 : 7)
               : (this.bottleOnCloth && this.leaves < 3 ? 7 : -1);
         };
      } else {
         return -1;
      }
   }

   private boolean rolling() {
      return this.budOnPaper || this.leafOnPaper || this.blankOnCloth || this.leaves >= 3 && !this.bottleOnCloth;
   }

   private boolean pressing() {
      return this.budOnCloth || this.leaves > 0 && (this.bottleOnCloth ? this.leaves >= 3 : this.leaves < 3);
   }

   private boolean littered() {
      return this.budOnCloth || this.paperOnCloth || this.leaves > 0 || this.bottleOnCloth || this.blankOnCloth;
   }

   private void tidy() {
      this.budOnCloth = this.paperOnCloth = this.budOnPaper = this.leafOnPaper = this.bottleOnCloth = this.blankOnCloth = this.stroking = false;
      this.leaves = this.crush = this.strokes = 0;
   }

   private boolean fits(int var1) {
      boolean var2 = this.stage == 0 && !this.littered();

      return switch (var1) {
         case 0, 1, 6, 8 -> var2;
         case 2 -> this.stage == 1 || var2 || this.stage == 0 && this.paperOnCloth && !this.budOnPaper && !this.leafOnPaper;
         case 3 -> this.stage == 2;
         case 4 -> this.stage == 3;
         default -> false;
         case 7 -> this.stage == 0 && !this.budOnCloth && !this.blankOnCloth && (this.paperOnCloth ? !this.budOnPaper && !this.leafOnPaper : this.leaves < 3);
         case 9 -> this.stage == 0 && !this.budOnCloth && !this.paperOnCloth && !this.blankOnCloth && !this.bottleOnCloth;
      };
   }

   private Vec3 at(LocalPlayer var1, double var2, double var4, double var6) {
      Vec3[] var8 = basis(var1);
      return new Vec3(this.pos.getX() + 0.5, this.pos.getY() + 0.978125F + var6, this.pos.getZ() + 0.5)
         .add(var8[0].scale(var2))
         .add(var8[1].scale(var4));
   }

   @Override
   protected void step(LocalPlayer var1, float var2) {
      Camera var3 = Minecraft.getInstance().gameRenderer.getMainCamera();
      Vector3f var4 = var3.getLookVector();
      Vector3f var5 = var3.getUpVector();
      Vector3f var6 = var3.getLeftVector();
      double var7 = this.mouseX / Math.max(1, this.width) * 2.0 - 1.0;
      double var9 = 1.0 - this.mouseY / Math.max(1, this.height) * 2.0;
      double var11 = Math.tan(Math.toRadians(fov) / 2.0);
      double var13 = (double)Math.max(1, this.width) / Math.max(1, this.height);
      Vec3 var15 = new Vec3(var4.x(), var4.y(), var4.z())
         .add(new Vec3(var6.x(), var6.y(), var6.z()).scale(-var7 * var11 * var13))
         .add(new Vec3(var5.x(), var5.y(), var5.z()).scale(var9 * var11))
         .normalize();
      Vec3 var16 = var3.getPosition();
      double var17 = var15.y < -0.001 ? (this.pos.getY() + 0.978125F - var16.y) / var15.y : 1.0;
      Vec3[] var19 = basis(var1);
      Vec3 var20 = new Vec3(this.pos.getX() + 0.5, this.pos.getY() + 0.978125F, this.pos.getZ() + 0.5);
      Vec3 var21 = var16.add(var15.scale(var17)).subtract(var20);
      this.pr = Mth.clamp(var21.dot(var19[0]), -0.45, 0.45);
      this.pf = Mth.clamp(var21.dot(var19[1]), -0.45, 0.45);
      this.point = this.at(var1, this.pr, this.pf, 0.0);
      Vec3 var22 = this.point.add(0.0, 0.08, 0.0);
      if (this.intro() < 1.0F) {
         var22 = var1.getEyePosition().add(var19[0].scale(0.3)).add(var19[1].scale(0.4)).add(0.0, -0.5, 0.0).lerp(var22, this.intro());
      }

      this.hand = this.hand == null ? var22 : this.hand.lerp(var22, Math.min(1.0F, var2 * 16.0F));
      this.hovered = -1;
      if (this.held < 0 && this.winding < 0 && !this.budOnPaper && !this.leafOnPaper && !this.stroking) {
         double var23 = 0.1F;

         for (int var25 = 0; var25 < 10; var25++) {
            double var26 = Mth.length(this.pr - PLACE[var25][0], this.pf - PLACE[var25][1]);
            if (this.shown(var25) > 0 && var26 <= var23) {
               this.hovered = var25;
               var23 = var26;
            }
         }
      }

      if (this.holding && this.winding >= 0) {
         this.wind();
      }

      if (this.holding && this.stroking && this.rolling()) {
         this.roll();
      }
   }

   private boolean onWork() {
      return Mth.length(this.pr - 0.0, this.pf - -0.06F) <= 0.13F;
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      super.mouseClicked(var1, var3, var5);
      if (var5 == 1 && this.intro() >= 1.0F && this.winding < 0) {
         if (this.held >= 0 || this.littered()) {
            this.sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.3F, 1.1F);
         }

         if (this.held >= 0) {
            this.held = -1;
         } else {
            this.tidy();
         }

         return true;
      } else if (var5 != 0 || this.intro() < 1.0F) {
         return true;
      } else if (this.winding >= 0) {
         this.lastAngle = Math.atan2(this.pf - -0.06F, this.pr - 0.0);
         return true;
      } else if (this.held < 0 && this.hovered < 0 && this.rolling()) {
         this.rollFrom = this.pr;
         this.rollDir = 0;
         this.stroking = true;
         return true;
      } else if (this.held >= 0) {
         int var6 = this.held;
         this.held = -1;
         if (!this.onWork()) {
            this.sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.3F, 1.1F);
            return true;
         } else {
            this.put(var6);
            return true;
         }
      } else if (this.hovered < 0 && this.pressing() && this.onWork()) {
         this.press();
         return true;
      } else {
         if (this.hovered >= 0) {
            this.held = this.hovered;
            this.sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.4F, 1.4F);
         }

         return true;
      }
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      if (var5 == 0) {
         this.stroking = false;
      }

      return super.mouseReleased(var1, var3, var5);
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (this.blankOnCloth && this.strokes <= 0 && var5 != 0.0) {
         pipe = Math.floorMod(pipe + (var5 > 0.0 ? -1 : 1), SmokeKind.PIPES.size());
         this.sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.25F, 1.7F);
         return true;
      } else {
         return true;
      }
   }

   private void press() {
      this.crush++;
      this.sound(this.bottleOnCloth ? SoundEvents.HONEY_BLOCK_STEP : SoundEvents.AZALEA_LEAVES_BREAK, 0.5F, 1.4F + this.crush * 0.1F);
      if (this.crush >= 3) {
         this.crush = 0;
         if (this.budOnCloth) {
            this.budOnCloth = false;
            AppsClient.send("weed", 23, var0 -> {});
            this.done((Item)FLPVItems.WEED_SEED.get());
         } else if (this.bottleOnCloth) {
            this.make(3, (Item)FLPVItems.NICOTINE.get());
         } else {
            this.make(0, (Item)FLPVItems.TOBACCO_SEED.get());
         }
      }
   }

   private void make(int var1, Item var2) {
      AppsClient.send("weed", 26, var1x -> var1x.writeVarInt(var1));
      this.tidy();
      this.done(var2);
   }

   private void done(Item var1) {
      this.made = new ItemStack(var1);
      this.fly(11);
   }

   private static Item smoke(SmokeKind var0) {
      return (Item)FLPVItems.SMOKES.get(var0.ordinal() - SmokeKind.CIGAR.ordinal()).get();
   }

   private void put(int var1) {
      this.sound(SoundEvents.BUNDLE_DROP_CONTENTS, 0.5F, 1.4F);
      if (this.fits(var1)) {
         this.crush = this.strokes = 0;
         switch (var1) {
            case 0:
            case 1:
               if (this.stage == 0) {
                  AppsClient.send("weed", 20, var1x -> var1x.writeBoolean(var1 == 1));
               }
               break;
            case 2:
               if (this.stage == 1) {
                  AppsClient.send("weed", 21, var0 -> {});
               } else if (this.paperOnCloth) {
                  this.budOnPaper = true;
               } else {
                  this.budOnCloth = true;
               }
               break;
            case 3:
               if (this.stage == 2) {
                  this.startWinding(0);
               }
               break;
            case 4:
               if (this.stage == 3) {
                  this.startWinding(1);
               }
            case 5:
            default:
               break;
            case 6:
               this.paperOnCloth = true;
               break;
            case 7:
               if (this.paperOnCloth) {
                  this.leafOnPaper = true;
               } else {
                  this.leaves++;
               }
               break;
            case 8:
               this.blankOnCloth = true;
               break;
            case 9:
               this.bottleOnCloth = true;
         }
      }
   }

   private void startWinding(int var1) {
      this.winding = var1;
      this.wound = 0.0;
      this.lastAngle = Math.atan2(this.pf - -0.06F, this.pr - 0.0);
   }

   private void wind() {
      double var1 = Math.atan2(this.pf - -0.06F, this.pr - 0.0);
      double var3 = var1 - this.lastAngle;
      if (var3 > Math.PI) {
         var3 -= Math.PI * 2;
      }

      if (var3 < -Math.PI) {
         var3 += Math.PI * 2;
      }

      if (Mth.length(this.pr - 0.0, this.pf - -0.06F) > 0.04) {
         this.wound += var3;
      }

      this.lastAngle = var1;
      if (!(Math.abs(this.wound) < Math.PI * 4)) {
         int var5 = this.winding;
         this.winding = -1;
         this.sound(SoundEvents.WOOL_PLACE, 0.6F, 1.4F);
         AppsClient.send("weed", 22, var1x -> var1x.writeByte(var5));
      }
   }

   private void roll() {
      if (this.rollDir == 0) {
         if (Math.abs(this.pr - this.rollFrom) >= 0.06F) {
            this.stroke(this.pr > this.rollFrom ? 1 : -1);
         }
      } else if (this.rollDir > 0 ? !(this.pr > this.rollFrom) : !(this.pr < this.rollFrom)) {
         if (Math.abs(this.pr - this.rollFrom) >= 0.06F) {
            this.stroke(-this.rollDir);
         }
      } else {
         this.rollFrom = this.pr;
      }
   }

   private void stroke(int var1) {
      this.rollDir = var1;
      this.rollFrom = this.pr;
      this.strokes++;
      this.sound(this.blankOnCloth ? SoundEvents.AXE_STRIP : SoundEvents.BOOK_PAGE_TURN, 0.4F, 1.6F);
      if (this.strokes >= 6) {
         if (this.budOnPaper) {
            this.tidy();
            AppsClient.send("weed", 25, var0 -> {});
            this.done((Item)FLPVItems.JOINT.get());
         } else if (this.leafOnPaper) {
            this.make(1, (Item)FLPVItems.CIGARETTE.get());
         } else if (this.blankOnCloth) {
            if (this.counts[5] > 0) {
               this.make(4 + pipe, smoke(SmokeKind.PIPES.get(pipe)));
            } else {
               this.strokes = 0;
            }
         } else {
            this.make(2, smoke(SmokeKind.CIGAR));
         }
      }
   }

   private void sound(SoundEvent var1, float var2, float var3) {
      Minecraft.getInstance()
         .level
         .playLocalSound(this.pos.getX() + 0.5, this.pos.getY() + 1.0, this.pos.getZ() + 0.5, var1, SoundSource.PLAYERS, var2, var3, false);
   }

   @Override
   protected void draw(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      if (this.point != null) {
         int var4 = LevelRenderer.getLightColor(var3.level(), this.pos.above());
         float var5 = (float)Math.toDegrees(Math.atan2(-basis(var3)[1].x, basis(var3)[1].z));
         float var6 = (0.6F + 0.4F * Mth.sin((float)(System.currentTimeMillis() - this.openedAt) / 140.0F)) * 0.02F;
         int var7 = this.nextPile();

         for (int var8 = 0; var8 < 10; var8++) {
            int var9 = Math.min(this.shown(var8), var8 == 2 ? 6 : (var8 != 3 && var8 != 4 ? 5 : 3));
            float var10 = var8 == this.hovered ? var6 : (var8 == var7 ? var6 * 0.5F : 0.0F);
            MultiBufferSource var11 = var8 == this.hovered ? WeedOutline.of(16777215) : (var8 == var7 ? WeedOutline.of(16762940) : var2);

            for (int var12 = 0; var12 < var9; var12++) {
               this.pile(var1, var11, var3, var8, var12, this.at(var3, PLACE[var8][0], PLACE[var8][1], var10), var5, var4);
            }
         }

         int var13 = this.held >= 0
            ? (this.onWork() && this.fits(this.held) ? 8191868 : 0)
            : (!this.pressing() && !this.rolling() && this.winding < 0 ? 0 : (this.onWork() ? 16777215 : 16762940));
         this.cloth(var1, var13 == 0 ? var2 : WeedOutline.of(var13), var3, var5, var4);
         this.flight(var1, var2, var3, var5, var4);
         this.marks(var1, var2, var3, var4);
         if (this.held >= 0) {
            this.lying(var1, var2, var3, new ItemStack(item(this.held)), this.held, this.hand.add(0.0, -0.04, 0.0), var5, var4, 0);
         }

         if (this.winding >= 0) {
            this.winding(var1, var2, var3, var5, var4);
         }

         Vec3[] var14 = basis(var3);
         Vec3 var15 = var14[0].scale(var3.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0);
         arm(var1, var2, var3, this.hand.add(0.0, 0.03, 0.0), var15.scale(0.5).add(0.0, 0.55, 0.0).subtract(var14[1].scale(0.75)), 0.6F, 2.2F);
      }
   }

   private void flight(PoseStack var1, MultiBufferSource var2, LocalPlayer var3, float var4, int var5) {
      if (this.flyKind >= 0) {
         float var6 = (float)(System.currentTimeMillis() - this.flyAt) / 450.0F;
         if (var6 >= 1.0F) {
            this.flyKind = -1;
         } else {
            float var7 = var6 * var6 * (3.0F - 2.0F * var6);
            Vec3 var8 = this.at(var3, 0.0, -0.06F, 0.0);
            Vec3 var9 = this.flyKind == 1 ? this.at(var3, PLACE[1][0], PLACE[1][1], Math.min(this.shown(1), 5) * 0.02) : this.at(var3, 0.35, -0.55, 0.3);
            Vec3 var10 = var8.lerp(var9, var7).add(0.0, Mth.sin(var6 * (float) Math.PI) * 0.12, 0.0);
            ItemStack var11 = this.flyKind == 11
               ? this.made
               : new ItemStack(this.flyKind == 1 ? (ItemLike)FLPVItems.WEED_ZIPBAG_FULL.get() : (ItemLike)FLPVItems.WEED_STASH.get());
            this.lying(var1, var2, var3, var11, this.flyKind, var10, var4 + var7 * (this.flyKind == 1 ? 25.0F : 180.0F), var5, 0);
         }
      }
   }

   private String[][] keys() {
      if (this.stage == 0 && this.winding < 0 && this.counts[7] + this.counts[8] > 0 && !this.budOnCloth && !this.budOnPaper) {
         int var1 = 3 - this.leaves;
         if (this.leafOnPaper) {
            return new String[][]{{"ЛКМ", "Зажми и води вбок: 4 сигареты"}, {"ПКМ", "Убрать со стола"}};
         } else if (this.blankOnCloth) {
            return new String[][]{
               {"КОЛЕСО", smoke(SmokeKind.PIPES.get(pipe)).getDescription().getString()},
               this.counts[5] > 0 ? new String[]{"ЛКМ", "Зажми и води вбок: вырезать"} : new String[]{"", "!Нужен секатор"},
               {"ПКМ", "Убрать со стола"}
            };
         } else if (this.bottleOnCloth) {
            return new String[][]{
               var1 > 0 ? new String[]{"", "Нужно ещё листьев: " + var1} : new String[]{"ЛКМ", "Нажми три раза: никотин"}, {"ПКМ", "Убрать со стола"}
            };
         } else if (this.leaves > 0 && var1 > 0) {
            return new String[][]{{"ЛКМ", "Нажми три раза: семечко табака"}, {"", "Ещё листьев до сигары: " + var1}, {"ПКМ", "Убрать со стола"}};
         } else if (this.leaves > 0) {
            return new String[][]{
               {"ЛКМ", "Зажми и води вбок: сигара"},
               {"", this.counts[9] > 0 ? "С бутылочкой: никотин" : "Для никотина нужна бутылочка"},
               {"ПКМ", "Убрать со стола"}
            };
         } else if (this.paperOnCloth) {
            return null;
         } else {
            String[] var2 = new String[]{"", "Лист и бумага: сигареты. Три листа: сигара. С бутылочкой: никотин"};
            String[] var3 = new String[]{"", "Заготовка: трубка на выбор"};
            return this.counts[7] <= 0 ? new String[][]{var3} : (this.counts[8] <= 0 ? new String[][]{var2} : new String[][]{var2, var3});
         }
      } else {
         return null;
      }
   }

   @Override
   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      String[][] var5 = this.intro() < 1.0F ? null : this.keys();
      if (var5 != null) {
         BattleHud.push(var1);

         try {
            int var6 = 0;
            int var7 = 0;
            byte var8 = 14;
            byte var9 = 9;

            for (String[] var13 : var5) {
               if (!var13[0].isEmpty()) {
                  var6 = Math.max(var6, BattleHud.smallWidth(var13[0]) + 13);
               }

               var7 = Math.max(var7, BattleHud.smallWidth(var13[1]));
            }

            int var21 = var6 + var7 + 2 * var9;
            int var22 = var5.length * var8 + 10;
            int var23 = (BattleHud.width() - var21) / 2;
            int var24 = BattleHud.height() - 8 - var22;
            var1.fill(var23, var24, var23 + var21, var24 + var22, -1005712374);
            var1.fill(var23, var24, var23 + var21, var24 + 1, -1713583704);

            for (int var14 = 0; var14 < var5.length; var14++) {
               String[] var15 = var5[var14];
               boolean var16 = var15[1].startsWith("!");
               if (!var15[0].isEmpty()) {
                  int var17 = BattleHud.smallWidth(var15[0]) + 6;
                  var1.fill(var23 + var9, var24 + 6 + var14 * var8, var23 + var9 + var17, var24 + 18 + var14 * var8, -2307672);
                  BattleHud.small(var1, var15[0], var23 + var9 + 3, var24 + 9 + var14 * var8, -15462131, false);
               }

               BattleHud.small(var1, var16 ? var15[1].substring(1) : var15[1], var23 + var9 + var6, var24 + 9 + var14 * var8, var16 ? -46532 : -1, true);
            }
         } finally {
            BattleHud.pop(var1);
         }
      }
   }

   private void marks(PoseStack var1, MultiBufferSource var2, LocalPlayer var3, int var4) {
      Vec3[] var5 = basis(var3);
      Vec3 var6 = var5[0];
      Vec3 var7 = var5[1];
      Vec3 var8 = this.at(var3, 0.0, -0.06F, 0.003);
      float var9 = (float)(System.currentTimeMillis() - this.openedAt) / 1000.0F;
      float var10 = 0.5F + 0.5F * Mth.sin(var9 * 4.0F);
      VertexConsumer var11 = var2.getBuffer(RenderType.entityTranslucent(WHITE));
      if (this.held >= 0) {
         boolean var24 = this.fits(this.held);
         int var26 = Math.round((var24 ? 120.0F : 70.0F) + (var24 ? 110.0F : 50.0F) * var10);
         ring(var11, var1, var8, var6, var7, 0.1F + 0.008F * var10, 0.012F, 0.0, 1.0F, 48, false, var26 << 24 | (var24 ? 8191868 : 16734794), 1);
         if (var24) {
            ring(var11, var1, var8, var6, var7, 0.035F, 0.07F, 0.0, 1.0F, 24, false, Math.round(40.0F + 40.0F * var10) << 24 | 8191868, 1);
         }
      } else if (this.winding >= 0) {
         float var23 = (float)Math.min(1.0, Math.abs(this.wound) / (Math.PI * 4));
         int var25 = this.wound < 0.0 ? -1 : 1;
         double var27 = Math.atan2(this.pf - -0.06F, this.pr - 0.0);
         double var16 = var27 - var25 * Math.min(Math.abs(this.wound), Math.PI * 2);
         ring(var11, var1, var8, var6, var7, 0.1F, 0.016F, 0.0, 1.0F, 40, true, Math.round(110.0F + 80.0F * var10) << 24 | 16777215, 1);
         ring(var11, var1, var8.add(0.0, 0.001, 0.0), var6, var7, 0.1F, 0.022F, var16, Math.min(1.0F, var23 * 2.0F), 48, false, -14276, var25);
         if (var23 > 0.5F) {
            ring(
               var11,
               var1,
               var8.add(0.0, 0.002, 0.0),
               var6,
               var7,
               0.120000005F,
               0.01F,
               var27 - var25 * (Math.abs(this.wound) - (Math.PI * 2)),
               (var23 - 0.5F) * 2.0F,
               48,
               false,
               -14276,
               var25
            );
         }

         for (int var18 = 0; var18 < 4; var18++) {
            double var19 = var9 * 1.6 * var25 + var18 * (float) (Math.PI / 2);
            Vec3 var21 = point(var8.add(0.0, 0.002, 0.0), var6, var7, var19, 0.1F);
            Vec3 var22 = var6.scale(-Math.sin(var19) * var25).add(var7.scale(Math.cos(var19) * var25));
            chevron(var11, var1, var21, var22, 0.028F, 0.008F, (this.holding ? 120 : 230) << 24 | 16777215);
         }
      } else if (this.rolling()) {
         for (byte var12 = -1; var12 <= 1; var12 += 2) {
            float var13 = 0.5F + 0.5F * Mth.sin(var9 * 6.0F + (var12 > 0 ? 0.0F : (float) Math.PI));
            Vec3 var14 = var8.add(var6.scale(var12 * (0.085 + 0.012 * var13)));
            chevron(var11, var1, var14, var6.scale(var12), 0.03F, 0.009F, Math.round(130.0F + 120.0F * var13) << 24 | 16777215);
         }

         pips(var11, var1, var8.subtract(var7.scale(0.08)), var6, var7, 6, this.strokes);
      } else {
         if (this.pressing()) {
            ring(var11, var1, var8, var6, var7, 0.055F + 0.006F * var10, 0.01F, 0.0, 1.0F, 40, true, Math.round(120.0F + 100.0F * var10) << 24 | 16762940, 1);
            pips(var11, var1, var8.subtract(var7.scale(0.08)), var6, var7, 3, this.crush);
         }
      }
   }

   private static void pips(VertexConsumer var0, PoseStack var1, Vec3 var2, Vec3 var3, Vec3 var4, int var5, int var6) {
      for (int var7 = 0; var7 < var5; var7++) {
         Vec3 var8 = var2.add(var3.scale((var7 - (var5 - 1) / 2.0) * 0.024));
         ring(var0, var1, var8, var3, var4, 0.0045F, 0.009F, 0.0, 1.0F, 12, false, var7 < var6 ? -14276 : -1862270977, 1);
         ring(var0, var1, var8, var3, var4, 0.008F, 0.003F, 0.0, 1.0F, 16, false, -1073741824 | (var7 < var6 ? 16762940 : 16777215), 1);
      }
   }

   private static void ring(
      VertexConsumer var0,
      PoseStack var1,
      Vec3 var2,
      Vec3 var3,
      Vec3 var4,
      float var5,
      float var6,
      double var7,
      float var9,
      int var10,
      boolean var11,
      int var12,
      int var13
   ) {
      Matrix4f var14 = var1.last().pose();
      Matrix3f var15 = var1.last().normal();
      int var16 = Math.round(var9 * var10);
      double var17 = Math.max(0.0F, var5 - var6 / 2.0F);
      double var19 = var5 + var6 / 2.0F;
      double var21 = (float) (Math.PI * 2) / var10 * var13;

      for (int var23 = 0; var23 < var16; var23++) {
         if (!var11 || var23 % 2 != 1) {
            double var24 = var7 + var23 * var21;
            double var26 = var24 + var21;
            quad(
               var0,
               var14,
               var15,
               point(var2, var3, var4, var24, var17),
               point(var2, var3, var4, var26, var17),
               point(var2, var3, var4, var26, var19),
               point(var2, var3, var4, var24, var19),
               var12,
               15728880
            );
         }
      }
   }

   private static Vec3 point(Vec3 var0, Vec3 var1, Vec3 var2, double var3, double var5) {
      return var0.add(var1.scale(Math.cos(var3) * var5)).add(var2.scale(Math.sin(var3) * var5));
   }

   private static void chevron(VertexConsumer var0, PoseStack var1, Vec3 var2, Vec3 var3, float var4, float var5, int var6) {
      Vec3 var7 = var3.normalize();
      Vec3 var8 = new Vec3(-var7.z, 0.0, var7.x);
      Vec3 var9 = var2.add(var7.scale(var4 * 0.5));
      Vec3 var10 = var2.subtract(var7.scale(var4 * 0.5));
      strip(var0, var1, var10.add(var8.scale(var4 * 0.6)), var9, var5, var6, 15728880);
      strip(var0, var1, var10.subtract(var8.scale(var4 * 0.6)), var9, var5, var6, 15728880);
   }

   private static void strip(VertexConsumer var0, PoseStack var1, Vec3 var2, Vec3 var3, float var4, int var5, int var6) {
      Vec3 var7 = var3.subtract(var2);
      Vec3 var8 = new Vec3(-var7.z, 0.0, var7.x);
      if (!(var8.lengthSqr() < 1.0E-9)) {
         var8 = var8.normalize().scale(var4 / 2.0);
         quad(
            var0,
            var1.last().pose(),
            var1.last().normal(),
            var2.add(var8),
            var3.add(var8),
            var3.subtract(var8),
            var2.subtract(var8),
            var5,
            var6
         );
      }
   }

   private static void quad(VertexConsumer var0, Matrix4f var1, Matrix3f var2, Vec3 var3, Vec3 var4, Vec3 var5, Vec3 var6, int var7, int var8) {
      vertex(var0, var1, var2, (float)var3.x, (float)var3.y, (float)var3.z, 0.0F, 0.0F, var7, var8, 0.0F, 1.0F, 0.0F);
      vertex(var0, var1, var2, (float)var4.x, (float)var4.y, (float)var4.z, 0.0F, 1.0F, var7, var8, 0.0F, 1.0F, 0.0F);
      vertex(var0, var1, var2, (float)var5.x, (float)var5.y, (float)var5.z, 1.0F, 1.0F, var7, var8, 0.0F, 1.0F, 0.0F);
      vertex(var0, var1, var2, (float)var6.x, (float)var6.y, (float)var6.z, 1.0F, 0.0F, var7, var8, 0.0F, 1.0F, 0.0F);
   }

   private void pile(PoseStack var1, MultiBufferSource var2, LocalPlayer var3, int var4, int var5, Vec3 var6, float var7, int var8) {
      float var9 = (var5 * 37 + var4 * 13) % 11 - 5;
      if (var4 == 7) {
         this.lying(var1, var2, var3, new ItemStack(item(var4)), var4, var6.add(0.0, var5 * 0.007, 0.0), var7 + (var5 - 2) * 17.0F, var8, var5);
      } else if (var4 != 8 && var4 != 9) {
         Vec3 var16 = var4 == 2
            ? var6.add(
               Mth.cos(var5 * 2.4F) * 0.035 * Math.min(var5, 1), var5 >= 3 ? 0.035 : 0.0, Mth.sin(var5 * 2.4F) * 0.035 * Math.min(var5, 1)
            )
            : var6.add(0.0, var5 * (var4 != 3 && var4 != 4 ? (var4 == 6 ? 0.006 : 0.02) : 0.056250002F), 0.0);
         this.lying(var1, var2, var3, new ItemStack(item(var4)), var4, var16, var7 + var9 * 3.0F, var8, var5);
      } else {
         double var10 = Math.toRadians(var7);
         double var12 = (var5 % 3 - 1) * 0.055 * (var4 == 8 ? 1.0 : 0.9);
         double var14 = var4 == 9 ? var5 / 3 * -0.06 : 0.0;
         this.lying(
            var1,
            var2,
            var3,
            new ItemStack(item(var4)),
            var4,
            var6.add(
               Math.cos(var10) * var12 + Math.sin(var10) * var14, var4 == 8 ? var5 / 3 * 0.075 : 0.0, -Math.sin(var10) * var12 + Math.cos(var10) * var14
            ),
            var7 + var9,
            var8,
            var5
         );
      }
   }

   private void lying(PoseStack var1, MultiBufferSource var2, LocalPlayer var3, ItemStack var4, int var5, Vec3 var6, float var7, int var8, int var9) {
      this.lying(var1, var2, var3, var4, var5, var6, var7, var8, var9, 1.0F);
   }

   private void lying(
      PoseStack var1, MultiBufferSource var2, LocalPlayer var3, ItemStack var4, int var5, Vec3 var6, float var7, int var8, int var9, float var10
   ) {
      var1.pushPose();
      var1.translate(var6.x, var6.y, var6.z);
      var1.mulPose(Axis.YP.rotationDegrees(var7));
      switch (var5) {
         case 0:
         case 1:
            var1.mulPose(Axis.XP.rotationDegrees(-90.0F));
            var1.translate(0.0F, -0.1F, 0.0F);
            var1.scale(0.4F, 0.4F, 0.4F);
            break;
         case 2:
            var1.mulPose(Axis.YP.rotationDegrees(var9 * 47.0F));
            var1.translate(0.0F, 0.020000001F, 0.0F);
            var1.scale(0.4F, 0.4F, 0.4F);
            break;
         case 3:
         case 4:
            var1.scale(0.3F, 0.3F, 0.3F);
            break;
         case 5:
         default:
            var1.mulPose(Axis.ZP.rotationDegrees(90.0F));
            var1.mulPose(Axis.XP.rotationDegrees(90.0F));
            var1.translate(0.0F, -0.19687499F, 0.0F);
            var1.scale(0.45F, 0.45F, 0.45F);
            break;
         case 6:
            var1.mulPose(Axis.XP.rotationDegrees(90.0F));
            var1.scale(0.3F, 0.3F * var10, 0.3F);
            break;
         case 7:
            var1.scale(0.38F * var10, 0.38F, 0.38F);
            break;
         case 8:
            var1.scale(0.32F, 0.32F, 0.32F);
            break;
         case 9:
            var1.mulPose(Axis.XP.rotationDegrees(90.0F));
            var1.translate(0.0F, 0.0F, -0.006F);
            var1.scale(0.2F, 0.2F, 0.2F);
            break;
         case 10:
            var1.scale(0.7F, 0.7F, 0.7F);
            break;
         case 11:
            if (var4.getItem() instanceof WeedGeoItem) {
               var1.scale(0.4F, 0.4F, 0.4F);
            } else {
               if (var4.getItem() instanceof WeedSeedItem) {
                  var1.mulPose(Axis.XP.rotationDegrees(90.0F));
               }

               var1.scale(0.3F, 0.3F, 0.3F);
            }
      }

      ItemDisplayContext var11 = var5 != 6 && var5 != 9 ? ItemDisplayContext.NONE : ItemDisplayContext.FIXED;
      Minecraft.getInstance().getItemRenderer().renderStatic(var3, var4, var11, false, var1, var2, var3.level(), var8, OverlayTexture.NO_OVERLAY, var9);
      var1.popPose();
   }

   private void winding(PoseStack var1, MultiBufferSource var2, LocalPlayer var3, float var4, int var5) {
      Vec3 var6 = this.at(var3, 0.0, -0.06F, 0.0);
      float var7 = (float)Math.min(1.0, Math.abs(this.wound) / (Math.PI * 4));
      boolean var8 = this.winding == 0;
      float[] var9 = var8 ? BLACK_BANDS : ORANGE_BANDS;
      float var10 = var8 ? 0.082F : 0.05F;
      float var11 = var8 ? 0.018F : 0.028F;
      int var12 = var8 ? -14935788 : -1542626;
      VertexConsumer var13 = var2.getBuffer(RenderType.entitySolid(WHITE));
      var1.pushPose();
      var1.translate(var6.x, var6.y, var6.z);
      var1.mulPose(Axis.YP.rotationDegrees(var4));
      float var14 = 0.0F;
      float var15 = 0.0F;

      for (int var16 = 0; var16 < var9.length; var16++) {
         float var17 = Mth.clamp(var7 * var9.length - var16, 0.0F, 1.0F);
         if (var17 <= 0.0F && var16 > 0) {
            break;
         }

         float var18 = -var10 + 2.0F * var10 * var17;
         if (var8) {
            if (var17 > 0.0F) {
               box(var13, var1, -var10, -0.004F, var9[var16] - var11 / 2.0F, var18, 0.023F, var9[var16] + var11 / 2.0F, 0.0F, 0.0F, 1.0F, 1.0F, var12, var5);
            }

            var14 = var18;
            var15 = var9[var16];
         } else {
            if (var17 > 0.0F) {
               box(var13, var1, var9[var16] - var11 / 2.0F, -0.002F, -var10, var9[var16] + var11 / 2.0F, 0.07F, var18, 0.0F, 0.0F, 1.0F, 1.0F, var12, var5);
            }

            var14 = var9[var16];
            var15 = var18;
         }
      }

      var1.popPose();
      double var23 = Math.toRadians(var4);
      Vec3 var24 = new Vec3(Math.cos(var23), 0.0, -Math.sin(var23));
      Vec3 var19 = new Vec3(Math.sin(var23), 0.0, Math.cos(var23));
      Vec3 var20 = var6.add(var24.scale(var14)).add(var19.scale(var15)).add(0.0, var8 ? 0.023 : 0.07, 0.0);
      Vec3 var21 = var8 ? var19 : var24;
      Vec3 var22 = new Vec3(this.hand.x, this.pos.getY() + 0.978125F + 0.008, this.hand.z);
      ribbon(var13, var1, var22, var20, var21.scale(var11 / 2.0), this.wound < 0.0 ? -1 : 1, var12, var5);
      this.roll(var1, var2, var3, var8 ? 3 : 4, var22, var6, var5);
   }

   private void roll(PoseStack var1, MultiBufferSource var2, LocalPlayer var3, int var4, Vec3 var5, Vec3 var6, int var7) {
      var1.pushPose();
      var1.translate(var5.x, var5.y, var5.z);
      Vec3 var8 = new Vec3(var6.x - var5.x, 0.0, var6.z - var5.z);
      if (var8.lengthSqr() > 1.0E-6) {
         Vec3 var9 = new Vec3(0.0, 1.0, 0.0).cross(var8).normalize();
         var1.mulPose(new Quaternionf().rotationAxis((float)Math.toRadians(20.0), (float)var9.x, (float)var9.y, (float)var9.z));
      }

      var1.mulPose(Axis.YP.rotation((float)(this.wound * 2.5)));
      var1.scale(0.3F, 0.3F, 0.3F);
      Minecraft.getInstance()
         .getItemRenderer()
         .renderStatic(var3, new ItemStack(item(var4)), ItemDisplayContext.NONE, false, var1, var2, var3.level(), var7, OverlayTexture.NO_OVERLAY, 0);
      var1.popPose();
   }

   private static void ribbon(VertexConsumer var0, PoseStack var1, Vec3 var2, Vec3 var3, Vec3 var4, int var5, int var6, int var7) {
      Vec3 var8 = new Vec3(var3.x - var2.x, 0.0, var3.z - var2.z);
      if (!(var8.lengthSqr() < 1.0E-6)) {
         var8 = var8.normalize();
         Vec3 var9 = var2.add(new Vec3(-var8.z, 0.0, var8.x).scale(var5 * 0.075F * 0.92));
         Vec3 var10 = var9.add(0.0, 0.006, 0.0);
         Vec3 var11 = var9.add(0.0, 0.05025000223517418, 0.0);
         Vec3 var12 = var3.subtract(var4);
         Vec3 var13 = var3.add(var4);
         Matrix4f var14 = var1.last().pose();
         Matrix3f var15 = var1.last().normal();
         quad(var0, var14, var15, var10, var11, var13, var12, var6, var7);
         quad(var0, var14, var15, var12, var13, var11, var10, var6, var7);
      }
   }

   private void cloth(PoseStack var1, MultiBufferSource var2, LocalPlayer var3, float var4, int var5) {
      Vec3 var6 = this.at(var3, 0.0, -0.06F, 0.0);
      switch (this.stage) {
         case 1:
            this.lying(var1, var2, var3, new ItemStack((ItemLike)FLPVItems.WEED_ZIPBAG.get()), 0, var6, var4, var5, 0);
            break;
         case 2:
            this.lying(var1, var2, var3, new ItemStack((ItemLike)FLPVItems.WEED_ZIPBAG_FULL.get()), 1, var6, var4, var5, 0);
            break;
         case 3:
            ItemStack var11 = new ItemStack((ItemLike)FLPVItems.WEED_STASH.get());
            var11.getOrCreateTag().putBoolean("Cocoon", true);
            this.lying(var1, var2, var3, var11, 10, var6, var4, var5, 0);
            break;
         default:
            if (this.paperOnCloth) {
               float var7 = this.strokes / 6.0F;
               this.lying(var1, var2, var3, new ItemStack(Items.PAPER), 6, var6, var4, var5, 0, 1.0F - 0.75F * var7);
               if (this.budOnPaper) {
                  this.lying(var1, var2, var3, new ItemStack((ItemLike)FLPVItems.WEED_BUD.get()), 2, var6.add(0.0, 0.005, 0.0), var4, var5, 1);
               }

               if (this.leafOnPaper) {
                  this.lying(
                     var1,
                     var2,
                     var3,
                     new ItemStack((ItemLike)FLPVItems.TOBACCO_LEAF.get()),
                     7,
                     var6.add(0.0, 0.005, 0.0),
                     var4 + 90.0F,
                     var5,
                     1,
                     0.8F - 0.55F * var7
                  );
               }
            } else if (this.blankOnCloth) {
               ItemStack var9 = new ItemStack(smoke(SmokeKind.PIPES.get(pipe)));
               if (this.strokes * 2 < 6) {
                  this.lying(var1, var2, var3, new ItemStack((ItemLike)FLPVItems.PIPE_BLANK.get()), 8, var6, var4 + 90.0F, var5, 0);
               } else {
                  this.lying(var1, var2, var3, var9, 11, this.at(var3, -0.09, -0.06F, 0.04), var4 + 90.0F, var5, 0);
               }

               var1.pushPose();
               Vec3 var8 = this.at(var3, 0.0, 0.11, 0.1);
               var1.translate(var8.x, var8.y, var8.z);
               var1.mulPose(Axis.YP.rotationDegrees((float)((System.currentTimeMillis() - this.openedAt) % 9000L) * 0.04F));
               var1.translate(0.0F, 0.0F, 0.09F);
               var1.scale(0.36F, 0.36F, 0.36F);
               Minecraft.getInstance()
                  .getItemRenderer()
                  .renderStatic(var3, var9, ItemDisplayContext.NONE, false, var1, var2, var3.level(), var5, OverlayTexture.NO_OVERLAY, 0);
               var1.popPose();
            } else if (this.leaves <= 0 && !this.bottleOnCloth) {
               if (this.budOnCloth) {
                  this.lying(var1, var2, var3, new ItemStack((ItemLike)FLPVItems.WEED_BUD.get()), 2, var6, var4, var5, 0);
               }
            } else {
               float var10 = this.bottleOnCloth ? 0.0F : this.strokes / 6.0F;

               for (int var12 = 0; var12 < this.leaves; var12++) {
                  this.lying(
                     var1,
                     var2,
                     var3,
                     new ItemStack((ItemLike)FLPVItems.TOBACCO_LEAF.get()),
                     7,
                     var6.add(0.0, var12 * 0.007, 0.0),
                     var4 + 90.0F + (var12 - 1) * 22.0F * (1.0F - var10),
                     var5,
                     var12,
                     1.0F - 0.62F * var10
                  );
               }

               if (this.bottleOnCloth) {
                  this.lying(
                     var1, var2, var3, new ItemStack(Items.GLASS_BOTTLE), 9, this.at(var3, 0.0, -0.03999999865889549, this.leaves * 0.007 + 0.022), var4, var5, 0
                  );
               }
            }
      }
   }
}
