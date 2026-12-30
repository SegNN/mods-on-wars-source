package com.flpv.client.gui.menu;

import com.flpv.client.FLPVClientData;
import com.flpv.client.ui.FLPVFont;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.UnlockWeaponNodeC2SPacket;
import com.flpv.tech.FLPVWeaponTechRegistry;
import com.flpv.tech.WeaponFaction;
import com.flpv.tech.WeaponResearchNode;
import com.flpv.tech.WeaponSpecialization;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class FLPVArmoryScreen extends FLPVTitleBaseScreen {
   private WeaponFaction selectedFaction = WeaponFaction.RF;
   private WeaponSpecialization selectedSpec = null;
   private float viewX = 0.0F;
   private float viewY = 60.0F;
   private float targetViewX = 0.0F;
   private float targetViewY = 60.0F;
   private float zoom = 0.85F;
   private float targetZoom = 0.85F;
   private boolean isDragging = false;
   private double lastDragMouseX = 0.0;
   private double lastDragMouseY = 0.0;
   private String hoveredNodeId = null;
   private String selectedNodeId = null;
   private String responseMessage = "";
   private boolean responseSuccess = false;
   private long responseMessageTime = 0L;
   private float unlockBtnHoverAnim = 0.0F;
   private float resetBtnHoverAnim = 0.0F;
   private float openAttBtnHoverAnim = 0.0F;
   private float exBtnHoverAnim = 0.0F;
   private float dollarHeaderHoverAnim = 0.0F;
   private WeaponResearchNode contextMenuNode = null;
   private int contextMenuX = 0;
   private int contextMenuY = 0;
   private boolean contextMenuOpen = false;
   private float contextMenuAnim = 0.0F;
   private WeaponResearchNode attachmentModalGunNode = null;
   private float attachmentModalAnim = 0.0F;
   private String hoveredAttachmentId = null;
   private WeaponResearchNode hoveredAttachmentNode = null;
   private float modalCloseBtnHoverAnim = 0.0F;
   private final Map<String, Long> unlockAnimStartTimes = new HashMap<>();
   private static final Map<String, ResourceLocation> TEXTURE_CACHE = new HashMap<>();

   public FLPVArmoryScreen() {
      super(Component.literal("ВООРУЖЕНИЕ"), FLPVTopBar.NavTab.ARMORY);
   }

   @Override
   protected void init() {
      super.init();
      FLPVWeaponTechRegistry.ensureInitialized();
      if (this.selectedNodeId != null && FLPVWeaponTechRegistry.getNode(this.selectedNodeId) == null) {
         this.selectedNodeId = null;
      }
   }

   public void onUnlockResponse(String var1, boolean var2, String var3) {
      this.responseMessage = var3 != null ? var3 : (var2 ? "Успешно изучено!" : "Ошибка");
      this.responseSuccess = var2;
      this.responseMessageTime = System.currentTimeMillis();
      if (var2 && var1 != null) {
         this.unlockAnimStartTimes.put(var1, System.currentTimeMillis());
         Minecraft var4 = Minecraft.getInstance();
         if (var4.player != null) {
            var4.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F));
         }
      }
   }

   @Override
   public boolean isModalActive() {
      return this.attachmentModalAnim > 0.005F && this.attachmentModalGunNode != null
         || this.contextMenuOpen && this.contextMenuAnim > 0.01F && this.contextMenuNode != null;
   }

   @Override
   protected void renderMenuContent(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      PoseStack var7 = var1.pose();
      if (this.isDragging) {
         this.viewX = this.targetViewX;
         this.viewY = this.targetViewY;
      } else {
         this.viewX = FLPVTopBar.lerp(this.viewX, this.targetViewX, 0.35F);
         this.viewY = FLPVTopBar.lerp(this.viewY, this.targetViewY, 0.35F);
      }

      this.zoom = FLPVTopBar.lerp(this.zoom, this.targetZoom, 0.35F);
      this.attachmentModalAnim = FLPVTopBar.lerp(this.attachmentModalAnim, this.attachmentModalGunNode != null ? 1.0F : 0.0F, 0.28F);
      this.contextMenuAnim = FLPVTopBar.lerp(this.contextMenuAnim, this.contextMenuOpen ? 1.0F : 0.0F, 0.3F);
      this.drawTacticalGrid(var1, var2, var3);
      byte var8 = 98;
      byte var9 = 32;
      int var10 = var8 + 14;
      byte var11 = 88;
      short var12 = 480;
      int var13 = var2 - var12 - 54;
      byte var14 = 32;
      int var15 = var10 + var11 + 12;
      int var16 = var13;
      int var17 = var3 - var15 - 24;
      int var18 = var14 + var13 + 18;
      int var20 = var3 - var10 - 24;
      int var21 = var14 + var13 / 2;
      int var22 = var15 + var17 / 2;
      boolean var23 = this.isModalActive();
      int var24 = var23 ? -9999 : var4;
      int var25 = var23 ? -9999 : var5;
      this.renderHeaderArea(var1, var9, var10, var13, var11, var24, var25);
      var1.fill(var14, var15, var14 + var13, var15 + var17, -301529595);
      FLPVMenusDesign.drawOutline(var1, var14, var15, var13, var17, 1, -14607081);
      FLPVMenusDesign.startScissor(this, var14, var15, var14 + var13, var15 + var17);
      this.drawViewportGrid(var1, var14, var15, var13, var17, var21, var22);
      this.hoveredNodeId = null;
      List<WeaponResearchNode> var26 = FLPVWeaponTechRegistry.getNodesByFaction(this.selectedFaction);
      long var27 = System.currentTimeMillis();

      for (WeaponResearchNode var30 : var26) {
         if (var30.parentNodeId() != null && !var30.parentNodeId().isEmpty()) {
            WeaponResearchNode var31 = FLPVWeaponTechRegistry.getNode(var30.parentNodeId());
            if (var31 != null && var31.nodeType() != WeaponResearchNode.NodeType.ATTACHMENT) {
               int var32 = (int)(var21 + (var31.gridX() + this.viewX) * this.zoom);
               int var33 = (int)(var22 + (var31.gridY() + this.viewY) * this.zoom);
               int var34 = (int)(var21 + (var30.gridX() + this.viewX) * this.zoom);
               int var35 = (int)(var22 + (var30.gridY() + this.viewY) * this.zoom);
               int var36 = Math.min(var32, var34);
               int var37 = Math.max(var32, var34);
               int var38 = Math.min(var33, var35);
               int var39 = Math.max(var33, var35);
               if (var37 >= var14 - 20 && var36 <= var14 + var16 + 20 && var39 >= var15 - 20 && var38 <= var15 + var17 + 20) {
                  boolean var40 = FLPVClientData.isNodeUnlocked(var31.id());
                  boolean var41 = FLPVClientData.isNodeUnlocked(var30.id());
                  int var42;
                  int var43;
                  if (var40 && var41) {
                     var42 = this.selectedFaction == WeaponFaction.NATO ? -12877066 : -1096636;
                     var43 = Math.max(2, (int)(4.0F * this.zoom));
                  } else if (var40) {
                     var42 = -4156888;
                     var43 = Math.max(2, (int)(3.0F * this.zoom));
                  } else {
                     var42 = -14080995;
                     var43 = Math.max(1, (int)(2.0F * this.zoom));
                  }

                  Long var44 = this.unlockAnimStartTimes.get(var30.id());
                  float var45 = 1.0F;
                  if (var44 != null) {
                     long var46 = var27 - var44;
                     if (var46 < 1600L) {
                        var45 = Mth.clamp((float)var46 / 1600.0F, 0.05F, 1.0F);
                     }
                  }

                  this.drawAnimatedConnector(var1, var32, var33, var34, var35, var42, var43, var45);
               }
            }
         }
      }

      byte var49 = 76;
      int var50 = (int)(var49 * this.zoom);
      int var51 = var50 / 2;
      boolean var52 = var24 >= var14 && var24 <= var14 + var16 && var25 >= var15 && var25 <= var15 + var17;

      for (WeaponResearchNode var54 : var26) {
         int var55 = (int)(var21 + (var54.gridX() + this.viewX) * this.zoom);
         int var56 = (int)(var22 + (var54.gridY() + this.viewY) * this.zoom);
         if (var54.nodeType() == WeaponResearchNode.NodeType.SPECIALIZATION_HEADER) {
            int var58 = (int)(220.0F * this.zoom);
            int var60 = (int)(38.0F * this.zoom);
            int var62 = var55 - var58 / 2;
            int var64 = var56 - var60 / 2;
            if (var62 + var58 >= var14 && var62 <= var14 + var16 && var64 + var60 >= var15 && var64 <= var15 + var17) {
               boolean var66 = var52 && var24 >= var62 && var24 <= var62 + var58 && var25 >= var64 && var25 <= var64 + var60;
               if (var66) {
                  this.hoveredNodeId = var54.id();
               }

               this.renderSpecializationHeader(var1, var54, var62, var64, var58, var60, var66);
            }
         } else {
            int var57 = var55 - var51;
            int var59 = var56 - var51;
            if (var57 + var50 >= var14 && var57 <= var14 + var16 && var59 + var50 >= var15 && var59 <= var15 + var17) {
               boolean var61 = var52 && var24 >= var57 && var24 <= var57 + var50 && var25 >= var59 && var25 <= var59 + var50;
               if (var61) {
                  this.hoveredNodeId = var54.id();
               }

               boolean var63 = var54.id().equals(this.selectedNodeId);
               boolean var65 = FLPVClientData.isNodeUnlocked(var54.id());
               boolean var67 = !var65 && this.isNodeAvailable(var54);
               Long var68 = this.unlockAnimStartTimes.get(var54.id());
               float var69 = 1.0F;
               float var70 = 0.0F;
               if (var68 != null) {
                  long var71 = var27 - var68;
                  if (var71 < 2400L) {
                     float var48 = (float)var71 / 2400.0F;
                     var69 = 1.0F + (float)Math.sin(var48 * Math.PI * 4.0) * 0.08F * (1.0F - var48);
                     var70 = 1.0F - var48;
                  }
               }

               this.renderTechNode(var1, var54, var57, var59, var50, var61, var63, var65, var67, var69, var70);
            }
         }
      }

      FLPVMenusDesign.endScissor();
      this.renderViewportHudOverlay(var1, var14, var15, var16, var17, var24, var25);
      this.renderInspectorPanel(var1, var18, var10, var12, var20, var24, var25);
      if (System.currentTimeMillis() - this.responseMessageTime < 4500L && !this.responseMessage.isEmpty()) {
         this.renderResponseToast(var1, var2, var3);
      }

      if (this.contextMenuOpen && this.contextMenuAnim > 0.01F && this.contextMenuNode != null) {
         this.renderContextMenu(var1, var2, var3, var4, var5);
      }

      if (this.attachmentModalAnim > 0.005F && this.attachmentModalGunNode != null) {
         this.renderRadialAttachmentOverlay(var1, var2, var3, var4, var5);
      }
   }

   private void renderHeaderArea(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      PoseStack var8 = var1.pose();
      var1.fill(var2, var3, var2 + var4, var3 + var5, -301332217);
      FLPVMenusDesign.drawOutline(var1, var2, var3, var4, var5, 1, -13620959);
      int var9 = this.selectedFaction == WeaponFaction.NATO ? -13994541 : -2937041;
      var1.fill(var2, var3, var2 + 5, var3 + var5, var9);
      int var10 = var3 + 7;
      byte var11 = 32;
      FLPVFont var12 = FLPVFont.get(18.0F);
      String var13 = "ВООРУЖЕНИЕ: " + (this.selectedFaction == WeaponFaction.NATO ? "\ud83d\udd35 СИНИЕ — NATO" : "\ud83d\udd34 КРАСНЫЕ — РФ");
      int var14 = this.selectedFaction == WeaponFaction.NATO ? -10048769 : -39322;
      int var15 = var10 + (var11 - var12.getLineHeight()) / 2 + 1;
      var12.draw(var8, var13, var2 + 16, var15, var14);
      int var16 = 0;
      List<WeaponResearchNode> var17 = FLPVWeaponTechRegistry.getNodesByFaction(this.selectedFaction);
      int var18 = var17.size();

      for (WeaponResearchNode var20 : var17) {
         if (FLPVClientData.isNodeUnlocked(var20.id())) {
            var16++;
         }
      }

      short var74 = 220;
      int var21 = var2 + var4 - var74 - 12;
      var1.fill(var21, var10, var21 + var74, var10 + var11, -15527667);
      FLPVMenusDesign.drawOutline(var1, var21, var10, var74, var11, 1, -14607081);
      FLPVFont var23 = FLPVFont.get(13.5F);
      String var24 = "ОТКРЫТО: " + var16 + " / " + var18;
      var23.draw(var8, var24, var21 + 10, var10 + 9, -2963528);
      String var25 = this.formatNumber(FLPVClientData.dollars) + "$";
      int var26 = var23.width(var25);
      int var27 = var21 + var74 - var26 - 16;
      int var28 = var26 + 12;
      int var29 = var10 + 4;
      int var30 = var11 - 8;
      boolean var31 = var6 >= var27 && var6 <= var27 + var28 && var7 >= var29 && var7 <= var29 + var30;
      this.dollarHeaderHoverAnim = FLPVTopBar.lerp(this.dollarHeaderHoverAnim, var31 ? 1.0F : 0.0F, 0.25F);
      if (this.dollarHeaderHoverAnim > 0.02F) {
         int var32 = FLPVTopBar.interpolateColor(0, -299819753, this.dollarHeaderHoverAnim);
         int var33 = FLPVTopBar.interpolateColor(0, -10496, this.dollarHeaderHoverAnim);
         var1.fill(var27, var29, var27 + var28, var29 + var30, var32);
         FLPVMenusDesign.drawOutline(var1, var27, var29, var28, var30, 1, var33);
      }

      int var75 = FLPVTopBar.interpolateColor(-10496, -1, this.dollarHeaderHoverAnim);
      var23.draw(var8, var25, var21 + var74 - var26 - 10, var10 + 9, var75);
      short var76 = 150;
      int var36 = var21 - var76 - 12;
      int var37 = var36 - var76 - 8;
      boolean var38 = this.selectedFaction == WeaponFaction.RF;
      boolean var39 = var6 >= var37 && var6 <= var37 + var76 && var7 >= var10 && var7 <= var10 + var11;
      int var40 = var38 ? -581299180 : (var39 ? -1439165934 : -2011427314);
      int var41 = var38 ? -48060 : (var39 ? -6737101 : -11919328);
      var1.fill(var37, var10, var37 + var76, var10 + var11, var40);
      FLPVMenusDesign.drawOutline(var1, var37, var10, var76, var11, var38 ? 2 : 1, var41);
      FLPVFont var42 = FLPVFont.get(13.5F);
      String var43 = "\ud83d\udd34 КРАСНЫЕ — РФ";
      var42.drawCentered(var8, var43, var37 + var76 / 2.0F, var10 + (var11 - var42.getLineHeight()) / 2.0F + 1.0F, var38 ? -1 : -3372920);
      boolean var44 = this.selectedFaction == WeaponFaction.NATO;
      boolean var45 = var6 >= var36 && var6 <= var36 + var76 && var7 >= var10 && var7 <= var10 + var11;
      int var46 = var44 ? -582401997 : (var45 ? -1439486684 : -2011424748);
      int var47 = var44 ? -12285697 : (var45 ? -13408615 : -12963288);
      var1.fill(var36, var10, var36 + var76, var10 + var11, var46);
      FLPVMenusDesign.drawOutline(var1, var36, var10, var76, var11, var44 ? 2 : 1, var47);
      String var48 = "\ud83d\udd35 СИНИЕ — NATO";
      var42.drawCentered(var8, var48, var36 + var76 / 2.0F, var10 + (var11 - var42.getLineHeight()) / 2.0F + 1.0F, var44 ? -1 : -3752786);
      int var49 = var3 + 46;
      byte var50 = 34;
      WeaponSpecialization[] var51 = WeaponSpecialization.values();
      int var52 = var51.length + 1;
      byte var53 = 4;
      int var54 = var4 - 24;
      int var55 = (var54 - (var52 - 1) * var53) / var52;
      FLPVFont var56 = FLPVFont.get(11.5F);
      int var57 = var2 + 12;
      boolean var58 = this.selectedSpec == null;
      boolean var59 = var6 >= var57 && var6 <= var57 + var55 && var7 >= var49 && var7 <= var49 + var50;
      int var60 = var58 ? -584243424 : (var59 ? -2011227370 : 1427312909);
      int var61 = var58 ? -2307672 : -14607081;
      var1.fill(var57, var49, var57 + var55, var49 + var50, var60);
      FLPVMenusDesign.drawOutline(var1, var57, var49, var55, var50, var58 ? 2 : 1, var61);
      String var62 = "★ ВСЕ ВЕТВИ";
      int var63 = var56.width(var62);
      var56.draw(var8, var62, var57 + (var55 - var63) / 2, var49 + (var50 - var56.getLineHeight()) / 2, var58 ? -1 : -6383725);
      var57 += var55 + var53;

      for (WeaponSpecialization var67 : var51) {
         boolean var68 = this.selectedSpec == var67;
         boolean var69 = var6 >= var57 && var6 <= var57 + var55 && var7 >= var49 && var7 <= var49 + var50;
         int var70 = var68 ? -584243424 : (var69 ? -2011227370 : 1427312909);
         int var71 = var68 ? -2307672 : (var69 ? -12963288 : -14607081);
         var1.fill(var57, var49, var57 + var55, var49 + var50, var70);
         FLPVMenusDesign.drawOutline(var1, var57, var49, var55, var50, var68 ? 2 : 1, var71);
         String var72 = var67.getShortName();
         int var73 = var56.width(var72);
         var56.draw(var8, var72, var57 + (var55 - var73) / 2, var49 + (var50 - var56.getLineHeight()) / 2, var68 ? -1 : -6383725);
         var57 += var55 + var53;
      }
   }

   private void renderSpecializationHeader(GuiGraphics var1, WeaponResearchNode var2, int var3, int var4, int var5, int var6, boolean var7) {
      PoseStack var8 = var1.pose();
      int var9 = this.selectedFaction == WeaponFaction.NATO ? -12877066 : -1096636;
      int var10 = this.selectedFaction == WeaponFaction.NATO ? -299753960 : -299233778;
      var1.fill(var3, var4, var3 + var5, var4 + var6, var10);
      FLPVMenusDesign.drawOutline(var1, var3, var4, var5, var6, 2, var9);
      var1.fill(var3, var4, var3 + 5, var4 + var6, var9);
      var1.fill(var3 + var5 - 5, var4, var3 + var5, var4 + var6, var9);
      if (var7) {
         var1.fill(var3, var4, var3 + var5, var4 + var6, 587202559);
      }

      FLPVFont var11 = FLPVFont.get(15.0F);
      String var12 = "┌── " + var2.displayName().toUpperCase(Locale.ROOT) + " ──┐";
      int var13 = var11.width(var12);
      var11.draw(var8, var12, var3 + (var5 - var13) / 2, var4 + (var6 - var11.getLineHeight()) / 2, -1);
   }

   private boolean isNodeAvailable(WeaponResearchNode var1) {
      if (!"center_hub".equals(var1.id())
         && !"rf_hub".equals(var1.id())
         && !"nato_hub".equals(var1.id())
         && !"start".equals(var1.id())
         && !var1.isDefaultUnlocked()) {
         int var2 = Math.max(1, 1 + FLPVClientData.clientLevel / 100);
         if (var2 < var1.requiredLevel()) {
            return false;
         } else if (var1.parentNodeId() != null
            && !var1.parentNodeId().isEmpty()
            && !FLPVClientData.isNodeUnlocked(var1.parentNodeId())
            && !"center_hub".equals(var1.parentNodeId())
            && !"rf_hub".equals(var1.parentNodeId())
            && !"nato_hub".equals(var1.parentNodeId())) {
            return false;
         } else {
            if (var1.requiredNodeIds() != null && !var1.requiredNodeIds().isEmpty()) {
               for (String var4 : var1.requiredNodeIds()) {
                  if (var4 != null
                     && !var4.isEmpty()
                     && !FLPVClientData.isNodeUnlocked(var4)
                     && !"center_hub".equals(var4)
                     && !"rf_hub".equals(var4)
                     && !"nato_hub".equals(var4)) {
                     return false;
                  }
               }
            }

            return true;
         }
      } else {
         return true;
      }
   }

   private void renderTechNode(
      GuiGraphics var1, WeaponResearchNode var2, int var3, int var4, int var5, boolean var6, boolean var7, boolean var8, boolean var9, float var10, float var11
   ) {
      PoseStack var12 = var1.pose();
      boolean var13 = var2.isSponsorItem();
      int var14 = var13 ? -14152949 : (var8 ? -15330545 : (var9 ? -15001837 : -16119801));
      int var15 = var7 ? -1 : (var13 ? -52429 : (var8 ? -2307672 : (var9 ? -19712 : -14607081)));
      int var16 = var7 ? 2 : (!var8 && !var13 ? 1 : 2);
      if (var2.nodeType() != WeaponResearchNode.NodeType.CENTER && !"center_hub".equals(var2.id())) {
         if (var11 > 0.01F) {
            int var42 = (int)(6.0F * var10);
            int var45 = (int)(var11 * 255.0F) << 24 | 14469544;
            var1.fill(var3 - var42, var4 - var42, var3 + var5 + var42, var4 + var5 + var42, var45);
         }

         var1.fill(var3, var4, var3 + var5, var4 + var5, var14);
         if (var6) {
            var1.fill(var3, var4, var3 + var5, var4 + var5, var13 ? 872358434 : 587202559);
         }

         FLPVMenusDesign.drawOutline(var1, var3, var4, var5, var5, var16, var15);
         if (!var8 && !var13) {
            FLPVFont var43 = FLPVFont.get(Math.round(Math.max(8.0F, 9.5F * this.zoom)));
            String var46 = "\ud83d\udd12";
            int var48 = Math.max(3, (int)(5.0F * this.zoom));
            int var50 = var43.width(var46);
            var43.draw(var12, var46, var3 + var5 - var50 - var48, var4 + var48, -6251884);
         }

         int var44 = (int)(var5 * 0.52F);
         int var47 = (int)(var5 * 0.28F);
         int var49 = var5 - var44 - var47;
         ResourceLocation var51 = getCachedTexture(var2.displayName(), var2.categoryName());
         ItemStack var52 = var2.getResolvedStack();
         if (!var8 && !var9 && !var13) {
            RenderSystem.setShaderColor(0.35F, 0.35F, 0.35F, 1.0F);
         } else if (var13) {
            RenderSystem.setShaderColor(1.0F, 0.55F, 0.55F, 1.0F);
         } else {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         }

         if (var51 != null) {
            int var53 = (int)(var44 * 0.85F);
            int var56 = var3 + (var5 - var53) / 2;
            int var24 = var4 + (var44 - var53) / 2 + 2;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            var1.blit(var51, var56, var24, 0.0F, 0.0F, var53, var53, var53, var53);
            RenderSystem.disableBlend();
         } else if (var52 != null && !var52.isEmpty()) {
            var12.pushPose();
            float var54 = var44 * 0.8F / 16.0F;
            float var57 = var3 + (var5 - 16.0F * var54) / 2.0F;
            float var59 = var4 + (var44 - 16.0F * var54) / 2.0F + 2.0F;
            var12.translate(var57, var59, 100.0F);
            var12.scale(var54, var54, 1.0F);
            Lighting.setupFor3DItems();
            var1.renderFakeItem(var52, 0, 0);
            var12.popPose();
         }

         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         FLPVFont var55 = FLPVFont.get(Math.round(Math.max(8.0F, 9.5F * this.zoom)));
         List var58 = var55.wrap(var2.displayName(), var5 - 6);
         int var60 = var4 + var44 + 1;
         int var25 = Math.min(2, var58.size());

         for (int var26 = 0; var26 < var25; var26++) {
            String var27 = (String)var58.get(var26);
            int var28 = var55.width(var27);
            int var29 = var7 ? -1 : (var13 ? -26215 : -2963528);
            var55.draw(var12, var27, var3 + (var5 - var28) / 2, var60 + var26 * (var55.getLineHeight() - 1), var29);
         }

         int var61 = var4 + var5 - var49;
         FLPVFont var62 = FLPVFont.get(Math.round(Math.max(7.0F, 8.0F * this.zoom)));
         if (var13) {
            var1.fill(var3 + 1, var61, var3 + var5 - 1, var4 + var5 - 1, -582741743);
            FLPVMenusDesign.drawOutline(var1, var3 + 1, var61, var5 - 2, var49, 1, -52429);
            String var63 = "\ud83d\udd12 В РАЗРАБОТКЕ";
            int var66 = var62.width(var63);
            var62.draw(var12, var63, var3 + (var5 - var66) / 2, var61 + (var49 - var62.getLineHeight()) / 2, -39322);
         } else if (var8) {
            var1.fill(var3 + 1, var61, var3 + var5 - 1, var4 + var5 - 1, -870631397);
            String var64 = "✔ ИЗУЧЕНО";
            int var67 = var62.width(var64);
            var62.draw(var12, var64, var3 + (var5 - var67) / 2, var61 + (var49 - var62.getLineHeight()) / 2, -11141291);
         } else {
            int var65 = Math.max(1, 1 + FLPVClientData.clientLevel / 100);
            boolean var68 = var65 >= var2.requiredLevel();
            boolean var30 = FLPVClientData.dollars >= var2.costDollars();
            int var31 = var9 ? -869981926 : -870771439;
            var1.fill(var3 + 1, var61, var3 + var5 - 1, var4 + var5 - 1, var31);
            String var32 = "УР." + var2.requiredLevel();
            String var33 = this.formatNumber(var2.costDollars()) + "$";
            String var34 = var32 + " • " + var33;
            int var35 = var62.width(var34);
            int var36 = var3 + (var5 - var35) / 2;
            int var37 = var61 + (var49 - var62.getLineHeight()) / 2;
            int var38 = var68 ? -11141291 : -43691;
            int var39 = var30 ? -10496 : -3372920;
            var62.draw(var12, var32, var36, var37, var38);
            int var40 = var62.width(var32);
            var62.draw(var12, " • ", var36 + var40, var37, -10661567);
            int var41 = var62.width(" • ");
            var62.draw(var12, var33, var36 + var40 + var41, var37, var39);
         }
      } else {
         int var17 = -2307672;
         int var18 = var3 + var5 / 2;
         int var19 = var4 + var5 / 2;
         int var20 = (int)(18.0F * this.zoom);
         var1.fill(var3, var4, var3 + var5, var4 + var5, -15330545);
         FLPVMenusDesign.drawOutline(var1, var3, var4, var5, var5, var7 ? 2 : 1, var7 ? -1 : var17);
         var1.fill(var18 - var20, var19, var18, var19 - var20, var17);
         var1.fill(var18, var19 - var20, var18 + var20, var19, var17);
         var1.fill(var18 - var20, var19, var18, var19 + var20, var17);
         var1.fill(var18, var19 + var20, var18 + var20, var19, var17);
         FLPVFont var21 = FLPVFont.get(Math.max(10.0F, 12.0F * this.zoom));
         String var22 = "АРСЕНАЛ";
         int var23 = var21.width(var22);
         var21.draw(var12, var22, var18 - var23 / 2, var4 + var5 - (int)(18.0F * this.zoom), -1);
      }
   }

   private void renderInspectorPanel(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      PoseStack var8 = var1.pose();
      var1.fill(var2, var3, var2 + var4, var3 + var5, -301332217);
      FLPVMenusDesign.drawOutline(var1, var2, var3, var4, var5, 1, -13620959);
      WeaponResearchNode var9 = this.selectedNodeId != null ? FLPVWeaponTechRegistry.getNode(this.selectedNodeId) : null;
      if (var9 == null) {
         FLPVFont var51 = FLPVFont.get(18.0F);
         String var52 = "ВЫБЕРИТЕ ПРЕДМЕТ ДЛЯ ОСМОТРА";
         var51.drawCentered(var8, var52, var2 + var4 / 2.0F, var3 + var5 / 2.0F - var51.getLineHeight() / 2.0F, -7699842);
      } else {
         FLPVFont var10 = FLPVFont.get(24.0F);
         FLPVFont var11 = FLPVFont.get(14.0F);
         FLPVFont var12 = FLPVFont.get(14.0F);
         byte var13 = 22;
         int var14 = var3 + var13;
         String var15 = var9.faction() == WeaponFaction.RF ? "\ud83d\udd34 РФ" : (var9.faction() == WeaponFaction.NATO ? "\ud83d\udd35 NATO" : "★ ОБЩИЙ");
         int var16 = var9.faction() == WeaponFaction.RF ? -39322 : (var9.faction() == WeaponFaction.NATO ? -10048769 : -10496);
         var11.draw(var8, "[" + var15 + "]", var2 + var13, var14, var16);
         int var17 = var11.width("[" + var15 + "]");
         String var18 = "[" + var9.specialization().getDisplayName().toUpperCase(Locale.ROOT) + "]";
         var11.draw(var8, var18, var2 + var13 + var17 + 8, var14, -2307672);
         int var19 = var11.width(var18);
         String var20 = "[" + var9.categoryName().toUpperCase(Locale.ROOT) + "]";
         var11.draw(var8, var20, var2 + var13 + var17 + var19 + 16, var14, -7699842);
         var14 += var11.getLineHeight() + 8;
         var10.draw(var8, var9.displayName(), var2 + var13, var14, -1);
         var14 += var10.getLineHeight() + 14;
         short var21 = 140;
         var1.fill(var2 + var13, var14, var2 + var4 - var13, var14 + var21, -16251131);
         FLPVMenusDesign.drawOutline(var1, var2 + var13, var14, var4 - var13 * 2, var21, 1, -14607081);
         ResourceLocation var22 = getCachedTexture(var9.displayName(), var9.categoryName());
         ItemStack var23 = var9.getResolvedStack();
         if (var22 != null) {
            byte var24 = 120;
            int var25 = var2 + var13 + (var4 - var13 * 2 - var24) / 2;
            int var26 = var14 + (var21 - var24) / 2;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            var1.blit(var22, var25, var26, 0.0F, 0.0F, var24, var24, var24, var24);
            RenderSystem.disableBlend();
         } else if (var23 != null && !var23.isEmpty()) {
            var8.pushPose();
            float var59 = 5.0F;
            float var61 = var2 + var13 + (var4 - var13 * 2 - 16.0F * var59) / 2.0F;
            float var65 = var14 + (var21 - 16.0F * var59) / 2.0F;
            var8.translate(var61, var65, 100.0F);
            var8.scale(var59, var59, 1.0F);
            Lighting.setupFor3DItems();
            var1.renderFakeItem(var23, 0, 0);
            var8.popPose();
         }

         var14 += var21 + 14;
         Map<String, String> var60 = var9.stats();
         if (var60 != null && !var60.isEmpty()) {
            var11.draw(var8, "ТАКТИКО-ТЕХНИЧЕСКИЕ ХАРАКТЕРИСТИКИ", var2 + var13, var14, -7699842);
            var14 += var11.getLineHeight() + 6;

            for (Entry var66 : var60.entrySet()) {
               String var27 = (String)var66.getKey();
               String var28 = (String)var66.getValue();
               var12.draw(var8, var27, var2 + var13, var14, -5530231);
               int var29 = var12.width(var28);
               var12.draw(var8, var28, var2 + var4 - var13 - var29, var14, -1);
               var14 += var12.getLineHeight() + 3;
               int var30 = var4 - var13 * 2;
               var1.fill(var2 + var13, var14, var2 + var13 + var30, var14 + 3, -15001837);
               float var31 = this.parseStatRatio(var28);
               if (var31 > 0.01F) {
                  int var32 = (int)(var30 * var31);
                  var1.fill(var2 + var13, var14, var2 + var13 + var32, var14 + 3, -2307672);
               }

               var14 += 10;
            }

            var14 += 4;
         }

         if (var9.description() != null && !var9.description().isEmpty()) {
            var11.draw(var8, "ОПИСАНИЕ", var2 + var13, var14, -7699842);
            var14 += var11.getLineHeight() + 4;

            for (String var69 : var12.wrap(var9.description(), var4 - var13 * 2)) {
               var12.draw(var8, var69, var2 + var13, var14, -6383725);
               var14 += var12.getLineHeight() + 2;
            }
         }

         int var64 = Math.max(1, 1 + FLPVClientData.clientLevel / 100);
         boolean var68 = FLPVClientData.isNodeUnlocked(var9.id());
         boolean var70 = var9.isDefaultUnlocked();
         boolean var71 = var70 || var64 >= var9.requiredLevel();
         boolean var72 = var70 || FLPVClientData.dollars >= var9.costDollars();
         boolean var73 = true;
         String var74 = "";
         if (var9.parentNodeId() != null
            && !var9.parentNodeId().isEmpty()
            && !FLPVClientData.isNodeUnlocked(var9.parentNodeId())
            && !"center_hub".equals(var9.parentNodeId())
            && !"rf_hub".equals(var9.parentNodeId())
            && !"nato_hub".equals(var9.parentNodeId())) {
            var73 = false;
            WeaponResearchNode var75 = FLPVWeaponTechRegistry.getNode(var9.parentNodeId());
            if (var75 != null) {
               var74 = var75.displayName();
            }
         }

         if (var73 && var9.requiredNodeIds() != null) {
            for (String var33 : var9.requiredNodeIds()) {
               if (var33 != null
                  && !var33.isEmpty()
                  && !FLPVClientData.isNodeUnlocked(var33)
                  && !"center_hub".equals(var33)
                  && !"rf_hub".equals(var33)
                  && !"nato_hub".equals(var33)) {
                  var73 = false;
                  WeaponResearchNode var34 = FLPVWeaponTechRegistry.getNode(var33);
                  if (var34 != null) {
                     var74 = var34.displayName();
                  }
                  break;
               }
            }
         }

         FLPVFont var77 = FLPVFont.get(18.0F);
         FLPVFont var78 = FLPVFont.get(17.0F);
         byte var79 = 122;
         byte var35 = 54;
         int var36 = var4 - var13 * 2;
         int var37 = var2 + var13;
         int var38 = var3 + var5 - var13 - var35;
         int var39 = var38 - 14 - var79;
         byte var40 = 34;
         int var41 = var39 - 8 - var40;
         if (this.isGunNode(var9)) {
            boolean var42 = var6 >= var37 && var6 <= var37 + var36 && var7 >= var41 && var7 <= var41 + var40;
            this.openAttBtnHoverAnim = FLPVTopBar.lerp(this.openAttBtnHoverAnim, var42 ? 1.0F : 0.0F, 0.25F);
            int var43 = FLPVTopBar.interpolateColor(-15198959, -13620959, this.openAttBtnHoverAnim);
            var1.fill(var37, var41, var37 + var36, var41 + var40, var43);
            FLPVMenusDesign.drawOutline(var1, var37, var41, var36, var40, 1, var42 ? -2307672 : -12963288);
            FLPVFont var44 = FLPVFont.get(15.0F);
            String var45 = "⚙  ОТКРЫТЬ ВЕТКУ ОБВЕСОВ  [ПКМ]";
            int var46 = var44.width(var45);
            var44.draw(var8, var45, var37 + (var36 - var46) / 2, var41 + (var40 - var44.getLineHeight()) / 2, -10496);
         }

         boolean var80 = var9.isSponsorItem();
         if (var80) {
            var1.fill(var2 + var13, var39, var2 + var4 - var13, var39 + var79, -299234035);
            FLPVMenusDesign.drawOutline(var1, var2 + var13, var39, var4 - var13 * 2, var79, 2, -52429);
            var77.draw(var8, "\ud83d\udd12 ПРЕДМЕТ В РАЗРАБОТКЕ", var2 + var13 + 16, var39 + 12, -43691);
            String var81 = "Этого предмета пока не существует в игре.";
            String var84 = "Поддержите проект покупкой доната —";
            String var87 = "и мы обязательно закажем его разработку!";
            var78.draw(var8, var81, var2 + var13 + 16, var39 + 38, -26215);
            var78.draw(var8, var84, var2 + var13 + 16, var39 + 60, -26215);
            var78.draw(var8, var87, var2 + var13 + 16, var39 + 84, -10496);
         } else {
            var1.fill(var2 + var13, var39, var2 + var4 - var13, var39 + var79, -15987959);
            FLPVMenusDesign.drawOutline(var1, var2 + var13, var39, var4 - var13 * 2, var79, 2, -12963288);
            var77.draw(var8, "ТРЕБОВАНИЯ ДЛЯ ИССЛЕДОВАНИЯ:", var2 + var13 + 16, var39 + 12, -2307672);
            if (var70) {
               var78.draw(var8, "✔  Уровень игрока: 1 (Базовый комплект)", var2 + var13 + 16, var39 + 38, -11141291);
               var78.draw(var8, "✔  Стоимость: 0$ (Бесплатно)", var2 + var13 + 16, var39 + 64, -11141291);
               var78.draw(var8, "✔  Базовое вооружение специализации", var2 + var13 + 16, var39 + 90, -11141291);
            } else {
               String var82 = "Уровень игрока:  " + var9.requiredLevel() + "  (Ваш уровень: " + var64 + ")";
               var78.draw(var8, (var71 ? "✔  " : "✖  ") + var82, var2 + var13 + 16, var39 + 38, var71 ? -11141291 : -43691);
               String var85 = "Стоимость:  " + this.formatNumber(var9.costDollars()) + "$  (У вас: " + this.formatNumber(FLPVClientData.dollars) + "$)";
               var78.draw(var8, (var72 ? "✔  " : "✖  ") + var85, var2 + var13 + 16, var39 + 64, var72 ? -11141291 : -43691);
               String var88 = var73 ? "✔  Предшествующие узлы ветки исследованы" : "✖  Требуется изучить: " + (var74.isEmpty() ? "предыдущий узел" : var74);
               var78.draw(var8, var88, var2 + var13 + 16, var39 + 90, var73 ? -11141291 : -43691);
            }
         }

         boolean var83 = !var80 && !var68 && var71 && var73 && var72;
         boolean var86 = var6 >= var37 && var6 <= var37 + var36 && var7 >= var38 && var7 <= var38 + var35;
         this.unlockBtnHoverAnim = FLPVTopBar.lerp(this.unlockBtnHoverAnim, var83 && var86 ? 1.0F : 0.0F, 0.25F);
         int var47;
         String var48;
         int var89;
         int var90;
         if (var80) {
            var89 = var86 ? -10873579 : -12775922;
            var90 = -48060;
            var47 = -26215;
            var48 = "\ud83d\udd12 ПРЕДМЕТ В РАЗРАБОТКЕ (ПОДДЕРЖАТЬ ПРОЕКТ)";
         } else if (var68 || var70) {
            var89 = -15457260;
            var90 = -13737170;
            var47 = -11141291;
            var48 = "✔ ИССЛЕДОВАНО И ДОСТУПНО";
         } else if (var83) {
            var89 = FLPVTopBar.interpolateColor(-2307672, -1386052, this.unlockBtnHoverAnim);
            var90 = -990520;
            var47 = -1;
            var48 = "ИССЛЕДОВАТЬ ЗА " + this.formatNumber(var9.costDollars()) + "$ (ТРЕБ. УР. " + var9.requiredLevel() + ")";
         } else if (!var73) {
            var89 = -15001837;
            var90 = -14080995;
            var47 = -7699842;
            var48 = "ЗАКРЫТО (ИЗУЧИТЕ ПРЕДЫДУЩИЕ УЗЛЫ)";
         } else if (!var71) {
            var89 = -14412780;
            var90 = -11394012;
            var47 = -39322;
            var48 = "ТРЕБУЕТСЯ УРОВЕНЬ " + var9.requiredLevel() + " (ЦЕНА " + this.formatNumber(var9.costDollars()) + "$)";
         } else {
            var89 = -14412780;
            var90 = -11394012;
            var47 = -39322;
            var48 = "НЕДОСТАТОЧНО ДОЛЛАРОВ (" + this.formatNumber(var9.costDollars()) + "$ • УР. " + var9.requiredLevel() + ")";
         }

         var1.fill(var37, var38, var37 + var36, var38 + var35, var89);
         FLPVMenusDesign.drawOutline(var1, var37, var38, var36, var35, 2, var90);
         FLPVFont var49 = FLPVFont.get(20.0F);
         int var50 = var49.width(var48);
         var49.draw(var8, var48, var37 + (var36 - var50) / 2, var38 + (var35 - var49.getLineHeight()) / 2, var47);
      }
   }

   private void renderViewportHudOverlay(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      PoseStack var8 = var1.pose();
      FLPVFont var9 = FLPVFont.get(14.0F);
      String var10 = "[ЛКМ / СКМ] Перемещение  •  [ПКМ по оружию] Меню обвесов  •  [Колесико] Масштаб  •  [R] Сброс";
      var9.draw(var8, var10, var2 + 16, var3 + var5 - 22, -7699842);
      String var11 = String.format(Locale.US, "%.0f%%", this.zoom * 100.0F);
      int var12 = var9.width(var11);
      var1.fill(var2 + var4 - 160 - var12 - 16, var3 + var5 - 36, var2 + var4 - 160 - 8, var3 + var5 - 14, -1441591027);
      FLPVMenusDesign.drawOutline(var1, var2 + var4 - 160 - var12 - 16, var3 + var5 - 36, var12 + 8, 22, 1, -14607081);
      var9.draw(var8, var11, var2 + var4 - 160 - var12 - 12, var3 + var5 - 31, -2307672);
      short var13 = 140;
      byte var14 = 32;
      int var15 = var2 + var4 - var13 - 14;
      int var16 = var3 + var5 - var14 - 14;
      boolean var17 = var6 >= var15 && var6 <= var15 + var13 && var7 >= var16 && var7 <= var16 + var14;
      this.resetBtnHoverAnim = FLPVTopBar.lerp(this.resetBtnHoverAnim, var17 ? 1.0F : 0.0F, 0.25F);
      int var18 = FLPVTopBar.interpolateColor(-15001837, -14541288, this.resetBtnHoverAnim);
      var1.fill(var15, var16, var15 + var13, var16 + var14, var18);
      FLPVMenusDesign.drawOutline(var1, var15, var16, var13, var14, 1, -12963288);
      String var19 = "⟲ Сбросить вид";
      int var20 = var9.width(var19);
      var9.draw(var8, var19, var15 + (var13 - var20) / 2, var16 + (var14 - var9.getLineHeight()) / 2, -1);
   }

   private void renderResponseToast(GuiGraphics var1, int var2, int var3) {
      PoseStack var4 = var1.pose();
      FLPVFont var5 = FLPVFont.get(18.0F);
      int var6 = var5.width(this.responseMessage) + 40;
      byte var7 = 40;
      int var8 = (var2 - var6) / 2;
      int var9 = var3 - 100;
      int var10 = this.responseSuccess ? -300533738 : -297528300;
      int var11 = this.responseSuccess ? -11751600 : -48060;
      var1.fill(var8, var9, var8 + var6, var9 + var7, var10);
      FLPVMenusDesign.drawOutline(var1, var8, var9, var6, var7, 1, var11);
      var5.draw(var4, this.responseMessage, var8 + 20, var9 + (var7 - var5.getLineHeight()) / 2, -1);
   }

   private void renderContextMenu(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      if (this.contextMenuNode != null) {
         PoseStack var6 = var1.pose();
         short var7 = 190;
         byte var8 = 80;
         int var9 = Math.min(this.contextMenuX, var2 - var7 - 10);
         int var10 = Math.min(this.contextMenuY, var3 - var8 - 10);
         var6.pushPose();
         var6.translate(0.0F, 0.0F, 300.0F);
         float var11 = 0.95F + 0.05F * this.contextMenuAnim;
         var6.translate(var9 + var7 / 2.0F, var10 + var8 / 2.0F, 0.0F);
         var6.scale(var11, var11, 1.0F);
         var6.translate(-(var9 + var7 / 2.0F), -(var10 + var8 / 2.0F), 0.0F);
         var1.fill(var9, var10, var9 + var7, var10 + var8, -132968179);
         FLPVMenusDesign.drawOutline(var1, var9, var10, var7, var8, 1, -2307672);
         FLPVFont var12 = FLPVFont.get(13.5F);
         FLPVFont var13 = FLPVFont.get(11.0F);
         var1.fill(var9, var10, var9 + var7, var10 + 18, -585361388);
         var13.draw(var6, "ДЕРЕВО МОДИФИКАЦИЙ", var9 + 8, var10 + 4, -2307672);
         int var14 = var10 + 22;
         byte var15 = 24;
         boolean var16 = var4 >= var9 + 4 && var4 <= var9 + var7 - 4 && var5 >= var14 && var5 <= var14 + var15;
         var1.fill(var9 + 4, var14, var9 + var7 - 4, var14 + var15, var16 ? -584046303 : -1441065197);
         FLPVMenusDesign.drawOutline(var1, var9 + 4, var14, var7 - 8, var15, 1, var16 ? -10496 : -13620959);
         var12.draw(var6, "⚙  ВЕТКА ОБВЕСОВ", var9 + 12, var14 + 5, var16 ? -10496 : -2041141);
         int var17 = var10 + 50;
         boolean var18 = var4 >= var9 + 4 && var4 <= var9 + var7 - 4 && var5 >= var17 && var5 <= var17 + var15;
         boolean var19 = FLPVClientData.isNodeUnlocked(this.contextMenuNode.id());
         var1.fill(var9 + 4, var17, var9 + var7 - 4, var17 + var15, var18 ? -585032425 : -1441065197);
         FLPVMenusDesign.drawOutline(var1, var9 + 4, var17, var7 - 8, var15, 1, var18 ? -1 : -13620959);
         String var20 = var19 ? "✔  ОСМОТРЕТЬ В ПАНЕЛИ" : "⚡  ИССЛЕДОВАТЬ В ПАНЕЛИ";
         var12.draw(var6, var20, var9 + 12, var17 + 5, var19 ? -11141291 : (var18 ? -1 : -5530231));
         var6.popPose();
      }
   }

   private boolean handleContextMenuClick(int var1, int var2, int var3, int var4) {
      if (this.contextMenuOpen && this.contextMenuNode != null) {
         short var5 = 190;
         byte var6 = 80;
         int var7 = Math.min(this.contextMenuX, var3 - var5 - 10);
         int var8 = Math.min(this.contextMenuY, var4 - var6 - 10);
         int var9 = var8 + 22;
         byte var10 = 24;
         if (var1 >= var7 + 4 && var1 <= var7 + var5 - 4 && var2 >= var9 && var2 <= var9 + var10) {
            this.openAttachmentModal(this.contextMenuNode);
            this.closeContextMenu();
            return true;
         } else {
            int var11 = var8 + 50;
            if (var1 >= var7 + 4 && var1 <= var7 + var5 - 4 && var2 >= var11 && var2 <= var11 + var10) {
               this.selectedNodeId = this.contextMenuNode.id();
               this.closeContextMenu();
               this.playClickSound();
               return true;
            } else {
               this.closeContextMenu();
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private void closeContextMenu() {
      this.contextMenuOpen = false;
      this.contextMenuNode = null;
   }

   private boolean isGunNode(WeaponResearchNode var1) {
      return var1 == null
         ? false
         : var1.nodeType() == WeaponResearchNode.NodeType.PRIMARY_GUN
            || var1.nodeType() == WeaponResearchNode.NodeType.PISTOL
            || var1.nodeType() == WeaponResearchNode.NodeType.SHOTGUN
            || var1.itemResId() != null && var1.itemResId().startsWith("gun:")
            || !FLPVWeaponTechRegistry.getAttachmentsForGun(var1.id()).isEmpty();
   }

   private void openAttachmentModal(WeaponResearchNode var1) {
      if (var1.nodeType() == WeaponResearchNode.NodeType.ATTACHMENT && var1.parentNodeId() != null) {
         WeaponResearchNode var2 = FLPVWeaponTechRegistry.getNode(var1.parentNodeId());
         if (var2 != null) {
            this.attachmentModalGunNode = var2;
            this.selectedNodeId = var1.id();
            this.playClickSound();
            return;
         }
      }

      this.attachmentModalGunNode = var1;
      this.selectedNodeId = var1.id();
      this.closeContextMenu();
      this.playClickSound();
   }

   private void closeAttachmentModal() {
      this.attachmentModalGunNode = null;
      this.hoveredAttachmentNode = null;
      this.hoveredAttachmentId = null;
      this.playClickSound();
   }

   private void playClickSound() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null) {
         var1.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      }
   }

   private void renderRadialAttachmentOverlay(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      if (this.attachmentModalGunNode != null) {
         PoseStack var6 = var1.pose();
         var1.flush();
         RenderSystem.disableDepthTest();
         int var7 = (int)(252.0F * this.attachmentModalAnim);
         var1.fill(0, 0, var2, var3, var7 << 24 | 328707);
         var6.pushPose();
         var6.translate(0.0F, 0.0F, 500.0F);
         float var8 = 0.94F + 0.06F * this.attachmentModalAnim;
         var6.translate(var2 / 2.0F, var3 / 2.0F, 0.0F);
         var6.scale(var8, var8, 1.0F);
         var6.translate(-var2 / 2.0F, -var3 / 2.0F, 0.0F);
         int var9 = Math.min(1240, var2 - 20);
         int var10 = Math.min(800, var3 - 20);
         int var11 = (var2 - var9) / 2;
         int var12 = (var3 - var10) / 2;
         int var13 = this.attachmentModalGunNode.faction() == WeaponFaction.NATO ? -12877066 : -1096636;
         var1.fill(var11, var12, var11 + var9, var12 + var10, -66451193);
         FLPVMenusDesign.drawOutline(var1, var11, var12, var9, var10, 2, var13);
         var1.fill(var11, var12, var11 + 6, var12 + var10, var13);
         FLPVFont var14 = FLPVFont.get(22.0F);
         FLPVFont var15 = FLPVFont.get(14.0F);
         FLPVFont var16 = FLPVFont.get(12.5F);
         String var17 = "МОДИФИКАЦИИ И ОБВЕСЫ: " + this.attachmentModalGunNode.displayName().toUpperCase(Locale.ROOT);
         var14.draw(var6, var17, var11 + 20, var12 + 14, -1);
         String var18 = "4-позиционная тактическая схема  •  [ЛКМ] Исследовать  •  [ПКМ] или [ESC] Закрыть";
         var15.draw(var6, var18, var11 + 20, var12 + 38, -6383725);
         short var19 = 180;
         byte var20 = 30;
         int var21 = var11 + var9 - var19 - 60;
         int var22 = var12 + 14;
         var1.fill(var21, var22, var21 + var19, var22 + var20, -300740339);
         FLPVMenusDesign.drawOutline(var1, var21, var22, var19, var20, 1, -14607081);
         String var23 = this.formatNumber(FLPVClientData.dollars) + "$";
         int var24 = var15.width(var23);
         var15.draw(var6, var23, var21 + (var19 - var24) / 2, var22 + 8, -10496);
         byte var25 = 34;
         byte var26 = 34;
         int var27 = var11 + var9 - var25 - 14;
         int var28 = var12 + 12;
         boolean var29 = var4 >= var27 && var4 <= var27 + var25 && var5 >= var28 && var5 <= var28 + var26;
         this.modalCloseBtnHoverAnim = FLPVTopBar.lerp(this.modalCloseBtnHoverAnim, var29 ? 1.0F : 0.0F, 0.25F);
         int var30 = FLPVTopBar.interpolateColor(-1440083438, -293070310, this.modalCloseBtnHoverAnim);
         var1.fill(var27, var28, var27 + var25, var28 + var26, var30);
         FLPVMenusDesign.drawOutline(var1, var27, var28, var25, var26, 1, var29 ? -43691 : -8969694);
         byte var31 = 10;
         int var32 = var29 ? -1 : -1140327;

         for (int var33 = 0; var33 <= var25 - var31 * 2; var33++) {
            var1.fill(var27 + var31 + var33, var28 + var31 + var33, var27 + var31 + var33 + 2, var28 + var31 + var33 + 2, var32);
            var1.fill(var27 + var25 - var31 - var33 - 2, var28 + var31 + var33, var27 + var25 - var31 - var33, var28 + var31 + var33 + 2, var32);
         }

         var1.fill(var11 + 12, var12 + 58, var11 + var9 - 12, var12 + 59, -14607081);
         int var53 = var11 + var9 / 2;
         int var34 = var12 + var10 / 2 + 18;
         List<WeaponResearchNode> var35 = FLPVWeaponTechRegistry.getAttachmentsForGun(this.attachmentModalGunNode.id());
         ArrayList var36 = new ArrayList();
         ArrayList var37 = new ArrayList();
         ArrayList var38 = new ArrayList();
         ArrayList var39 = new ArrayList();

         for (WeaponResearchNode var41 : var35) {
            FLPVWeaponTechRegistry.AttachmentDirection var42 = FLPVWeaponTechRegistry.getAttachmentDirection(var41);
            switch (var42) {
               case TOP:
                  var36.add(var41);
                  break;
               case BOTTOM:
                  var37.add(var41);
                  break;
               case RIGHT:
                  var38.add(var41);
                  break;
               case LEFT:
                  var39.add(var41);
            }
         }

         this.hoveredAttachmentId = null;
         this.hoveredAttachmentNode = null;
         byte var54 = 70;
         this.renderCompassBranch(
            var1, var6, var36, var53, var34 - var54, var53, var34 - 210, 0, -1, FLPVWeaponTechRegistry.AttachmentDirection.TOP.getTitle(), var4, var5, true
         );
         this.renderCompassBranch(
            var1, var6, var37, var53, var34 + var54, var53, var34 + 200, 0, 1, FLPVWeaponTechRegistry.AttachmentDirection.BOTTOM.getTitle(), var4, var5, true
         );
         this.renderCompassBranch(
            var1, var6, var38, var53 + var54, var34, var53 + 260, var34, 1, 0, FLPVWeaponTechRegistry.AttachmentDirection.RIGHT.getTitle(), var4, var5, false
         );
         this.renderCompassBranch(
            var1, var6, var39, var53 - var54, var34, var53 - 260, var34, -1, 0, FLPVWeaponTechRegistry.AttachmentDirection.LEFT.getTitle(), var4, var5, false
         );
         short var55 = 140;
         int var56 = var53 - var55 / 2;
         int var43 = var34 - var55 / 2;
         boolean var44 = FLPVClientData.isNodeUnlocked(this.attachmentModalGunNode.id());
         var1.fill(var56, var43, var56 + var55, var43 + var55, -15527667);
         FLPVMenusDesign.drawOutline(var1, var56, var43, var55, var55, 2, var13);
         FLPVMenusDesign.drawOutline(var1, var56 + 3, var43 + 3, var55 - 6, var55 - 6, 1, 1157627903);
         ResourceLocation var45 = getCachedTexture(this.attachmentModalGunNode.displayName(), this.attachmentModalGunNode.categoryName());
         ItemStack var46 = this.attachmentModalGunNode.getResolvedStack();
         if (var45 != null) {
            byte var47 = 104;
            int var48 = var56 + (var55 - var47) / 2;
            int var49 = var43 + 8;
            RenderSystem.enableBlend();
            var1.blit(var45, var48, var49, 0.0F, 0.0F, var47, var47, var47, var47);
            RenderSystem.disableBlend();
         } else if (var46 != null && !var46.isEmpty()) {
            var6.pushPose();
            float var57 = 5.2F;
            float var59 = var56 + (var55 - 16.0F * var57) / 2.0F;
            float var61 = var43 + 12;
            var6.translate(var59, var61, 100.0F);
            var6.scale(var57, var57, 1.0F);
            Lighting.setupFor3DItems();
            var1.renderFakeItem(var46, 0, 0);
            var6.popPose();
         }

         FLPVFont var58 = FLPVFont.get(14.0F);
         int var60 = var58.width(this.attachmentModalGunNode.displayName());
         var58.draw(var6, this.attachmentModalGunNode.displayName(), var56 + (var55 - var60) / 2, var43 + var55 - 34, -1);
         byte var62 = 18;
         int var50 = var43 + var55 - 20;
         String var51 = var44 ? "✔ ДОСТУПНО" : "\ud83d\udd12 НЕ ИЗУЧЕНО";
         int var52 = var16.width(var51);
         var1.fill(var56 + 4, var50, var56 + var55 - 4, var50 + var62, var44 ? -585418725 : -583525862);
         var16.draw(var6, var51, var56 + (var55 - var52) / 2, var50 + 3, var44 ? -11141291 : -39322);
         if (this.hoveredAttachmentNode != null) {
            this.renderAttachmentTooltip(var1, this.hoveredAttachmentNode, var4, var5, var2, var3);
         }

         RenderSystem.enableDepthTest();
         var6.popPose();
      }
   }

   private void renderCompassBranch(
      GuiGraphics var1,
      PoseStack var2,
      List<WeaponResearchNode> var3,
      int var4,
      int var5,
      int var6,
      int var7,
      int var8,
      int var9,
      String var10,
      int var11,
      int var12,
      boolean var13
   ) {
      FLPVFont var14 = FLPVFont.get(16.0F);
      FLPVFont var15 = FLPVFont.get(13.5F);
      FLPVFont var16 = FLPVFont.get(12.0F);
      byte var17 = 120;
      int var18 = var17 / 2;
      if (!var3.isEmpty()) {
         int var19 = var6;
         int var20 = var9 < 0 ? var7 - 84 : (var9 > 0 ? var7 + 84 : var7 - 84);
         if (var8 != 0) {
            var19 = var6 + var8 * 20;
         }

         int var21 = var14.width(var10) + 28;
         byte var22 = 26;
         var1.fill(var19 - var21 / 2, var20, var19 + var21 / 2, var20 + var22, -300346095);
         FLPVMenusDesign.drawOutline(var1, var19 - var21 / 2, var20, var21, var22, 1, -2307672);
         var14.draw(var2, var10, var19 - (var21 - 28) / 2, var20 + 5, -2307672);
         int var23 = var3.size();
         short var24 = 135;

         for (int var25 = 0; var25 < var23 && var25 < 2; var25++) {
            WeaponResearchNode var26 = (WeaponResearchNode)var3.get(var25);
            int var27;
            int var28;
            if (var13) {
               if (var23 == 1) {
                  var27 = var6 - var18;
                  var28 = var7 - var18;
               } else {
                  int var29 = var25 == 0 ? -72 : 72;
                  var27 = var6 + var29 - var18;
                  var28 = var7 - var18;
               }
            } else {
               var27 = var6 + var25 * var8 * var24 - var18;
               var28 = var7 - var18;
            }

            int var53 = var27 + var18;
            int var30 = var28 + var18;
            boolean var31 = FLPVClientData.isNodeUnlocked(var26.id());
            int var32 = var31 ? -11751600 : -13620959;
            int var33 = var31 ? 2 : 1;
            if (var4 == var53) {
               int var34 = Math.min(var5, var30);
               int var35 = Math.max(var5, var30);
               var1.fill(var4 - var33 / 2, var34, var4 + var33 / 2 + 1, var35, var32);
            } else if (var5 == var30) {
               int var54 = Math.min(var4, var53);
               int var57 = Math.max(var4, var53);
               var1.fill(var54, var5 - var33 / 2, var57, var5 + var33 / 2 + 1, var32);
            } else {
               int var55 = var4 + (var53 - var4) / 2;
               int var58 = Math.min(var4, var55);
               int var36 = Math.max(var4, var55);
               var1.fill(var58, var5 - var33 / 2, var36, var5 + var33 / 2 + 1, var32);
               int var37 = Math.min(var5, var30);
               int var38 = Math.max(var5, var30);
               var1.fill(var55 - var33 / 2, var37, var55 + var33 / 2 + 1, var38, var32);
               int var39 = Math.min(var55, var53);
               int var40 = Math.max(var55, var53);
               var1.fill(var39, var30 - var33 / 2, var40, var30 + var33 / 2 + 1, var32);
            }

            boolean var56 = var11 >= var27 && var11 <= var27 + var17 && var12 >= var28 && var12 <= var28 + var17;
            if (var56) {
               this.hoveredAttachmentId = var26.id();
               this.hoveredAttachmentNode = var26;
            }

            int var59 = Math.max(1, 1 + FLPVClientData.clientLevel / 100);
            boolean var60 = var59 >= var26.requiredLevel();
            boolean var61 = FLPVClientData.isNodeUnlocked(this.attachmentModalGunNode.id());
            boolean var62 = !var31 && var60 && var61;
            int var63 = var31 ? -15459308 : (var62 ? -15001837 : -15987959);
            int var64 = var56 ? -1 : (var31 ? -11751600 : (var62 ? -2307672 : -14607081));
            var1.fill(var27, var28, var27 + var17, var28 + var17, var63);
            FLPVMenusDesign.drawOutline(var1, var27, var28, var17, var17, var56 ? 2 : 1, var64);
            List var41 = var15.wrap(var26.displayName(), var17 - 8);
            if (!var41.isEmpty()) {
               String var42 = (String)var41.get(0);
               int var43 = var15.width(var42);
               var15.draw(var2, var42, var27 + (var17 - var43) / 2, var28 + 8, var56 ? -1 : -2174013);
            }

            ResourceLocation var65 = getCachedTexture(var26.displayName(), var26.categoryName());
            ItemStack var66 = var26.getResolvedStack();
            if (var65 != null) {
               byte var44 = 64;
               int var45 = var27 + (var17 - var44) / 2;
               int var46 = var28 + 28;
               RenderSystem.enableBlend();
               var1.blit(var65, var45, var46, 0.0F, 0.0F, var44, var44, var44, var44);
               RenderSystem.disableBlend();
            } else if (var66 != null && !var66.isEmpty()) {
               var2.pushPose();
               float var67 = 3.6F;
               float var69 = var27 + (var17 - 16.0F * var67) / 2.0F;
               float var71 = var28 + 30;
               var2.translate(var69, var71, 100.0F);
               var2.scale(var67, var67, 1.0F);
               Lighting.setupFor3DItems();
               var1.renderFakeItem(var66, 0, 0);
               var2.popPose();
            }

            byte var68 = 20;
            int var70 = var28 + var17 - var68 - 5;
            if (var31) {
               var1.fill(var27 + 4, var70, var27 + var17 - 4, var70 + var68, -585418725);
               FLPVMenusDesign.drawOutline(var1, var27 + 4, var70, var17 - 8, var68, 1, -11751600);
               String var72 = "✔ ИЗУЧЕНО";
               int var47 = var16.width(var72);
               var16.draw(var2, var72, var27 + (var17 - var47) / 2, var70 + 4, -11141291);
            } else {
               boolean var73 = var59 >= var26.requiredLevel();
               boolean var74 = FLPVClientData.dollars >= var26.costDollars();
               int var48 = var62 ? -584769254 : -585558767;
               int var49 = var73 ? (var74 ? -990520 : -9808329) : -10083806;
               var1.fill(var27 + 4, var70, var27 + var17 - 4, var70 + var68, var48);
               FLPVMenusDesign.drawOutline(var1, var27 + 4, var70, var17 - 8, var68, 1, var49);
               String var50 = "УР." + var26.requiredLevel() + " • " + this.formatNumber(var26.costDollars()) + "$";
               int var51 = var16.width(var50);
               int var52 = !var73 ? -43691 : (var74 ? -10496 : -2062200);
               var16.draw(var2, var50, var27 + (var17 - var51) / 2, var70 + 4, var52);
            }
         }
      }
   }

   private void renderAttachmentTooltip(GuiGraphics var1, WeaponResearchNode var2, int var3, int var4, int var5, int var6) {
      PoseStack var7 = var1.pose();
      FLPVFont var8 = FLPVFont.get(15.0F);
      FLPVFont var9 = FLPVFont.get(13.0F);
      short var10 = 260;
      byte var11 = 120;
      int var12 = var3 + 16;
      int var13 = var4 + 16;
      if (var12 + var10 > var5 - 10) {
         var12 = var3 - var10 - 10;
      }

      if (var13 + var11 > var6 - 10) {
         var13 = var4 - var11 - 10;
      }

      var7.pushPose();
      var7.translate(0.0F, 0.0F, 400.0F);
      var1.fill(var12, var13, var12 + var10, var13 + var11, -132968179);
      FLPVMenusDesign.drawOutline(var1, var12, var13, var10, var11, 1, -2307672);
      int var14 = var13 + 8;
      var8.draw(var7, var2.displayName(), var12 + 10, var14, -1);
      var14 += var8.getLineHeight() + 3;
      var9.draw(var7, "[" + var2.categoryName().toUpperCase(Locale.ROOT) + "]", var12 + 10, var14, -2307672);
      var14 += var9.getLineHeight() + 4;
      Map<String, String> var15 = var2.stats();
      if (var15 != null && !var15.isEmpty()) {
         for (Entry var26 : var15.entrySet()) {
            String var18 = "• " + (String)var26.getKey() + ": " + (String)var26.getValue();
            var9.draw(var7, var18, var12 + 10, var14, -2963528);
            var14 += var9.getLineHeight() + 1;
         }
      } else if (var2.description() != null && !var2.description().isEmpty()) {
         List var16 = var9.wrap(var2.description(), var10 - 20);

         for (int var17 = 0; var17 < Math.min(2, var16.size()); var17++) {
            var9.draw(var7, (String)var16.get(var17), var12 + 10, var14, -6383725);
            var14 += var9.getLineHeight() + 1;
         }
      }

      boolean var25 = FLPVClientData.isNodeUnlocked(var2.id());
      int var27 = Math.max(1, 1 + FLPVClientData.clientLevel / 100);
      boolean var28 = var27 >= var2.requiredLevel();
      boolean var19 = FLPVClientData.dollars >= var2.costDollars();
      String var20;
      int var21;
      if (var25) {
         var20 = "✔ ИЗУЧЕНО И ГОТОВО К УСТАНОВКЕ";
         var21 = -11141291;
      } else {
         var20 = "ЦЕНА: " + this.formatNumber(var2.costDollars()) + "$  •  ТРЕБ. УРОВЕНЬ: " + var2.requiredLevel() + " (Ваш: " + var27 + ")";
         var21 = !var28 ? -43691 : (var19 ? -10496 : -2062200);
      }

      var9.draw(var7, var20, var12 + 10, var13 + var11 - 20, var21);
      var7.popPose();
   }

   private boolean handleAttachmentModalClick(int var1, int var2, int var3, int var4) {
      if (this.attachmentModalGunNode == null) {
         return false;
      } else {
         int var5 = Math.min(1240, var3 - 20);
         int var6 = Math.min(800, var4 - 20);
         int var7 = (var3 - var5) / 2;
         int var8 = (var4 - var6) / 2;
         byte var9 = 34;
         byte var10 = 34;
         int var11 = var7 + var5 - var9 - 14;
         int var12 = var8 + 12;
         if (var1 >= var11 && var1 <= var11 + var9 && var2 >= var12 && var2 <= var12 + var10) {
            this.closeAttachmentModal();
            return true;
         } else if (var1 >= var7 && var1 <= var7 + var5 && var2 >= var8 && var2 <= var8 + var6) {
            if (this.hoveredAttachmentId != null) {
               WeaponResearchNode var13 = FLPVWeaponTechRegistry.getNode(this.hoveredAttachmentId);
               if (var13 != null) {
                  boolean var14 = FLPVClientData.isNodeUnlocked(var13.id());
                  int var15 = Math.max(1, 1 + FLPVClientData.clientLevel / 100);
                  boolean var16 = var15 >= var13.requiredLevel();
                  boolean var17 = FLPVClientData.dollars >= var13.costDollars();
                  boolean var18 = FLPVClientData.isNodeUnlocked(this.attachmentModalGunNode.id());
                  if (!var14 && var18 && var16 && var17) {
                     FLPVNetwork.sendToServerSafe(new UnlockWeaponNodeC2SPacket(var13.id()));
                     this.selectedNodeId = var13.id();
                     this.playClickSound();
                     return true;
                  }
               }
            }

            return true;
         } else {
            this.closeAttachmentModal();
            return true;
         }
      }
   }

   @Override
   protected boolean onMenuMouseClicked(int var1, int var2, int var3) {
      float var4 = this.getScale();
      int var5 = (int)(this.width / var4);
      int var6 = (int)(this.height / var4);
      if (this.attachmentModalGunNode != null && this.attachmentModalAnim > 0.05F) {
         if (var3 == 1) {
            this.closeAttachmentModal();
            return true;
         } else {
            return var3 == 0 ? this.handleAttachmentModalClick(var1, var2, var5, var6) : true;
         }
      } else {
         if (this.contextMenuOpen && this.contextMenuAnim > 0.05F) {
            if (var3 == 0) {
               return this.handleContextMenuClick(var1, var2, var5, var6);
            }

            if (var3 == 1) {
               this.closeContextMenu();
               return true;
            }
         }

         if (var3 == 1 && this.hoveredNodeId != null) {
            WeaponResearchNode var7 = FLPVWeaponTechRegistry.getNode(this.hoveredNodeId);
            if (var7 != null && var7.isSponsorItem()) {
               this.playClickSound();
               return true;
            }

            if (var7 != null && this.isGunNode(var7)) {
               this.contextMenuNode = var7;
               this.contextMenuX = var1;
               this.contextMenuY = var2;
               this.contextMenuOpen = true;
               this.playClickSound();
               return true;
            }
         }

         byte var51 = 98;
         byte var8 = 32;
         int var9 = var51 + 14;
         byte var10 = 88;
         short var11 = 480;
         int var12 = var5 - var11 - 54;
         byte var13 = 32;
         int var14 = var9 + var10 + 12;
         int var16 = var6 - var14 - 24;
         int var17 = var13 + var12 + 18;
         int var19 = var6 - var9 - 24;
         short var20 = 220;
         byte var21 = 32;
         int var22 = var8 + var12 - var20 - 12;
         int var23 = var9 + 7;
         if (var1 >= var22 + var20 - 100 && var1 <= var22 + var20 && var2 >= var23 && var2 <= var23 + var21) {
            this.playClickSound();
            FLPVExchangeModal.open();
            return true;
         } else {
            short var24 = 150;
            byte var25 = 32;
            int var26 = var9 + 7;
            int var27 = var22 - var24 - 12;
            int var28 = var27 - var24 - 8;
            if (var1 >= var28 && var1 <= var28 + var24 && var2 >= var26 && var2 <= var26 + var25) {
               this.selectedFaction = WeaponFaction.RF;
               this.targetViewX = 0.0F;
               this.targetViewY = 60.0F;
               this.targetZoom = 0.85F;
               this.selectedNodeId = null;
               this.playClickSound();
               return true;
            } else if (var1 >= var27 && var1 <= var27 + var24 && var2 >= var26 && var2 <= var26 + var25) {
               this.selectedFaction = WeaponFaction.NATO;
               this.targetViewX = 0.0F;
               this.targetViewY = 60.0F;
               this.targetZoom = 0.85F;
               this.selectedNodeId = null;
               this.playClickSound();
               return true;
            } else if (var1 >= var27 && var1 <= var27 + var24 && var2 >= var26 && var2 <= var26 + var25) {
               this.selectedFaction = WeaponFaction.NATO;
               this.targetViewX = 0.0F;
               this.targetViewY = 60.0F;
               this.targetZoom = 0.85F;
               this.selectedNodeId = "nato_assault_hk416";
               return true;
            } else {
               int var29 = var9 + 46;
               byte var30 = 34;
               WeaponSpecialization[] var31 = WeaponSpecialization.values();
               int var32 = var31.length + 1;
               byte var33 = 4;
               int var34 = var12 - 24;
               int var35 = (var34 - (var32 - 1) * var33) / var32;
               int var36 = var8 + 12;
               if (var1 >= var36 && var1 <= var36 + var35 && var2 >= var29 && var2 <= var29 + var30) {
                  this.selectedSpec = null;
                  this.targetViewX = 0.0F;
                  this.targetViewY = 60.0F;
                  this.targetZoom = 0.85F;
                  return true;
               } else {
                  var36 += var35 + var33;

                  for (WeaponSpecialization var40 : var31) {
                     if (var1 >= var36 && var1 <= var36 + var35 && var2 >= var29 && var2 <= var29 + var30) {
                        this.selectedSpec = var40;

                        for (WeaponResearchNode var43 : FLPVWeaponTechRegistry.getNodesByFaction(this.selectedFaction)) {
                           if (var43.specialization() == var40 && var43.nodeType() == WeaponResearchNode.NodeType.SPECIALIZATION_HEADER) {
                              this.selectedNodeId = var43.id();
                              this.targetViewX = -var43.gridX();
                              this.targetViewY = 60.0F;
                              this.targetZoom = 0.85F;
                              break;
                           }
                        }

                        return true;
                     }

                     var36 += var35 + var33;
                  }

                  byte var53 = 22;
                  int var54 = var11 - var53 * 2;
                  byte var55 = 54;
                  int var56 = var17 + var53;
                  int var57 = var9 + var19 - var53 - var55;
                  byte var58 = 122;
                  int var59 = var57 - 14 - var58;
                  WeaponResearchNode var44 = FLPVWeaponTechRegistry.getNode(this.selectedNodeId);
                  byte var45 = 34;
                  int var46 = var59 - 8 - var45;
                  if (var44 != null && this.isGunNode(var44) && var1 >= var56 && var1 <= var56 + var54 && var2 >= var46 && var2 <= var46 + var45) {
                     this.openAttachmentModal(var44);
                     return true;
                  } else {
                     if (var1 >= var56 && var1 <= var56 + var54 && var2 >= var57 && var2 <= var57 + var55 && var44 != null) {
                        if (var44.isSponsorItem()) {
                           this.playClickSound();
                           return true;
                        }

                        if (!FLPVClientData.isNodeUnlocked(var44.id()) && !var44.isDefaultUnlocked()) {
                           boolean var47 = this.isNodeAvailable(var44);
                           boolean var48 = FLPVClientData.dollars >= var44.costDollars();
                           if (var47 && var48) {
                              FLPVNetwork.sendToServerSafe(new UnlockWeaponNodeC2SPacket(var44.id()));
                              return true;
                           }
                        }
                     }

                     short var60 = 140;
                     byte var61 = 32;
                     int var49 = var13 + var12 - var60 - 14;
                     int var50 = var14 + var16 - var61 - 14;
                     if (var1 >= var49 && var1 <= var49 + var60 && var2 >= var50 && var2 <= var50 + var61) {
                        this.targetViewX = 0.0F;
                        this.targetViewY = 60.0F;
                        this.targetZoom = 0.85F;
                        return true;
                     } else if (this.hoveredNodeId != null) {
                        this.selectedNodeId = this.hoveredNodeId;
                        this.playClickSound();
                        return true;
                     } else if (var1 >= var13 && var1 <= var13 + var12 && var2 >= var14 && var2 <= var14 + var16) {
                        this.isDragging = true;
                        this.lastDragMouseX = var1;
                        this.lastDragMouseY = var2;
                        return true;
                     } else {
                        return super.onMenuMouseClicked(var1, var2, var3);
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   protected boolean onMenuMouseReleased(int var1, int var2, int var3) {
      this.isDragging = false;
      return super.onMenuMouseReleased(var1, var2, var3);
   }

   @Override
   protected boolean onMenuMouseDragged(int var1, int var2, int var3, double var4, double var6) {
      if (this.isDragging) {
         this.targetViewX = this.targetViewX + (float)(var4 / this.zoom);
         this.targetViewY = this.targetViewY + (float)(var6 / this.zoom);
         this.targetViewX = Mth.clamp(this.targetViewX, -6000.0F, 6000.0F);
         this.targetViewY = Mth.clamp(this.targetViewY, -650.0F, 250.0F);
         this.viewX = this.targetViewX;
         this.viewY = this.targetViewY;
         return true;
      } else {
         return super.onMenuMouseDragged(var1, var2, var3, var4, var6);
      }
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5) {
      this.targetZoom = Mth.clamp(this.targetZoom + (float)var5 * 0.1F, 0.75F, 1.5F);
      return true;
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256) {
         if (this.attachmentModalGunNode != null && this.attachmentModalAnim > 0.05F) {
            this.closeAttachmentModal();
            return true;
         }

         if (this.contextMenuOpen) {
            this.closeContextMenu();
            return true;
         }
      }

      if (var1 == 82) {
         if (this.selectedFaction == WeaponFaction.NATO) {
            this.targetViewX = -500.0F;
         } else {
            this.targetViewX = 500.0F;
         }

         this.targetViewY = 100.0F;
         this.targetZoom = 0.85F;
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   private static ResourceLocation getCachedTexture(String var0, String var1) {
      String var2 = (var0 != null ? var0 : "") + "|" + (var1 != null ? var1 : "");
      return TEXTURE_CACHE.computeIfAbsent(var2, var2x -> FLPVInventoryScreen.getItemTextureForName(var0, var1));
   }

   private void drawTacticalGrid(GuiGraphics var1, int var2, int var3) {
      byte var4 = 48;
      int var5 = 285212671;

      for (byte var6 = 0; var6 < var2; var6 += var4) {
         var1.fill(var6, 0, var6 + 1, var3, var5);
      }

      for (byte var7 = 0; var7 < var3; var7 += var4) {
         var1.fill(0, var7, var2, var7 + 1, var5);
      }
   }

   private void drawViewportGrid(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      byte var8 = 60;
      int var9 = (int)(var8 * this.zoom);
      if (var9 < 16) {
         var9 = 16;
      }

      int var10 = var2 + (int)(var6 + this.viewX * this.zoom - var2) % var9;
      if (var10 < var2) {
         var10 += var9;
      }

      for (int var11 = var10; var11 < var2 + var4; var11 += var9) {
         var1.fill(var11, var3, var11 + 1, var3 + var5, 218103807);
      }

      int var13 = var3 + (int)(var7 + this.viewY * this.zoom - var3) % var9;
      if (var13 < var3) {
         var13 += var9;
      }

      for (int var12 = var13; var12 < var3 + var5; var12 += var9) {
         var1.fill(var2, var12, var2 + var4, var12 + 1, 218103807);
      }
   }

   private void drawAnimatedConnector(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, float var8) {
      int var9 = var2 + (var4 - var2) / 2;
      int var10 = var7 / 2;
      if (var8 >= 0.99F) {
         if (var2 == var4) {
            int var11 = Math.min(var3, var5);
            int var12 = Math.max(var3, var5);
            var1.fill(var2 - var10, var11, var2 - var10 + var7, var12, var6);
         } else if (var3 == var5) {
            int var17 = Math.min(var2, var4);
            int var21 = Math.max(var2, var4);
            var1.fill(var17, var3 - var10, var21, var3 - var10 + var7, var6);
         } else {
            int var18 = Math.min(var2, var9);
            int var22 = Math.max(var2, var9);
            var1.fill(var18, var3 - var10, var22, var3 - var10 + var7, var6);
            int var13 = Math.min(var3, var5);
            int var14 = Math.max(var3, var5);
            var1.fill(var9 - var10, var13, var9 - var10 + var7, var14, var6);
            int var15 = Math.min(var9, var4);
            int var16 = Math.max(var9, var4);
            var1.fill(var15, var5 - var10, var16, var5 - var10 + var7, var6);
         }

         if (var5 > var3 + 30) {
            int var19 = Math.max(3, (int)(5.0F * this.zoom));

            for (int var23 = 0; var23 <= var19; var23++) {
               var1.fill(
                  var4 - var23,
                  var5 - (int)(38.0F * this.zoom) - (var19 - var23),
                  var4 + var23 + 1,
                  var5 - (int)(38.0F * this.zoom) - (var19 - var23) + 1,
                  var6
               );
            }
         }
      } else {
         int var20 = (int)(var2 + (var4 - var2) * var8);
         int var24 = (int)(var3 + (var5 - var3) * var8);
         int var25 = Math.min(var2, var20);
         int var26 = Math.max(var2, var20);
         int var27 = Math.min(var3, var24);
         int var28 = Math.max(var3, var24);
         var1.fill(var25 - var10, var27 - var10, var26 + var10 + var7, var28 + var10 + var7, var6);
      }
   }

   private float parseStatRatio(String var1) {
      if (var1 == null) {
         return 0.0F;
      } else {
         try {
            if (var1.endsWith("%")) {
               return Mth.clamp(Float.parseFloat(var1.replace("%", "").trim()) / 100.0F, 0.0F, 1.0F);
            } else if (var1.contains("/")) {
               String[] var4 = var1.split("/");
               return Mth.clamp(Float.parseFloat(var4[0].trim()) / Float.parseFloat(var4[1].trim()), 0.0F, 1.0F);
            } else {
               float var2 = Float.parseFloat(var1.replaceAll("[^0-9.]", "").trim());
               return Mth.clamp(var2 / 100.0F, 0.1F, 1.0F);
            }
         } catch (Throwable var3) {
            return 0.5F;
         }
      }
   }

   private String formatNumber(int var1) {
      return String.format(Locale.US, "%,d", Math.max(0, var1));
   }
}
