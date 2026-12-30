package com.raiiiden.warborn.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.raiiiden.warborn.client.patch.PatchClientData;
import com.raiiiden.warborn.common.item.WBArmorItem;
import com.raiiiden.warborn.common.network.ApplyPatchPacket;
import com.raiiiden.warborn.common.network.ModNetworking;
import com.raiiiden.warborn.common.network.PatchCatalogPacket;
import com.raiiiden.warborn.common.patch.PatchAttachment;
import com.raiiiden.warborn.common.patch.PatchItemHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

public class PatchMenuScreen extends Screen {
   private static final int BORDER = 8;
   private static final int PATCH_ICON = 22;
   private static final int PATCH_ROW_H = 24;
   private static final int PATCH_GAP = 4;
   private static final int SCROLLBAR_W = 6;
   private static final int PREVIEW_Y_OFFSET = 90;
   private static final int PREVIEW_SCALE = 74;
   private static final float MAX_PITCH_UP = 22.0F;
   private static final float MAX_PITCH_DOWN = 40.0F;
   private static final float YAW_DRAG_SENSITIVITY = 0.55F;
   private static final float PITCH_DRAG_SENSITIVITY = 0.55F;
   private float previewYaw;
   private float previewPitch;
   private boolean isDraggingPreview;
   private String selectedPatchId;
   private PatchMenuScreen.PatchTab activeTab = PatchMenuScreen.PatchTab.ALL;
   private int patchScrollOffset;
   private List<PatchCatalogPacket.PatchEntry> patches = List.of();
   private List<PatchCatalogPacket.PatchEntry> filteredPatches = List.of();
   private int panelW;
   private int panelH;
   private int rightColW;
   private int panelX;
   private int panelY;
   private int leftX;
   private int rightColX;
   private int listY;
   private int listHeight;
   private int statusY;
   private int btnY;
   private int hintY;
   private int legendY;
   private int scrollBarX;
   private int scrollThumbY;
   private int scrollThumbH;
   private boolean draggingScrollbar;
   private boolean removeConfirmOpen;
   private int removeConfirmCount;
   private int confirmModalX;
   private int confirmModalY;
   private int confirmModalW;
   private int confirmModalH;
   private int confirmYesX;
   private int confirmYesY;
   private int confirmNoX;
   private int confirmNoY;
   private int confirmBtnW;
   private int confirmBtnH;
   private ArmorStand displayStand;
   private EditBox searchBox;
   private String pendingSearch = "";
   private final List<WarbornGuiButton> tabButtons = new ArrayList<>();

   public PatchMenuScreen() {
      super(Component.translatable("warborn.gui.patch_menu_title"));
   }

   private PatchMenuScreen(PatchMenuScreen.PatchTab tab, String search, String selected, float yaw, float pitch) {
      super(Component.translatable("warborn.gui.patch_menu_title"));
      this.activeTab = tab;
      this.pendingSearch = search != null ? search : "";
      this.selectedPatchId = selected;
      this.previewYaw = yaw;
      this.previewPitch = pitch;
   }

   private PatchMenuScreen copyState() {
      String search = this.searchBox != null ? this.searchBox.getValue() : this.pendingSearch;
      return new PatchMenuScreen(this.activeTab, search, this.selectedPatchId, this.previewYaw, this.previewPitch);
   }

   private void computeLayout() {
      int armorColW = 52;
      int gap = 10;
      int footerH = 58;
      this.panelW = 220;
      this.rightColW = Math.min(240, Math.max(168, this.width / 3));
      this.panelH = 170;
      int totalW = armorColW + gap + this.panelW + gap + this.rightColW + 4;
      if (totalW > this.width - 12) {
         int overflow = totalW - (this.width - 12);
         this.rightColW = Math.max(140, this.rightColW - overflow / 2);
         this.panelW = Math.max(160, this.panelW - overflow - overflow / 2);
         totalW = armorColW + gap + this.panelW + gap + this.rightColW + 4;
      }

      int layoutLeft = Math.max(6, (this.width - totalW) / 2);
      this.leftX = layoutLeft;
      this.panelX = layoutLeft + armorColW + gap;
      this.rightColX = this.panelX + this.panelW + gap;
      int contentH = this.panelH + footerH;
      this.panelY = Math.max(8, (this.height - contentH) / 2);
      this.listY = this.panelY + 78;
      this.listHeight = this.panelH - 78 - 6;
      this.legendY = this.listY + this.listHeight + 3;
      this.statusY = this.panelY + this.panelH + 6;
      this.btnY = this.statusY + 12;
      this.hintY = this.btnY + 24;
      this.scrollBarX = this.rightColX + this.rightColW - 6 - 2;
   }

   protected void init() {
      super.init();
      this.computeLayout();
      this.patches = PatchClientData.getAllPatches();
      this.displayStand = null;
      this.draggingScrollbar = false;
      this.removeConfirmOpen = false;
      this.clearWidgets();
      this.tabButtons.clear();
      int searchY = this.panelY + 38;
      this.searchBox = new EditBox(this.font, this.rightColX, searchY, this.rightColW, 16, Component.translatable("warborn.gui.search_hint"));
      this.searchBox.setMaxLength(48);
      this.searchBox.setHint(Component.translatable("warborn.gui.search_hint"));
      if (!this.pendingSearch.isEmpty()) {
         this.searchBox.setValue(this.pendingSearch);
         this.pendingSearch = "";
      }

      this.searchBox.setResponder(query -> this.rebuildFilteredPatches());
      this.addRenderableWidget(this.searchBox);
      int tabY = this.panelY + 56;
      int tabW = this.rightColW / 5;
      this.tabButtons.add(this.addTabButton(PatchMenuScreen.PatchTab.ALL, "warborn.gui.tab.all", this.rightColX, tabY, tabW));
      this.tabButtons.add(this.addTabButton(PatchMenuScreen.PatchTab.FLAGS, "warborn.gui.tab.flags", this.rightColX + tabW, tabY, tabW));
      this.tabButtons.add(this.addTabButton(PatchMenuScreen.PatchTab.EMBLEMS, "warborn.gui.tab.emblems", this.rightColX + tabW * 2, tabY, tabW));
      this.tabButtons.add(this.addTabButton(PatchMenuScreen.PatchTab.ON_ARMOR, "warborn.gui.tab.on_armor", this.rightColX + tabW * 3, tabY, tabW));
      this.tabButtons.add(this.addTabButton(PatchMenuScreen.PatchTab.IN_INVENTORY, "warborn.gui.tab.in_inventory", this.rightColX + tabW * 4, tabY, tabW));
      this.refreshTabStyles();
      this.rebuildFilteredPatches();
      int btnW = Math.min(108, (this.width - 24) / 2 - 6);
      this.addRenderableWidget(
         new WarbornGuiButton(this.width / 2 - btnW - 4, this.btnY, btnW, 20, Component.translatable("warborn.gui.apply"), btn -> this.applySelectedPatch())
            .style(WarbornGuiButton.Style.ACCENT)
      );
      this.addRenderableWidget(
         new WarbornGuiButton(this.width / 2 + 4, this.btnY, btnW, 20, Component.translatable("warborn.gui.remove"), btn -> this.openRemoveConfirm())
            .style(WarbornGuiButton.Style.DANGER)
      );
   }

   private WarbornGuiButton addTabButton(PatchMenuScreen.PatchTab tab, String labelKey, int x, int y, int w) {
      WarbornGuiButton button = new WarbornGuiButton(x, y, w, 18, Component.translatable(labelKey), b -> {
         this.activeTab = tab;
         this.rebuildFilteredPatches();
         this.refreshTabStyles();
      });
      this.addRenderableWidget(button);
      return button;
   }

   private void refreshTabStyles() {
      PatchMenuScreen.PatchTab[] tabs = PatchMenuScreen.PatchTab.values();

      for (int i = 0; i < this.tabButtons.size() && i < tabs.length; i++) {
         this.tabButtons.get(i).style(tabs[i] == this.activeTab ? WarbornGuiButton.Style.TAB_ACTIVE : WarbornGuiButton.Style.TAB);
      }
   }

   private void rebuildFilteredPatches() {
      String query = this.searchBox != null ? this.searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
      List<PatchCatalogPacket.PatchEntry> next = new ArrayList<>();

      for (PatchCatalogPacket.PatchEntry patch : this.patches) {
         if (this.matchesTab(patch) && this.matchesSearch(patch, query)) {
            next.add(patch);
         }
      }

      this.filteredPatches = List.copyOf(next);
      this.patchScrollOffset = Mth.clamp(this.patchScrollOffset, 0, this.maxPatchScroll());
      if (this.selectedPatchId != null && this.filteredPatches.stream().noneMatch(p -> p.id().equals(this.selectedPatchId))) {
         this.selectedPatchId = null;
      }
   }

   private boolean matchesTab(PatchCatalogPacket.PatchEntry patch) {
      return switch (this.activeTab) {
         case ALL -> true;
         case FLAGS -> patch.id().contains("_flag_");
         case EMBLEMS -> !patch.id().contains("_flag_") && !patch.id().contains("debug");
         case ON_ARMOR -> this.playerArmorHasPatch(patch.id(), patch.slot());
         case IN_INVENTORY -> this.playerHasPatchItem(patch.id());
      };
   }

   private boolean matchesSearch(PatchCatalogPacket.PatchEntry patch, String query) {
      return query.isEmpty() ? true : PatchNames.matchesSearch(patch.id(), query.toLowerCase(Locale.ROOT));
   }

   private void applySelectedPatch() {
      if (!this.removeConfirmOpen) {
         if (this.selectedPatchId == null) {
            this.showActionBar(Component.translatable("warborn.gui.status.select_patch"));
         } else {
            PatchCatalogPacket.PatchEntry entry = this.findPatch(this.selectedPatchId);
            if (entry != null) {
               String patchId = entry.id();
               String patchSlot = entry.slot();
               if (!this.playerHasPatchItem(patchId)) {
                  this.showActionBar(Component.translatable("warborn.patch.need_item"));
               } else if (!this.playerHasWarbornArmorForSlot(patchSlot)) {
                  this.showActionBar(Component.translatable("warborn.message.no_armor_for_slot", new Object[]{patchSlot}));
               } else if (this.playerArmorHasPatch(patchId, patchSlot)) {
                  this.showActionBar(Component.translatable("warborn.patch.already_on_armor"));
               } else {
                  ModNetworking.sendToServer(ApplyPatchPacket.apply(patchId));
               }
            }
         }
      }
   }

   private void removeSelectedPatch() {
      if (this.selectedPatchId == null) {
         this.showActionBar(Component.translatable("warborn.gui.status.select_patch"));
      } else {
         PatchCatalogPacket.PatchEntry entry = this.findPatch(this.selectedPatchId);
         if (entry != null && this.playerArmorHasPatch(entry.id(), entry.slot())) {
            ModNetworking.sendToServer(ApplyPatchPacket.removeOne(this.selectedPatchId));
         } else {
            this.showActionBar(Component.translatable("warborn.message.patch_not_on_armor", new Object[]{this.selectedPatchId}));
         }
      }
   }

   private void openRemoveConfirm() {
      if (this.minecraft != null) {
         this.removeConfirmCount = this.countPatchesOnArmor();
         if (this.removeConfirmCount == 0) {
            this.showActionBar(Component.translatable("warborn.gui.status.no_patches_on_armor"));
         } else {
            this.removeConfirmOpen = true;
            this.layoutConfirmModal();
         }
      }
   }

   private void layoutConfirmModal() {
      this.confirmModalW = Math.min(260, Math.max(200, this.width - 32));
      int innerW = this.confirmModalW - 28;
      Component title = Component.translatable("warborn.gui.remove_confirm_title");
      Component body = Component.translatable("warborn.gui.remove_confirm_body", new Object[]{this.removeConfirmCount});
      int textLines = this.font.split(title, innerW).size() + this.font.split(body, innerW).size();
      this.confirmModalH = 54 + textLines * 9;
      this.confirmModalX = (this.width - this.confirmModalW) / 2;
      this.confirmModalY = (this.height - this.confirmModalH) / 2;
      this.confirmBtnW = Math.min(100, (this.confirmModalW - 28) / 2);
      this.confirmBtnH = 20;
      this.confirmYesX = this.confirmModalX + this.confirmModalW / 2 - this.confirmBtnW - 4;
      this.confirmNoX = this.confirmModalX + this.confirmModalW / 2 + 4;
      this.confirmYesY = this.confirmModalY + this.confirmModalH - 28;
      this.confirmNoY = this.confirmYesY;
   }

   private void closeRemoveConfirm() {
      this.removeConfirmOpen = false;
   }

   private void confirmRemoveAll() {
      ModNetworking.sendToServer(ApplyPatchPacket.removeAll());
      this.closeRemoveConfirm();
   }

   private PatchCatalogPacket.PatchEntry findPatch(String patchId) {
      for (PatchCatalogPacket.PatchEntry patch : this.patches) {
         if (patch.id().equals(patchId)) {
            return patch;
         }
      }

      return null;
   }

   private int countPatchesOnArmor() {
      if (this.minecraft != null && this.minecraft.player != null) {
         int count = 0;
         count += PatchAttachment.count(this.minecraft.player.getItemBySlot(EquipmentSlot.HEAD));
         return count + PatchAttachment.count(this.minecraft.player.getItemBySlot(EquipmentSlot.CHEST));
      } else {
         return 0;
      }
   }

   private Component getStatusMessage() {
      if (this.selectedPatchId == null) {
         return Component.translatable("warborn.gui.status.select_patch");
      } else {
         PatchCatalogPacket.PatchEntry entry = this.findPatch(this.selectedPatchId);
         if (entry == null) {
            return Component.empty();
         } else if (this.playerArmorHasPatch(entry.id(), entry.slot())) {
            return Component.translatable("warborn.gui.status.on_armor_click_remove", new Object[]{PatchNames.displayName(entry.id())});
         } else if (!this.playerHasPatchItem(entry.id())) {
            return Component.translatable("warborn.gui.status.need_item", new Object[]{PatchNames.displayName(entry.id())});
         } else {
            return !this.playerHasWarbornArmorForSlot(entry.slot())
               ? Component.translatable("warborn.gui.status.need_armor", new Object[]{entry.slot()})
               : Component.translatable("warborn.gui.status.ready_apply", new Object[]{PatchNames.displayName(entry.id())});
         }
      }
   }

   private void showActionBar(Component message) {
      if (this.minecraft != null && this.minecraft.player != null) {
         this.minecraft.player.displayClientMessage(message, true);
      }
   }

   private boolean playerHasPatchItem(String patchId) {
      if (this.minecraft != null && this.minecraft.player != null) {
         for (ItemStack stack : this.minecraft.player.getInventory().items) {
            if (PatchItemHelper.isPatchStackFor(stack, patchId)) {
               return true;
            }
         }

         return PatchItemHelper.isPatchStackFor(this.minecraft.player.getOffhandItem(), patchId);
      } else {
         return false;
      }
   }

   private static EquipmentSlot slotForPatchString(String patchSlot) {
      return "head".equals(patchSlot) ? EquipmentSlot.HEAD : EquipmentSlot.CHEST;
   }

   private boolean playerHasWarbornArmorForSlot(String patchSlot) {
      if (this.minecraft != null && this.minecraft.player != null) {
         ItemStack armor = this.minecraft.player.getItemBySlot(slotForPatchString(patchSlot));
         return !armor.isEmpty() && armor.getItem() instanceof WBArmorItem;
      } else {
         return false;
      }
   }

   private boolean playerArmorHasPatch(String patchId, String patchSlot) {
      if (this.minecraft != null && this.minecraft.player != null) {
         ItemStack armor = this.minecraft.player.getItemBySlot(slotForPatchString(patchSlot));
         return PatchAttachment.contains(armor, patchId);
      } else {
         return false;
      }
   }

   private void syncDisplayStand() {
      if (this.minecraft != null && this.minecraft.level != null && this.minecraft.player != null) {
         if (this.displayStand == null) {
            this.displayStand = new ArmorStand(this.minecraft.level, 0.0, 0.0, 0.0);
            this.displayStand.setInvisible(true);
            this.displayStand.setNoBasePlate(true);
            this.displayStand.setShowArms(false);
         }

         this.displayStand.setItemSlot(EquipmentSlot.HEAD, this.minecraft.player.getItemBySlot(EquipmentSlot.HEAD).copy());
         this.displayStand.setItemSlot(EquipmentSlot.CHEST, this.minecraft.player.getItemBySlot(EquipmentSlot.CHEST).copy());
      }
   }

   public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(gfx);
      super.render(gfx, mouseX, mouseY, partialTick);
      if (!PatchClientData.isCatalogReady()) {
         gfx.drawCenteredString(this.font, Component.translatable("warborn.gui.patch_loading"), this.width / 2, this.height / 2, 11184810);
      } else {
         int cx = this.panelX + this.panelW / 2;
         int cy = this.panelY + this.panelH / 2;
         int previewY = cy + 90;
         gfx.fill(this.panelX, this.panelY, this.panelX + this.panelW, this.panelY + this.panelH, -870309856);
         this.drawCrosshair(gfx, cx, cy);
         this.drawHazardBorder(gfx, this.panelX, this.panelY, this.panelW, this.panelH, 8);
         if (!this.removeConfirmOpen) {
            this.syncDisplayStand();
            if (this.displayStand != null) {
               float pitchRad = this.previewPitch * (float) (Math.PI / 180.0);
               Quaternionf bodyPose = new Quaternionf().rotateZ((float) Math.PI).rotateX(pitchRad);
               Quaternionf cameraPose = new Quaternionf();
               this.displayStand.yBodyRot = 180.0F + this.previewYaw;
               this.displayStand.setYRot(180.0F + this.previewYaw);
               gfx.enableScissor(this.panelX + 8, this.panelY + 8, this.panelX + this.panelW - 8, this.panelY + this.panelH - 8);
               InventoryScreen.renderEntityInInventory(gfx, cx, previewY, 74, bodyPose, cameraPose, this.displayStand);
               gfx.disableScissor();
            }
         } else {
            gfx.drawCenteredString(this.font, Component.literal("—"), cx, cy, 1157627903);
         }

         int leftY = this.panelY + 25;
         gfx.drawString(this.font, Component.translatable("warborn.gui.armor"), this.leftX, leftY, 16777215, false);
         if (this.minecraft != null && this.minecraft.player != null) {
            this.drawArmorSlot(gfx, this.leftX + 2, leftY + 14, this.minecraft.player.getItemBySlot(EquipmentSlot.HEAD));
            this.drawArmorSlot(gfx, this.leftX + 2, leftY + 40, this.minecraft.player.getItemBySlot(EquipmentSlot.CHEST));
         }

         gfx.drawString(this.font, Component.translatable("warborn.gui.patches"), this.rightColX, this.panelY + 25, 16777215, false);
         int listX = this.rightColX + 3;
         int rowRight = this.scrollBarX - 3;
         int rowW = rowRight - listX;
         gfx.enableScissor(this.rightColX, this.listY, this.rightColX + this.rightColW, this.listY + this.listHeight);
         PatchCatalogPacket.PatchEntry hovered = null;

         for (int i = this.patchScrollOffset; i < this.filteredPatches.size(); i++) {
            int py = this.listY + (i - this.patchScrollOffset) * 28;
            if (py + 24 > this.listY + this.listHeight) {
               break;
            }

            PatchCatalogPacket.PatchEntry patch = this.filteredPatches.get(i);
            boolean onArmor = this.playerArmorHasPatch(patch.id(), patch.slot());
            boolean canApply = !onArmor && this.playerHasPatchItem(patch.id()) && this.playerHasWarbornArmorForSlot(patch.slot());
            boolean selected = patch.id().equals(this.selectedPatchId);
            this.drawPatchRow(gfx, listX, py, rowW, patch, selected, canApply, onArmor);
            if (mouseX >= listX && mouseX <= rowRight && mouseY >= py && mouseY <= py + 24) {
               hovered = patch;
            }
         }

         gfx.disableScissor();
         if (hovered != null && !this.removeConfirmOpen) {
            gfx.renderComponentTooltip(this.font, this.buildPatchTooltip(hovered), mouseX, mouseY);
         }

         this.updateScrollMetrics();
         if (this.maxPatchScroll() > 0) {
            gfx.fill(this.scrollBarX, this.listY, this.scrollBarX + 6, this.listY + this.listHeight, 1711276032);
            gfx.fill(this.scrollBarX, this.scrollThumbY, this.scrollBarX + 6, this.scrollThumbY + this.scrollThumbH, -855648512);
         }

         if (this.legendY + 10 <= this.panelY + this.panelH) {
            gfx.drawString(this.font, Component.translatable("warborn.gui.legend_compact"), this.rightColX, this.legendY, 11184810, false);
         }

         Component status = this.getStatusMessage();
         gfx.drawCenteredString(this.font, status, this.width / 2, this.statusY, 5635925);
         Component hint = this.width < 420 ? Component.translatable("warborn.gui.hint_controls_short") : Component.translatable("warborn.gui.hint_controls");
         gfx.drawCenteredString(this.font, hint, this.width / 2, this.hintY, 8947848);
         if (this.filteredPatches.isEmpty()) {
            gfx.drawCenteredString(this.font, Component.translatable("warborn.gui.no_patches_match"), this.rightColX + this.rightColW / 2, this.listY + 20, 8947848);
         }

         if (this.removeConfirmOpen) {
            this.renderRemoveConfirm(gfx, mouseX, mouseY);
         }
      }
   }

   private void renderRemoveConfirm(GuiGraphics gfx, int mouseX, int mouseY) {
      RenderSystem.disableDepthTest();
      RenderSystem.enableBlend();
      gfx.fill(0, 0, this.width, this.height, -872415232);
      gfx.fill(this.confirmModalX, this.confirmModalY, this.confirmModalX + this.confirmModalW, this.confirmModalY + this.confirmModalH, -300279270);
      this.drawHazardBorder(gfx, this.confirmModalX, this.confirmModalY, this.confirmModalW, this.confirmModalH, 6);
      int innerW = this.confirmModalW - 28;
      int textX = this.confirmModalX + this.confirmModalW / 2;
      int textY = this.confirmModalY + 10;
      textY = this.drawWrappedCentered(gfx, Component.translatable("warborn.gui.remove_confirm_title"), textX, textY, innerW, -10496);
      textY += 4;
      this.drawWrappedCentered(
         gfx, Component.translatable("warborn.gui.remove_confirm_body", new Object[]{this.removeConfirmCount}), textX, textY, innerW, 13421772
      );
      this.drawOverlayButton(
         gfx,
         this.confirmYesX,
         this.confirmYesY,
         this.confirmBtnW,
         this.confirmBtnH,
         Component.translatable("warborn.gui.confirm_yes"),
         WarbornGuiButton.Style.DANGER,
         mouseX,
         mouseY
      );
      this.drawOverlayButton(
         gfx,
         this.confirmNoX,
         this.confirmNoY,
         this.confirmBtnW,
         this.confirmBtnH,
         Component.translatable("warborn.gui.confirm_no"),
         WarbornGuiButton.Style.NEUTRAL,
         mouseX,
         mouseY
      );
      RenderSystem.enableDepthTest();
   }

   private int drawWrappedCentered(GuiGraphics gfx, Component text, int centerX, int y, int maxWidth, int color) {
      for (FormattedCharSequence line : this.font.split(text, maxWidth)) {
         int lineW = this.font.width(line);
         gfx.drawString(this.font, line, centerX - lineW / 2, y, color, false);
         y += 9;
      }

      return y;
   }

   private void drawOverlayButton(GuiGraphics gfx, int x, int y, int w, int h, Component label, WarbornGuiButton.Style style, int mouseX, int mouseY) {
      boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
      int bg = hovered ? -12961222 : -14342875;

      int accent = switch (style) {
         case DANGER -> hovered ? -39322 : -48060;
         default -> hovered ? -4473925 : -8947849;
      };
      gfx.fill(x, y, x + w, y + h, bg);
      gfx.fill(x, y, x + w, y + 2, accent);
      gfx.renderOutline(x, y, w, h, accent);
      gfx.drawCenteredString(this.font, label, x + w / 2, y + (h - 8) / 2, 16777215);
   }

   private List<Component> buildPatchTooltip(PatchCatalogPacket.PatchEntry patch) {
      List<Component> lines = new ArrayList<>();
      lines.add(PatchNames.displayName(patch.id()).copy().withStyle(ChatFormatting.WHITE));
      lines.add(Component.translatable("warborn.gui.tooltip.id", new Object[]{patch.id()}).withStyle(ChatFormatting.GRAY));
      lines.add(Component.translatable("warborn.gui.tooltip.slot", new Object[]{patch.slot()}).withStyle(ChatFormatting.DARK_GRAY));
      if (this.playerArmorHasPatch(patch.id(), patch.slot())) {
         lines.add(Component.translatable("warborn.gui.tooltip.rmb_remove").withStyle(ChatFormatting.AQUA));
      } else if (this.playerHasPatchItem(patch.id()) && this.playerHasWarbornArmorForSlot(patch.slot())) {
         lines.add(Component.translatable("warborn.gui.tooltip.lmb_select").withStyle(ChatFormatting.GREEN));
      }

      return lines;
   }

   private void drawCrosshair(GuiGraphics gfx, int cx, int cy) {
      int c = 1157627903;
      gfx.fill(cx - 80, cy, cx - 18, cy + 1, c);
      gfx.fill(cx + 18, cy, cx + 80, cy + 1, c);
      gfx.fill(cx, cy - 70, cx + 1, cy - 18, c);
      gfx.fill(cx, cy + 18, cx + 1, cy + 70, c);
   }

   private void drawHazardBorder(GuiGraphics gfx, int x, int y, int w, int h, int sz) {
      int yellow = -10496;
      int dark = -14671840;
      int bx = x;

      while (bx < x + w) {
         boolean topY = (bx - x) / sz % 2 == 0;
         gfx.fill(bx, y, Math.min(bx + sz, x + w), y + sz, topY ? yellow : dark);
         boolean botY = ((bx - x) / sz + 1) % 2 == 0;
         gfx.fill(bx, y + h - sz, Math.min(bx + sz, x + w), y + h, botY ? yellow : dark);
         bx += sz;
      }

      for (int by = y + sz; by < y + h - sz; by += sz) {
         boolean leftY = (by - y) / sz % 2 == 0;
         gfx.fill(x, by, x + sz, Math.min(by + sz, y + h - sz), leftY ? yellow : dark);
         boolean rightY = ((by - y) / sz + 1) % 2 == 0;
         gfx.fill(x + w - sz, by, x + w, Math.min(by + sz, y + h - sz), rightY ? yellow : dark);
      }
   }

   private void drawArmorSlot(GuiGraphics gfx, int x, int y, ItemStack stack) {
      gfx.fill(x, y, x + 20, y + 20, -2013265920);
      gfx.renderOutline(x, y, 20, 20, -16724992);
      if (!stack.isEmpty()) {
         gfx.renderItem(stack, x + 2, y + 2);
      }
   }

   private void drawPatchRow(GuiGraphics gfx, int x, int y, int rowW, PatchCatalogPacket.PatchEntry patch, boolean selected, boolean canApply, boolean onArmor) {
      int outline;
      if (selected) {
         outline = -52429;
      } else if (onArmor) {
         outline = -13395457;
      } else if (canApply) {
         outline = -16724992;
      } else {
         outline = -10066330;
      }

      gfx.fill(x, y, x + rowW, y + 24, 1711276032);
      gfx.renderOutline(x, y, rowW, 24, outline);
      int iconY = y + 1;
      gfx.fill(x + 1, iconY, x + 1 + 22, iconY + 22, -2013265920);
      ResourceLocation tex = PatchClientData.getTexture(patch.id());
      if (tex == null) {
         PatchClientData.requestTexture(patch.id());
         tex = PatchClientData.getTexture(patch.id());
      }

      if (tex != null) {
         gfx.blit(tex, x + 3, iconY + 3, 0.0F, 0.0F, 16, 16, 16, 16);
      } else {
         gfx.drawCenteredString(this.font, "?", x + 1 + 11, iconY + 7, 11184810);
      }

      int nameColor;
      if (onArmor) {
         nameColor = -10048769;
      } else if (canApply) {
         nameColor = -11141291;
      } else {
         nameColor = -6710887;
      }

      String name = PatchNames.displayNamePlain(patch.id());
      int nameMaxW = rowW - 22 - 10;
      if (this.font.width(name) > nameMaxW) {
         name = this.font.plainSubstrByWidth(name, nameMaxW - this.font.width("…")) + "…";
      }

      gfx.drawString(this.font, name, x + 22 + 6, y + 8, nameColor, false);
      if (!canApply && !onArmor) {
         gfx.fill(x, y, x + rowW, y + 24, 1996488704);
      }
   }

   private void updateScrollMetrics() {
      this.scrollThumbH = this.maxPatchScroll() == 0 ? this.listHeight : Math.max(14, this.listHeight * this.visiblePatchCount() / this.filteredPatches.size());
      int maxScroll = this.maxPatchScroll();
      this.scrollThumbY = this.listY + (maxScroll == 0 ? 0 : (this.listHeight - this.scrollThumbH) * this.patchScrollOffset / maxScroll);
   }

   private void setScrollFromMouse(double mouseY) {
      int maxScroll = this.maxPatchScroll();
      if (maxScroll > 0) {
         int track = this.listHeight - this.scrollThumbH;
         if (track <= 0) {
            this.patchScrollOffset = 0;
         } else {
            int relative = Mth.clamp((int)mouseY - this.listY - this.scrollThumbH / 2, 0, track);
            this.patchScrollOffset = Mth.clamp(relative * maxScroll / track, 0, maxScroll);
         }
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (this.removeConfirmOpen) {
         if (button == 0) {
            if (mouseX >= this.confirmYesX
               && mouseX <= this.confirmYesX + this.confirmBtnW
               && mouseY >= this.confirmYesY
               && mouseY <= this.confirmYesY + this.confirmBtnH) {
               this.confirmRemoveAll();
               return true;
            }

            if (mouseX >= this.confirmNoX
               && mouseX <= this.confirmNoX + this.confirmBtnW
               && mouseY >= this.confirmNoY
               && mouseY <= this.confirmNoY + this.confirmBtnH) {
               this.closeRemoveConfirm();
               return true;
            }
         }

         return true;
      } else {
         if (this.searchBox != null && this.searchBox.isFocused()) {
            if (super.mouseClicked(mouseX, mouseY, button)) {
               return true;
            }
         } else if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
         }

         if (button == 0 && this.isOnScrollbar(mouseX, mouseY) && this.maxPatchScroll() > 0) {
            this.draggingScrollbar = true;
            this.setScrollFromMouse(mouseY);
            return true;
         } else {
            if (this.isInsidePatchList(mouseX, mouseY)) {
               int listX = this.rightColX + 3;
               int rowRight = this.scrollBarX - 3;

               for (int i = this.patchScrollOffset; i < this.filteredPatches.size(); i++) {
                  int py = this.listY + (i - this.patchScrollOffset) * 28;
                  if (py + 24 > this.listY + this.listHeight) {
                     break;
                  }

                  if (mouseX >= listX && mouseX <= rowRight && mouseY >= py && mouseY <= py + 24) {
                     PatchCatalogPacket.PatchEntry patch = this.filteredPatches.get(i);
                     if (button == 1) {
                        this.selectedPatchId = patch.id();
                        this.removeSelectedPatch();
                     } else if (button == 0) {
                        this.selectedPatchId = patch.id();
                     }

                     return true;
                  }
               }
            }

            if (button == 0 && this.isInsidePanel(mouseX, mouseY)) {
               this.isDraggingPreview = true;
               return true;
            } else {
               return false;
            }
         }
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (button == 0) {
         this.isDraggingPreview = false;
         this.draggingScrollbar = false;
      }

      return super.mouseReleased(mouseX, mouseY, button);
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (this.draggingScrollbar && button == 0) {
         this.setScrollFromMouse(mouseY);
         return true;
      } else if (this.isDraggingPreview) {
         this.previewYaw -= (float)dragX * 0.55F;
         this.previewPitch -= (float)dragY * 0.55F;
         this.previewPitch = Mth.clamp(this.previewPitch, -40.0F, 22.0F);
         return true;
      } else {
         return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      if (this.removeConfirmOpen) {
         return true;
      } else if (this.isInsidePatchList(mouseX, mouseY) && this.maxPatchScroll() > 0) {
         this.patchScrollOffset = Mth.clamp(this.patchScrollOffset - (int)delta, 0, this.maxPatchScroll());
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, delta);
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.removeConfirmOpen) {
         if (keyCode == 256) {
            this.closeRemoveConfirm();
            return true;
         } else if (keyCode == 257) {
            this.confirmRemoveAll();
            return true;
         } else {
            return true;
         }
      } else if (this.searchBox != null && this.searchBox.isFocused()) {
         if (keyCode == 257) {
            this.setFocused(null);
            return true;
         } else {
            return this.searchBox.keyPressed(keyCode, scanCode, modifiers) || this.searchBox.canConsumeInput() || super.keyPressed(keyCode, scanCode, modifiers);
         }
      } else if (keyCode == 257) {
         this.applySelectedPatch();
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   private int visiblePatchCount() {
      return this.listHeight / 28;
   }

   private int maxPatchScroll() {
      return Math.max(0, this.filteredPatches.size() - this.visiblePatchCount());
   }

   private boolean isInsidePatchList(double mx, double my) {
      return mx >= this.rightColX && mx <= this.rightColX + this.rightColW && my >= this.listY && my <= this.listY + this.listHeight;
   }

   private boolean isOnScrollbar(double mx, double my) {
      return mx >= this.scrollBarX && mx <= this.scrollBarX + 6 && my >= this.listY && my <= this.listY + this.listHeight;
   }

   private boolean isInsidePanel(double mx, double my) {
      return mx >= this.panelX + 8 && mx <= this.panelX + this.panelW - 8 && my >= this.panelY + 8 && my <= this.panelY + this.panelH - 8;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static enum PatchTab {
      ALL,
      FLAGS,
      EMBLEMS,
      ON_ARMOR,
      IN_INVENTORY;
   }
}
