package com.flpv.client.look;

import com.flpv.client.heads.ClientHeads;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.hud.NewbieGuide;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.DrawnPatchEditorApp;
import com.flpv.client.kpk.app.InventoryApp;
import com.flpv.client.kpk.app.MaskShopApp;
import com.flpv.client.patch.DrawnPatchClient;
import com.flpv.client.patch.FLPVPatchLayer;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.UiFont;
import com.flpv.client.ui.UiSounds;
import com.flpv.kit.KitNetwork;
import com.flpv.kit.client.KitClient;
import com.flpv.kit.client.KitLockerScreen;
import com.flpv.look.HairStyles;
import com.flpv.look.LookData;
import com.flpv.look.LookFaceMasks;
import com.flpv.look.LookSlot;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class LookEditorScreen extends Screen {
   private static final int[] SKIN_SWATCHES = new int[]{15716531, 15712637, 14724201, 13010498, 10511935, 9262372, 7619883, 6175268};
   private static final int[] HAIR_SWATCHES = new int[]{1644051, 3875862, 6963491, 10514495, 15123822, 10502172, 9800056, 14800582};
   private static final int[] HAIR_SWATCHES_WOMAN = new int[]{
      1644051, 3875862, 6963491, 10514495, 15123822, 10502172, 9800056, 15591138, 14920120, 11546682, 12032720, 9417177
   };
   private static final int[] EYE_SWATCHES = new int[]{5913118, 2824718, 9071150, 4094522, 3829429, 14274495, 9208176, 12618272};
   private static final int[] TINS = new int[]{
      15716531, 14724201, 13010498, 9262372, 6175268, 5913118, 3829429, 4094522, 9208176, 1644051, 6963491, 15123822, 14800582
   };
   private static final List<LookFaceMasks.Mask> MASKS = LookFaceMasks.all();
   private static final int CREAM = -2307672;
   private static final int INK = -15068147;
   private static final int TEXT = -923173;
   private static final int SOFT = -3160910;
   private static final int MUTED = -5924216;
   private static final int CARD = -233960180;
   private static final int GHOST = -1207170294;
   private static final int EDGE = 704643071;
   private static final int TAPE = -2502738;
   private static final int TAPE_INK = -14080998;
   private static final int GOOD = -6565254;
   private static final int BAD = -1542036;
   private static final int GOLD = -998837;
   private static final int LID = 9344396;
   private static final float SHELF_STEP = 0.26F;
   private static final float SHELF_SCALE = 0.17F;
   private static final float FACE_SCALE = 0.4125F;
   private static final int SHELF_COLS = 5;
   private static final float HOME_YAW = -24.0F;
   private static final LockerScene.Cam FIRST = new LockerScene.Cam(0.1F, 1.13F, 0.0F, 2.95F, 24.5F, 3.6F, 2.5F);
   private static final LockerScene.Cam NEAR = new LockerScene.Cam(-1.05F, 1.38F, 0.25F, 1.18F, 24.5F, 2.0F, 0.0F);
   private static final LockerScene.Cam SKIN_VIEW = new LockerScene.Cam(-0.8899999F, 1.27F, 0.25F, 1.62F, 24.5F, 2.0F, 0.0F);
   private static final LockerScene.Cam FACE_VIEW = new LockerScene.Cam(-1.1899999F, 1.6F, 0.25F, 0.88F, 24.5F, 1.5F, 0.0F);
   private static final LockerScene.Cam HAIR_VIEW = new LockerScene.Cam(-1.13F, 1.52F, 0.25F, 1.06F, 24.5F, 2.0F, 0.0F);
   private static final LockerScene.Cam HAIR_LOW = new LockerScene.Cam(-1.01F, 1.36F, 0.25F, 1.4F, 24.5F, 2.0F, 0.0F);
   private static final LockerScene.Cam CHEST_VIEW = new LockerScene.Cam(-1.03F, 1.3F, 0.25F, 1.26F, 24.5F, 2.0F, 0.0F);
   private static final int NOTHING = 0;
   private static final int MASK = 1000;
   private static final int PATCH = 2000;
   private static final int TIN = 3000;
   private static final int HANGER = 4000;
   private static final int RULER = 5000;
   private static final int DRAWN_PLACE = 6000;
   private final BlockPos wardrobe;
   private final boolean female;
   private LookData edit;
   private final LookData shown;
   private LookEditorScreen.Sub colourSub = LookEditorScreen.Sub.SKIN;
   private LookEditorScreen.Panel panel = LookEditorScreen.Panel.NONE;
   private LookEditorScreen.Panel drawnPanel = LookEditorScreen.Panel.COLOUR;
   private LookEditorScreen.Drag drag = LookEditorScreen.Drag.NONE;
   private float dragX;
   private float dragW;
   private float dragY;
   private float dragH;
   private double dragLastX;
   private float hue;
   private float sat;
   private float val = 0.5F;
   private String status = "";
   private int statusColor = -3160910;
   private long statusUntil;
   private boolean waiting;
   private long lastSaveMs;
   private boolean patchActive;
   private int patchDays = -1;
   private int patchSpot;
   private int pickSpot;
   private String pickPatch;
   private boolean patchTouched;
   private boolean vest;
   private int dataSig = Integer.MIN_VALUE;
   private long last;
   private float age;
   private float shutting = -1.0F;
   private float leaving = -1.0F;
   private float back = -1.0F;
   private LockerScene.Cam cam = FIRST;
   private LockerScene.Cam lead = FIRST;
   private LockerScene.Cam camFrom = FIRST;
   private float yaw = -24.0F;
   private float yawGoal = -24.0F;
   private float yawFrom;
   private float headYaw;
   private float headPitch;
   private float nod;
   private float zoom;
   private float zoomGoal;
   private float tiltX;
   private float tiltY;
   private float panelIn;
   private float homeIn = 1.0F;
   private float tall;
   private float shelf;
   private float doorScroll;
   private int shelfGoal;
   private int doorGoal;
   private final int[] order = new int[MASKS.size()];
   private final boolean[] owned = new boolean[MASKS.size()];
   private final float[] maskUp = new float[MASKS.size()];
   private final float[] tinUp = new float[TINS.length];
   private final float[] tinPress = new float[TINS.length];
   private final float[] swayV = new float[8];
   private float[] patchUp = new float[0];
   private float rulerUp;
   private float drawnUp;
   private float bounce;
   private final List<LookEditorScreen.Fly> flies = new ArrayList<>();
   private boolean doorsHeard;
   private final Map<String, Float> glide = new HashMap<>();
   private int hot;
   private int cardFor;
   private float cardIn;
   private String cardKicker = "";
   private String cardName = "";
   private String cardKey = "";
   private String cardText = "";
   private int cardColour;
   private float[] cardBox = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
   private final List<LookEditorScreen.Zone> zones = new ArrayList<>();
   private float mouseX;
   private float mouseY;
   private float mouseWasX;
   private long mouseMoved;
   private boolean overZone;
   private String cmLabel = "";
   private int cmFor = Integer.MIN_VALUE;
   private String hexLabel = "";
   private int hexFor = Integer.MIN_VALUE;
   private boolean stays;
   public static final float SEG_Y = 3.0F;
   public static final float SEG_H = 13.0F;
   public static final float SEG_X0 = 70.0F;
   public static final float SEG_W = 44.0F;
   public static final float SEG_X1 = 116.0F;
   private LookEditorScreen.Panel under = LookEditorScreen.Panel.NONE;
   private float dt;
   private boolean broken;
   private boolean asked;
   private static final float RULE_X0 = 0.1F;
   private static final float RULE_X1 = 0.58F;
   private static final float RULE_Y = 0.775F;
   private float[] tagSkin = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
   private float[] ruleBox = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
   private static final float BUTTON_H = 15.6F;
   private float[] saveBox = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
   private static final float PANEL_W = 186.0F;
   private float px;
   private float py;
   private float ph;
   private static final LookEditorScreen.Sub[] COLOURS = new LookEditorScreen.Sub[]{
      LookEditorScreen.Sub.SKIN, LookEditorScreen.Sub.EYES, LookEditorScreen.Sub.HAIR
   };
   private static final LookEditorScreen.Sub[] COLOURS_BOW = new LookEditorScreen.Sub[]{
      LookEditorScreen.Sub.SKIN, LookEditorScreen.Sub.EYES, LookEditorScreen.Sub.HAIR, LookEditorScreen.Sub.BOW
   };
   private static final LookEditorScreen.Sub[] HAIRS = new LookEditorScreen.Sub[]{
      LookEditorScreen.Sub.STYLE, LookEditorScreen.Sub.FACE, LookEditorScreen.Sub.BOW
   };
   private static final LookEditorScreen.Sub[] HAIRS_M = new LookEditorScreen.Sub[]{LookEditorScreen.Sub.STYLE, LookEditorScreen.Sub.BEARD};
   private static final int GRID_COLS = 40;
   private static final int GRID_ROWS = 14;
   private static final int HUE_CELLS = 60;
   private LookEditorScreen.Sub hairTab = LookEditorScreen.Sub.STYLE;
   private LookData[] cards = new LookData[0];
   private long cardsFor = Long.MIN_VALUE;
   private boolean sawColour;
   private boolean sawBody;
   private static float[] guideBox;

   private static String t(String var0, Object... var1) {
      return I18n.get(var0, var1);
   }

   public LookEditorScreen(BlockPos var1, boolean var2, LookData var3) {
      super(Component.translatable("flpv.look.title"));
      this.wardrobe = var1;
      this.female = var2;
      this.edit = var3.copy();
      this.shown = var3.copy();
      this.tall = this.edit.height;
      ClientLook.setPreview(this.shown);
      this.syncHsv();
      AppsClient.send("inv", 1);
      MaskShopApp.askState();
      if (InventoryApp.patchesKnown()) {
         this.pickPatch = InventoryApp.equippedPatch();
      }

      this.vest = FLPVPatchLayer.wearsPatchVest(Minecraft.getInstance().player);
      this.dataSig = dataSignature();
      this.sort();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void removed() {
      super.removed();
      if (this.stays) {
         this.stays = false;
      } else {
         LockerGuard.act("locker.look.shut", this::clearPreviews);
         LockerGuard.act("locker.look.shut", LockerScene::release);
         KitClient.closed(this.wardrobe);
      }
   }

   public BlockPos wardrobePos() {
      return this.wardrobe;
   }

   public void openKit() {
      KitNetwork.Open var1 = KitClient.at(this.wardrobe);
      if (var1 != null && !(this.shutting >= 0.0F) && this.minecraft != null) {
         this.stays = true;
         this.leaving = -1.0F;
         this.minecraft.setScreen(new KitLockerScreen(var1, this));
      }
   }

   private void goToKit() {
      if (KitClient.at(this.wardrobe) != null && !this.busy()) {
         this.leaving = 0.0F;
         this.camFrom = this.cam;
         this.yawFrom = this.yaw;
         this.zoomGoal = 0.0F;
         this.panel = LookEditorScreen.Panel.NONE;
         sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.9F, 0.7F);
      }
   }

   public void closedFromKit() {
      this.clearPreviews();
      LockerScene.release();
   }

   private void clearPreviews() {
      ClientLook.setPreview(null);
      DrawnPatchClient.setPreviewSpot(-1);
      FLPVPatchLayer.setPreview(null);
   }

   protected void init() {
      super.init();
      if (!(this.shutting >= 0.0F)) {
         ClientLook.setPreview(this.shown);
         if (this.patchActive) {
            DrawnPatchClient.setPreviewSpot(this.pickSpot);
         }

         if (this.pickPatch != null && this.patchTouched) {
            FLPVPatchLayer.setPreview(this.pickPatch);
         }

         this.last = 0L;
         if (LockerScene.handCam != null) {
            this.cam = this.lead = LockerScene.handCam;
            this.yaw = LockerScene.handYaw;
            this.yawGoal = this.turnTo(-24.0F);
            LockerScene.handCam = null;
            this.back = 0.0F;
            this.homeIn = 0.0F;
            this.age = 9.0F;
         }
      }
   }

   void patchInfo(boolean var1, int var2, int var3) {
      this.patchActive = var1;
      this.patchDays = var2;
      this.patchSpot = Mth.clamp(var3, 0, 5);
      this.pickSpot = this.patchSpot;
      if (var1) {
         DrawnPatchClient.setPreviewSpot(this.pickSpot);
      }
   }

   void patchMessage(String var1, boolean var2) {
      this.say(var1, var2 ? -6565254 : -1542036);
   }

   public void tick() {
      LockerGuard.act("locker.look.tick", this::tickWindow);
   }

   private void tickWindow() {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var1 != null
         && var1.isAlive()
         && !(var1.distanceToSqr(this.wardrobe.getX() + 0.5, this.wardrobe.getY() + 0.5, this.wardrobe.getZ() + 0.5) > 49.0)) {
         this.vest = FLPVPatchLayer.wearsPatchVest(var1);
         int var2 = dataSignature();
         if (var2 != this.dataSig) {
            this.dataSig = var2;
            if (!this.patchTouched && InventoryApp.patchesKnown()) {
               this.pickPatch = InventoryApp.equippedPatch();
            }

            this.sort();
         }
      } else {
         this.onClose();
      }
   }

   private static int dataSignature() {
      int var0 = InventoryApp.patchStamp();

      for (int var1 = 0; var1 < MASKS.size(); var1++) {
         if (MaskShopApp.owns(MASKS.get(var1).id())) {
            var0 = var0 * 31 + var1 + 1;
         }
      }

      return var0;
   }

   private void sort() {
      ArrayList<Integer> var1 = new ArrayList<>();

      for (int var2 = 0; var2 < MASKS.size(); var2++) {
         this.owned[var2] = MaskShopApp.owns(MASKS.get(var2).id()) || MASKS.get(var2).accessoryId().equals(this.edit.accessory(LookSlot.FACE));
         var1.add(var2);
      }

      var1.sort((var1x, var2x) -> this.owned[var1x] != this.owned[var2x] ? (this.owned[var1x] ? -1 : 1) : MASKS.get(var2x).coins() - MASKS.get(var1x).coins());

      for (int var3 = 0; var3 < this.order.length; var3++) {
         this.order[var3] = (Integer)var1.get(var3);
      }

      if (this.patchUp.length != InventoryApp.patchCount()) {
         this.patchUp = new float[InventoryApp.patchCount()];
      }
   }

   private int wornMask() {
      String var1 = this.edit.accessory(LookSlot.FACE);
      if (var1 != null) {
         for (int var2 = 0; var2 < MASKS.size(); var2++) {
            if (MASKS.get(var2).accessoryId().equals(var1)) {
               return var2;
            }
         }
      }

      return -1;
   }

   private int wornPatch() {
      if (this.pickPatch != null && !this.pickPatch.isEmpty()) {
         for (int var1 = 0; var1 < InventoryApp.patchCount(); var1++) {
            if (this.pickPatch.equals(InventoryApp.patchId(var1))) {
               return var1;
            }
         }
      }

      return -1;
   }

   private static LookEditorScreen.Sub subOf(int var0) {
      return var0 < 5 ? LookEditorScreen.Sub.SKIN : (var0 < 9 ? LookEditorScreen.Sub.EYES : LookEditorScreen.Sub.HAIR);
   }

   private int colourOf(LookEditorScreen.Sub var1) {
      return switch (var1) {
         case EYES -> this.edit.eyes;
         case HAIR -> this.edit.hair;
         case BOW -> this.edit.bowColour;
         default -> this.edit.skin;
      };
   }

   private int colour() {
      return this.colourOf(this.colourSub);
   }

   private void setColour(int var1) {
      switch (this.colourSub) {
         case EYES:
            this.edit.eyes = var1;
            break;
         case HAIR:
            this.edit.hair = var1;
            break;
         case BOW:
            this.edit.bowColour = var1;
            break;
         default:
            this.edit.skin = LookData.skinTone(var1);
      }
   }

   private int[] swatches() {
      return switch (this.colourSub) {
         case EYES -> EYE_SWATCHES;
         case HAIR -> this.female ? HAIR_SWATCHES_WOMAN : HAIR_SWATCHES;
         case BOW -> HairStyles.BOW_SWATCHES;
         default -> SKIN_SWATCHES;
      };
   }

   private boolean skinRange() {
      return this.colourSub == LookEditorScreen.Sub.SKIN;
   }

   private float hueLo() {
      return this.skinRange() ? 0.03F : 0.0F;
   }

   private float hueHi() {
      return this.skinRange() ? 0.13F : 0.999F;
   }

   private float valLo() {
      return this.skinRange() ? 0.36F : 0.0F;
   }

   private float valHi() {
      return this.skinRange() ? 0.94F : 1.0F;
   }

   private float satLo(float var1) {
      return this.skinRange() ? LookData.skinSatMin(var1) : 0.0F;
   }

   private float satHi(float var1) {
      return this.skinRange() ? LookData.skinSatMax(var1) : 1.0F;
   }

   private void syncHsv() {
      int var1 = this.colour();
      if (var1 < 0) {
         this.hue = this.skinRange() ? (this.hueLo() + this.hueHi()) / 2.0F : 0.08F;
         this.sat = this.skinRange() ? 0.45F : 0.5F;
         this.val = this.skinRange() ? 0.7F : 0.5F;
      } else {
         float[] var2 = LookData.toHsv(var1);
         this.hue = var2[0];
         this.sat = var2[1];
         this.val = var2[2];
      }
   }

   private void setView(LookEditorScreen.Cat var1, LookEditorScreen.Sub var2, LookSlot var3) {
      if (var1 == LookEditorScreen.Cat.COLOUR) {
         this.colourSub = var2 != LookEditorScreen.Sub.EYES && var2 != LookEditorScreen.Sub.HAIR ? LookEditorScreen.Sub.SKIN : var2;
         this.open(LookEditorScreen.Panel.COLOUR);
      } else if (var1 == LookEditorScreen.Cat.BODY && var2 == LookEditorScreen.Sub.BUST && this.female) {
         this.open(LookEditorScreen.Panel.BUST);
      } else if (var1 == LookEditorScreen.Cat.PATCH && var2 == LookEditorScreen.Sub.DRAWN && this.patchActive) {
         this.open(LookEditorScreen.Panel.DRAWN);
      } else {
         this.open(LookEditorScreen.Panel.NONE);
      }

      if (var1 == LookEditorScreen.Cat.BODY && this.sawColour) {
         this.sawBody = true;
      }
   }

   private void open(LookEditorScreen.Panel var1) {
      this.panel = var1;
      this.zoomGoal = 0.0F;
      if (var1 != LookEditorScreen.Panel.NONE) {
         this.drawnPanel = var1;
      }

      if (var1 == LookEditorScreen.Panel.COLOUR) {
         this.sawColour = true;
         this.syncHsv();
      } else {
         this.under = LookEditorScreen.Panel.NONE;
      }

      this.yawGoal = this.turnTo(var1 != LookEditorScreen.Panel.NONE && var1 != LookEditorScreen.Panel.HAIR ? -14.0F : -24.0F);
   }

   private LockerScene.Cam goal() {
      float var1 = this.shown.scale();

      LockerScene.Cam var2 = switch (this.panel) {
         case NONE -> LockerScene.HOME.mix(NEAR, this.zoomGoal);
         case COLOUR -> this.colourSub == LookEditorScreen.Sub.SKIN ? SKIN_VIEW : FACE_VIEW;
         case BUST, DRAWN -> CHEST_VIEW;
         case HAIR -> this.hairTab != LookEditorScreen.Sub.FACE && this.hairTab != LookEditorScreen.Sub.BEARD
            ? (this.lowHair() ? HAIR_LOW : HAIR_VIEW)
            : FACE_VIEW;
      };
      return this.panel != LookEditorScreen.Panel.NONE
         ? new LockerScene.Cam(var2.x(), var2.y() * var1, var2.z(), var2.height() * (1.0F - 0.35F * this.zoomGoal), var2.fov(), var2.pitch(), var2.yaw())
         : new LockerScene.Cam(var2.x(), var2.y() * Mth.lerp(this.zoomGoal, 1.0F, var1), var2.z(), var2.height(), var2.fov(), var2.pitch(), var2.yaw());
   }

   private boolean lowHair() {
      HairStyles.Style var1 = HairStyles.style(this.edit.hairStyle);
      return var1 != null && var1.low();
   }

   private float turnTo(float var1) {
      return var1 + Math.round((this.yaw - var1) / 360.0F) * 360.0F;
   }

   private boolean busy() {
      return this.shutting >= 0.0F || this.leaving >= 0.0F;
   }

   static float clamp01(float var0) {
      return Mth.clamp(var0, 0.0F, 1.0F);
   }

   static float ease(float var0) {
      var0 = clamp01(var0);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   static float out(float var0) {
      var0 = 1.0F - clamp01(var0);
      return 1.0F - var0 * var0 * var0;
   }

   static float over(float var0, float var1) {
      var0 = clamp01(var0) - 1.0F;
      return 1.0F + (var1 + 1.0F) * var0 * var0 * var0 + var1 * var0 * var0;
   }

   private static float near(float var0, float var1, float var2, float var3) {
      return var0 + (var1 - var0) * (1.0F - (float)Math.exp(-var2 * var3));
   }

   private float follow(String var1, boolean var2, float var3) {
      float var4 = near(this.glide.getOrDefault(var1, 0.0F), var2 ? 1.0F : 0.0F, 16.0F, var3);
      this.glide.put(var1, var4);
      return var4;
   }

   private static void sound(SoundEvent var0, float var1, float var2) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(var0, var1, var2));
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      if (!this.broken) {
         UiFont.enterCaps();

         try {
            if (!LockerGuard.draw("locker.look", var1, () -> this.frame(var1), null)) {
               this.broken = true;
               LockerGuard.shut(this);
            }
         } finally {
            UiFont.exitCaps();
         }
      }
   }

   private void frame(GuiGraphics var1) {
      Minecraft var2 = Minecraft.getInstance();
      LocalPlayer var3 = var2.player;
      if (var3 != null) {
         long var4 = Util.getNanos();
         this.dt = this.last == 0L ? 0.0F : Mth.clamp((float)(var4 - this.last) / 1.0E9F, 0.0F, 0.1F);
         this.last = var4;
         this.mouseX = (float)(var2.mouseHandler.xpos() * this.width / Math.max(1, var2.getWindow().getScreenWidth()));
         this.mouseY = (float)(var2.mouseHandler.ypos() * this.height / Math.max(1, var2.getWindow().getScreenHeight()));
         LockerScene var6 = LockerScene.get();
         if (this.patchUp.length != InventoryApp.patchCount()) {
            this.sort();
         }

         this.step(var6);
         var6.look(this.cam, this.width, this.height);
         this.point(var6);
         var6.draw(var1, new LockerScene.Man(var3, this.yaw, this.headYaw, this.headPitch), this::things);
         FLPVPixelCanvas var7 = this.canvas(var1);
         float var8 = this.shutting >= 0.0F
            ? 1.0F - clamp01(this.shutting / 0.16F)
            : (
               this.leaving >= 0.0F
                  ? 1.0F - clamp01(this.leaving / 0.2F)
                  : (this.back >= 0.0F ? ease((this.back - 0.2F) / 0.35F) : ease((this.age - 0.62F) / 0.4F))
            );
         this.zones.clear();
         var7.begin();

         try {
            RenderSystem.enableBlend();
            var7.alpha = var8;
            this.marks(var7, var6);
            this.top(var7);
            var7.alpha = var8;
            this.bottom(var7);
            var7.alpha = var8 * ease(this.panelIn);
            if (this.panelIn > 0.01F) {
               this.panel(var7);
            }

            var7.alpha = var8;
            this.card(var7);
            this.tips(var7, var6);
         } finally {
            var7.end();
         }

         this.overZone = !this.busy() && this.zoneAt(this.mouseX, this.mouseY) != null;
      }
   }

   private FLPVPixelCanvas canvas(GuiGraphics var1) {
      Window var2 = Minecraft.getInstance().getWindow();
      float var3 = Math.max(1.0F, Math.min(var2.getWidth() / 480.0F, var2.getHeight() / 270.0F));
      return FLPVPixelCanvas.anchored(var1, 0, 0, (int)Math.ceil(var2.getWidth() / var3), (int)Math.ceil(var2.getHeight() / var3), var3);
   }

   private static float wide(FLPVPixelCanvas var0) {
      return var0.fbW / var0.k;
   }

   private static float high(FLPVPixelCanvas var0) {
      return var0.fbH / var0.k;
   }

   private static float d(FLPVPixelCanvas var0, float var1) {
      return (float)(var1 * Minecraft.getInstance().getWindow().getGuiScale() / var0.k);
   }

   private void later(Runnable var1) {
      if (!this.asked) {
         this.asked = true;
         Minecraft.getInstance().tell(() -> {
            this.asked = false;
            if (Minecraft.getInstance().screen == this) {
               var1.run();
            }
         });
      }
   }

   private void step(LockerScene var1) {
      this.age = this.age + this.dt;
      if (this.back >= 0.0F) {
         this.back = this.back + this.dt;
      }

      if (this.shutting >= 0.0F && (this.shutting = this.shutting + this.dt) > 0.46F) {
         this.later(() -> super.onClose());
      }

      if (this.leaving >= 0.0F && (this.leaving = this.leaving + this.dt) > 0.72F) {
         this.later(this::openKit);
      }

      boolean var2 = this.back < 0.0F;
      float var3 = var2 ? over((this.age - 0.16F) / 0.85F, 0.9F) : 1.0F;
      float var4 = var2 ? over((this.age - 0.25F) / 0.88F, 0.9F) : 1.0F;
      if (var2 && !this.doorsHeard && this.age > 0.14F) {
         this.doorsHeard = true;
         sound(SoundEvents.IRON_TRAPDOOR_OPEN, 0.72F, 0.45F);
      }

      if (this.shutting >= 0.0F) {
         var3 *= 1.0F - ease(this.shutting / 0.3F);
         var4 *= 1.0F - ease((this.shutting - 0.03F) / 0.3F);
      }

      var1.open = var3;
      var1.openRight = var4;
      float var5 = !var2 || this.age > 0.42F
         ? 1.0F
         : (this.age < 0.07F ? 0.3F : (this.age < 0.12F ? 0.85F : Mth.lerp(ease((this.age - 0.12F) / 0.3F), 0.45F, 1.0F)));
      var1.lamp = var1.manLamp = var5;
      if (this.leaving >= 0.0F) {
         var1.lamp = Mth.lerp(ease(this.leaving / 0.62F), 1.0F, 0.42F);
      } else if (this.back >= 0.0F) {
         var1.lamp = Mth.lerp(ease(this.back / 0.55F), 0.42F, 1.0F);
      }

      var1.fade = (var2 ? clamp01(this.age / 0.18F) : 1.0F) * (this.shutting >= 0.0F ? 1.0F - ease((this.shutting - 0.2F) / 0.26F) : 1.0F);
      if (Math.abs(this.mouseX - this.mouseWasX) > 0.5F) {
         this.mouseMoved = Util.getMillis();
      }

      float var6 = clamp01(this.mouseX / Math.max(1, this.width)) - 0.5F;
      float var7 = clamp01(this.mouseY / Math.max(1, this.height)) - 0.5F;
      this.tiltX = near(this.tiltX, this.busy() ? 0.0F : var6, 5.0F, this.dt);
      this.tiltY = near(this.tiltY, this.busy() ? 0.0F : var7, 5.0F, this.dt);
      this.panelIn = Mth.clamp(this.panelIn + (this.panel != LookEditorScreen.Panel.NONE && !this.busy() ? this.dt : -this.dt) / 0.3F, 0.0F, 1.0F);
      if (this.leaving >= 0.0F) {
         float var8 = ease(this.leaving / 0.68F);
         this.cam = this.lead = this.camFrom.mix(KitLockerScreen.cam(0.85F), var8);
         float var9 = 20.0F;
         this.yaw = Mth.lerp(var8, this.yawFrom, var9 + Math.round((this.yawFrom - var9) / 360.0F) * 360.0F);
      } else {
         LockerScene.Cam var13 = this.shutting >= 0.0F ? new LockerScene.Cam(0.02F, 1.1F, 0.0F, 2.75F, 24.5F, 2.8F, 0.0F) : this.goal();
         var13 = new LockerScene.Cam(
            var13.x(), var13.y(), var13.z(), var13.height(), var13.fov(), var13.pitch() + this.tiltY * 1.6F, var13.yaw() - this.tiltX * 3.2F
         );
         float var20 = var2 && this.age < 1.6F ? 4.4F : 9.0F;
         float var10 = 1.0F - (float)Math.exp(-var20 * this.dt);
         this.lead = this.lead.mix(var13, var10);
         this.cam = this.cam.mix(this.lead, 1.0F - (float)Math.exp(-var20 * 1.5F * this.dt));
         if (this.drag != LookEditorScreen.Drag.ROTATE) {
            this.yaw = near(this.yaw, this.yawGoal, 7.0F, this.dt);
         }
      }

      this.homeIn = near(
         this.homeIn,
         this.panel == LookEditorScreen.Panel.NONE && this.zoomGoal < 0.3F && this.leaving < 0.0F ? 1.0F : 0.0F,
         this.homeIn < 0.5F && this.panel == LookEditorScreen.Panel.NONE ? 6.0F : 12.0F,
         this.dt
      );
      this.zoom = near(this.zoom, this.zoomGoal, 9.0F, this.dt);
      this.look(var1);
      this.tall = Math.abs(this.edit.height - this.tall) < 0.4F ? this.edit.height : near(this.tall, this.edit.height, 11.0F, this.dt);

      for (int var15 = this.flies.size() - 1; var15 >= 0; var15--) {
         LookEditorScreen.Fly var21 = this.flies.get(var15);
         var21.t = var21.t + this.dt / 0.46F;
         if (!(var21.t < 1.0F)) {
            this.flies.remove(var15);
            if (var21.out) {
               this.nod = 1.0F;
            }

            if (var21.thing >= 2000) {
               FLPVPatchLayer.setPreview(this.pickPatch);
            }

            sound(var21.thing >= 2000 ? SoundEvents.WOOL_PLACE : SoundEvents.ARMOR_EQUIP_LEATHER, var21.out ? 1.1F : 0.85F, 0.5F);
         }
      }

      this.nod = near(this.nod, 0.0F, 7.0F, this.dt);
      this.sync();
      this.shelf = near(this.shelf, this.shelfGoal, 9.0F, this.dt);
      this.doorScroll = near(this.doorScroll, this.doorGoal, 9.0F, this.dt);

      for (int var16 = 0; var16 < this.maskUp.length; var16++) {
         this.maskUp[var16] = near(this.maskUp[var16], this.hot == 1000 + var16 ? 1.0F : 0.0F, 13.0F, this.dt);
      }

      for (int var17 = 0; var17 < this.patchUp.length; var17++) {
         this.patchUp[var17] = near(this.patchUp[var17], this.hot == 2000 + var17 ? 1.0F : 0.0F, 13.0F, this.dt);
      }

      for (int var18 = 0; var18 < TINS.length; var18++) {
         this.tinUp[var18] = near(this.tinUp[var18], this.hot == 3000 + var18 ? 1.0F : 0.0F, 13.0F, this.dt);
         this.tinPress[var18] = near(this.tinPress[var18], 0.0F, 8.0F, this.dt);
      }

      this.rulerUp = near(this.rulerUp, this.hot != 5000 && this.drag != LookEditorScreen.Drag.HEIGHT ? 0.0F : 1.0F, 13.0F, this.dt);
      this.drawnUp = near(this.drawnUp, this.hot == 6000 ? 1.0F : 0.0F, 13.0F, this.dt);
      float var19 = Mth.clamp((this.mouseX - this.mouseWasX) / Math.max(1.0F, (float)this.width) * 26.0F, -1.6F, 1.6F);
      this.mouseWasX = this.mouseX;

      for (int var22 = 0; var22 < var1.hang.length && var22 < var1.sway.length; var22++) {
         boolean var23 = this.hot == 4000 + var22 || this.leaving >= 0.0F && this.leaving < 0.3F;
         if (this.hot == 4000 + var22) {
            this.swayV[var22] = this.swayV[var22] + var19 * 0.55F;
         }

         if (var2 && this.age > 0.25F && this.age < 0.32F) {
            this.swayV[var22] = 0.9F - 0.13F * var22;
         }

         for (float var11 = this.dt; var11 > 0.0F; var11 -= 0.01F) {
            float var12 = Math.min(var11, 0.01F);
            this.swayV[var22] = this.swayV[var22] + (-46.0F * var1.sway[var22] - 2.6F * this.swayV[var22]) * var12;
            var1.sway[var22] = Mth.clamp(var1.sway[var22] + this.swayV[var22] * var12, -0.3F, 0.3F);
         }

         var1.pull[var22] = near(var1.pull[var22], var23 ? 1.0F : 0.0F, 10.0F, this.dt);
      }
   }

   private void look(LockerScene var1) {
      float[] var2 = var1.at(LockerScene.on(this.yaw, 0.0F, 1.62F * this.shown.scale(), 0.0F));
      float var3 = (this.mouseX - var2[0]) / Math.max(1.0F, (float)this.height);
      float var4 = (this.mouseY - var2[1]) / Math.max(1.0F, (float)this.height);
      float var5 = (float)(Util.getMillis() - this.mouseMoved) / 1000.0F;
      float var6 = -((float)Math.atan2(var3, 0.62F)) * (180.0F / (float)Math.PI);
      float var7 = (float)Math.atan2(var4, 0.95F) * (180.0F / (float)Math.PI);
      if (var5 > 5.0F) {
         float var8 = clamp01((var5 - 5.0F) / 1.5F);
         float var9 = (float)Util.getMillis() / 1000.0F;
         var6 = Mth.lerp(var8, var6, -24.0F + 26.0F * Mth.sin(var9 * 0.42F) * Math.abs(Mth.sin(var9 * 0.17F)));
         var7 = Mth.lerp(var8, var7, 3.0F * Mth.sin(var9 * 0.31F));
      }

      float var10 = Mth.wrapDegrees(this.yaw);
      float var11 = !(Math.abs(var10) > 100.0F) && !this.busy() && this.drag != LookEditorScreen.Drag.ROTATE
         ? Mth.clamp(Mth.wrapDegrees(var6 - this.yaw) * 0.8F, -34.0F, 34.0F)
         : 0.0F;
      if (Math.abs(var10) > 100.0F || this.busy()) {
         var7 = 0.0F;
      }

      this.headYaw = near(this.headYaw, var11, 6.0F, this.dt);
      this.headPitch = near(
         this.headPitch, Mth.clamp(var7 * 0.7F, -14.0F, 15.0F) + 9.0F * Mth.sin(Math.min(1.0F, this.nod * 1.4F) * (float) Math.PI), 9.0F, this.dt
      );
   }

   private void sync() {
      this.shown.skin = this.edit.skin;
      this.shown.hair = this.edit.hair;
      this.shown.eyes = this.edit.eyes;
      this.shown.height = Math.round(this.tall);

      for (LookSlot var4 : LookSlot.ALL) {
         this.shown.setAccessory(var4, this.edit.accessory(var4));
      }

      for (LookEditorScreen.Fly var6 : this.flies) {
         if (var6.thing < 2000 && var6.out) {
            this.shown.setAccessory(LookSlot.FACE, null);
         }
      }

      this.shown.bust = this.edit.bust;
      this.shown.bustX = this.edit.bustX;
      this.shown.bustY = this.edit.bustY;
      this.shown.bustZ = this.edit.bustZ;
      this.shown.bustRot = this.edit.bustRot;
      this.shown.uniboob = this.edit.uniboob;
      this.shown.physics = this.edit.physics;
      this.shown.hairStyle = this.edit.hairStyle;
      this.shown.beard = this.edit.beard;
      this.shown.bow = this.edit.bow;
      this.shown.bowColour = this.edit.bowColour;
      this.shown.face = this.edit.face;
   }

   private float[] maskPlace(LockerScene var1, int var2) {
      int var3 = 0;

      while (var3 < this.order.length - 1 && this.order[var3] != var2) {
         var3++;
      }

      float var4 = var3 / 2 - this.shelf;
      int var5 = var3 % 2;
      float var6 = clamp01(Math.min(var4 + 0.75F, 4.75F - var4) / 0.45F);
      if (this.back < 0.0F) {
         var6 *= over((this.age - 0.58F - 0.045F * Math.max(0.0F, var4) - 0.08F * var5) / 0.34F, 1.4F);
      }

      float[] var7 = var1.masks[var5 * 5];
      return new float[]{var7[0] + var4 * 0.26F, var7[1] + 0.105F, var7[2] - 0.055F, Math.max(0.0F, var6), Mth.clamp(Math.round(var4), 0, 4) + var5 * 5};
   }

   private float[] patchPlace(LockerScene var1, int var2) {
      float var3 = var2 / 2 - this.doorScroll;
      float var4 = clamp01(Math.min(var3 + 0.6F, 4.6F - var3) / 0.4F);
      if (this.back < 0.0F) {
         var4 *= over((this.age - 0.7F - 0.03F * var2) / 0.3F, 1.2F);
      }

      int var5 = Mth.clamp(Math.round(var3), 0, 4) * 2 + var2 % 2;
      return new float[]{var1.patches[var2 % 2][0], var1.patches[0][1] - var3 * 0.225F, Math.max(0.0F, var4), var5};
   }

   public void things(LockerScene var1) {
      if (var1.masks.length >= 10 && var1.patches.length >= 10 && var1.tins.length >= TINS.length) {
         Matrix4f var2 = new Matrix4f().translation(var1.ax, var1.ay, var1.az);
         float var3 = 0.3F + 0.7F * clamp01(var1.open * 1.4F - 0.3F);
         float var4 = (float)(Util.getMillis() % 3600000L) / 1000.0F;
         int var5 = this.wornMask();

         for (int var6 = 0; var6 < MASKS.size(); var6++) {
            boolean var7 = false;

            for (LookEditorScreen.Fly var9 : this.flies) {
               var7 |= var9.thing == 1000 + var6;
            }

            float[] var15 = this.maskPlace(var1, var6);
            if (!(var15[3] <= 0.01F)) {
               float var16 = this.maskUp[var6];
               float var10 = 0.75F + 0.25F * Mth.sin(var4 * 4.0F);
               float[] var11 = var1.maskLight[(int)var15[4]];
               var1.glow(var2, var15[0], var15[1] - 0.1F, var15[2] + 0.075F, 0.12F, 0.022F, 0, 0.75F * var15[3] * (1.0F - 0.5F * var16), true);
               if (!var7 && var6 != var5) {
                  var1.glow(
                     var2, var15[0], var15[1] + 0.01F, var15[2] - 0.06F, 0.25F, 0.27F, this.owned[var6] ? 16761962 : 10466504, 0.62F * var16 * var10, false
                  );
                  Matrix4f var12 = new Matrix4f(var2)
                     .translate(var15[0], var15[1] + 0.022F * var16, var15[2] + 0.085F * var16)
                     .rotateY(var16 * (0.3F * Mth.sin(var4 * 1.7F) + this.tiltX * 0.5F))
                     .rotateX(-0.1F * var16);
                  var1.accessory(
                     MASKS.get(var6).accessoryId(),
                     var12,
                     0.17F * var15[3] * (1.0F + 0.1F * var16),
                     var11,
                     (this.owned[var6] ? 1.0F : 0.42F + 0.25F * var16) * (1.0F + 0.3F * var16) * var3
                  );
               }
            }
         }

         this.tins(var1, var2, var3);
         this.patches(var1, var4, var3);
         this.ruler(var1);

         for (LookEditorScreen.Fly var14 : this.flies) {
            this.fly(var1, var2, var14);
         }
      }
   }

   private void tins(LockerScene var1, Matrix4f var2, float var3) {
      for (int var4 = 0; var4 < TINS.length; var4++) {
         float[] var5 = var1.tins[var4];
         float var6 = var5[3] / 2.0F;
         float var7 = this.tinUp[var4];
         float var8 = this.follow("tin" + var4, this.colourOf(subOf(var4)) == TINS[var4], this.dt);
         float var9 = Math.max(var8, 0.38F * var7);
         float var10 = this.back < 0.0F ? ease((this.age - 0.75F - 0.02F * var4) / 0.25F) : 1.0F;
         if (!(var10 <= 0.01F)) {
            Matrix4f var11 = new Matrix4f(var2)
               .translate(var5[0], var5[1] + 0.012F * var7, var5[2] + 0.02F * var7)
               .scale(1.0F + 0.1F * this.tinPress[var4], var10 * (1.0F - 0.16F * this.tinPress[var4]), 1.0F + 0.1F * this.tinPress[var4]);
            if (var7 > 0.01F || var8 > 0.01F) {
               var1.glow(var2, var5[0], var5[1] + 0.07F, var5[2] - var6 - 0.01F, 0.13F, 0.15F, 16761962, 0.4F * Math.max(var7, 0.6F * var8), false);
            }

            var1.block(var11, -var6, 0.0F, -var6, var6, 0.112F, var6, TINS[var4], var1.tinLight[var4], var1.lidLight[var4], var3 * (1.0F + 0.25F * var7));
            var1.block(
               var11,
               -var6 - 0.001F,
               0.046F,
               var6 - 0.002F,
               var6 + 0.001F,
               0.074F,
               var6 + 0.0012F,
               14274478,
               var1.tinLight[var4],
               var1.lidLight[var4],
               var3 * 0.92F
            );
            var1.block(
               new Matrix4f(var11).translate(0.0F, 0.112F, -var6).rotateX(-1.25F * var9),
               -var6 - 0.003F,
               0.0F,
               -0.003F,
               var6 + 0.003F,
               0.013F,
               2.0F * var6 + 0.003F,
               9344396,
               var1.tinLight[var4],
               var1.lidLight[var4],
               var3 * (1.0F + 0.4F * var9)
            );
         }
      }
   }

   private void patches(LockerScene var1, float var2, float var3) {
      Matrix4f var4 = var1.leftDoor();
      int var5 = this.wornPatch();

      for (int var6 = 0; var6 < this.patchUp.length; var6++) {
         ResourceLocation var7 = InventoryApp.patchPicture(var6);
         float[] var8 = this.patchPlace(var1, var6);
         if (var7 != null && !(var8[2] <= 0.01F)) {
            float var9 = this.patchUp[var6];
            float var10 = 0.083F * var8[2];
            float var11 = this.follow("patch" + var6, var6 == var5, this.dt);
            float var12 = var1.lamp * var3 * (InventoryApp.patchWearable(var6) ? 1.0F : 0.5F) * (1.0F + 0.25F * var9);
            float[] var13 = var1.patchLight[(int)var8[3]];
            var1.glow(var4, var8[0] + 0.006F, var8[1] - 0.01F, 0.0135F, var10 * 1.45F, var10 * 1.45F, 0, 0.75F, true);
            if (var9 > 0.01F) {
               var1.glow(var4, var8[0], var8[1], 0.0137F, var10 * 2.0F, var10 * 2.0F, 16761962, 0.55F * var9, false);
            }

            Matrix4f var14 = new Matrix4f(var4)
               .translate(var8[0], var8[1] + var10, 0.0145F + 0.006F * var9)
               .rotateX(-0.42F * var9)
               .rotateZ(0.05F * var9 * Mth.sin(var2 * 3.0F));
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderTexture(0, var7);
            var1.face(var14, -var10, -2.0F * var10, var10, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, var13[0] * var12, var13[1] * var12, var13[2] * var12, 1.0F);
            RenderSystem.disableBlend();
            if (var11 > 0.02F) {
               frame(var1, var14, -var10 - 0.01F, -2.0F * var10 - 0.01F, var10 + 0.01F, 0.01F, 0.001F, 0.006F, -2307672, var11);
            }
         }
      }

      float var17 = this.back < 0.0F ? ease((this.age - 0.85F) / 0.3F) : 1.0F;
      float var18 = -0.585F;
      float var19 = -0.095F;
      float var20 = 0.655F;
      float var21 = 0.845F;
      float var22 = var2 * 0.05F * this.drawnUp % 0.045F;
      if (var17 > 0.01F) {
         float var23 = (0.62F + 0.38F * this.drawnUp) * var17 * var1.lamp;
         if (this.drawnUp > 0.01F) {
            var1.glow(var4, (var18 + var19) / 2.0F, (var20 + var21) / 2.0F, 0.0136F, 0.34F, 0.2F, 16761962, 0.3F * this.drawnUp, false);
         }

         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderTexture(0, LockerScene.tex("white"));

         for (float var25 = -0.045F + var22; var25 < 0.5F; var25 += 0.045F) {
            float var26 = Math.max(0.0F, var25);
            float var15 = Math.min(var19 - var18, var25 + 0.026F);
            if (var15 > var26) {
               var1.face(
                  var4, var18 + var26, var21 - 0.006F, var18 + var15, var21, 0.0145F, 0.0F, 0.0F, 1.0F, 1.0F, 0.86F * var23, 0.8F * var23, 0.66F * var23, var23
               );
               var1.face(
                  var4, var19 - var15, var20, var19 - var26, var20 + 0.006F, 0.0145F, 0.0F, 0.0F, 1.0F, 1.0F, 0.86F * var23, 0.8F * var23, 0.66F * var23, var23
               );
            }

            float var16 = Math.min(var21 - var20, var25 + 0.026F);
            if (var16 > var26) {
               var1.face(
                  var4, var19 - 0.006F, var21 - var16, var19, var21 - var26, 0.0145F, 0.0F, 0.0F, 1.0F, 1.0F, 0.86F * var23, 0.8F * var23, 0.66F * var23, var23
               );
               var1.face(
                  var4, var18, var20 + var26, var18 + 0.006F, var20 + var16, 0.0145F, 0.0F, 0.0F, 1.0F, 1.0F, 0.86F * var23, 0.8F * var23, 0.66F * var23, var23
               );
            }
         }

         RenderSystem.disableBlend();
      }

      int[] var24 = this.ownPixels();
      if (var24 != null) {
         var1.drawing(var4, var24, var18 + 0.095F, (var20 + var21) / 2.0F, 0.015F + 0.02F * this.drawnUp, 0.145F, var1.patchLight[8], var17 * var3);
      }
   }

   private int[] ownPixels() {
      LocalPlayer var1 = Minecraft.getInstance().player;
      return this.patchActive && var1 != null ? DrawnPatchClient.pixelsOf(var1.getUUID()) : null;
   }

   private static void frame(LockerScene var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8, float var9) {
      float var10 = (var8 >> 16 & 0xFF) / 255.0F;
      float var11 = (var8 >> 8 & 0xFF) / 255.0F;
      float var12 = (var8 & 0xFF) / 255.0F;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderTexture(0, LockerScene.tex("white"));
      var0.face(var1, var2, var5 - var7, var4, var5, var6, 0.0F, 0.0F, 1.0F, 1.0F, var10, var11, var12, var9);
      var0.face(var1, var2, var3, var4, var3 + var7, var6, 0.0F, 0.0F, 1.0F, 1.0F, var10, var11, var12, var9);
      var0.face(var1, var2, var3 + var7, var2 + var7, var5 - var7, var6, 0.0F, 0.0F, 1.0F, 1.0F, var10, var11, var12, var9);
      var0.face(var1, var4 - var7, var3 + var7, var4, var5 - var7, var6, 0.0F, 0.0F, 1.0F, 1.0F, var10, var11, var12, var9);
      RenderSystem.disableBlend();
   }

   private void ruler(LockerScene var1) {
      Matrix4f var2 = var1.rightDoor();
      float var3 = this.back < 0.0F ? ease((this.age - 0.7F) / 0.35F) : 1.0F;
      float var4 = var1.lamp;
      if (!(var3 <= 0.01F)) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderTexture(0, LockerScene.tex("white"));
         var1.face(var2, 0.1F, 0.775F, 0.1F + 0.48F * var3, 0.78F, 0.004F, 0.0F, 0.0F, 1.0F, 1.0F, 0.86F * var4, 0.8F * var4, 0.66F * var4, 1.0F);
         float var5 = (this.tall - LookData.MIN_CM) / (LookData.MAX_CM - LookData.MIN_CM);
         float var6 = Mth.lerp(clamp01(var5), 0.1F, 0.58F);

         for (int var7 = 0; var7 <= 15; var7++) {
            float var8 = Mth.lerp(var7 / 15.0F, 0.1F, 0.58F);
            float var9 = (var7 % 5 == 0 ? 0.044F : 0.027F) * ease(var3 * 2.0F - var7 / 15.0F);
            float var10 = 0.72F + 0.28F * clamp01(1.0F - Math.abs(var8 - var6) * 12.0F);
            var9 *= 1.0F + 0.45F * this.rulerUp * clamp01(1.0F - Math.abs(var8 - var6) * 9.0F);
            var1.face(
               var2,
               var8 - 0.0022F,
               0.775F,
               var8 + 0.0022F,
               0.775F + var9,
               0.004F,
               0.0F,
               0.0F,
               1.0F,
               1.0F,
               0.9F * var4 * var10,
               0.84F * var4 * var10,
               0.7F * var4 * var10,
               1.0F
            );
         }

         RenderSystem.disableBlend();
         var1.glow(var2, var6, 0.775F, 0.0045F, 0.1F, 0.1F, 16761962, 0.55F * this.rulerUp, false);
         float[] var11 = new float[]{1.0F, 1.0F, 1.0F};
         var1.block(
            var2,
            var6 - 0.014F - 0.003F * this.rulerUp,
            0.743F,
            0.005F,
            var6 + 0.014F + 0.003F * this.rulerUp,
            0.815F,
            0.03F + 0.01F * this.rulerUp,
            14469544,
            var11,
            var11,
            var3
         );
      }
   }

   private void fly(LockerScene var1, Matrix4f var2, LookEditorScreen.Fly var3) {
      float var4 = ease(var3.out ? var3.t : 1.0F - var3.t);
      float var5 = Mth.sin(var4 * (float) Math.PI);
      float var6 = this.shown.scale();
      if (var3.thing < 2000) {
         float[] var15 = this.maskPlace(var1, var3.thing - 1000);
         Vector3f var16 = var1.body(var15[0], var15[1], var15[2]);
         Vector3f var17 = LockerScene.on(this.yaw, 0.0F, 1.658F * var6, 0.13F);
         Vector3f var18 = new Vector3f(var16).lerp(var17, var4).add(0.0F, 0.16F * var5, 0.55F * var5);
         float var19 = -(this.yaw + this.headYaw) * (float) (Math.PI / 180.0) * var4 + 0.9F * var5;
         float[] var20 = var1.maskLight[(int)var15[4]];
         var1.accessory(
            MASKS.get(var3.thing - 1000).accessoryId(),
            new Matrix4f().translation(var18).rotateY(var19).rotateX(-0.35F * var5),
            Mth.lerp(var4, 0.17F * Math.max(0.4F, var15[3]), 0.4125F * var6),
            var20,
            1.05F
         );
      } else {
         int var7 = var3.thing - 2000;
         if (var7 < this.patchUp.length && InventoryApp.patchPicture(var7) != null) {
            float[] var8 = this.patchPlace(var1, var7);
            Vector3f var9 = var1.leftDoor().transformPosition(new Vector3f(var8[0], var8[1], 0.02F));
            Vector3f var10 = LockerScene.on(this.yaw, 0.0F, 1.22F * var6, 0.2F);
            Vector3f var11 = new Vector3f(var9).lerp(var10, var4).add(0.0F, 0.12F * var5, 0.45F * var5);
            float var12 = Mth.lerp(var4, 0.083F, 0.06F);
            float var13 = var1.lamp;
            Matrix4f var14 = new Matrix4f().translation(var11).rotateY(Mth.lerp(var4, 38.0F, -this.yaw) * (float) (Math.PI / 180.0)).rotateZ(0.5F * var5);
            RenderSystem.setShaderTexture(0, InventoryApp.patchPicture(var7));
            var1.face(var14, -var12, -var12, var12, var12, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, var13, var13, var13, 1.0F);
         }
      }
   }

   private static float[] around(LockerScene var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6) {
      float[] var7 = new float[]{1.0E9F, 1.0E9F, -1.0E9F, -1.0E9F};

      for (int var8 = 0; var8 < 4; var8++) {
         float[] var9 = var0.at(var1, (var8 & 1) == 0 ? var2 : var4, var8 < 2 ? var3 : var5, var6);
         var7[0] = Math.min(var7[0], var9[0]);
         var7[1] = Math.min(var7[1], var9[1]);
         var7[2] = Math.max(var7[2], var9[0]);
         var7[3] = Math.max(var7[3], var9[1]);
      }

      return var7;
   }

   private static boolean in(float[] var0, double var1, double var3) {
      return var1 >= var0[0] && var1 < var0[2] && var3 >= var0[1] && var3 < var0[3];
   }

   private float[] boxOf(LockerScene var1, int var2) {
      Matrix4f var3 = new Matrix4f().translation(var1.ax, var1.ay, var1.az);
      int var4 = var2 / 1000 * 1000;
      int var5 = var2 - var4;
      switch (var4) {
         case 1000:
            float[] var10 = this.maskPlace(var1, var5);
            return var10[3] < 0.6F ? null : around(var1, var3, var10[0] - 0.115F, var10[1] - 0.115F, var10[0] + 0.115F, var10[1] + 0.125F, var10[2] + 0.05F);
         case 2000:
            if (var5 < this.patchUp.length && InventoryApp.patchPicture(var5) != null) {
               float[] var9 = this.patchPlace(var1, var5);
               return var9[2] < 0.6F ? null : around(var1, var1.leftDoor(), var9[0] - 0.105F, var9[1] - 0.105F, var9[0] + 0.105F, var9[1] + 0.105F, 0.014F);
            }

            return null;
         case 3000:
            float[] var8 = var1.tins[var5];
            float var7 = var8[3] / 2.0F + 0.005F;
            return around(var1, var3, var8[0] - var7, var8[1], var8[0] + var7, var8[1] + 0.145F, var8[2] + var7);
         case 4000:
            float[] var6 = var1.hang[var5];
            return around(var1, new Matrix4f(), var6[0] - 0.13F, var6[1] - 0.52F, var6[0] + 0.13F, var6[1] + 0.02F, var6[2] + 0.1F);
         case 5000:
            return around(var1, var1.rightDoor(), 0.07F, 0.715F, 0.60999995F, 0.85499996F, 0.01F);
         case 6000:
            return around(var1, var1.leftDoor(), -0.6F, 0.64F, -0.08F, 0.86F, 0.014F);
         default:
            return null;
      }
   }

   private int find(LockerScene var1, double var2, double var4) {
      if (!this.busy()
         && this.panel == LookEditorScreen.Panel.NONE
         && !(this.homeIn < 0.6F)
         && var1.masks.length >= 10
         && (!(this.back < 0.0F) || !(this.age < 0.9F))) {
         if (in(this.boxOf(var1, 5000), var2, var4)) {
            return 5000;
         } else {
            int var6 = 0;

            for (int var7 = 0; var7 < MASKS.size(); var7++) {
               float[] var8 = this.boxOf(var1, 1000 + var7);
               if (var8 != null && in(var8, var2, var4)) {
                  var6 = 1000 + var7;
               }
            }

            if (var6 != 0) {
               return var6;
            } else {
               for (int var9 = 0; var9 < TINS.length; var9++) {
                  if (in(this.boxOf(var1, 3000 + var9), var2, var4)) {
                     return 3000 + var9;
                  }
               }

               for (int var10 = 0; var10 < this.patchUp.length; var10++) {
                  float[] var12 = this.boxOf(var1, 2000 + var10);
                  if (var12 != null && in(var12, var2, var4)) {
                     return 2000 + var10;
                  }
               }

               if (in(this.boxOf(var1, 6000), var2, var4)) {
                  return 6000;
               } else {
                  for (int var11 = var1.hang.length - 1; var11 >= 0; var11--) {
                     if (in(this.boxOf(var1, 4000 + var11), var2, var4)) {
                        return 4000 + var11;
                     }
                  }

                  return 0;
               }
            }
         }
      } else {
         return 0;
      }
   }

   private void point(LockerScene var1) {
      int var2 = this.hot;
      this.hot = this.drag == LookEditorScreen.Drag.HEIGHT
         ? 5000
         : (this.drag == LookEditorScreen.Drag.NONE && !this.overZone ? this.find(var1, this.mouseX, this.mouseY) : 0);
      if (this.hot != var2 && this.hot != 0 && (this.hot < 4000 || this.hot / 1000 != var2 / 1000)) {
         UiSounds.hover();
      }

      boolean var3 = this.hot != 0 && this.hot != 5000;
      if (var3 && this.hot != this.cardFor) {
         if (this.cardIn > 0.5F || this.cardFor == 0) {
            this.cardIn = Math.min(this.cardIn, 0.35F);
         }

         this.cardFor = this.hot;
         this.describe();
      }

      if (var3) {
         this.describe();
         float[] var4 = this.hot >= 4000 && this.hot < 5000
            ? around(var1, new Matrix4f(), var1.hang[0][0], 0.8F, var1.hang[var1.hang.length - 1][0], 1.12F, -0.2F)
            : this.boxOf(var1, this.hot);
         if (var4 != null) {
            this.cardBox = var4;
         }
      }

      this.cardIn = Mth.clamp(this.cardIn + (var3 ? this.dt : -this.dt) / 0.16F, 0.0F, 1.0F);
      if (this.cardIn <= 0.0F) {
         this.cardFor = 0;
      }
   }

   private void describe() {
      int var1 = this.cardFor / 1000 * 1000;
      int var2 = this.cardFor - var1;
      this.cardKey = t("flpv.locker.lmb");
      this.cardColour = -2307672;
      this.cardText = "";
      switch (var1) {
         case 1000:
            LookFaceMasks.Mask var5 = MASKS.get(var2);
            this.cardKicker = nice(var5.rarity().label);
            this.cardColour = var5.rarity().color;
            this.cardName = nice(var5.name());
            if (this.owned[var2]) {
               this.cardText = t(var2 == this.wornMask() ? "flpv.locker.off" : "flpv.locker.on");
            } else {
               this.cardKey = var5.coins() + " FP";
               this.cardText = t("flpv.locker.shop");
            }
            break;
         case 2000:
            String var4 = InventoryApp.patchName(var2);
            this.cardKicker = t("flpv.locker.patch");
            this.cardName = nice(var4.isEmpty() ? InventoryApp.patchId(var2) : var4);
            if (InventoryApp.patchWearable(var2)) {
               this.cardText = t(var2 == this.wornPatch() ? "flpv.locker.unstick" : "flpv.locker.stick");
            } else {
               this.cardKey = "";
               this.cardText = t("flpv.locker.unpainted");
            }
            break;
         case 3000:
            LookEditorScreen.Sub var3 = subOf(var2);
            this.cardKicker = t("flpv.locker.colour." + var3.name().toLowerCase(Locale.ROOT));
            this.cardColour = 0xFF000000 | TINS[var2];
            if (((TINS[var2] >> 16 & 0xFF) * 3 + (TINS[var2] >> 8 & 0xFF) * 6 + (TINS[var2] & 0xFF)) / 10 < 90) {
               this.cardColour = FLPVPixelCanvas.mix(this.cardColour, -1, 0.45F);
            }

            this.cardName = t("flpv.locker.tin." + var2);
            this.cardText = t(this.colourOf(var3) == TINS[var2] ? "flpv.locker.natural" : "flpv.locker.paint");
            break;
         case 4000:
            this.cardKicker = t("flpv.locker.kit");
            this.cardName = t("flpv.locker.kit.name");
            this.cardText = t("flpv.locker.kit.go");
            break;
         case 6000:
            this.cardKicker = t("flpv.locker.patch");
            this.cardName = t("flpv.locker.own");
            if (this.patchActive) {
               this.cardText = t("flpv.locker.own.open", Math.max(0, this.patchDays));
            } else {
               this.cardKey = "80 FP";
               this.cardText = t("flpv.locker.own.buy");
            }
      }
   }

   private static String nice(String var0) {
      return var0 != null && !var0.isEmpty() && var0.equals(var0.toUpperCase(Locale.ROOT)) ? var0.charAt(0) + var0.substring(1).toLowerCase(Locale.ROOT) : var0;
   }

   private LookEditorScreen.Zone zoneAt(double var1, double var3) {
      FLPVPixelCanvas var5 = this.canvas(null);
      double var6 = var5.toDesignX(var1);
      double var8 = var5.toDesignY(var3);

      for (int var10 = this.zones.size() - 1; var10 >= 0; var10--) {
         LookEditorScreen.Zone var11 = this.zones.get(var10);
         if (var6 >= var11.x && var6 < var11.x + var11.w && var8 >= var11.y && var8 < var11.y + var11.h) {
            return var11;
         }
      }

      return null;
   }

   private boolean zone(FLPVPixelCanvas var1, float var2, float var3, float var4, float var5, Runnable var6) {
      this.zones.add(new LookEditorScreen.Zone(var2, var3, var4, var5, var6));
      return !this.busy() && this.drag == LookEditorScreen.Drag.NONE && var1.hit(this.mouseX, this.mouseY, var2, var3, var4, var5);
   }

   private float[] tape(FLPVPixelCanvas var1, String var2, float[] var3, float var4, float var5, Runnable var6) {
      float var7 = d(var1, var3[0]);
      float var8 = d(var1, var3[1]);
      float var9 = 4.9F;
      float var10 = var1.textWidth(var2, var9) + 8.0F;
      float var11 = 7.6F;
      if (var5 <= 0.02F) {
         return new float[]{var7 - var10 / 2.0F, var8 - var11 / 2.0F, var10, var11};
      } else {
         boolean var12 = var6 != null && this.zone(var1, var7 - var10 / 2.0F - 1.0F, var8 - var11 / 2.0F - 1.0F, var10 + 2.0F, var11 + 2.0F, var6);
         float var13 = var6 == null ? 0.0F : this.follow("tape" + var2, var12, this.dt);
         float var14 = var1.alpha;
         var1.alpha = var14 * var5;
         PoseStack var15 = var1.pose();
         var15.pushPose();
         var15.translate(var7 * var1.k, var8 * var1.k, 0.0F);
         var15.mulPose(Axis.ZP.rotationDegrees(var4 * (1.0F - 0.6F * var13)));
         var15.scale(1.0F + 0.07F * var13, 1.0F + 0.07F * var13, 1.0F);
         var15.translate(-var7 * var1.k, -var8 * var1.k, 0.0F);
         var1.rect(var7 - var10 / 2.0F + 0.6F, var8 - var11 / 2.0F + 0.9F, var10, var11, 1493172224);
         var1.rect(var7 - var10 / 2.0F, var8 - var11 / 2.0F, var10, var11, FLPVPixelCanvas.mix(-2502738, -1, 0.35F * var13));
         var1.text(var2, var7 - var10 / 2.0F, var8 - var11 / 2.0F, var10, var11, FLPVPixelCanvas.Align.CENTER, var9, -14080998);
         var15.popPose();
         var1.alpha = var14;
         return new float[]{var7 - var10 / 2.0F, var8 - var11 / 2.0F, var10, var11};
      }
   }

   private void marks(FLPVPixelCanvas var1, LockerScene var2) {
      if (var2.masks.length >= 10) {
         Matrix4f var3 = new Matrix4f().translation(var2.ax, var2.ay, var2.az);
         Matrix4f var4 = var2.leftDoor();
         Matrix4f var5 = var2.rightDoor();
         float var6 = this.homeIn;
         if (!(var6 <= 0.02F)) {
            this.tape(var1, t("flpv.locker.patches"), var2.at(var4, -0.34F, 2.045F, 0.012F), 3.2F, var6, null);
            this.tape(var1, t("flpv.locker.masks"), var2.at(var3, 0.165F, 1.68F, 0.0F), -0.8F, var6, null);
            boolean var7 = KitClient.at(this.wardrobe) != null;
            this.tape(var1, t("flpv.locker.kit"), var2.at(var3, 0.61F, 1.215F, 0.0F), 0.8F, var6, var7 ? this::goToKit : null);
            this.tagSkin = this.tape(
               var1, t("flpv.locker.colour.skin"), var2.at(var3, 0.165F, 0.335F, 0.0F), -0.9F, var6, () -> this.colours(LookEditorScreen.Sub.SKIN)
            );
            this.tape(var1, t("flpv.locker.colour.eyes"), var2.at(var3, 0.715F, 0.335F, 0.0F), 0.7F, var6, () -> this.colours(LookEditorScreen.Sub.EYES));
            this.tape(var1, t("flpv.locker.colour.hair"), var2.at(var3, 1.115F, 0.335F, 0.0F), -0.7F, var6, () -> this.colours(LookEditorScreen.Sub.HAIR));
            this.tape(var1, t("flpv.locker.height"), var2.at(var5, 0.23F, 2.045F, 0.0F), -2.4F, var6, null);
            if (this.female) {
               this.tape(var1, t("flpv.locker.bust"), var2.at(var5, 0.34F, 0.64F, 0.0F), 1.6F, var6, () -> this.open(LookEditorScreen.Panel.BUST));
            }

            this.tape(
               var1,
               t("flpv.locker.hair.style"),
               var2.at(var5, 0.34F, this.female ? 0.54F : 0.64F, 0.0F),
               -1.4F,
               var6,
               () -> this.hair(LookEditorScreen.Sub.STYLE)
            );
            if (this.female) {
               this.tape(var1, t("flpv.locker.hair.bow"), var2.at(var5, 0.34F, 0.44F, 0.0F), 1.1F, var6, () -> this.hair(LookEditorScreen.Sub.BOW));
            } else {
               this.tape(var1, t("flpv.locker.hair.beard"), var2.at(var5, 0.34F, 0.54F, 0.0F), 1.1F, var6, () -> this.hair(LookEditorScreen.Sub.BEARD));
            }

            float var8 = var1.alpha;
            var1.alpha = var8 * var6;
            float[] var9 = var2.at(var5, 0.1F, 0.885F, 0.0F);
            float[] var10 = var2.at(var5, 0.58F, 0.885F, 0.0F);
            float var11 = (float)Math.atan2(var10[1] - var9[1], var10[0] - var9[0]) * (180.0F / (float)Math.PI);
            this.leaning(var1, String.valueOf(LookData.MIN_CM), var9, var11, 4.6F, -3160910, FLPVPixelCanvas.Align.LEFT);
            this.leaning(var1, String.valueOf(200), var10, var11, 4.6F, -3160910, FLPVPixelCanvas.Align.RIGHT);
            int var12 = Math.round(this.tall);
            if (this.cmFor != var12) {
               this.cmFor = var12;
               this.cmLabel = t("flpv.look.cm", var12);
            }

            this.leaning(var1, this.cmLabel, var2.at(var5, 0.34F, 0.878F, 0.0F), var11, 6.8F + 0.6F * this.rulerUp, -1, FLPVPixelCanvas.Align.CENTER);
            float[] var13 = this.boxOf(var2, 5000);
            this.ruleBox = new float[]{d(var1, var13[0]), d(var1, var13[1]) - 9.0F, d(var1, var13[2] - var13[0]), d(var1, var13[3] - var13[1]) + 9.0F};
            if (this.ownPixels() == null) {
               float[] var14 = var2.at(var4, -0.34F, 0.75F, 0.014F);
               float[] var15 = var2.at(var4, -0.585F, 0.75F, 0.014F);
               float[] var16 = var2.at(var4, -0.095F, 0.75F, 0.014F);
               float var17 = (float)Math.atan2(var16[1] - var15[1], var16[0] - var15[0]) * (180.0F / (float)Math.PI);
               this.leaning(
                  var1,
                  t("flpv.locker.draw1"),
                  new float[]{var14[0], var14[1] - (float)(2.9F * var1.k / gui())},
                  var17,
                  4.5F,
                  -2502738,
                  FLPVPixelCanvas.Align.CENTER
               );
               this.leaning(
                  var1,
                  t("flpv.locker.draw2"),
                  new float[]{var14[0], var14[1] + (float)(2.9F * var1.k / gui())},
                  var17,
                  4.5F,
                  -2502738,
                  FLPVPixelCanvas.Align.CENTER
               );
            } else {
               this.leaning(var1, t("flpv.locker.own.short"), var2.at(var4, -0.265F, 0.75F, 0.014F), 0.0F, 4.6F, -2502738, FLPVPixelCanvas.Align.CENTER);
            }

            var1.alpha = var8;
            int var21 = (this.order.length + 1) / 2;
            this.arrow(var1, var2.at(var3, -0.004F, 1.625F, 0.0F), true, this.shelfGoal > 0, var6);
            this.arrow(var1, var2.at(var3, 1.364F, 1.625F, 0.0F), false, this.shelfGoal < var21 - 5, var6);

            for (int var22 = 0; var22 < MASKS.size(); var22++) {
               if (!this.owned[var22]) {
                  float[] var23 = this.maskPlace(var2, var22);
                  if (!(var23[3] < 0.9F)) {
                     float[] var24 = var2.at(var3, var23[0] + 0.075F, var23[1] - 0.075F, var23[2] + 0.08F);
                     float var18 = d(var1, var24[0]);
                     float var19 = d(var1, var24[1]);
                     float var20 = var6 * (1.0F - this.maskUp[var22]);
                     var1.rect(var18 - 3.6F, var19 - 3.4F, 7.2F, 6.8F, FLPVPixelCanvas.withAlpha(-804385524, var20));
                     var1.rect(var18 - 1.8F, var19 - 0.4F, 3.6F, 2.6F, FLPVPixelCanvas.withAlpha(-998837, var20));
                     var1.outline(var18 - 1.2F, var19 - 2.3F, 2.4F, 2.4F, 0.6F, FLPVPixelCanvas.withAlpha(-998837, var20));
                  }
               }
            }
         }
      }
   }

   private static double gui() {
      return Minecraft.getInstance().getWindow().getGuiScale();
   }

   private void leaning(FLPVPixelCanvas var1, String var2, float[] var3, float var4, float var5, int var6, FLPVPixelCanvas.Align var7) {
      float var8 = d(var1, var3[0]);
      float var9 = d(var1, var3[1]);
      PoseStack var10 = var1.pose();
      var10.pushPose();
      var10.translate(var8 * var1.k, var9 * var1.k, 0.0F);
      var10.mulPose(Axis.ZP.rotationDegrees(var4));
      var10.translate(-var8 * var1.k, -var9 * var1.k, 0.0F);
      float var11 = 80.0F;
      float var12 = var7 == FLPVPixelCanvas.Align.LEFT ? var8 : (var7 == FLPVPixelCanvas.Align.RIGHT ? var8 - var11 : var8 - var11 / 2.0F);
      var1.text(var2, var12 + 0.4F, var9 - 5.0F + 0.5F, var11, 10.0F, var7, var5, FLPVPixelCanvas.withAlpha(-16777216, 0.55F));
      var1.text(var2, var12, var9 - 5.0F, var11, 10.0F, var7, var5, var6);
      var10.popPose();
   }

   private void arrow(FLPVPixelCanvas var1, float[] var2, boolean var3, boolean var4, float var5) {
      float var6 = this.follow(var3 ? "arrowL" : "arrowR", var4, this.dt) * var5;
      if (!(var6 < 0.03F)) {
         float var7 = d(var1, var2[0]);
         float var8 = d(var1, var2[1]);
         float var9 = 8.0F;
         float var10 = 15.0F;
         boolean var11 = var4
            && this.zone(var1, var7 - var9 / 2.0F - 1.0F, var8 - var10 / 2.0F - 1.0F, var9 + 2.0F, var10 + 2.0F, () -> this.scrollShelf(var3 ? -5 : 5));
         float var12 = this.follow(var3 ? "arrowLo" : "arrowRo", var11, this.dt);
         float var13 = var3 ? -1.0F : 1.0F;
         float var14 = var13 * (0.9F * var12 + 0.35F * Mth.sin((float)Util.getMillis() / 260.0F));
         var1.rect(var7 - var9 / 2.0F, var8 - var10 / 2.0F, var9, var10, FLPVPixelCanvas.withAlpha(FLPVPixelCanvas.mix(-266988270, -2307672, var12), var6));
         int var15 = FLPVPixelCanvas.withAlpha(FLPVPixelCanvas.mix(-2307672, -15068147, var12), var6);
         var1.line(var7 - var13 * 1.4F + var14, var8 - 3.0F, var7 + var13 * 1.5F + var14, var8, 1.1F, var15);
         var1.line(var7 + var13 * 1.5F + var14, var8, var7 - var13 * 1.4F + var14, var8 + 3.0F, 1.1F, var15);
      }
   }

   private void top(FLPVPixelCanvas var1) {
      float var2 = var1.alpha;
      var1.text(t("flpv.locker.title"), 11.0F, 3.0F, 13.0F, 7.8F, -923173);
      boolean var3 = KitClient.at(this.wardrobe) != null;
      this.segment(var1, t("flpv.locker.look"), 70.0F, true, true, () -> this.open(LookEditorScreen.Panel.NONE));
      this.segment(var1, t("flpv.locker.kit"), 116.0F, false, var3, this::goToKit);
      var1.alpha = var2;
   }

   private void segment(FLPVPixelCanvas var1, String var2, float var3, boolean var4, boolean var5, Runnable var6) {
      boolean var7 = var5 && this.zone(var1, var3, 3.0F, 44.0F, 13.0F, var6);
      float var8 = this.follow("seg" + var2, var7, this.dt);
      var1.text(var2, var3, 3.0F, 44.0F, 13.0F, FLPVPixelCanvas.Align.CENTER, 5.4F, var4 ? -1 : FLPVPixelCanvas.mix(var5 ? -4608614 : -9804968, -1, var8));
      float var9 = var4 ? 44.0F : 44.0F * var8;
      if (var9 > 0.5F) {
         var1.rect(var3 + (44.0F - var9) / 2.0F, 15.1F, var9, 0.9F, var4 ? -2307672 : FLPVPixelCanvas.withAlpha(-2307672, var8));
      }
   }

   private void bottom(FLPVPixelCanvas var1) {
      float var2 = wide(var1);
      float var3 = high(var1) - 7.8F - 15.6F;
      float var4 = var2 - 10.8F;
      boolean var5 = !this.waiting && this.cooldownLeftMs() == 0L;
      var4 -= 64.0F;
      this.saveBox = new float[]{var4, var3, 64.0F, 15.6F};
      this.button(var1, "save", this.waiting ? t("flpv.locker.saving") : t("flpv.locker.save"), var4, var3, 64.0F, true, var5, this::save);
      var4 -= 41.6F;
      this.button(var1, "cancel", t("flpv.locker.cancel"), var4, var3, 38.0F, false, true, () -> {
         UiSounds.click();
         this.onClose();
      });
      var4 -= 47.1F;
      this.button(var1, "reset", t("flpv.locker.reset"), var4, var3, 43.5F, false, true, this::reset);
      float var6 = 11.0F;
      float var7 = high(var1) - 16.8F;
      var6 = this.key(var1, t("flpv.locker.lmb"), t("flpv.locker.turn"), var6, var7);
      this.key(var1, t("flpv.locker.wheel"), t("flpv.locker.closer"), var6, var7);
      float var8 = clamp01((float)(this.statusUntil - System.currentTimeMillis()) / 300.0F);
      if (var8 > 0.02F && !this.status.isEmpty()) {
         float var9 = var1.textWidth(this.status, 5.0F) + 12.0F;
         float var10 = 11.0F;
         var1.rect(var10, var7 - 17.0F, var9, 12.0F, FLPVPixelCanvas.withAlpha(-233960180, var8));
         var1.rect(var10, var7 - 17.0F, 1.0F, 12.0F, FLPVPixelCanvas.withAlpha(this.statusColor, var8));
         var1.text(this.status, var10 + 6.0F, var7 - 17.0F, 12.0F, 5.0F, FLPVPixelCanvas.withAlpha(this.statusColor, var8));
      }
   }

   private void button(FLPVPixelCanvas var1, String var2, String var3, float var4, float var5, float var6, boolean var7, boolean var8, Runnable var9) {
      boolean var10 = this.zone(var1, var4, var5, var6, 15.6F, var9) && var8;
      float var11 = this.follow("b" + var2, var10, this.dt);
      if (var7) {
         var1.rect(var4, var5, var6, 15.6F, FLPVPixelCanvas.mix(var8 ? -2307672 : -7700629, -1, 0.45F * var11));
         var1.text(var3, var4, var5, var6, 15.6F, FLPVPixelCanvas.Align.CENTER, 5.7F, -15068147);
      } else {
         var1.rect(var4, var5, var6, 15.6F, FLPVPixelCanvas.mix(-1207170294, -432984793, var11));
         var1.outlineThin(var4, var5, var6, 15.6F, FLPVPixelCanvas.mix(704643071, -1327707736, var11));
         var1.text(var3, var4, var5, var6, 15.6F, FLPVPixelCanvas.Align.CENTER, 5.7F, FLPVPixelCanvas.mix(-2568773, -1, var11));
      }
   }

   private float key(FLPVPixelCanvas var1, String var2, String var3, float var4, float var5) {
      float var6 = var1.textWidth(var2, 4.2F) + 5.0F;
      var1.rect(var4, var5, var6, 7.4F, -1946157056);
      var1.outlineThin(var4, var5, var6, 7.4F, 1090519039);
      var1.text(var2, var4, var5, var6, 7.4F, FLPVPixelCanvas.Align.CENTER, 4.2F, -923173);
      if (var3.isEmpty()) {
         return var4 + var6 + 3.0F;
      } else {
         var1.text(var3, var4 + var6 + 2.4F, var5, 7.4F, 4.8F, -3160910);
         return var4 + var6 + 2.4F + var1.textWidth(var3, 4.8F) + 5.0F;
      }
   }

   private void card(FLPVPixelCanvas var1) {
      if (!(this.cardIn <= 0.01F) && this.cardFor != 0) {
         float var2 = out(this.cardIn);
         float var3 = this.cardKey.isEmpty() ? 0.0F : var1.textWidth(this.cardKey, 4.2F) + 5.0F + 2.4F;
         float var4 = Math.max(var1.textWidth(this.cardName, 7.2F), Math.max(var1.textWidth(this.cardKicker, 4.3F), var3 + var1.textWidth(this.cardText, 4.6F)))
            + 13.0F;
         float var5 = 32.0F;
         float var6 = d(var1, this.cardBox[0]);
         float var7 = d(var1, this.cardBox[2]);
         float var8 = Mth.clamp((d(var1, this.cardBox[1]) + d(var1, this.cardBox[3])) / 2.0F - var5 / 2.0F, 18.0F, high(var1) - var5 - 28.0F);
         boolean var9 = var7 + 3.0F + var4 < wide(var1) - 4.0F;
         float var10 = var9 ? var7 + 3.0F - 4.0F * (1.0F - var2) : var6 - 3.0F - var4 + 4.0F * (1.0F - var2);
         float var11 = var1.alpha;
         var1.alpha = var11 * var2;
         var1.pose().pushPose();
         var1.pose().translate(0.0F, 0.0F, 50.0F);
         var1.rect(var10, var8, var4, var5, -233960180);
         var1.rect(var9 ? var10 : var10 + var4 - 0.9F, var8, 0.9F, var5, this.cardColour);
         var1.text(this.cardKicker, var10 + 6.0F, var8 + 3.6F, 6.0F, 4.3F, this.cardColour);
         var1.text(this.cardName, var10 + 6.0F, var8 + 9.8F, 9.6F, 7.2F, -1);
         if (this.cardKey.isEmpty()) {
            var1.text(this.cardText, var10 + 6.0F, var8 + 21.0F, 7.4F, 4.6F, -3160910);
         } else {
            this.key(var1, this.cardKey, this.cardText, var10 + 6.0F, var8 + 21.0F);
         }

         var1.pose().popPose();
         var1.alpha = var11;
      }
   }

   private void panel(FLPVPixelCanvas var1) {
      float var2 = 26.0F * (1.0F - out(this.panelIn));
      this.px = wide(var1) - 10.8F - 186.0F + var2;
      this.py = 26.0F;
      this.ph = high(var1) - 7.8F - 15.6F - 8.0F - this.py;
      var1.rect(this.px, this.py, 186.0F, this.ph, -233960180);
      var1.rect(this.px, this.py, 186.0F, 0.9F, -2307672);
      this.zones.add(new LookEditorScreen.Zone(this.px, this.py, 186.0F, this.ph, () -> {}));
      float var3 = this.px + 11.0F;
      float var4 = 164.0F;
      float var5 = this.py + 8.0F;
      boolean var6 = this.zone(var1, var3 - 3.0F, var5 - 2.0F, 58.0F, 12.0F, () -> {
         UiSounds.click();
         this.open(this.under);
      });
      float var7 = this.follow("back", var6, this.dt);
      var1.line(var3 + 2.6F - var7, var5 + 1.4F, var3 - 0.4F - var7, var5 + 4.0F, 0.9F, -2307672);
      var1.line(var3 - 0.4F - var7, var5 + 4.0F, var3 + 2.6F - var7, var5 + 6.6F, 0.9F, -2307672);
      var1.text(t("flpv.locker.back"), var3 + 6.5F, var5, 8.0F, 4.7F, FLPVPixelCanvas.mix(-3160910, -1, var7));
      var5 += 17.0F;
      switch (this.drawnPanel) {
         case COLOUR:
            this.colourPanel(var1, var3, var5, var4);
            break;
         case BUST:
            this.bustPanel(var1, var3, var5, var4);
            break;
         case DRAWN:
            this.drawnPanel(var1, var3, var5, var4);
            break;
         case HAIR:
            this.hairPanel(var1, var3, var5, var4);
      }
   }

   private void colours(LookEditorScreen.Sub var1) {
      UiSounds.click();
      this.colourSub = var1;
      this.open(LookEditorScreen.Panel.COLOUR);
   }

   private void tabs(
      FLPVPixelCanvas var1,
      LookEditorScreen.Sub[] var2,
      LookEditorScreen.Sub var3,
      String var4,
      float var5,
      float var6,
      float var7,
      Consumer<LookEditorScreen.Sub> var8
   ) {
      float var9 = var7 / var2.length;

      for (int var10 = 0; var10 < var2.length; var10++) {
         LookEditorScreen.Sub var11 = var2[var10];
         boolean var12 = var11 == var3;
         boolean var13 = this.zone(var1, var5 + var10 * var9, var6, var9, 13.0F, () -> var8.accept(var11));
         float var14 = this.follow("sub" + var11, var13 || var12, this.dt);
         float var15 = this.follow("subOn" + var11, var12, this.dt);
         var1.text(
            t(var4 + var11.name().toLowerCase(Locale.ROOT)),
            var5 + var10 * var9,
            var6,
            var9,
            12.0F,
            FLPVPixelCanvas.Align.CENTER,
            5.6F,
            FLPVPixelCanvas.mix(-5924216, -1, var14)
         );
         var1.rect(var5 + var10 * var9 + var9 / 2.0F - var9 * 0.5F * var15, var6 + 12.4F, var9 * var15, 0.9F, -2307672);
      }

      var1.rect(var5, var6 + 13.2F, var7, 0.3F, 704643071);
   }

   private void colourPanel(FLPVPixelCanvas var1, float var2, float var3, float var4) {
      this.tabs(var1, this.edit.bowed() ? COLOURS_BOW : COLOURS, this.colourSub, "flpv.locker.colour.", var2, var3, var4, this::colours);
      var3 += 20.0F;
      int[] var5 = this.swatches();
      float var6 = var4 / (var5.length + 1);
      float var7 = var6 - 2.4F;

      for (int var8 = 0; var8 <= var5.length; var8++) {
         int var9 = var8 == 0 ? -1 : var5[var8 - 1];
         float var10 = var2 + var8 * var6 + 1.2F;
         boolean var11 = this.colour() == var9 || var8 == 0 && this.colour() < 0;
         boolean var12 = this.zone(var1, var10, var3, var7, var7, () -> {
            UiSounds.click();
            this.setColour0(var9);
         });
         float var13 = this.follow("sw" + var8, var12, this.dt);
         float var14 = this.follow("swOn" + var8, var11, this.dt);
         float var15 = 0.8F * var13;
         var1.rect(var10 - var15, var3 - var15, var7 + 2.0F * var15, var7 + 2.0F * var15, var8 == 0 ? -13883358 : 0xFF000000 | var9);
         var1.rect(var10 - var15, var3 - var15, var7 + 2.0F * var15, 1.2F, 956301311);
         var1.rect(var10 - var15, var3 + var7 + var15 - 1.2F, var7 + 2.0F * var15, 1.2F, 1207959552);
         if (var8 == 0) {
            var1.line(var10 + 2.5F, var3 + var7 - 2.5F, var10 + var7 - 2.5F, var3 + 2.5F, 0.9F, -5924216);
         }

         if (var14 > 0.02F) {
            var1.outline(var10 - 1.6F, var3 - 1.6F, var7 + 3.2F, var7 + 3.2F, 0.8F, FLPVPixelCanvas.withAlpha(-2307672, var14));
         }
      }

      var3 += var7 + 5.0F;
      var1.text(this.colour() < 0 ? t("flpv.locker.natural.now") : t("flpv.locker.own.shade"), var2, var3, 7.0F, 4.6F, -3160910);
      int var25 = this.colour();
      if (this.hexFor != var25) {
         this.hexFor = var25;
         this.hexLabel = var25 < 0 ? "" : String.format("#%06X", var25);
      }

      var1.text(this.hexLabel, var2, var3, var4, 7.0F, FLPVPixelCanvas.Align.RIGHT, 4.6F, -923173);
      var3 += 10.0F;
      float var26 = Math.max(40.0F, this.py + this.ph - 34.0F - var3);
      float var27 = var4 / 40.0F;
      float var28 = var26 / 14.0F;

      for (int var29 = 0; var29 < 14; var29++) {
         float var31 = Mth.lerp(1.0F - var29 / 13.0F, this.valLo(), this.valHi());

         for (int var32 = 0; var32 < 40; var32++) {
            var1.rect(
               var2 + var32 * var27,
               var3 + var29 * var28,
               var27,
               var28,
               0xFF000000 | LookData.hsv(this.hue, Mth.lerp(var32 / 39.0F, this.satLo(var31), this.satHi(var31)), var31)
            );
         }
      }

      float var30 = var3;
      this.zones
         .add(
            new LookEditorScreen.Zone(var2 - 2.0F, var3 - 2.0F, var4 + 4.0F, var26 + 4.0F, () -> this.grab(LookEditorScreen.Drag.SV, var2, var4, var30, var26))
         );
      if (var25 >= 0) {
         float var33 = this.satLo(this.val);
         float var35 = this.satHi(this.val);
         float var16 = var35 > var33 ? clamp01((this.sat - var33) / (var35 - var33)) : 0.0F;
         float var17 = clamp01(1.0F - (this.val - this.valLo()) / (this.valHi() - this.valLo()));
         float var18 = var2 + var16 * var4;
         float var19 = var3 + var17 * var26;
         var1.outline(var18 - 3.2F, var19 - 3.2F, 6.4F, 6.4F, 0.6F, -1342177280);
         var1.outline(var18 - 2.6F, var19 - 2.6F, 5.2F, 5.2F, 0.9F, -1);
      }

      var3 += var26 + 5.0F;
      float var34 = var4 / 60.0F;

      for (int var36 = 0; var36 < 60; var36++) {
         float var38 = Mth.lerp((var36 + 0.5F) / 60.0F, this.hueLo(), this.hueHi());
         var1.rect(
            var2 + var36 * var34, var3, var34, 6.0F, 0xFF000000 | (this.skinRange() ? LookData.hsv(var38, 0.55F, 0.85F) : LookData.hsv(var38, 1.0F, 1.0F))
         );
      }

      this.zones
         .add(new LookEditorScreen.Zone(var2 - 2.0F, var3 - 2.0F, var4 + 4.0F, 10.0F, () -> this.grab(LookEditorScreen.Drag.HUE, var2, var4, 0.0F, 1.0F)));
      float var37 = clamp01((this.hue - this.hueLo()) / (this.hueHi() - this.hueLo()));
      var1.rect(var2 + var37 * var4 - 1.6F, var3 - 1.8F, 3.2F, 9.6F, -1342177280);
      var1.rect(var2 + var37 * var4 - 1.0F, var3 - 1.2F, 2.0F, 8.4F, -1);
      var3 += 11.0F;
      var1.text(t(this.skinRange() ? "flpv.look.skin.range" : "flpv.look.note"), var2, var3, var4, 7.0F, FLPVPixelCanvas.Align.LEFT, 4.2F, -5924216);
   }

   private void setColour0(int var1) {
      if (var1 < 0) {
         switch (this.colourSub) {
            case EYES:
               this.edit.eyes = -1;
               break;
            case HAIR:
               this.edit.hair = -1;
               break;
            case BOW:
               this.edit.bowColour = -1;
               break;
            default:
               this.edit.skin = -1;
         }
      } else {
         this.setColour(var1);
      }

      this.syncHsv();
   }

   private void hair(LookEditorScreen.Sub var1) {
      UiSounds.click();
      this.hairTab = !this.female && var1 != LookEditorScreen.Sub.BEARD ? LookEditorScreen.Sub.STYLE : var1;
      if (this.panel != LookEditorScreen.Panel.HAIR) {
         this.open(LookEditorScreen.Panel.HAIR);
      } else {
         this.yawGoal = this.turnTo(-24.0F);
      }
   }

   private void hairPanel(FLPVPixelCanvas var1, float var2, float var3, float var4) {
      this.tabs(var1, this.female ? HAIRS : HAIRS_M, this.hairTab, "flpv.locker.hair.", var2, var3, var4, this::hair);
      var3 += 18.0F;
      LocalPlayer var5 = Minecraft.getInstance().player;
      if (var5 != null) {
         ResourceLocation var6 = ClientHeads.baseOf(var5.getSkinTextureLocation());
         LookMasks.Mask var7 = LookMasks.forSkin(var6);
         boolean var8 = "slim".equals(var5.getModelName());
         this.lookCards();
         float var9 = this.py + this.ph - 19.0F;
         switch (this.hairTab) {
            case BOW:
               List var26 = HairStyles.bows();
               float var30 = grid(var3, var9 - 16.0F, this.cards.length);
               float var33 = (var4 - 7.5F) / 4.0F;

               for (int var36 = 0; var36 < this.cards.length; var36++) {
                  HairStyles.Bow var40 = var36 == 0 ? null : (HairStyles.Bow)var26.get(var36 - 1);
                  String var43 = var40 == null ? "" : var40.id();
                  this.hairCard(
                     var1,
                     "b" + var43,
                     t(var40 == null ? "flpv.bow.none" : var40.langKey()),
                     this.cards[var36],
                     var6,
                     var7,
                     var8,
                     var43.equals(this.edit.bow),
                     var40 != null && var40.back(),
                     var2 + var36 % 4 * (var33 + 2.5F),
                     var3 + var36 / 4 * (var30 + 2.5F),
                     var33,
                     var30,
                     var30 * 0.051F,
                     -3.0F,
                     () -> this.bow(var43)
                  );
               }

               float var37 = var9 - 12.0F;
               float var41 = var4 / HairStyles.BOW_SWATCHES.length;
               float var44 = var41 - 2.4F;

               for (int var16 = 0; var16 < HairStyles.BOW_SWATCHES.length; var16++) {
                  int var17 = HairStyles.BOW_SWATCHES[var16];
                  float var18 = var2 + var16 * var41 + 1.2F;
                  boolean var19 = this.zone(var1, var18, var37, var44, 9.5F, () -> {
                     UiSounds.click();
                     this.edit.bowColour = var17;
                  });
                  float var20 = this.follow("bs" + var16, var19, this.dt);
                  float var21 = this.follow("bsOn" + var16, this.edit.bowRgb() == var17, this.dt);
                  float var22 = 0.8F * var20;
                  var1.rect(var18 - var22, var37 - var22, var44 + 2.0F * var22, 9.5F + 2.0F * var22, 0xFF000000 | var17);
                  var1.rect(var18 - var22, var37 - var22, var44 + 2.0F * var22, 1.0F, 956301311);
                  if (var21 > 0.02F) {
                     var1.outline(var18 - 1.4F, var37 - 1.4F, var44 + 2.8F, 12.3F, 0.8F, FLPVPixelCanvas.withAlpha(-2307672, var21));
                  }
               }

               this.link(var1, "bow", t("flpv.locker.hair.any"), this.edit.bowRgb(), var2, var9 + 3.0F, var4, () -> this.dye(LookEditorScreen.Sub.BOW));
               break;
            case FACE:
               float var25 = (var4 - 3.0F) / 2.0F;
               float var29 = Math.min(66.0F, (var9 - 3.0F - var3) / 2.0F);

               for (int var32 = 0; var32 < this.cards.length; var32++) {
                  int var35 = var32 + 1;
                  boolean var39 = this.edit.face == var35 || this.edit.face == 0 && var35 == 1 && var7 != null && HairStore.girl(var7, this.edit);
                  this.hairCard(
                     var1,
                     "f" + var35,
                     t("flpv.hair.face." + var35),
                     this.cards[var32],
                     var6,
                     var7,
                     var8,
                     var39,
                     false,
                     var2 + var32 % 2 * (var25 + 3.0F),
                     var3 + var32 / 2 * (var29 + 3.0F),
                     var25,
                     var29,
                     3.3F,
                     -3.4F,
                     () -> this.face(var35)
                  );
               }

               this.link(
                  var1,
                  "eyes",
                  t("flpv.locker.colour.eyes"),
                  this.edit.eyes >= 0 ? this.edit.eyes : (var7 == null ? 5913118 : var7.plain()[1]),
                  var2,
                  var9 + 3.0F,
                  (var4 - 3.0F) / 2.0F,
                  () -> this.dye(LookEditorScreen.Sub.EYES)
               );
               this.link(
                  var1,
                  "skin",
                  t("flpv.locker.colour.skin"),
                  var7 == null ? 14724201 : HairStore.skin(var7, this.edit),
                  var2 + (var4 + 3.0F) / 2.0F,
                  var9 + 3.0F,
                  (var4 - 3.0F) / 2.0F,
                  () -> this.dye(LookEditorScreen.Sub.SKIN)
               );
               break;
            case BEARD:
               List var24 = HairStyles.beards();
               float var28 = grid(var3, var9, this.cards.length);
               float var31 = (var4 - 7.5F) / 4.0F;

               for (int var34 = 0; var34 < this.cards.length; var34++) {
                  HairStyles.Beard var38 = var34 == 0 ? null : (HairStyles.Beard)var24.get(var34 - 1);
                  String var42 = var38 == null ? "" : var38.id();
                  this.hairCard(
                     var1,
                     "d" + var42,
                     t(var38 == null ? "flpv.hair.uniform" : var38.langKey()),
                     this.cards[var34],
                     var6,
                     var7,
                     var8,
                     var42.equals(this.edit.beard),
                     false,
                     var2 + var34 % 4 * (var31 + 2.5F),
                     var3 + var34 / 4 * (var28 + 2.5F),
                     var31,
                     var28,
                     var28 * 0.051F,
                     -2.4F,
                     () -> this.beard(var42)
                  );
               }

               this.link(
                  var1,
                  "hair",
                  t("flpv.locker.colour.hair"),
                  var7 == null ? 3875862 : HairStore.hair(var7, this.edit),
                  var2,
                  var9 + 3.0F,
                  var4,
                  () -> this.dye(LookEditorScreen.Sub.HAIR)
               );
               break;
            default:
               List var10 = HairStyles.styles(this.female);
               float var11 = grid(var3, var9, this.cards.length);
               float var12 = (var4 - 7.5F) / 4.0F;

               for (int var13 = 0; var13 < this.cards.length; var13++) {
                  HairStyles.Style var14 = var13 == 0 ? null : (HairStyles.Style)var10.get(var13 - 1);
                  String var15 = var14 == null ? "" : var14.id();
                  this.hairCard(
                     var1,
                     "s" + var15,
                     t(var14 == null ? "flpv.hair.uniform" : var14.langKey()),
                     this.cards[var13],
                     var6,
                     var7,
                     var8,
                     var15.equals(this.edit.hairStyle),
                     var14 != null && var14.back(),
                     var2 + var13 % 4 * (var12 + 2.5F),
                     var3 + var13 / 4 * (var11 + 2.5F),
                     var12,
                     var11,
                     var11 * (this.female ? 0.0405F : 0.051F),
                     this.female ? 0.8F : -3.0F,
                     () -> this.style(var15)
                  );
               }

               this.link(
                  var1,
                  "hair",
                  t("flpv.locker.colour.hair"),
                  var7 == null ? 3875862 : HairStore.hair(var7, this.edit),
                  var2,
                  var9 + 3.0F,
                  var4,
                  () -> this.dye(LookEditorScreen.Sub.HAIR)
               );
         }

         String var27 = var7 == null
            ? t("flpv.locker.hair.noskin")
            : (this.female && (this.edit.face > 0 || this.edit.styled()) && ClientHeads.drawn(var5.getUUID()) ? t("flpv.locker.hair.site") : "");
         if (!var27.isEmpty()) {
            var1.text(var27, var2, this.py + this.ph + 2.0F, var4, 7.0F, FLPVPixelCanvas.Align.LEFT, 4.2F, -3160910);
         }
      }
   }

   private static float grid(float var0, float var1, int var2) {
      int var3 = (var2 + 3) / 4;
      return Math.min(46.0F, (var1 - var0 - 2.5F * (var3 - 1)) / var3);
   }

   private void lookCards() {
      long var1 = this.edit.colourKey() * 31L + this.hairTab.ordinal() * 173961102589770L;
      if (var1 != this.cardsFor) {
         this.cardsFor = var1;

         int var3 = switch (this.hairTab) {
            case BOW -> HairStyles.bows().size() + 1;
            case FACE -> 4;
            case BEARD -> HairStyles.beards().size() + 1;
            default -> HairStyles.styles(this.female).size() + 1;
         };
         this.cards = new LookData[var3];

         for (int var4 = 0; var4 < var3; var4++) {
            LookData var5 = this.cards[var4] = this.edit.copy();
            switch (this.hairTab) {
               case BOW:
                  var5.bow = var4 == 0 ? "" : HairStyles.bows().get(var4 - 1).id();
                  break;
               case FACE:
                  var5.face = var4 + 1;
                  break;
               case BEARD:
                  var5.beard = var4 == 0 ? "" : HairStyles.beards().get(var4 - 1).id();
                  break;
               default:
                  var5.hairStyle = var4 == 0 ? "" : HairStyles.styles(this.female).get(var4 - 1).id();
            }
         }
      }
   }

   private void hairCard(
      FLPVPixelCanvas var1,
      String var2,
      String var3,
      LookData var4,
      ResourceLocation var5,
      LookMasks.Mask var6,
      boolean var7,
      boolean var8,
      boolean var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      Runnable var16
   ) {
      boolean var17 = this.zone(var1, var10, var11, var12, var13, var16);
      float var18 = this.follow("hc" + var2, var17, this.dt);
      float var19 = this.follow("hcOn" + var2, var8, this.dt);
      float var20 = near(this.glide.getOrDefault("hcT" + var2, 0.0F), var17 && var9 ? 1.0F : 0.0F, 7.0F, this.dt);
      this.glide.put("hcT" + var2, var20);
      var1.rect(var10, var11, var12, var13, FLPVPixelCanvas.mix(FLPVPixelCanvas.mix(-15001837, -14015459, var18), -13292252, var19));
      ResourceLocation var21 = ClientLook.portrait(var5, var4);
      float var22 = this.follow("hcIn" + var2, var21 != null, this.dt);
      float var23 = var1.alpha;
      float var24 = (var9 ? 146.0F - 176.0F * var20 : -30.0F) + (var9 ? 0.0F : 20.0F * var18 * Mth.sin((float)(Util.getMillis() % 100000L) / 460.0F));
      if (var21 != null) {
         var1.alpha = var23 * var22;
         HairCards.head(var1, var10 + 0.4F, var11 + 0.4F, var12 - 0.8F, var13 - 8.4F, var21, var7, var14 * (1.0F + 0.05F * var18), var15, var24, 10.0F);
         var1.alpha = var23;
      }

      float var25 = 4.2F * Math.min(1.0F, (var12 - 2.0F) / Math.max(1.0F, var1.textWidth(var3, 4.2F)));
      var1.text(var3, var10, var11 + var13 - 7.6F, var12, 6.4F, FLPVPixelCanvas.Align.CENTER, var25, FLPVPixelCanvas.mix(-3160910, -1, Math.max(var18, var19)));
      var1.outlineThin(var10, var11, var12, var13, FLPVPixelCanvas.mix(704643071, -1327707736, var18));
      if (var19 > 0.02F) {
         var1.outline(var10, var11, var12, var13, 0.8F, FLPVPixelCanvas.withAlpha(-2307672, var19));
      }
   }

   private void link(FLPVPixelCanvas var1, String var2, String var3, int var4, float var5, float var6, float var7, Runnable var8) {
      boolean var9 = this.zone(var1, var5, var6, var7, 11.0F, var8);
      float var10 = this.follow("ln" + var2, var9, this.dt);
      var1.rect(var5, var6, var7, 11.0F, FLPVPixelCanvas.mix(-14541287, -12962772, var10));
      var1.rect(var5 + 2.0F, var6 + 2.0F, 7.0F, 7.0F, 0xFF000000 | var4);
      var1.outlineThin(var5 + 2.0F, var6 + 2.0F, 7.0F, 7.0F, 1358954495);
      var1.text(var3, var5 + 13.0F, var6, 11.0F, 4.7F, FLPVPixelCanvas.mix(-923173, -1, var10));
      float var11 = var5 + var7 - 7.0F + var10;
      var1.line(var11, var6 + 3.4F, var11 + 2.2F, var6 + 5.5F, 0.8F, -2307672);
      var1.line(var11 + 2.2F, var6 + 5.5F, var11, var6 + 7.6F, 0.8F, -2307672);
   }

   private void dye(LookEditorScreen.Sub var1) {
      UiSounds.click();
      this.colourSub = var1;
      this.open(LookEditorScreen.Panel.COLOUR);
      this.under = LookEditorScreen.Panel.HAIR;
   }

   private void style(String var1) {
      if (var1.equals(this.edit.hairStyle)) {
         UiSounds.click();
      } else {
         sound(SoundEvents.SHEEP_SHEAR, 1.15F, 0.45F);
      }

      this.edit.hairStyle = var1;
      HairStyles.Style var2 = HairStyles.style(var1);
      this.yawGoal = this.turnTo(var2 != null && var2.back() ? 150.0F : -24.0F);
   }

   private void beard(String var1) {
      if (var1.equals(this.edit.beard)) {
         UiSounds.click();
      } else {
         sound(SoundEvents.SHEEP_SHEAR, 1.35F, 0.35F);
      }

      this.edit.beard = var1;
      this.yawGoal = this.turnTo(-24.0F);
   }

   private void face(int var1) {
      UiSounds.click();
      this.edit.face = var1;
      this.yawGoal = this.turnTo(-10.0F);
   }

   private void bow(String var1) {
      if (var1.equals(this.edit.bow)) {
         UiSounds.click();
      } else {
         sound(SoundEvents.WOOL_PLACE, 1.3F, 0.5F);
      }

      this.edit.bow = var1;
      HairStyles.Bow var2 = HairStyles.bow(var1);
      this.yawGoal = this.turnTo(var2 != null && var2.back() ? 150.0F : -24.0F);
   }

   private void bustPanel(FLPVPixelCanvas var1, float var2, float var3, float var4) {
      var1.text(t("flpv.locker.bust"), var2, var3, 10.0F, 7.2F, -923173);
      var3 += 16.0F;
      String[] var5 = new String[]{"size", "height", "sep", "depth", "rot"};
      LookEditorScreen.Drag[] var6 = new LookEditorScreen.Drag[]{
         LookEditorScreen.Drag.BUST_SIZE,
         LookEditorScreen.Drag.BUST_Y,
         LookEditorScreen.Drag.BUST_X,
         LookEditorScreen.Drag.BUST_Z,
         LookEditorScreen.Drag.BUST_ROT
      };
      int[] var7 = new int[]{this.edit.bust, this.edit.bustY, this.edit.bustX, this.edit.bustZ, this.edit.bustRot};
      float[] var8 = new float[]{
         this.edit.bust / 100.0F, (this.edit.bustY + 10) / 20.0F, (this.edit.bustX + 10) / 20.0F, (this.edit.bustZ + 10) / 10.0F, this.edit.bustRot / 10.0F
      };

      for (int var9 = 0; var9 < var5.length; var9++) {
         this.slider(var1, var6[var9], var2, var3, var4, nice(t("flpv.look.bust." + var5[var9])), String.valueOf(var7[var9]), var8[var9]);
         var3 += 20.0F;
      }

      this.toggle(var1, var2, var3, var4, t("flpv.look.bust.uniboob"), this.edit.uniboob, () -> this.edit.uniboob = !this.edit.uniboob);
      this.toggle(var1, var2, var3 + 13.0F, var4, t("flpv.look.bust.physics"), this.edit.physics, () -> this.edit.physics = !this.edit.physics);
      var1.text(t("flpv.look.bust.note"), var2, var3 + 28.0F, 7.0F, 4.2F, -5924216);
   }

   private void slider(FLPVPixelCanvas var1, LookEditorScreen.Drag var2, float var3, float var4, float var5, String var6, String var7, float var8) {
      float var9 = clamp01(near(this.glide.getOrDefault("sl" + var6, var8), var8, 24.0F, this.dt));
      this.glide.put("sl" + var6, var9);
      var1.text(var6, var3, var4, 7.0F, 4.7F, -3160910);
      var1.text(var7, var3, var4, var5, 7.0F, FLPVPixelCanvas.Align.RIGHT, 4.9F, -1);
      boolean var10 = this.zone(var1, var3 - 3.0F, var4 + 6.0F, var5 + 6.0F, 11.0F, () -> this.grab(var2, var3, var5, 0.0F, 1.0F)) || this.drag == var2;
      float var11 = this.follow("sk" + var6, var10, this.dt);
      float var12 = var3 + var5 * var9;
      var1.rect(var3, var4 + 11.0F, var5, 1.2F, 956301311);
      var1.rect(var3, var4 + 11.0F, var5 * var9, 1.2F, -2307672);
      var1.rect(var12 - 1.5F - 0.5F * var11, var4 + 7.8F - 0.6F * var11, 3.0F + var11, 7.6F + 1.2F * var11, FLPVPixelCanvas.mix(-2307672, -1, var11));
   }

   private void toggle(FLPVPixelCanvas var1, float var2, float var3, float var4, String var5, boolean var6, Runnable var7) {
      boolean var8 = this.zone(var1, var2, var3, var4, 11.0F, () -> {
         UiSounds.click();
         var7.run();
      });
      float var9 = this.follow("tg" + var5, var6, this.dt);
      float var10 = this.follow("tgo" + var5, var8, this.dt);
      float var11 = var2 + var4 - 17.0F;
      var1.text(var5, var2, var3, 11.0F, 4.7F, FLPVPixelCanvas.mix(-3160910, -1, Math.max(var10, var9)));
      var1.rect(var11, var3 + 2.0F, 17.0F, 7.0F, FLPVPixelCanvas.mix(-13883358, -2307672, var9));
      var1.rect(var11 + 1.0F + 9.0F * var9, var3 + 3.0F, 6.0F, 5.0F, FLPVPixelCanvas.mix(-5924216, -15068147, var9));
   }

   private void drawnPanel(FLPVPixelCanvas var1, float var2, float var3, float var4) {
      var1.text(t("flpv.locker.own"), var2, var3, 10.0F, 7.2F, -923173);
      var3 += 15.0F;
      var1.rect(var2, var3, 50.0F, 50.0F, -15067373);
      var1.outlineThin(var2, var3, 50.0F, 50.0F, 704643071);
      int[] var5 = this.ownPixels();

      for (int var6 = 0; var6 < 256; var6++) {
         int var7 = var5 == null ? 0 : var5[var6];
         float var8 = 3.0F;
         if (var7 >>> 24 != 0) {
            var1.rect(var2 + 1.0F + (var6 & 15) * var8, var3 + 1.0F + (var6 >> 4) * var8, var8, var8, var7);
         } else if (((var6 & 15) + (var6 >> 4) & 1) == 0) {
            var1.rect(var2 + 1.0F + (var6 & 15) * var8, var3 + 1.0F + (var6 >> 4) * var8, var8, var8, -14607080);
         }
      }

      if (var5 == null) {
         var1.text(t("flpv.look.patch.empty"), var2, var3 + 20.0F, 50.0F, 10.0F, FLPVPixelCanvas.Align.CENTER, 4.2F, -5924216);
      }

      var1.text(
         t("flpv.look.patch.days", Math.max(0, this.patchDays)),
         var2 + 58.0F,
         var3 + 1.0F,
         8.0F,
         4.8F,
         this.patchDays >= 0 && this.patchDays <= 3 ? -1542036 : -3160910
      );
      var1.text(t("flpv.look.patch.size"), var2 + 58.0F, var3 + 10.0F, 8.0F, 4.3F, -5924216);
      this.button(var1, "draw", t("flpv.locker.draw"), var2 + 58.0F, var3 + 50.0F - 15.6F, var4 - 58.0F, true, true, () -> {
         UiSounds.click();
         this.stays = true;
         DrawnPatchEditorApp.open(this.patchDays);
      });
      var3 += 58.0F;
      var1.text(t("flpv.look.patch.place"), var2, var3, 8.0F, 4.8F, -3160910);
      var3 += 11.0F;
      float var19 = (var4 - 3.0F) / 2.0F;

      for (int var20 = 0; var20 < 6; var20++) {
         int var21 = var20;
         float var9 = var2 + var20 % 2 * (var19 + 3.0F);
         float var10 = var3 + var20 / 2 * 16.0F;
         boolean var11 = this.pickSpot == var20;
         boolean var12 = this.zone(var1, var9, var10, var19, 13.0F, () -> this.spot(var21));
         float var13 = this.follow("sp" + var20, var12, this.dt);
         float var14 = this.follow("spOn" + var20, var11, this.dt);
         var1.rect(var9, var10, var19, 13.0F, FLPVPixelCanvas.mix(FLPVPixelCanvas.mix(-14541287, -12962772, var13), -2307672, var14));
         var1.text(
            nice(t("flpv.look.patch.spot." + var20)),
            var9,
            var10,
            var19,
            13.0F,
            FLPVPixelCanvas.Align.CENTER,
            4.6F,
            FLPVPixelCanvas.mix(-923173, -15068147, var14)
         );
      }

      var3 += 51.0F;
      var1.text(t("flpv.look.patch.note"), var2, var3, 7.0F, 4.2F, -5924216);
   }

   private void spot(int var1) {
      UiSounds.click();
      this.pickSpot = var1;
      DrawnPatchClient.setPreviewSpot(var1);
      if (var1 == 5) {
         this.yawGoal = this.turnTo(180.0F);
      } else if (var1 == 3) {
         this.yawGoal = this.turnTo(70.0F);
      } else if (var1 == 4) {
         this.yawGoal = this.turnTo(-70.0F);
      } else if (var1 != 0) {
         this.yawGoal = this.turnTo(-6.0F);
      }
   }

   private void tips(FLPVPixelCanvas var1, LockerScene var2) {
      boolean var3 = FLPVRecruitPathHud.guides("kit");
      if (var3 || FLPVRecruitPathHud.guides("look")) {
         if (var3) {
            lit(var1, 116.0F, 3.0F, 44.0F, 13.0F);
            tip(var1, 3, t("flpv.locker.tip.kit"), t("flpv.locker.tip.kit2"));
         } else if (!this.sawColour) {
            if (this.homeIn > 0.8F && var2.tins.length > 4) {
               float[] var4 = this.boxOf(var2, 3000);
               float[] var5 = this.boxOf(var2, 3004);
               lit(
                  var1,
                  d(var1, var4[0]) - 1.5F,
                  d(var1, var4[1]) - 1.5F,
                  d(var1, var5[2] - var4[0]) + 3.0F,
                  this.tagSkin[1] + this.tagSkin[3] - d(var1, var4[1]) + 3.0F
               );
            }

            tip(var1, 0, t("flpv.locker.tip.colour"), t("flpv.locker.tip.colour2"));
         } else if (!this.sawBody) {
            if (this.homeIn > 0.8F) {
               lit(var1, this.ruleBox[0], this.ruleBox[1], this.ruleBox[2], this.ruleBox[3]);
            }

            tip(var1, 1, t("flpv.locker.tip.height"), t("flpv.locker.tip.height2"));
         } else {
            lit(var1, this.saveBox[0], this.saveBox[1], this.saveBox[2], this.saveBox[3]);
            tip(var1, 2, t("flpv.locker.tip.save"), t("flpv.locker.tip.save2"));
         }
      }
   }

   private static void lit(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4) {
      float var5 = FLPVRecruitPathHud.pulse();
      var0.rect(var1, var2, var3, var4, FLPVPixelCanvas.withAlpha(-998837, 0.08F + 0.14F * var5));
      guideBox = new float[]{var1, var2, var3, var4};
   }

   private static void tip(FLPVPixelCanvas var0, int var1, String var2, String var3) {
      NewbieGuide.draw(
         var0,
         11.0F,
         high(var0) - 24.0F,
         156.0F,
         true,
         var2,
         var3,
         List.of(t("flpv.locker.step.colour"), t("flpv.locker.step.height"), t("flpv.locker.step.save"), t("flpv.locker.step.kit")),
         List.of(var1 > 0, var1 > 1, var1 > 2, false),
         var1,
         guideBox,
         var1 == 1 ? NewbieGuide.Mouse.DRAG : NewbieGuide.Mouse.CLICK
      );
      guideBox = null;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256) {
         if (this.panel != LookEditorScreen.Panel.NONE) {
            this.open(this.under);
         } else {
            this.onClose();
         }

         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   public void onClose() {
      if (!(this.shutting >= 0.0F)) {
         this.shutting = 0.0F;
         this.panel = LookEditorScreen.Panel.NONE;
         sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.75F, 0.45F);
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      return LockerGuard.act("locker.look.click", () -> this.clicked(var1, var3, var5));
   }

   private boolean clicked(double var1, double var3, int var5) {
      if (var5 == 0 && !this.busy()) {
         LookEditorScreen.Zone var6 = this.zoneAt(var1, var3);
         if (var6 != null) {
            var6.run.run();
            if (this.drag != LookEditorScreen.Drag.NONE) {
               this.dragTo(var1, var3);
            }

            return true;
         } else {
            LockerScene var7 = LockerScene.get();
            int var8 = this.find(var7, var1, var3);
            if (var8 == 0) {
               this.drag = LookEditorScreen.Drag.ROTATE;
               this.dragLastX = var1;
            } else {
               this.use(var8, var1, var3);
            }

            return true;
         }
      } else {
         return true;
      }
   }

   private void use(int var1, double var2, double var4) {
      int var6 = var1 / 1000 * 1000;
      int var7 = var1 - var6;
      switch (var6) {
         case 1000:
            if (!this.owned[var7]) {
               UiSounds.click();
               this.say(t("flpv.look.mask.shop"), -998837);
            } else {
               this.wearMask(var7 == this.wornMask() ? -1 : var7);
            }
            break;
         case 2000:
            if (!InventoryApp.patchWearable(var7)) {
               UiSounds.click();
               this.say(t("flpv.look.patch.paint"), -1542036);
            } else {
               this.wearPatch(var7 == this.wornPatch() ? -1 : var7);
            }
            break;
         case 3000:
            this.colourSub = subOf(var7);
            this.setColour0(this.colour() == TINS[var7] ? -1 : TINS[var7]);
            this.sawColour = true;
            this.tinPress[var7] = 1.0F;
            sound(SoundEvents.DYE_USE, 1.1F, 0.7F);
            break;
         case 4000:
            this.goToKit();
            break;
         case 5000:
            this.drag = LookEditorScreen.Drag.HEIGHT;
            UiSounds.click();
            this.dragTo(var2, var4);
            break;
         case 6000:
            UiSounds.click();
            if (this.patchActive) {
               this.open(LookEditorScreen.Panel.DRAWN);
            } else {
               this.say(t("flpv.look.patch.buy"), -3160910);
            }
      }
   }

   private void wearMask(int var1) {
      int var2 = this.wornMask();

      for (LookEditorScreen.Fly var4 : this.flies) {
         if (var4.thing < 2000) {
            return;
         }
      }

      if (var2 >= 0) {
         this.flies.add(new LookEditorScreen.Fly(1000 + var2, false));
      }

      if (var1 >= 0) {
         this.bring(var1);
         this.flies.add(new LookEditorScreen.Fly(1000 + var1, true));
      }

      this.edit.setAccessory(LookSlot.FACE, var1 < 0 ? null : MASKS.get(var1).accessoryId());
      this.yawGoal = this.turnTo(-24.0F);
      sound(SoundEvents.ARMOR_EQUIP_GENERIC, 1.2F, 0.6F);
   }

   private void wearPatch(int var1) {
      int var2 = this.wornPatch();

      for (LookEditorScreen.Fly var4 : this.flies) {
         if (var4.thing >= 2000) {
            return;
         }
      }

      this.pickPatch = var1 < 0 ? "" : InventoryApp.patchId(var1);
      this.patchTouched = true;
      sound(SoundEvents.WOOL_BREAK, 1.3F, 0.6F);
      if (!this.vest) {
         FLPVPatchLayer.setPreview(this.pickPatch);
         if (var1 >= 0) {
            this.say(t("flpv.look.patch.vest"), -3160910);
         }
      } else {
         this.yawGoal = this.turnTo(-14.0F);
         this.flies.add(new LookEditorScreen.Fly(2000 + (var1 >= 0 ? var1 : var2), var1 >= 0));
         if (var1 < 0) {
            FLPVPatchLayer.setPreview("");
         }
      }
   }

   private void bring(int var1) {
      int var2 = 0;

      while (var2 < this.order.length - 1 && this.order[var2] != var1) {
         var2++;
      }

      this.shelfGoal = Mth.clamp(this.shelfGoal, var2 / 2 - 5 + 1, var2 / 2);
   }

   private void scrollShelf(int var1) {
      int var2 = Mth.clamp(this.shelfGoal + var1, 0, Math.max(0, (this.order.length + 1) / 2 - 5));
      if (var2 != this.shelfGoal) {
         this.shelfGoal = var2;
         sound(SoundEvents.IRON_TRAPDOOR_OPEN, 1.7F, 0.12F);
      }
   }

   private void reset() {
      UiSounds.click();
      int var1 = this.wornMask();
      this.edit = new LookData();
      if (var1 >= 0) {
         this.flies.add(new LookEditorScreen.Fly(1000 + var1, false));
      }

      this.syncHsv();
   }

   private void grab(LookEditorScreen.Drag var1, float var2, float var3, float var4, float var5) {
      this.drag = var1;
      this.dragX = var2;
      this.dragW = var3;
      this.dragY = var4;
      this.dragH = var5;
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      return this.drag == LookEditorScreen.Drag.NONE
         ? super.mouseDragged(var1, var3, var5, var6, var8)
         : LockerGuard.act("locker.look.drag", () -> this.dragged(var1, var3));
   }

   private boolean dragged(double var1, double var3) {
      if (this.drag == LookEditorScreen.Drag.ROTATE) {
         this.yaw = this.yaw - (float)(var1 - this.dragLastX) * 720.0F / Math.max(1, this.width);
         this.yawGoal = this.yaw;
         this.dragLastX = var1;
         return true;
      } else {
         this.dragTo(var1, var3);
         return true;
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      this.drag = LookEditorScreen.Drag.NONE;
      return super.mouseReleased(var1, var3, var5);
   }

   private void dragTo(double var1, double var3) {
      if (this.drag == LookEditorScreen.Drag.HEIGHT) {
         LockerScene var10 = LockerScene.get();
         float var11 = 0.1F;
         float var7 = 0.58F;

         for (int var8 = 0; var8 < 20; var8++) {
            float var9 = (var11 + var7) / 2.0F;
            if (var10.at(var10.rightDoor(), var9, 0.775F, 0.0F)[0] < var1) {
               var11 = var9;
            } else {
               var7 = var9;
            }
         }

         int var12 = Math.round(Mth.lerp(clamp01((var11 - 0.1F) / 0.48F), (float)LookData.MIN_CM, (float)LookData.MAX_CM));
         if (var12 != this.edit.height) {
            UiSounds.notch((var12 - LookData.MIN_CM) / (float)(LookData.MAX_CM - LookData.MIN_CM));
         }

         this.edit.height = var12;
         this.sawBody = this.sawBody | this.sawColour;
      } else {
         FLPVPixelCanvas var5 = this.canvas(null);
         float var6 = clamp01((float)((var5.toDesignX(var1) - this.dragX) / this.dragW));
         switch (this.drag) {
            case SV:
               this.val = Mth.lerp(1.0F - clamp01((float)((var5.toDesignY(var3) - this.dragY) / this.dragH)), this.valLo(), this.valHi());
               this.sat = Mth.lerp(var6, this.satLo(this.val), this.satHi(this.val));
               this.setColour(LookData.hsv(this.hue, this.sat, this.val));
               break;
            case HUE:
               this.hue = Mth.lerp(var6, this.hueLo(), this.hueHi());
               if (this.sat < 0.05F) {
                  this.sat = 0.6F;
               }

               this.setColour(LookData.hsv(this.hue, this.sat, this.val));
               break;
            case BUST_SIZE:
               this.edit.bust = Math.round(var6 * 100.0F);
               break;
            case BUST_Y:
               this.edit.bustY = Math.round(Mth.lerp(var6, -10.0F, 10.0F));
               break;
            case BUST_X:
               this.edit.bustX = Math.round(Mth.lerp(var6, -10.0F, 10.0F));
               break;
            case BUST_Z:
               this.edit.bustZ = Math.round(Mth.lerp(var6, -10.0F, 0.0F));
               break;
            case BUST_ROT:
               this.edit.bustRot = Math.round(var6 * 10.0F);
         }
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      return LockerGuard.act("locker.look.scroll", () -> this.scrolled(var1, var3, var5));
   }

   private boolean scrolled(double var1, double var3, double var5) {
      if (this.busy()) {
         return true;
      } else {
         LockerScene var7 = LockerScene.get();
         int var8 = -((int)Math.signum(var5));
         if (this.panel == LookEditorScreen.Panel.NONE && this.homeIn > 0.6F && var7.masks.length >= 10) {
            Matrix4f var9 = new Matrix4f().translation(var7.ax, var7.ay, var7.az);
            if (in(around(var7, var9, 0.0F, 1.28F, var7.w, 2.0F, 0.0F), var1, var3)) {
               this.scrollShelf(var8);
               return true;
            }

            int var10 = (this.patchUp.length + 1) / 2;
            if (var10 > 5 && in(around(var7, var7.leftDoor(), -0.62F, 0.88F, -0.06F, 2.0F, 0.0F), var1, var3)) {
               this.doorGoal = Mth.clamp(this.doorGoal + var8, 0, var10 - 5);
               return true;
            }
         }

         this.zoomGoal = clamp01(this.zoomGoal + (float)Math.signum(var5) * 0.25F);
         return true;
      }
   }

   private long cooldownLeftMs() {
      return Math.max(0L, this.lastSaveMs + 5000L - System.currentTimeMillis());
   }

   private void save() {
      if (!this.waiting) {
         if (this.cooldownLeftMs() > 0L) {
            this.say(t("flpv.look.wait", (this.cooldownLeftMs() + 999L) / 1000L), -1542036);
         } else {
            UiSounds.confirm();
            this.waiting = true;
            this.lastSaveMs = System.currentTimeMillis();
            if (this.patchActive && this.pickSpot != this.patchSpot) {
               int var1 = this.pickSpot;
               AppsClient.send("look", 3, var2x -> {
                  var2x.writeLong(this.wardrobe.asLong());
                  var2x.writeByte(var1);
               });
               this.patchSpot = var1;
            }

            if (this.patchTouched && this.pickPatch != null && !this.pickPatch.equals(InventoryApp.equippedPatch())) {
               String var2 = this.pickPatch;
               AppsClient.send("inv", 3, var1x -> var1x.writeUtf(var2, 64));
            }

            LookData var3 = this.edit.forSex(this.female);
            this.say(t("flpv.look.saving"), -3160910);
            AppsClient.send("look", 1, var2x -> {
               var2x.writeLong(this.wardrobe.asLong());
               var3.write(var2x);
               var3.writeHair(var2x);
            });
         }
      }
   }

   void onResult(boolean var1, String var2) {
      this.waiting = false;
      this.say(t(var2), var1 ? -6565254 : -1542036);
      if (var1) {
         Minecraft.getInstance().player.displayClientMessage(Component.translatable(var2), true);
         this.onClose();
      }
   }

   private void say(String var1, int var2) {
      this.status = var1;
      this.statusColor = var2;
      this.statusUntil = System.currentTimeMillis() + 4000L;
   }

   public void testTab(int var1) {
      switch (var1) {
         case 0:
            this.colourSub = LookEditorScreen.Sub.SKIN;
            this.setView(LookEditorScreen.Cat.BODY, LookEditorScreen.Sub.HEIGHT, null);
            break;
         case 1:
            this.setView(LookEditorScreen.Cat.COLOUR, LookEditorScreen.Sub.EYES, null);
            break;
         case 2:
            this.setView(LookEditorScreen.Cat.COLOUR, LookEditorScreen.Sub.HAIR, null);
            break;
         case 3:
            this.setView(LookEditorScreen.Cat.ACC, LookEditorScreen.Sub.ALL, null);
            break;
         case 4:
            this.setView(LookEditorScreen.Cat.BODY, this.female ? LookEditorScreen.Sub.BUST : LookEditorScreen.Sub.HEIGHT, null);
            break;
         case 5:
         default:
            this.setView(LookEditorScreen.Cat.PATCH, LookEditorScreen.Sub.DRAWN, null);
            break;
         case 6:
            this.hair(LookEditorScreen.Sub.STYLE);
            break;
         case 7:
            this.hair(LookEditorScreen.Sub.BOW);
            break;
         case 8:
            this.hair(LookEditorScreen.Sub.FACE);
            break;
         case 9:
            this.hair(LookEditorScreen.Sub.BEARD);
      }

      this.syncHsv();
   }

   public LookEditorScreen testColour(int var1) {
      this.setColour(var1);
      this.syncHsv();
      return this;
   }

   public void testHair(String var1, int var2, String var3) {
      if (var1 != null) {
         this.style(var1);
      }

      if (var2 > 0) {
         this.face(var2);
      }

      if (var3 != null) {
         this.bow(var3);
      }
   }

   public void testBeard(String var1) {
      this.beard(var1);
   }

   public LookData testEdit() {
      return this.edit;
   }

   public void testYaw(float var1) {
      this.yaw = var1;
      this.yawGoal = var1;
   }

   public float testYawValue() {
      return this.yaw;
   }

   public void testSave() {
      this.save();
   }

   public double[] testPlace(String var1, int var2) {
      LockerScene var3 = LockerScene.get();

      int var4 = switch (var1) {
         case "mask" -> 1000 + this.order[var2];
         case "patch" -> 2000 + var2;
         case "tin" -> 3000 + var2;
         case "hanger" -> 4000 + var2;
         case "ruler" -> 5000;
         default -> 6000;
      };
      float[] var5 = this.boxOf(var3, var4);
      return var5 == null ? null : new double[]{(var5[0] + var5[2]) / 2.0, (var5[1] + var5[3]) / 2.0};
   }

   private static enum Cat {
      ALL,
      BODY,
      COLOUR,
      ACC,
      PATCH;
   }

   private static enum Drag {
      NONE,
      ROTATE,
      HEIGHT,
      SV,
      HUE,
      BUST_SIZE,
      BUST_Y,
      BUST_X,
      BUST_Z,
      BUST_ROT;
   }

   private static final class Fly {
      final int thing;
      final boolean out;
      float t;

      Fly(int var1, boolean var2) {
         this.thing = var1;
         this.out = var2;
      }
   }

   private static enum Panel {
      NONE,
      COLOUR,
      BUST,
      DRAWN,
      HAIR;
   }

   private static enum Sub {
      ALL,
      WORN,
      HEIGHT,
      BUST,
      SKIN,
      EYES,
      HAIR,
      SLOT,
      SHOP,
      ARMOR,
      DRAWN,
      BOW,
      STYLE,
      FACE,
      BEARD;
   }

   private record Zone(float x, float y, float w, float h, Runnable run) {
   }
}
