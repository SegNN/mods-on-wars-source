package com.flpv.client.gui.reforger;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.menu.FLPVExchangeModal;
import com.flpv.client.gunskin.InspectOverlay;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.UiFont;
import com.flpv.client.view.DollOnFoot;
import com.flpv.item.MedicalItem;
import com.flpv.medical.FLPVBodyDamageSystem;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.HealBodyPartPacket;
import com.flpv.network.VicinityActionPacket;
import com.flpv.server.combat.FLPVBackpackRules;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ichttt.mods.firstaid.api.CapabilityExtendedHealthSystem;
import ichttt.mods.firstaid.api.damagesystem.AbstractDamageablePart;
import ichttt.mods.firstaid.api.damagesystem.AbstractPlayerDamageModel;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public class ReforgerInventoryScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
   private static final ResourceLocation SPR15_ICON = new ResourceLocation("flpv", "textures/gui/icons/spr15hb_hud_icon.png");
   private static final ResourceLocation RUKZAK_ICON = new ResourceLocation("flpv", "textures/gui/icons/rukzak.png");
   private static final ResourceLocation MK23_ICON = new ResourceLocation("flpv", "textures/gui/icons/hk_mk23_icon.png");
   public static final int COLOR_PANEL_BG = -770634229;
   public static final int COLOR_PANEL_BORDER = -12963544;
   public static final int COLOR_ORANGE = -2307672;
   public static final int COLOR_SLOT_BG = -1977738988;
   public static final int COLOR_SLOT_BORDER = -13423838;
   public static final int COLOR_SLOT_HOVER = -2307672;
   public static final int COLOR_SLOT_HOV_BG = 953993640;
   public static final int COLOR_CARD_BG = -435089652;
   public static final int COLOR_CARD_EDGE = 1090519039;
   public static final int SLOT_SIZE = 38;
   public static final int SLOT_GAP = 3;
   public static final int EQ_SLOT_SIZE = 52;
   public static final int WEAPON_H = 50;
   public static final int QUICK_H = 38;
   private final List<ItemEntity> vicinityItems = new ArrayList<>();
   private int vicinityScanTimer = 0;
   private ReforgerInventoryScreen.ContextMenu activeContextMenu = null;
   private Slot dragSource;
   private boolean dragLeft;
   private Item dragItem;
   private double pressX;
   private double pressY;
   private long pressAt;
   private final InspectOverlay inspect = new InspectOverlay();
   private int lastClickSlot = -1;
   private long lastClickAt;
   private float[] slotHover = new float[0];
   private long[] slotPopAt = new long[0];
   private float[] slotFromX = new float[0];
   private float[] slotFromY = new float[0];
   private Item[] slotSeen = new Item[0];
   private long lastFrameNanos;
   private Item flyItem;
   private float flyX;
   private float flyY;
   private long flyAt;
   private boolean wasCarrying;
   private long carryAt;
   private int hitX;
   private int hitY;
   private int hitW;
   private int hitH;
   private long openStartTime = 0L;
   private boolean isClosing = false;
   private long closeStartTime = 0L;
   public static final Map<UUID, long[]> HEALING_START_TIMES = new ConcurrentHashMap<>();
   private static final ResourceLocation BLUR_SHADER = new ResourceLocation("shaders/post/flpv_blur.json");
   private static Field passesField = null;
   private static boolean passesFieldInitialized = false;
   private int cachedSlotSize = 34;
   private int cachedSlotGap = 2;
   private int cachedEqSlotSize = 46;
   private int cachedWeaponH = 44;
   private int cachedQuickH = 34;
   private int cachedMarginX = 20;
   private int cachedMarginY = 16;
   private int cachedLeftPanelX = 20;
   private int cachedLeftPanelY = 16;
   private int cachedLeftPanelW = 224;
   private int cachedLeftPanelH = 328;
   private int cachedRightPanelX = 400;
   private int cachedRightPanelY = 16;
   private int cachedRightPanelW = 346;
   private int cachedRightPanelH = 328;
   private int cachedCenterPodX = 250;
   private int cachedCenterPodY = 16;
   private int cachedCenterPodW = 144;
   private int cachedCenterPodH = 328;
   private int[][] eqCards = new int[4][4];
   private static final int FIGHTER_H = 44;
   private int cachedCenterPlayerX = 290;
   private int cachedCenterPlayerY = 320;
   private int cachedCenterPlayerScale = 120;
   private int cachedWeapon1W = 110;
   private int cachedPistolW = 60;
   private int cachedGrenadeW = 44;
   private int lastCoins = -1;
   private int lastDollars = -1;
   private String cachedCoinsStr = "0";
   private String cachedDollarsStr = "0$";
   private String cachedWalletCoinsFormatted = "⛃ 0";
   private int cachedTotalWalletW = 110;
   private float lastAppliedBlurRadius = -1.0F;
   private static final int DESIGN_W = 640;
   private static final int DESIGN_H = 384;
   private int corpsePage;
   private static final String[] PACK_TITLE = new String[]{"Рюкзак", "Рюкзак: 1 оружие", "Рюкзак: 2 оружия", "Рюкзак: 3 оружия"};

   public static AbstractPlayerDamageModel getPlayerDamageModel(Player var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            if (CapabilityExtendedHealthSystem.INSTANCE != null) {
               LazyOptional var1 = var0.getCapability(CapabilityExtendedHealthSystem.INSTANCE);
               if (var1.isPresent()) {
                  return (AbstractPlayerDamageModel)var1.resolve().orElse(null);
               }
            }
         } catch (Throwable var5) {
         }

         try {
            Class var6 = Class.forName("ichttt.mods.firstaid.api.CapabilityExtendedHealthSystem");
            if (var6.getField("INSTANCE").get(null) instanceof Capability var3) {
               return (AbstractPlayerDamageModel)var0.getCapability(var3).orElse(null);
            }
         } catch (Throwable var4) {
         }

         return null;
      }
   }

   public static ReforgerInventoryScreen.PartHealthInfo getPartHealthInfo(Player var0, ReforgerInventoryScreen.BodyPartTarget var1) {
      if (var0 == null) {
         return new ReforgerInventoryScreen.PartHealthInfo(6.0F, 6.0F, false, 0.0F, false);
      } else {
         long var2 = System.currentTimeMillis();
         long[] var4 = HEALING_START_TIMES.get(var0.getUUID());
         long var5 = var4 != null && var1.id < var4.length ? var4[var1.id] : 0L;
         boolean var7 = false;
         float var8 = 0.0F;
         if (var5 > 0L) {
            long var9 = var2 - var5;
            if (var9 < 10000L) {
               var7 = true;
               var8 = (float)(10000L - var9) / 1000.0F;
            } else if (var4 != null && var1.id < var4.length) {
               var4[var1.id] = 0L;
            }
         }

         float var14 = FLPVBodyDamageSystem.getMaxHealth(var1.id);
         float var10 = FLPVBodyDamageSystem.getClientPartHealth(var1.id);
         AbstractPlayerDamageModel var11 = getPlayerDamageModel(var0);
         if (var11 != null) {
            AbstractDamageablePart var12 = var1.getPart(var11);
            if (var12 != null) {
               var14 = Math.max(1.0F, (float)var12.getMaxHealth());
               var10 = Math.max(0.0F, Math.min(var14, var12.currentHealth));
            }
         }

         boolean var15 = var10 < var14 - 0.05F;
         float var13 = var7 ? Math.min(var14, var10 + (var14 - var10) * (1.0F - var8 / 10.0F)) : var10;
         return new ReforgerInventoryScreen.PartHealthInfo(var13, var14, var7, var8, var15);
      }
   }

   public ReforgerInventoryScreen(Player var1) {
      super((T)var1.inventoryMenu, var1.getInventory(), Component.literal("Инвентарь"));
      this.imageWidth = 600;
      this.imageHeight = 360;
   }

   public ReforgerInventoryScreen(T var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
      this.imageWidth = 600;
      this.imageHeight = 360;
   }

   public float uiScale() {
      float var1 = FLPVUtils.getGuiScaleCompensation();
      float var2 = Math.min(this.width / var1 / 640.0F, this.height / var1 / 384.0F);
      return var1 * Math.max(0.3F, var2);
   }

   public void recomputeLayout() {
      float var1 = this.uiScale();
      int var2 = (int)(this.width / var1);
      int var3 = (int)(this.height / var1);
      this.cachedSlotSize = Math.max(22, Math.min(36, Math.min((var3 - 140) / 11, (var2 - 256) / 15 - 2)));
      this.cachedSlotGap = this.cachedSlotSize >= 34 ? 3 : 2;
      this.cachedEqSlotSize = (int)(this.cachedSlotSize * 1.35F);
      this.cachedWeaponH = (int)(this.cachedSlotSize * 1.3F);
      this.cachedQuickH = this.cachedSlotSize;
      this.cachedMarginX = Math.max(16, (int)(var2 * 0.025F));
      this.cachedMarginY = Math.max(14, (int)(var3 * 0.03F));
      this.cachedLeftPanelX = this.cachedMarginX;
      this.cachedLeftPanelY = this.cachedMarginY;
      this.cachedLeftPanelH = var3 - this.cachedMarginY * 2;
      this.cachedRightPanelW = 9 * (this.cachedSlotSize + this.cachedSlotGap) - this.cachedSlotGap + 22;
      this.cachedRightPanelX = var2 - this.cachedMarginX - this.cachedRightPanelW;
      this.cachedRightPanelY = this.cachedMarginY;
      this.cachedRightPanelH = var3 - this.cachedMarginY * 2;
      this.cachedLeftPanelW = 6 * (this.cachedSlotSize + this.cachedSlotGap) - this.cachedSlotGap + 20;
      this.cachedCenterPodX = this.cachedLeftPanelX + this.cachedLeftPanelW + 6;
      this.cachedCenterPodY = this.cachedMarginY;
      this.cachedCenterPodW = Math.max(80, this.cachedRightPanelX - 6 - this.cachedCenterPodX);
      this.cachedCenterPodH = var3 - this.cachedMarginY * 2;
      int var4 = this.cachedCenterPodH - 44 - 18;
      this.cachedCenterPlayerScale = (int)Math.min(var4 / 2.15F, this.cachedCenterPodW * 0.43F);
      int var5 = (int)(this.cachedCenterPlayerScale * 2.1F);
      this.cachedCenterPlayerX = this.cachedCenterPodX + this.cachedCenterPodW / 2;
      this.cachedCenterPlayerY = this.cachedCenterPodY + 10 + (var4 + var5) / 2;
      int var6 = Mth.clamp(this.cachedEqSlotSize, 32, 42);
      int var7 = (int)(0.41F * this.cachedCenterPlayerScale);
      int var8 = this.cachedCenterPodW / 2 - 9 - var7;
      int var9 = Mth.clamp(var8, 40, 100);
      int var10 = Mth.clamp(var8 - var9, 0, 24);
      int var11 = this.cachedCenterPlayerX + var7 + var10;
      int var12 = this.cachedCenterPlayerX - var7 - var10 - var9;
      int var13 = this.cachedCenterPlayerY - (int)(1.8F * this.cachedCenterPlayerScale) - var6 / 2;
      int var14 = this.cachedCenterPlayerY - (int)(0.36F * this.cachedCenterPlayerScale) - var6 / 2;
      this.eqCards = new int[][]{{var11, var13, var9, var6}, {var12, var13, var9, var6}, {var12, var14, var9, var6}, {var11, var14, var9, var6}};
      int var15 = 9 * (this.cachedSlotSize + this.cachedSlotGap) - this.cachedSlotGap;
      int var16 = this.cachedSlotGap;
      int var17 = this.cachedWeaponH;
      int var18 = var15 - var17 - 3 * var16;
      int var19 = Math.round(var18 * 0.22F);
      this.cachedPistolW = var19;
      this.cachedWeapon1W = (var18 - var19) / 2;
      this.cachedGrenadeW = var15 - this.cachedWeapon1W * 2 - this.cachedPistolW - 3 * var16;
   }

   public void updateWalletCache() {
      int var1 = FLPVClientData.coins;
      int var2 = FLPVClientData.dollars;
      if (var1 != this.lastCoins || var2 != this.lastDollars) {
         this.lastCoins = var1;
         this.lastDollars = var2;
         this.cachedCoinsStr = String.format(Locale.US, "%,d", Math.max(0, var1));
         this.cachedDollarsStr = String.format(Locale.US, "%,d", Math.max(0, var2)) + "$";
         this.cachedWalletCoinsFormatted = "⛃ " + this.cachedCoinsStr;
         int var3 = 8 + this.font.width(this.cachedWalletCoinsFormatted);
         int var4 = 8 + this.font.width(this.cachedDollarsStr);
         this.cachedTotalWalletW = var3 + var4 + 22;
      }
   }

   protected void init() {
      super.init();
      this.imageWidth = this.width;
      this.imageHeight = this.height;
      this.leftPos = 0;
      this.topPos = 0;
      this.openStartTime = System.currentTimeMillis();
      this.isClosing = false;
      this.lastAppliedBlurRadius = -1.0F;
      this.recomputeLayout();
      this.updateWalletCache();
      this.scanVicinityItems();

      try {
         if (this.minecraft != null && this.minecraft.gameRenderer != null) {
            this.minecraft.gameRenderer.loadEffect(BLUR_SHADER);
            this.updateBlurRadius(0.0F);
         }
      } catch (Throwable var2) {
      }
   }

   public void resize(Minecraft var1, int var2, int var3) {
      super.resize(var1, var2, var3);
      this.recomputeLayout();

      try {
         if (var1.gameRenderer != null && var1.gameRenderer.currentEffect() != null) {
            var1.gameRenderer.currentEffect().resize(var1.getWindow().getWidth(), var1.getWindow().getHeight());
         }
      } catch (Throwable var5) {
      }
   }

   public void removed() {
      super.removed();
      this.inspect.close();

      try {
         if (this.minecraft != null && this.minecraft.gameRenderer != null) {
            this.minecraft.gameRenderer.shutdownEffect();
         }
      } catch (Throwable var2) {
      }
   }

   public void onClose() {
      if (FLPVExchangeModal.isOpen) {
         FLPVExchangeModal.close();
      } else if (!this.isClosing) {
         this.isClosing = true;
         this.closeStartTime = System.currentTimeMillis();
      } else {
         super.onClose();
      }
   }

   private void updateBlurRadius(float var1) {
      if (this.minecraft != null && this.minecraft.gameRenderer != null) {
         PostChain var2 = this.minecraft.gameRenderer.currentEffect();
         if (var2 != null) {
            float var3 = 6.5F * Math.max(0.0F, Math.min(1.0F, var1));
            if (!(Math.abs(var3 - this.lastAppliedBlurRadius) < 0.005F)) {
               this.lastAppliedBlurRadius = var3;

               try {
                  if (!passesFieldInitialized) {
                     passesFieldInitialized = true;

                     for (Field var7 : PostChain.class.getDeclaredFields()) {
                        if (List.class.isAssignableFrom(var7.getType())) {
                           var7.setAccessible(true);

                           try {
                              if (var7.get(var2) instanceof List var9 && !var9.isEmpty() && var9.get(0) instanceof PostPass) {
                                 passesField = var7;
                                 break;
                              }
                           } catch (Throwable var10) {
                           }
                        }
                     }
                  }

                  if (passesField != null) {
                     List var12 = (List)passesField.get(var2);
                     if (var12 != null) {
                        for (PostPass var14 : (List<PostPass>)var12) {
                           EffectInstance var15 = var14.getEffect();
                           if (var15 != null) {
                              Uniform var16 = var15.getUniform("Radius");
                              if (var16 != null) {
                                 var16.set(var3);
                              }
                           }
                        }
                     }
                  }
               } catch (Throwable var11) {
               }
            }
         }
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.inspect.keyPressed(var1)) {
         return true;
      } else if (FLPVExchangeModal.isOpen && var1 == 256) {
         FLPVExchangeModal.close();
         return true;
      } else if ((var1 == 256 || this.minecraft != null && this.minecraft.options.keyInventory.matches(var1, var2)) && !this.isClosing) {
         this.isClosing = true;
         this.closeStartTime = System.currentTimeMillis();
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   private void shut() {
      if (this.minecraft.player != null) {
         this.minecraft.player.closeContainer();
      } else {
         this.minecraft.setScreen(null);
      }
   }

   float getAnimationAlpha() {
      if (this.isClosing) {
         long var4 = System.currentTimeMillis() - this.closeStartTime;
         float var5 = Mth.clamp((float)var4 / 100.0F, 0.0F, 1.0F);
         if (var5 >= 1.0F && this.minecraft != null) {
            this.shut();
            return 0.0F;
         } else {
            return 1.0F - var5;
         }
      } else {
         long var1 = System.currentTimeMillis() - this.openStartTime;
         float var3 = Mth.clamp((float)var1 / 160.0F, 0.0F, 1.0F);
         return 1.0F - (float)Math.pow(1.0F - var3, 3.0);
      }
   }

   static int applyAlpha(int var0, float var1) {
      int var2 = (int)((var0 >> 24 & 0xFF) * var1);
      return var2 << 24 | var0 & 16777215;
   }

   protected void containerTick() {
      super.containerTick();
      if (++this.vicinityScanTimer >= 10) {
         this.vicinityScanTimer = 0;
         this.scanVicinityItems();
      }
   }

   private void scanVicinityItems() {
      if (this.minecraft != null && this.minecraft.player != null && this.minecraft.level != null) {
         LocalPlayer var1 = this.minecraft.player;
         ArrayList var2 = new ArrayList<>(this.vicinityItems);
         this.vicinityItems.clear();
         if (this.ownThings() && this.getCorpseSlotsCount() <= 0) {
            List<ItemEntity> var3 = var1.level().getEntitiesOfClass(ItemEntity.class, var1.getBoundingBox().inflate(4.5), Entity::isAlive);
            var3.sort(Comparator.comparingDouble(var1::distanceToSqr));
            var2.retainAll(var3);
            var3.removeAll(var2);
            this.vicinityItems.addAll(var2);
            this.vicinityItems.addAll(var3);
         }
      }
   }

   public int getCorpseSlotsCount() {
      return this.menu instanceof ReforgerInventoryMenu var1 ? var1.getCorpseSlotsCount() : 0;
   }

   public boolean hasBackpackEquipped() {
      if (this.menu instanceof ReforgerInventoryMenu var1) {
         return var1.hasBackpackEquipped();
      } else {
         return this.minecraft != null && this.minecraft.player != null ? !getEquippedBackpack(this.minecraft.player).isEmpty() : false;
      }
   }

   public static ItemStack getEquippedBackpack(Player var0) {
      if (var0 == null) {
         return ItemStack.EMPTY;
      } else {
         try {
            LazyOptional var1 = CuriosApi.getCuriosInventory(var0);
            if (var1.isPresent()) {
               ICuriosItemHandler var2 = (ICuriosItemHandler)var1.resolve().get();
               ICurioStacksHandler var3 = (ICurioStacksHandler)var2.getCurios().get("backpack");
               if (var3 != null && var3.getStacks().getSlots() > 0) {
                  ItemStack var4 = var3.getStacks().getStackInSlot(0);
                  if (!var4.isEmpty()) {
                     return var4;
                  }
               }

               var3 = (ICurioStacksHandler)var2.getCurios().get("back");
               if (var3 != null && var3.getStacks().getSlots() > 0) {
                  ItemStack var7 = var3.getStacks().getStackInSlot(0);
                  if (!var7.isEmpty()) {
                     return var7;
                  }
               }
            }
         } catch (Throwable var5) {
         }

         return ItemStack.EMPTY;
      }
   }

   public static IItemHandler getBackpackItemHandler(Player var0) {
      ItemStack var1 = getEquippedBackpack(var0);
      if (var1.isEmpty()) {
         return null;
      } else {
         LazyOptional var2 = var1.getCapability(ForgeCapabilities.ITEM_HANDLER);
         return (IItemHandler)(var2.isPresent() ? (IItemHandler)var2.resolve().get() : new ReforgerInventoryMenu.NbtBackedBackpackHandler(var1, 27));
      }
   }

   public int getSlotSize() {
      return this.cachedSlotSize;
   }

   public int getSlotGap() {
      return this.cachedSlotGap;
   }

   public int getEqSlotSize() {
      return this.cachedEqSlotSize;
   }

   public int getWeaponH() {
      return this.cachedWeaponH;
   }

   public int getQuickH() {
      return this.cachedQuickH;
   }

   public int getMarginX() {
      return this.cachedMarginX;
   }

   public int getMarginY() {
      return this.cachedMarginY;
   }

   public int getLeftPanelX() {
      return this.cachedLeftPanelX;
   }

   public int getLeftPanelY() {
      return this.cachedLeftPanelY;
   }

   public int getLeftPanelW() {
      return this.cachedLeftPanelW;
   }

   public int getLeftPanelH() {
      return this.cachedLeftPanelH;
   }

   public int getRightPanelW() {
      return this.cachedRightPanelW;
   }

   public int getRightPanelX() {
      return this.cachedRightPanelX;
   }

   public int getRightPanelY() {
      return this.cachedRightPanelY;
   }

   public int getRightPanelH() {
      return this.cachedRightPanelH;
   }

   public int getCenterPodX() {
      return this.cachedCenterPodX;
   }

   public int getCenterPodY() {
      return this.cachedCenterPodY;
   }

   public int getCenterPodW() {
      return this.cachedCenterPodW;
   }

   public int getCenterPodH() {
      return this.cachedCenterPodH;
   }

   int[] eqCard(int var1) {
      return this.eqCards[var1];
   }

   protected int own(Slot var1) {
      return var1.index;
   }

   protected int[] boxCell(int var1) {
      return new int[]{-10000, -10000};
   }

   protected boolean ownThings() {
      return true;
   }

   private boolean isWorn(Slot var1) {
      return this.menu instanceof ReforgerInventoryMenu
         ? var1.index < 5
         : this.menu instanceof InventoryMenu && var1.index >= 5 && var1.index < 9;
   }

   private boolean overEqCard(int var1, double var2, double var4) {
      if (!this.ownThings()) {
         return false;
      } else {
         int[] var6 = this.eqCards[var1];
         return this.hit(var2, var4, var6[0], var6[1], var6[2], var6[3]);
      }
   }

   public int getCenterPlayerX() {
      return this.cachedCenterPlayerX;
   }

   public int getCenterPlayerY() {
      return this.cachedCenterPlayerY;
   }

   public int getCenterPlayerScale() {
      return this.cachedCenterPlayerScale;
   }

   public int getSnarStartY() {
      return this.getRightPanelY() + 26;
   }

   public int getBackpackHeaderY() {
      return this.getSnarStartY() + 3 * (this.getSlotSize() + this.getSlotGap()) + 8;
   }

   public int getBackpackStartY() {
      return this.getBackpackHeaderY() + 20;
   }

   public int getQuickHeaderY() {
      return this.getRightPanelY() + this.getRightPanelH() - (this.getWeaponH() + this.getQuickH() + 34);
   }

   public int getQuickWeaponY() {
      return this.getQuickHeaderY() + 20;
   }

   public int getQuickSecondaryY() {
      return this.getQuickWeaponY() + this.getWeaponH() + this.getSlotGap();
   }

   public int getWeapon1W() {
      return this.cachedWeapon1W;
   }

   public int getPistolW() {
      return this.cachedPistolW;
   }

   public int getGrenadeW() {
      return this.cachedGrenadeW;
   }

   public int getWalletX() {
      this.updateWalletCache();
      return this.getCenterPodX() + this.getCenterPodW() - this.cachedTotalWalletW - 8;
   }

   public int getWalletY() {
      return this.getCenterPodY() + 4;
   }

   public int getWalletW() {
      this.updateWalletCache();
      return this.cachedTotalWalletW;
   }

   public int getWalletH() {
      return 16;
   }

   public int getLoadoutBtnX() {
      return this.getRightPanelX() + this.getRightPanelW() - 12 - this.getLoadoutBtnW();
   }

   public int getLoadoutBtnY() {
      return this.getRightPanelY() + 7;
   }

   public int getLoadoutBtnW() {
      return 80;
   }

   public int getLoadoutBtnH() {
      return 15;
   }

   private boolean bodycam(Slot slot) {
       return this.menu instanceof ReforgerInventoryMenu m && m.bodycamSlot>=0 && slot.index==m.bodycamSlot;
   }
   private int[] bodycamBox(){
       int[] card=this.eqCard(3);
       return new int[]{card[0],card[1]+card[3]+7,card[2],28};
   }
   public int getSlotItemX(Slot var1) {
      if(bodycam(var1))return bodycamBox()[0]+5;
      int var2 = var1.index;
      int var3 = this.getRightPanelX();
      int var4 = this.getSlotSize();
      int var5 = this.getSlotGap();
      if (this.menu instanceof ReforgerInventoryMenu) {
         if (var2 >= 0 && var2 <= 2) {
            return this.eqCard(var2)[0] + 5;
         } else if (var2 == 3) {
            return -10000;
         } else if (var2 == 4) {
            return this.eqCard(3)[0] + 5;
         } else if (var2 == 5) {
            return -10000;
         } else if (var2 >= 6 && var2 <= 32) {
            int var15 = (var2 - 6) % 9;
            return var3 + 12 + var15 * (var4 + var5) + (var4 - 16) / 2;
         } else if (var2 < 33 || var2 > 59) {
            int var14 = this.getWeapon1W();
            int var17 = this.getPistolW();
            if (var2 == 60) {
               return var3 + 12 + (var14 - 16) / 2;
            } else if (var2 == 61) {
               return var3 + 12 + var14 + var5 + (var14 - 16) / 2;
            } else if (var2 == 62) {
               return var3 + 12 + 2 * (var14 + var5) + (var17 - 16) / 2;
            } else if (var2 == 63) {
               return var3 + 12 + 2 * var14 + var17 + 3 * var5 + (this.getGrenadeW() - 16) / 2;
            } else if (var2 >= 64 && var2 <= 68) {
               int var19 = var2 - 64;
               int var21 = 9 * (var4 + var5) - var5;
               int var23 = (var21 - 4 * var5) / 5;
               return var3 + 12 + var19 * (var23 + var5) + (var23 - 16) / 2;
            } else if (var2 >= 69) {
               int var18 = this.corpseLocal(var2 - 69);
               if (var18 < 0) {
                  return -10000;
               } else {
                  int var20 = var18 % 6;
                  int var22 = this.getLeftPanelX() + 10;
                  return var22 + var20 * (var4 + var5) + (var4 - 16) / 2;
               }
            } else {
               return -10000;
            }
         } else if (!this.hasBackpackEquipped()) {
            return -10000;
         } else {
            int var13 = (var2 - 33) % 9;
            return var3 + 12 + var13 * (var4 + var5) + (var4 - 16) / 2;
         }
      } else {
         var2 = this.own(var1);
         if (var2 < 0) {
            return this.boxCell(-1 - var2)[0] + (var4 - 16) / 2;
         } else if (var2 >= 0 && var2 <= 4) {
            return -10000;
         } else if (var2 == 8) {
            return -10000;
         } else if (var2 == 45) {
            return -10000;
         } else if (var2 >= 5 && var2 <= 7) {
            return this.eqCard(var2 - 5)[0] + 5;
         } else if (var2 >= 9 && var2 <= 35) {
            int var12 = var2 - 9;
            int var16 = var12 % 9;
            return var3 + 12 + var16 * (var4 + var5) + (var4 - 16) / 2;
         } else {
            int var6 = this.getWeapon1W();
            int var7 = this.getPistolW();
            if (var2 == 36) {
               return var3 + 12 + (var6 - 16) / 2;
            } else if (var2 == 37) {
               return var3 + 12 + var6 + var5 + (var6 - 16) / 2;
            } else if (var2 == 38) {
               return var3 + 12 + 2 * (var6 + var5) + (var7 - 16) / 2;
            } else if (var2 == 39) {
               return var3 + 12 + 2 * var6 + var7 + 3 * var5 + (this.getGrenadeW() - 16) / 2;
            } else if (var2 >= 40 && var2 <= 44) {
               int var8 = var2 - 40;
               int var9 = 9 * (var4 + var5) - var5;
               int var10 = (var9 - 4 * var5) / 5;
               return var3 + 12 + var8 * (var10 + var5) + (var10 - 16) / 2;
            } else {
               return -10000;
            }
         }
      }
   }

   public int getSlotItemY(Slot var1) {
      if(bodycam(var1))return bodycamBox()[1]+6;
      int var2 = var1.index;
      int var3 = this.getSlotSize();
      int var4 = this.getSlotGap();
      int var5 = this.getWeaponH();
      int var6 = this.getQuickH();
      if (this.menu instanceof ReforgerInventoryMenu) {
         if (var2 >= 0 && var2 <= 2) {
            return this.eqCard(var2)[1] + (this.eqCard(var2)[3] - 16) / 2;
         } else if (var2 == 3) {
            return -10000;
         } else if (var2 == 4) {
            return this.eqCard(3)[1] + (this.eqCard(3)[3] - 16) / 2;
         } else if (var2 == 5) {
            return -10000;
         } else if (var2 >= 6 && var2 <= 32) {
            int var13 = (var2 - 6) / 9;
            return this.getSnarStartY() + var13 * (var3 + var4) + (var3 - 16) / 2;
         } else if (var2 >= 33 && var2 <= 59) {
            if (!this.hasBackpackEquipped()) {
               return -10000;
            } else {
               int var12 = (var2 - 33) / 9;
               return this.getBackpackStartY() + var12 * (var3 + var4) + (var3 - 16) / 2;
            }
         } else if (var2 >= 60 && var2 <= 63) {
            return this.getQuickWeaponY() + (var5 - 16) / 2;
         } else if (var2 >= 64 && var2 <= 68) {
            return this.getQuickSecondaryY() + (var6 - 16) / 2;
         } else if (var2 >= 69) {
            int var11 = this.corpseLocal(var2 - 69);
            if (var11 < 0) {
               return -10000;
            } else {
               int var14 = var11 / 6;
               int var9 = this.getLeftPanelY() + 32;
               return var9 + var14 * (var3 + var4) + (var3 - 16) / 2;
            }
         } else {
            return -10000;
         }
      } else {
         var2 = this.own(var1);
         if (var2 < 0) {
            return this.boxCell(-1 - var2)[1] + (var3 - 16) / 2;
         } else if (var2 >= 0 && var2 <= 4) {
            return -10000;
         } else if (var2 == 8) {
            return -10000;
         } else if (var2 == 45) {
            return -10000;
         } else if (var2 >= 5 && var2 <= 7) {
            return this.eqCard(var2 - 5)[1] + (this.eqCard(var2 - 5)[3] - 16) / 2;
         } else if (var2 >= 9 && var2 <= 35) {
            int var7 = var2 - 9;
            int var8 = var7 / 9;
            return this.getSnarStartY() + var8 * (var3 + var4) + (var3 - 16) / 2;
         } else if (var2 >= 36 && var2 <= 39) {
            return this.getQuickWeaponY() + (var5 - 16) / 2;
         } else {
            return var2 >= 40 && var2 <= 44 ? this.getQuickSecondaryY() + (var6 - 16) / 2 : -10000;
         }
      }
   }

   private int corpsePageSplit() {
      if (!(this.menu instanceof ReforgerInventoryMenu var1)) {
         return -1;
      } else {
         int var3 = var1.corpsePageSplit();
         return var3 > 0 && var3 < var1.getCorpseSlotsCount() ? var3 : -1;
      }
   }

   private int corpseLocal(int var1) {
      int var2 = this.corpsePageSplit();
      if (var2 < 0) {
         return var1;
      } else if (this.corpsePage == 0) {
         return var1 < var2 ? var1 : -1;
      } else {
         return var1 >= var2 ? var1 - var2 : -1;
      }
   }

   private int[] corpseTab(int var1) {
      int var2 = this.getSlotSize();
      int var3 = this.getSlotGap();
      int var4 = Math.max(1, this.corpsePageSplit());
      int var5 = (Math.max(var4, ((ReforgerInventoryMenu)this.menu).getCorpseSlotsCount() - var4) + 5) / 6;
      int var6 = (this.getLeftPanelW() - 20 - 4) / 2;
      return new int[]{this.getLeftPanelX() + 10 + var1 * (var6 + 4), this.getLeftPanelY() + 32 + var5 * (var2 + var3) + 6, var6, 16};
   }

   public static int calculateSlotX(Slot var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.screen instanceof ReforgerInventoryScreen var2 ? var2.getSlotItemX(var0) : var0.x;
   }

   public static int calculateSlotY(Slot var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.screen instanceof ReforgerInventoryScreen var2 ? var2.getSlotItemY(var0) : var0.y;
   }

   public void renderBackground(GuiGraphics var1) {
   }

   protected void renderLabels(GuiGraphics var1, int var2, int var3) {
   }

   protected void renderBg(GuiGraphics var1, float var2, int var3, int var4) {
      float var5 = this.getAnimationAlpha();
      this.renderLeft(var1, var3, var4, var5);
      this.renderMiddle(var1, var3, var4, var5);
      this.renderRight(var1, var3, var4, var5);
   }

   protected void renderLeft(GuiGraphics var1, int var2, int var3, float var4) {
      int var5 = this.getLeftPanelX();
      int var6 = this.getLeftPanelY();
      int var7 = this.getLeftPanelW();
      int var8 = this.getLeftPanelH();
      int var9 = this.getSlotSize();
      int var10 = this.getSlotGap();
      this.renderCustomPanel(var1, var5, var6, var7, var8, var4);
      String var11 = this.title == null ? "" : this.title.getString();
      boolean var12 = this.getCorpseSlotsCount() > 0;
      String var13 = var12 ? (var11.startsWith("Обыск") ? var11 : "Вещи убитого") : "Рядом";
      int var14 = this.vicinityItems.size();
      this.renderSectionHeader(var1, var5 + 10, var6 + 9, var7 - 20, var13, var12 ? "" : (var14 > 0 ? "предметов: " + var14 : "на земле пусто"), var4);
      int var15 = var6 + 32;
      int var16 = Math.max(1, (var8 - 42) / (var9 + var10));
      if (this.corpsePageSplit() > 0) {
         int[] var17 = this.corpseTab(0);
         var16 = Math.min(var16, (var17[1] - 6 - var15) / (var9 + var10));

         for (int var18 = 0; var18 < 2; var18++) {
            int[] var19 = this.corpseTab(var18);
            boolean var20 = this.corpsePage == var18;
            var1.fill(var19[0], var19[1], var19[0] + var19[2], var19[1] + var19[3], applyAlpha(var20 ? 1725745576 : 1426063360, var4));
            var1.fill(var19[0], var19[1] + var19[3] - 2, var19[0] + var19[2], var19[1] + var19[3], applyAlpha(var20 ? -2307672 : -11184811, var4));
            String var21 = var18 == 0 ? "Вещи" : "Рюкзак";
            InventoryCards.text(
               var1, var21, var19[0] + (var19[2] - InventoryCards.width(var21, 7.0F)) / 2.0F, var19[1] + 4.5F, 7.0F, var20 ? -923173 : -7108486, var4
            );
         }
      }

      for (int var22 = 0; var22 < var16; var22++) {
         for (int var23 = 0; var23 < 6; var23++) {
            int var24 = var5 + 10 + var23 * (var9 + var10);
            int var25 = var15 + var22 * (var9 + var10);
            this.renderCustomSlot(var1, var24, var25, var9, var9, var2, var3, var4);
         }
      }
   }

   private void renderMiddle(GuiGraphics var1, int var2, int var3, float var4) {
      int var5 = this.getCenterPodX();
      int var6 = this.getCenterPodY();
      int var7 = this.getCenterPodW();
      int var8 = this.getCenterPodH();
      this.renderCustomPanel(var1, var5, var6, var7, var8, var4);
      if (this.minecraft != null && this.minecraft.player != null) {
         float var9 = this.uiScale();
         var1.enableScissor((int)((var5 + 1) * var9), (int)((var6 + 1) * var9), (int)((var5 + var7 - 1) * var9), (int)((var6 + var8 - 44 - 2) * var9));
         renderPlayerReforger(var1, this.getCenterPlayerX(), this.getCenterPlayerY(), this.getCenterPlayerScale(), var2, var3, this.minecraft.player);
         var1.disableScissor();
         var1.flush();
         RenderSystem.clear(256, Minecraft.ON_OSX);
         InventoryCards.fighter(var1, this.minecraft.player, var5 + 9, var6 + var8 - 44, var7 - 18, var4);
      }

      if(this.menu instanceof ReforgerInventoryMenu m && m.bodycamSlot>=0) {
          int[] b=bodycamBox();
          this.renderCustomSlot(var1,b[0],b[1],b[2],b[3],var2,var3,var4);
          var1.drawString(this.font,"G-0",b[0]+26,b[1]+10,0xffded8cb,false);
      }
      String[] var19 = new String[]{"Шлем", "Броня", "Ноги", "Рюкзак"};
      int var10 = this.getCenterPlayerX();
      int var11 = this.getCenterPlayerY();
      int var12 = this.getCenterPlayerScale();

      for (int var13 = 0; var13 < 4; var13++) {
         int[] var14 = this.eqCard(var13);
         ItemStack var15 = var13 == 3
            ? getEquippedBackpack(this.minecraft != null ? this.minecraft.player : null)
            : (
               this.menu instanceof ReforgerInventoryMenu var16
                  ? ((Slot)var16.slots.get(var13)).getItem()
                  : (
                     this.minecraft != null && this.minecraft.player != null
                        ? (ItemStack)this.minecraft.player.getInventory().armor.get(3 - var13)
                        : ItemStack.EMPTY
                  )
            );
         if (!var15.isEmpty()) {
            if (var13 == 0) {
               InventoryCards.tie(var1, var14[0], var14[1] + var14[3] * 0.5F, var10 + 0.17F * var12, var11 - 1.9F * var12, var4);
            } else if (var13 == 1) {
               InventoryCards.tie(var1, var14[0] + var14[2], var14[1] + var14[3] * 0.7F, var10 - 0.08F * var12, var11 - 1.28F * var12, var4);
            } else if (var13 == 2) {
               InventoryCards.tie(var1, var14[0] + var14[2], var14[1] + var14[3] * 0.4F, var10 - 0.12F * var12, var11 - 0.55F * var12, var4);
            } else {
               InventoryCards.tie(var1, var14[0], var14[1] + var14[3] * 0.3F, var10 + 0.2F * var12, var11 - 1.02F * var12, var4);
            }
         }

         var1.fill(var14[0] + 1, var14[1] + 1, var14[0] + var14[2] - 1, var14[1] + var14[3] - 1, applyAlpha(-1877930227, var4));
         this.renderCustomSlot(var1, var14[0], var14[1], var14[2], var14[3], this.ownThings() ? var2 : -1, var3, var4);
         if (var15.isEmpty()) {
            int var20 = applyAlpha(1157627903, var4);
            int var21 = var14[0] + 5;
            int var18 = var14[1] + (var14[3] - 16) / 2;
            if (var13 == 0) {
               this.renderHelmetSilhouette(var1, var21, var18, var20);
            } else if (var13 == 1) {
               this.renderChestSilhouette(var1, var21, var18, var20);
            } else if (var13 == 2) {
               this.renderLegsSilhouette(var1, var21, var18, var20);
            } else {
               this.renderBackpackSilhouette(var1, var21, var18, var20);
            }
         }

         InventoryCards.worn(
            var1, var15, var19[var13], var13 == 3 ? "занято " + this.filledBackpack() + " из 27" : null, var14[0], var14[1], var14[2], var14[3], var4
         );
      }
   }

   private void renderRight(GuiGraphics var1, int var2, int var3, float var4) {
      int var5 = this.getSlotSize();
      int var6 = this.getSlotGap();
      int var7 = this.getWeaponH();
      int var8 = this.getQuickH();
      int var9 = this.getRightPanelX();
      int var10 = this.getRightPanelY();
      int var11 = this.getRightPanelW();
      int var12 = this.getRightPanelH();
      this.renderCustomPanel(var1, var9, var10, var11, var12, var4);
      this.renderSectionHeader(var1, var9 + 12, var10 + 9, var11 - 24, "Снаряжение", this.filledMain() + " из 27", var4);
      int var13 = this.getSnarStartY();

      for (int var14 = 0; var14 < 3; var14++) {
         for (int var15 = 0; var15 < 9; var15++) {
            int var16 = var9 + 12 + var15 * (var5 + var6);
            int var17 = var13 + var14 * (var5 + var6);
            this.renderCustomSlot(var1, var16, var17, var5, var5, var2, var3, var4);
         }
      }

      if (this.hasBackpackEquipped()) {
         int var28 = this.getBackpackHeaderY();
         this.renderSectionHeader(var1, var9 + 12, var28 + 2, var11 - 24, this.backpackTitle(), this.filledBackpack() + " из 27", var4);
         int var31 = this.getBackpackStartY();

         for (int var34 = 0; var34 < 3; var34++) {
            for (int var37 = 0; var37 < 9; var37++) {
               int var18 = var9 + 12 + var37 * (var5 + var6);
               int var19 = var31 + var34 * (var5 + var6);
               this.renderCustomSlot(var1, var18, var19, var5, var5, var2, var3, var4);
            }
         }
      }

      if (this.minecraft != null && this.minecraft.player != null) {
         int var29 = (this.hasBackpackEquipped() ? this.getBackpackStartY() : this.getSnarStartY()) + 3 * (var5 + var6) + 6;
         int var32 = this.getQuickHeaderY() - 6;
         int var35 = 9 * (var5 + var6) - var6;
         int var38 = var32 - var29;
         LocalPlayer var40 = this.minecraft.player;
         boolean var42 = this.hoveredSlot != null && this.hoveredSlot.hasItem() && this.menu.getCarried().isEmpty();
         ItemStack var20 = var42 ? this.hoveredSlot.getItem() : var40.getMainHandItem();
         byte var21 = 60;
         int var22 = var21 + 70;
         if (!var20.isEmpty() && (var38 >= var22 || var42 && var38 >= 46)) {
            InventoryCards.item(var1, var40, var20, var42 && var38 >= var21, var9 + 12, var29 + 2, var35, var4);
            if (var38 < var22) {
               var29 = var32;
            } else {
               var29 += var21 + 6;
            }
         }

         UnitBonusPanel.draw(var1, var40.getUUID(), var9 + 12, var29, var35, var32 - var29, var4, var2, var3, this.uiScale());
      }

      int var30 = this.getQuickHeaderY();
      this.renderSectionHeader(var1, var9 + 12, var30 + 2, var11 - 24, "Быстрый доступ", "", var4);
      int var33 = this.getQuickWeaponY();
      int var36 = this.getWeapon1W();
      int var39 = this.getPistolW();
      int var41 = this.getGrenadeW();
      int var43 = var9 + 12;
      this.renderCustomSlot(var1, var43, var33, var36, var7, var2, var3, var4);
      this.renderQuickLabel(var1, 0, var43, var33, var36, var7, var4);
      if (this.isSlotEmpty(36, 0)) {
         this.renderSilhouette(var1, SPR15_ICON, var43 + (var36 - 63) / 2, var33 + (var7 - 18) / 2, 63, 18, var4);
      }

      int var44 = var43 + var36 + var6;
      this.renderCustomSlot(var1, var44, var33, var36, var7, var2, var3, var4);
      this.renderQuickLabel(var1, 1, var44, var33, var36, var7, var4);
      if (this.isSlotEmpty(37, 1)) {
         this.renderSilhouette(var1, SPR15_ICON, var44 + (var36 - 63) / 2, var33 + (var7 - 18) / 2, 63, 18, var4);
      }

      int var45 = var44 + var36 + var6;
      this.renderCustomSlot(var1, var45, var33, var39, var7, var2, var3, var4);
      this.renderQuickLabel(var1, 2, var45, var33, var39, var7, var4);
      if (this.isSlotEmpty(38, 2)) {
         this.renderSilhouette(var1, MK23_ICON, var45 + (var39 - 26) / 2, var33 + (var7 - 16) / 2, 26, 16, var4);
      }

      int var46 = var45 + var39 + var6;
      this.renderCustomSlot(var1, var46, var33, var41, var7, var2, var3, var4);
      this.renderQuickLabel(var1, 3, var46, var33, var41, var7, var4);
      if (this.isSlotEmpty(39, 3)) {
         this.renderGrenadeSilhouette(var1, var46, var33, var41, var7, var4);
      }

      int var23 = this.getQuickSecondaryY();
      int var24 = 9 * (var5 + var6) - var6;
      int var25 = (var24 - 4 * var6) / 5;

      for (int var26 = 0; var26 < 5; var26++) {
         int var27 = var9 + 12 + var26 * (var25 + var6);
         this.renderCustomSlot(var1, var27, var23, var25, var8, var2, var3, var4);
         this.renderQuickLabel(var1, 4 + var26, var27, var23, var25, var8, var4);
      }
   }

   private void renderTacticalWallet(GuiGraphics var1, int var2, int var3, float var4) {
      this.updateWalletCache();
      int var5 = this.getWalletX();
      int var6 = this.getWalletY();
      int var7 = this.getWalletW();
      int var8 = this.getWalletH();
      boolean var9 = var2 >= var5 && var2 <= var5 + var7 && var3 >= var6 && var3 <= var6 + var8;
      this.drawPlate(
         var1,
         var5,
         var6,
         var7,
         var8,
         var9 ? applyAlpha(-432590809, var4) : applyAlpha(-534437606, var4),
         var9 ? applyAlpha(-11744401, var4) : applyAlpha(-12568531, var4)
      );
      this.drawFLPVText(var1, this.cachedWalletCoinsFormatted, var5 + 6, var6 + 2, applyAlpha(-998837, var4));
      int var10 = var5 + 8 + this.font.width(this.cachedWalletCoinsFormatted) + 2;
      var1.fill(var10, var6 + 3, var10 + 1, var6 + var8 - 3, applyAlpha(-12568531, var4));
      this.drawFLPVText(var1, this.cachedDollarsStr, var10 + 6, var6 + 2, applyAlpha(-11744401, var4));
      int var11 = var10 + 8 + this.font.width(this.cachedDollarsStr) + 2;
      var1.fill(var11, var6 + 3, var11 + 1, var6 + var8 - 3, applyAlpha(-12568531, var4));
      this.drawFLPVText(var1, "⇄", var11 + 5, var6 + 2, applyAlpha(var9 ? -1 : -6056318, var4));
   }

   private void drawPlate(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      int var8 = Math.min(3, Math.max(1, Math.min(var4, var5) / 6));
      var1.fill(var2 + var8, var3, var2 + var4 - var8, var3 + var5, var7);
      var1.fill(var2, var3 + var8, var2 + var4, var3 + var5 - var8, var7);
      var1.fill(var2 + 1, var3 + var8, var2 + var4 - 1, var3 + var5 - var8, var6);
      var1.fill(var2 + var8, var3 + 1, var2 + var4 - var8, var3 + var5 - 1, var6);
      if (var8 > 1) {
         var1.fill(var2 + 1, var3 + 1, var2 + var8, var3 + var8, var7);
         var1.fill(var2 + var4 - var8, var3 + 1, var2 + var4 - 1, var3 + var8, var7);
         var1.fill(var2 + 1, var3 + var5 - var8, var2 + var8, var3 + var5 - 1, var7);
         var1.fill(var2 + var4 - var8, var3 + var5 - var8, var2 + var4 - 1, var3 + var5 - 1, var7);
      }

      var1.fill(var2 + var8 + 1, var3 + 1, var2 + var4 - var8 - 1, var3 + 2, 352321535);
      var1.fill(var2 + var8 + 1, var3 + var5 - 2, var2 + var4 - var8 - 1, var3 + var5 - 1, 805306368);
   }

   void renderCustomPanel(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      var1.fill(var2, var3, var2 + var4, var3 + var5, applyAlpha(-770634229, var6));
   }

   void renderSectionHeader(GuiGraphics var1, int var2, int var3, int var4, String var5, String var6, float var7) {
      float var8 = InventoryCards.width(var6, 7.0F);
      InventoryCards.text(var1, InventoryCards.fit(var5, 11.0F, var4 - var8 - 8.0F), var2, var3, 11.0F, -923173, var7);
      InventoryCards.right(var1, var6, var2 + var4, var3 + 2, 7.0F, -4016479, var7);
   }

   static void tip(GuiGraphics var0, float var1, int var2, int var3, BiConsumer<Integer, Integer> var4) {
      var0.pose().pushPose();
      var0.pose().scale(1.0F / var1, 1.0F / var1, 1.0F);
      var4.accept((int)(var2 * var1), (int)(var3 * var1));
      var0.pose().popPose();
   }

   private void tip(GuiGraphics var1, int var2, int var3, BiConsumer<Integer, Integer> var4) {
      tip(var1, this.uiScale(), var2, var3, var4);
   }

   private int filledMain() {
      int var1 = 0;
      if (this.minecraft != null && this.minecraft.player != null) {
         for (int var2 = 9; var2 < 36; var2++) {
            if (!((ItemStack)this.minecraft.player.getInventory().items.get(var2)).isEmpty()) {
               var1++;
            }
         }

         return var1;
      } else {
         return 0;
      }
   }

   private String backpackTitle() {
      int var1 = this.minecraft == null ? 0 : FLPVBackpackRules.size(ReforgerInventoryMenu.getEquippedBackpackStack(this.minecraft.player));
      return PACK_TITLE[Math.max(0, Math.min(3, var1))];
   }

   private int filledBackpack() {
      int var1 = 0;
      if (this.menu instanceof ReforgerInventoryMenu var2) {
         for (int var5 = 33; var5 < 60; var5++) {
            if (((Slot)var2.slots.get(var5)).hasItem()) {
               var1++;
            }
         }
      } else if (this.minecraft != null && this.minecraft.player != null) {
         IItemHandler var6 = getBackpackItemHandler(this.minecraft.player);

         for (int var4 = 0; var6 != null && var4 < 27 && var4 < var6.getSlots(); var4++) {
            if (!var6.getStackInSlot(var4).isEmpty()) {
               var1++;
            }
         }
      }

      return var1;
   }

   void renderCustomSlot(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, float var8) {
      boolean var9 = var6 >= var2 && var6 < var2 + var4 && var7 >= var3 && var7 < var3 + var5;
      int var10 = var9 ? applyAlpha(-2307672, var8) : applyAlpha(-13423838, var8);
      int var11 = var9 ? applyAlpha(-1339284195, var8) : applyAlpha(-1977738988, var8);
      var1.fill(var2 + 1, var3, var2 + var4 - 1, var3 + 1, var10);
      var1.fill(var2 + 1, var3 + var5 - 1, var2 + var4 - 1, var3 + var5, var10);
      var1.fill(var2, var3 + 1, var2 + 1, var3 + var5 - 1, var10);
      var1.fill(var2 + var4 - 1, var3 + 1, var2 + var4, var3 + var5 - 1, var10);
      var1.fill(var2 + 1, var3 + 1, var2 + var4 - 1, var3 + var5 - 1, var11);
      if (var9) {
         var1.fill(var2 + 1, var3 + 1, var2 + var4 - 1, var3 + var5 - 1, applyAlpha(953993640, var8));
      }
   }

   private void drawFLPVText(GuiGraphics var1, String var2, int var3, int var4, int var5) {
      try {
         FLPVFont.getNoAA(12.0F).draw(var1.pose(), var2, var3, var4, var5);
      } catch (Throwable var7) {
         var1.drawString(this.font, "§l" + var2, var3, var4, var5, false);
      }
   }

   private void renderQuickLabel(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, float var7) {
      if (this.minecraft != null && this.minecraft.player != null) {
         Inventory var8 = this.minecraft.player.getInventory();
         boolean var9 = var8.selected == var2;
         if (var9) {
            var1.fill(var3 + 1, var4 + 1, var3 + var5 - 1, var4 + var6 - 1, applyAlpha(517786024, var7));
            this.drawBoxOutline(var1, var3, var4, var5, var6, applyAlpha(-2307672, var7));
         }

         InventoryCards.text(var1, String.valueOf(var2 + 1), var3 + 3, var4 + 3, 6.0F, var9 ? -2307672 : -7108486, var7);
         ItemStack var10 = (ItemStack)var8.items.get(var2);
         if (var2 < 3 && !var10.isEmpty()) {
            InventoryCards.text(var1, InventoryCards.fit(InventoryCards.plain(var10.getHoverName()), 6.0F, var5 - 13), var3 + 10, var4 + 3, 6.0F, -4016479, var7);
         }
      }
   }

   private void renderSilhouette(GuiGraphics var1, ResourceLocation var2, int var3, int var4, int var5, int var6, float var7) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.4F * var7);
      var1.blit(var2, var3, var4, 0.0F, 0.0F, var5, var6, var5, var6);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private void renderHelmetSilhouette(GuiGraphics var1, int var2, int var3, int var4) {
      var1.fill(var2 + 3, var3 + 2, var2 + 13, var3 + 4, var4);
      var1.fill(var2 + 2, var3 + 4, var2 + 14, var3 + 9, var4);
      var1.fill(var2 + 2, var3 + 9, var2 + 6, var3 + 14, var4);
      var1.fill(var2 + 10, var3 + 9, var2 + 14, var3 + 14, var4);
      var1.fill(var2 + 6, var3 + 11, var2 + 10, var3 + 13, var4);
   }

   private void renderChestSilhouette(GuiGraphics var1, int var2, int var3, int var4) {
      var1.fill(var2 + 2, var3 + 2, var2 + 6, var3 + 6, var4);
      var1.fill(var2 + 10, var3 + 2, var2 + 14, var3 + 6, var4);
      var1.fill(var2 + 1, var3 + 6, var2 + 15, var3 + 13, var4);
      var1.fill(var2 + 3, var3 + 13, var2 + 13, var3 + 15, var4);
   }

   private void renderLegsSilhouette(GuiGraphics var1, int var2, int var3, int var4) {
      var1.fill(var2 + 2, var3 + 2, var2 + 14, var3 + 5, var4);
      var1.fill(var2 + 2, var3 + 5, var2 + 7, var3 + 14, var4);
      var1.fill(var2 + 9, var3 + 5, var2 + 14, var3 + 14, var4);
   }

   private void renderBackpackSilhouette(GuiGraphics var1, int var2, int var3, int var4) {
      this.renderSilhouette(var1, RUKZAK_ICON, var2 - 2, var3 - 2, 20, 20, 1.0F);
   }

   private void renderGrenadeSilhouette(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      int var7 = applyAlpha(1442840575, var6);
      var1.fill(var2 + var4 / 2 - 3, var3 + 4, var2 + var4 / 2 + 3, var3 + 7, var7);
      this.drawBoxOutline(var1, var2 + var4 / 2 - 6, var3 + 7, 12, Math.max(4, var5 - 12), var7);
   }

   private void drawBoxOutline(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      var1.fill(var2, var3, var2 + var4, var3 + 1, var6);
      var1.fill(var2, var3 + var5 - 1, var2 + var4, var3 + var5, var6);
      var1.fill(var2, var3 + 1, var2 + 1, var3 + var5, var6);
      var1.fill(var2 + var4 - 1, var3, var2 + var4, var3 + var5, var6);
   }

   private boolean isSlotEmpty(int var1, int var2) {
      if (this.menu instanceof InventoryMenu) {
         if (var1 >= 0 && var1 < this.menu.slots.size()) {
            return !((Slot)this.menu.slots.get(var1)).hasItem();
         }
      } else if (this.menu instanceof ReforgerInventoryMenu var3) {
         int var5 = 60 + var2;
         if (var5 >= 0 && var5 < var3.slots.size()) {
            return !((Slot)var3.slots.get(var5)).hasItem();
         }
      } else if (this.minecraft != null && this.minecraft.player != null) {
         return ((ItemStack)this.minecraft.player.getInventory().items.get(var2)).isEmpty();
      }

      return true;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      UiFont.enterCaps();

      try {
         this.renderAll(var1, var2, var3, var4);
      } finally {
         UiFont.exitCaps();
      }
   }

   private void renderAll(GuiGraphics var1, int var2, int var3, float var4) {
      float var5 = this.getAnimationAlpha();
      if (var5 <= 0.01F) {
         if (this.isClosing && this.minecraft != null) {
            this.shut();
         }
      } else {
         this.updateBlurRadius(var5);
         float var6 = this.uiScale();
         InventoryCards.k = var6 * (float)this.minecraft.getWindow().getGuiScale();
         int var7 = (int)(var2 / var6);
         int var8 = (int)(var3 / var6);
         PoseStack var9 = var1.pose();
         var9.pushPose();
         if (var6 != 1.0F) {
            var9.scale(var6, var6, 1.0F);
         }

         this.renderBackground(var1);
         this.renderBg(var1, var4, var7, var8);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var5);
         boolean var10 = this.activeContextMenu != null && this.activeContextMenu.isMouseOver(var7, var8);
         this.hoveredSlot = var10 ? null : this.findCustomSlot(var7, var8);
         this.tickSlotAnimations();
         int var11 = this.getRightPanelX();

         for (Slot var13 : this.menu.slots) {
            int var14 = this.getSlotItemX(var13);
            int var15 = this.getSlotItemY(var13);
            if (var14 >= -5000 && var15 >= -5000) {
               ItemStack var16 = var13.getItem();
               if (!var16.isEmpty() && !this.isWorn(var13)) {
                  boolean var17 = this.menu instanceof ReforgerInventoryMenu && var13.index == 60
                     || !(this.menu instanceof ReforgerInventoryMenu) && this.own(var13) == 36;
                  boolean var18 = this.menu instanceof ReforgerInventoryMenu && var13.index == 61
                     || !(this.menu instanceof ReforgerInventoryMenu) && this.own(var13) == 37;
                  boolean var19 = this.menu instanceof ReforgerInventoryMenu && var13.index == 62
                     || !(this.menu instanceof ReforgerInventoryMenu) && this.own(var13) == 38;
                  if (var17 || var18) {
                     var9.pushPose();
                     int var38 = this.getWeapon1W();
                     int var43 = var11 + 12 + (var17 ? 0 : var38 + this.getSlotGap());
                     this.poseSlotItem(var9, var13.index, var43 + var38 / 2.0F, this.getQuickWeaponY() + this.getWeaponH() / 2.0F + 3.0F, 1.5F);
                     var1.renderItem(var16, -8, -8);
                     var1.renderItemDecorations(this.font, var16, -8, -8);
                     var9.popPose();
                  } else if (var19) {
                     var9.pushPose();
                     int var20 = this.getWeapon1W();
                     int var21 = this.getPistolW();
                     int var22 = var11 + 12 + 2 * (var20 + this.getSlotGap());
                     this.poseSlotItem(var9, var13.index, var22 + var21 / 2.0F, this.getQuickWeaponY() + this.getWeaponH() / 2.0F + 3.5F, 1.25F);
                     var1.renderItem(var16, -8, -8);
                     var1.renderItemDecorations(this.font, var16, -8, -8);
                     var9.popPose();
                  } else {
                     var9.pushPose();
                     this.poseSlotItem(var9, var13.index, var14 + 8.0F, var15 + 8.0F, 1.12F);
                     var1.renderItem(var16, -8, -8);
                     var1.renderItemDecorations(this.font, var16, -8, -8, "");
                     var9.popPose();
                     InventoryCards.count(var1, var16, var14 + 8.0F + this.getSlotSize() / 2.0F - 2.0F, var15 + 8.0F + this.getSlotSize() / 2.0F - 2.0F, var5);
                  }

                  if (this.menu instanceof ReforgerInventoryMenu var39
                     && var13.index >= 69
                     && var13.index < 69 + var39.getCorpseSlotsCount()
                     && ReforgerInventoryMenu.isForbiddenCorpseItem(var16)) {
                     var9.pushPose();
                     var9.translate(0.0F, 0.0F, 150.0F);
                     var1.fill(var14 - 1, var15 - 1, var14 + 17, var15 + 17, 1156531268);
                     this.drawBoxOutline(var1, var14 - 2, var15 - 2, 20, 20, -1997585340);
                     var9.popPose();
                  }
               }
            }
         }

         if (this.hoveredSlot != null && !this.menu.getCarried().isEmpty()) {
            this.hitW = 0;
            this.isMouseOverSlot(this.hoveredSlot, var7, var8);
            if (this.hitW > 0) {
               int var29 = this.fits(this.hoveredSlot, this.menu.getCarried()) ? 8248127 : 15680580;
               var1.fill(this.hitX + 1, this.hitY + 1, this.hitX + this.hitW - 1, this.hitY + this.hitH - 1, 805306368 | var29);
               this.drawBoxOutline(var1, this.hitX, this.hitY, this.hitW, this.hitH, 0xFF000000 | var29);
            }
         }

         int[] var30 = this.eqCard(3);
         ItemStack var31 = getEquippedBackpack(this.minecraft != null ? this.minecraft.player : null);
         boolean var32 = this.activeContextMenu != null && this.activeContextMenu.isMouseOver(var7, var8);
         int var33 = this.getLeftPanelX() + 10;
         int var34 = this.getLeftPanelY() + 32;
         int var35 = this.getSlotSize();
         int var36 = this.getSlotGap();
         int var37 = Math.max(1, (this.getLeftPanelH() - 42) / (var35 + var36));

         for (int var40 = 0; var40 < this.vicinityItems.size() && var40 < var37 * 6; var40++) {
            ItemEntity var45 = this.vicinityItems.get(var40);
            if (var45 != null && var45.isAlive()) {
               ItemStack var51 = var45.getItem();
               int var23 = var40 % 6;
               int var24 = var40 / 6;
               int var25 = var33 + var23 * (var35 + var36) + (var35 - 16) / 2;
               int var26 = var34 + var24 * (var35 + var36) + (var35 - 16) / 2;
               var9.pushPose();
               var9.translate(var25 + 8.0F, var26 + 8.0F, 100.0F);
               var9.scale(1.12F, 1.12F, 1.0F);
               var1.renderItem(var51, -8, -8);
               var1.renderItemDecorations(this.font, var51, -8, -8, "");
               var9.popPose();
               InventoryCards.count(var1, var51, var25 + 6.0F + var35 / 2.0F, var26 + 6.0F + var35 / 2.0F, var5);
               if (!var32 && var7 >= var25 - 7 && var7 < var25 + 23 && var8 >= var26 - 7 && var8 < var26 + 23 && this.menu.getCarried().isEmpty()) {
                  this.tip(var1, var7, var8, (var3x, var4x) -> var1.renderTooltip(this.font, var51, var3x, var4x));
               }
            }
         }

         if (this.hasBackpackEquipped() && this.menu instanceof InventoryMenu && this.minecraft != null && this.minecraft.player != null) {
            IItemHandler var41 = getBackpackItemHandler(this.minecraft.player);
            if (var41 != null) {
               int var46 = this.getRightPanelX() + 12;
               int var52 = this.getBackpackStartY();

               for (int var58 = 0; var58 < 27 && var58 < var41.getSlots(); var58++) {
                  ItemStack var60 = var41.getStackInSlot(var58);
                  int var62 = var58 % 9;
                  int var63 = var58 / 9;
                  int var27 = var46 + var62 * (var35 + var36) + (var35 - 16) / 2;
                  int var28 = var52 + var63 * (var35 + var36) + (var35 - 16) / 2;
                  if (!var60.isEmpty()) {
                     var9.pushPose();
                     var9.translate(var27 + 8.0F, var28 + 8.0F, 100.0F);
                     var9.scale(1.12F, 1.12F, 1.0F);
                     var1.renderItem(var60, -8, -8);
                     var1.renderItemDecorations(this.font, var60, -8, -8, "");
                     var9.popPose();
                     InventoryCards.count(var1, var60, var27 + 6.0F + var35 / 2.0F, var28 + 6.0F + var35 / 2.0F, var5);
                  }

                  if (!var32
                     && var7 >= var27 - 7
                     && var7 < var27 + 23
                     && var8 >= var28 - 7
                     && var8 < var28 + 23
                     && this.menu.getCarried().isEmpty()
                     && !var60.isEmpty()) {
                     this.tip(var1, var7, var8, (var3x, var4x) -> var1.renderTooltip(this.font, var60, var3x, var4x));
                  }
               }
            }
         }

         ItemStack var42 = this.menu.getCarried();
         if (!var42.isEmpty()) {
            var9.pushPose();
            float var47 = Mth.clamp((float)(System.currentTimeMillis() - this.carryAt) / 110.0F, 0.0F, 1.0F);
            float var53 = 1.12F + 0.22F * (1.0F - (1.0F - var47) * (1.0F - var47));
            var9.translate(this.preciseMouseX() / var6, this.preciseMouseY() / var6, 250.0F);
            var9.scale(var53, var53, 1.0F);
            var1.renderItem(var42, -8, -8);
            var1.renderItemDecorations(this.font, var42, -8, -8, "");
            InventoryCards.count(var1, var42, 9.0F, 9.0F, 1.0F);
            var9.popPose();
         }

         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         this.renderArmaBodyPartBadges(var1, var7, var8, var5);
         if (!var32) {
            if (this.ownThings()
               && inRect(var7, var8, var30[0], var30[1], var30[2], var30[3])
               && var42.isEmpty()
               && !var31.isEmpty()
               && !(this.menu instanceof ReforgerInventoryMenu)) {
               this.tip(var1, var7, var8, (var3x, var4x) -> var1.renderTooltip(this.font, var31, var3x, var4x));
            }

            if (this.hoveredSlot != null && this.hoveredSlot.hasItem() && var42.isEmpty()) {
               if (this.menu instanceof ReforgerInventoryMenu var48
                  && this.hoveredSlot.index >= 69
                  && this.hoveredSlot.index < 69 + var48.getCorpseSlotsCount()
                  && ReforgerInventoryMenu.isForbiddenCorpseItem(this.hoveredSlot.getItem())) {
                  List var55 = this.getTooltipFromContainerItem(this.hoveredSlot.getItem());
                  var55.add(Component.literal("§c\ud83d\udd12 Оружие/нож заблокировано (нельзя забрать)"));
                  this.tip(var1, var7, var8, (var3x, var4x) -> var1.renderComponentTooltip(this.font, var55, var3x, var4x));
               } else {
                  this.tip(var1, var7, var8, (var2x, var3x) -> var1.renderTooltip(this.font, this.hoveredSlot.getItem(), var2x, var3x));
               }
            }

            ReforgerInventoryScreen.BodyPartTarget var49 = this.findBodyPart(var7, var8);
            if (var49 != null && this.minecraft != null && this.minecraft.player != null) {
               ReforgerInventoryScreen.PartHealthInfo var56 = getPartHealthInfo(this.minecraft.player, var49);
               if (var56.isDamaged || var56.isHealing) {
                  this.renderArmaMedicalTooltip(var1, var7, var8, var49, var56);
               }
            }
         }

         if (this.activeContextMenu != null) {
            this.activeContextMenu.render(var1, this.font, var7, var8);
         }

         if (FLPVExchangeModal.isOpen) {
            float var50 = this.height / 1080.0F / var6;
            int var57 = (int)(this.width / var6 / var50);
            int var59 = (int)(var7 / var50);
            int var61 = (int)(var8 / var50);
            var1.pose().pushPose();
            var1.pose().translate(0.0F, 0.0F, 500.0F);
            var1.pose().scale(var50, var50, 1.0F);
            FLPVExchangeModal.render(var1, var57, 1080, var59, var61);
            var1.pose().popPose();
         }

         var9.popPose();
         this.inspect.render(var1, this.width, this.height);
      }
   }

   protected void slotClicked(Slot var1, int var2, int var3, ClickType var4) {
      if (!this.isClosing) {
         if (var1 != null && this.menu instanceof ReforgerInventoryMenu var5 && var1.index >= 69 && var1.index < 69 + var5.getCorpseSlotsCount()) {
            if ((var4 == ClickType.PICKUP || var4 == ClickType.QUICK_MOVE || var4 == ClickType.THROW)
               && ReforgerInventoryMenu.isForbiddenCorpseItem(var1.getItem())) {
               return;
            }

            if (!this.menu.getCarried().isEmpty() && ReforgerInventoryMenu.isForbiddenCorpseItem(this.menu.getCarried())) {
               return;
            }
         }

         int var13 = this.menu instanceof ReforgerInventoryMenu ? 60 : 36;
         int var14 = this.menu instanceof ReforgerInventoryMenu ? 61 : 37;
         int var7 = this.menu instanceof ReforgerInventoryMenu ? 62 : 38;
         if (var1 != null) {
            int var8 = this.own(var1);
            if (var8 != var13 && var8 != var14) {
               if (var8 == var7
                  && var4 == ClickType.PICKUP
                  && !this.menu.getCarried().isEmpty()
                  && !ReforgerInventoryMenu.isTacZPistol(this.menu.getCarried())
                  && !ReforgerInventoryMenu.isRPG(this.menu.getCarried())
                  && !ReforgerInventoryMenu.isMortarItem(this.menu.getCarried())
                  && !ReforgerInventoryMenu.isKnife(this.menu.getCarried())) {
                  return;
               }
            } else if (var4 == ClickType.PICKUP
               && !this.menu.getCarried().isEmpty()
               && !ReforgerInventoryMenu.isTacZMainWeapon(this.menu.getCarried())
               && !ReforgerInventoryMenu.isTacZPistol(this.menu.getCarried())
               && !ReforgerInventoryMenu.isRPG(this.menu.getCarried())
               && !ReforgerInventoryMenu.isMortarItem(this.menu.getCarried())) {
               return;
            }

            if (var4 == ClickType.SWAP && var3 >= 0 && var3 < 9) {
               ItemStack var9 = var1.getItem();
               ItemStack var10 = this.minecraft != null && this.minecraft.player != null
                  ? this.minecraft.player.getInventory().getItem(var3)
                  : ItemStack.EMPTY;
               if (var3 != 0 && var3 != 1) {
                  if (var3 == 2
                     && !var9.isEmpty()
                     && !ReforgerInventoryMenu.isTacZPistol(var9)
                     && !ReforgerInventoryMenu.isRPG(var9)
                     && !ReforgerInventoryMenu.isMortarItem(var9)
                     && !ReforgerInventoryMenu.isKnife(var9)) {
                     return;
                  }
               } else if (!var9.isEmpty()
                  && !ReforgerInventoryMenu.isTacZMainWeapon(var9)
                  && !ReforgerInventoryMenu.isTacZPistol(var9)
                  && !ReforgerInventoryMenu.isRPG(var9)
                  && !ReforgerInventoryMenu.isMortarItem(var9)) {
                  return;
               }

               if (var8 != var13 && var8 != var14) {
                  if (var8 == var7
                     && !var10.isEmpty()
                     && !ReforgerInventoryMenu.isTacZPistol(var10)
                     && !ReforgerInventoryMenu.isRPG(var10)
                     && !ReforgerInventoryMenu.isMortarItem(var10)
                     && !ReforgerInventoryMenu.isKnife(var10)) {
                     return;
                  }
               } else if (!var10.isEmpty()
                  && !ReforgerInventoryMenu.isTacZMainWeapon(var10)
                  && !ReforgerInventoryMenu.isTacZPistol(var10)
                  && !ReforgerInventoryMenu.isRPG(var10)
                  && !ReforgerInventoryMenu.isMortarItem(var10)) {
                  return;
               }

               if (this.menu instanceof ReforgerInventoryMenu var11
                  && var1.index >= 69
                  && var1.index < 69 + var11.getCorpseSlotsCount()
                  && (ReforgerInventoryMenu.isForbiddenCorpseItem(var9) || ReforgerInventoryMenu.isForbiddenCorpseItem(var10))) {
                  return;
               }
            }
         }

         super.slotClicked(var1, var2, var3, var4);
      }
   }

   private boolean isMouseOverSlot(Slot var1, double var2, double var4) {
      if(bodycam(var1)){
          int[] b=bodycamBox();return this.hit(var2,var4,b[0],b[1],b[2],b[3]);
      }
      int var6 = var1.index;
      int var7 = this.getRightPanelX();
      int var8 = this.getSlotSize();
      int var9 = this.getSlotGap();
      int var10 = this.getWeaponH();
      int var11 = this.getQuickH();
      int var12 = this.getQuickWeaponY();
      int var13 = this.getQuickSecondaryY();
      int var14 = this.getWeapon1W();
      int var15 = this.getPistolW();
      int var16 = this.getGrenadeW();
      int var17 = 9 * (var8 + var9) - var9;
      int var18 = (var17 - 4 * var9) / 5;
      if (this.menu instanceof ReforgerInventoryMenu) {
         if (var6 >= 0 && var6 <= 2) {
            return this.overEqCard(var6, var2, var4);
         } else if (var6 == 4) {
            return this.overEqCard(3, var2, var4);
         } else if (var6 >= 6 && var6 <= 32) {
            int var30 = (var6 - 6) % 9;
            int var35 = (var6 - 6) / 9;
            int var38 = var7 + 12 + var30 * (var8 + var9);
            int var41 = this.getSnarStartY() + var35 * (var8 + var9);
            return this.hit(var2, var4, var38, var41, var8, var8);
         } else if (var6 >= 33 && var6 <= 59) {
            if (!this.hasBackpackEquipped()) {
               return false;
            } else {
               int var29 = (var6 - 33) % 9;
               int var34 = (var6 - 33) / 9;
               int var37 = var7 + 12 + var29 * (var8 + var9);
               int var40 = this.getBackpackStartY() + var34 * (var8 + var9);
               return this.hit(var2, var4, var37, var40, var8, var8);
            }
         } else if (var6 == 60) {
            return this.hit(var2, var4, var7 + 12, var12, var14, var10);
         } else if (var6 == 61) {
            return this.hit(var2, var4, var7 + 12 + var14 + var9, var12, var14, var10);
         } else if (var6 == 62) {
            return this.hit(var2, var4, var7 + 12 + 2 * (var14 + var9), var12, var15, var10);
         } else if (var6 == 63) {
            return this.hit(var2, var4, var7 + 12 + 2 * var14 + var15 + 3 * var9, var12, var16, var10);
         } else if (var6 >= 64 && var6 <= 68) {
            int var28 = var6 - 64;
            int var33 = var7 + 12 + var28 * (var18 + var9);
            return this.hit(var2, var4, var33, var13, var18, var11);
         } else if (var6 >= 69) {
            int var27 = this.corpseLocal(var6 - 69);
            if (var27 < 0) {
               return false;
            } else {
               int var32 = var27 % 6;
               int var36 = var27 / 6;
               int var39 = this.getLeftPanelX() + 10 + var32 * (var8 + var9);
               int var42 = this.getLeftPanelY() + 32 + var36 * (var8 + var9);
               return this.hit(var2, var4, var39, var42, var8, var8);
            }
         } else {
            return false;
         }
      } else {
         var6 = this.own(var1);
         if (var6 < 0) {
            int[] var26 = this.boxCell(-1 - var6);
            return this.hit(var2, var4, var26[0], var26[1], var8, var8);
         } else if (var6 >= 0 && var6 <= 4) {
            return false;
         } else if (var6 == 8 || var6 == 45) {
            return false;
         } else if (var6 >= 5 && var6 <= 7) {
            return this.overEqCard(var6 - 5, var2, var4);
         } else if (var6 >= 9 && var6 <= 35) {
            int var25 = var6 - 9;
            int var31 = var25 % 9;
            int var21 = var25 / 9;
            int var22 = var7 + 12 + var31 * (var8 + var9);
            int var23 = this.getSnarStartY() + var21 * (var8 + var9);
            return this.hit(var2, var4, var22, var23, var8, var8);
         } else if (var6 == 36) {
            return this.hit(var2, var4, var7 + 12, var12, var14, var10);
         } else if (var6 == 37) {
            return this.hit(var2, var4, var7 + 12 + var14 + var9, var12, var14, var10);
         } else if (var6 == 38) {
            return this.hit(var2, var4, var7 + 12 + 2 * (var14 + var9), var12, var15, var10);
         } else if (var6 == 39) {
            return this.hit(var2, var4, var7 + 12 + 2 * var14 + var15 + 3 * var9, var12, var16, var10);
         } else if (var6 >= 40 && var6 <= 44) {
            int var19 = var6 - 40;
            int var20 = var7 + 12 + var19 * (var18 + var9);
            return this.hit(var2, var4, var20, var13, var18, var11);
         } else {
            return false;
         }
      }
   }

   boolean hit(double var1, double var3, int var5, int var6, int var7, int var8) {
      this.hitX = var5;
      this.hitY = var6;
      this.hitW = var7;
      this.hitH = var8;
      return var1 >= var5 && var1 < var5 + var7 && var3 >= var6 && var3 < var6 + var8;
   }

   public Slot findCustomSlot(double var1, double var3) {
      if (this.menu != null && this.menu.slots != null) {
         for (Slot var6 : this.menu.slots) {
            if (this.isMouseOverSlot(var6, var1, var3) && var6.isActive()) {
               return var6;
            }
         }

         double var9 = this.getSlotGap() / 2.0 + 0.5;

         for (Slot var8 : this.menu.slots) {
            if (var8.isActive()) {
               this.hitW = 0;
               this.isMouseOverSlot(var8, var1, var3);
               if (this.hitW > 0
                  && var1 >= this.hitX - var9
                  && var1 < this.hitX + this.hitW + var9
                  && var3 >= this.hitY - var9
                  && var3 < this.hitY + this.hitH + var9) {
                  return var8;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private boolean fits(Slot var1, ItemStack var2) {
      if (this.menu instanceof ReforgerInventoryMenu var3) {
         if (!ReforgerInventoryMenu.accepts(var1.index, var2)) {
            return false;
         }

         if (var1.index >= 69 && var1.index < 69 + var3.getCorpseSlotsCount() && ReforgerInventoryMenu.isForbiddenCorpseItem(var2)) {
            return false;
         }
      }

      return var1.mayPlace(var2);
   }

   private void returnToSource(Slot var1) {
      ItemStack var2 = this.menu.getCarried();
      if (!var2.isEmpty() && !var1.hasItem() && this.fits(var1, var2)) {
         if (var1.index < 69 || this.getCorpseSlotsCount() <= 0 || var2.getItem() == this.dragItem) {
            this.flyFromMouse(var2);
            this.slotClicked(var1, var1.index, 0, ClickType.PICKUP);
         }
      }
   }

   private void flyFromMouse(ItemStack var1) {
      if (this.minecraft != null) {
         float var2 = this.uiScale();
         this.flyItem = var1.getItem();
         this.flyX = this.preciseMouseX() / var2;
         this.flyY = this.preciseMouseY() / var2;
         this.flyAt = System.currentTimeMillis();
      }
   }

   private void flyFromSlot(Slot var1) {
      this.flyItem = var1.getItem().getItem();
      this.flyX = this.getSlotItemX(var1) + 8.0F;
      this.flyY = this.getSlotItemY(var1) + 8.0F;
      this.flyAt = System.currentTimeMillis();
   }

   private float preciseMouseX() {
      Window var1 = this.minecraft.getWindow();
      return (float)(this.minecraft.mouseHandler.xpos() * var1.getGuiScaledWidth() / Math.max(1, var1.getScreenWidth()));
   }

   private float preciseMouseY() {
      Window var1 = this.minecraft.getWindow();
      return (float)(this.minecraft.mouseHandler.ypos() * var1.getGuiScaledHeight() / Math.max(1, var1.getScreenHeight()));
   }

   private void tickSlotAnimations() {
      int var1 = this.menu.slots.size();
      long var2 = System.currentTimeMillis();
      long var4 = System.nanoTime();
      float var6 = this.lastFrameNanos == 0L ? 0.0F : Math.min(0.1F, (float)(var4 - this.lastFrameNanos) / 1.0E9F);
      this.lastFrameNanos = var4;
      boolean var7 = this.slotHover.length != var1;
      if (var7) {
         this.slotHover = new float[var1];
         this.slotPopAt = new long[var1];
         this.slotFromX = new float[var1];
         this.slotFromY = new float[var1];
         this.slotSeen = new Item[var1];
      }

      float var8 = 1.0F - (float)Math.exp(-var6 * 18.0F);

      for (int var9 = 0; var9 < var1; var9++) {
         Slot var10 = (Slot)this.menu.slots.get(var9);
         this.slotHover[var9] = this.slotHover[var9] + ((var10 == this.hoveredSlot ? 1.0F : 0.0F) - this.slotHover[var9]) * var8;
         ItemStack var11 = var10.getItem();
         Item var12 = var11.isEmpty() ? null : var11.getItem();
         if (!var7 && var12 != null && var12 != this.slotSeen[var9] && var2 - this.openStartTime > 400L) {
            this.slotPopAt[var9] = var2;
            this.slotFromX[var9] = Float.NaN;
            if (var12 == this.flyItem && var2 - this.flyAt < 700L) {
               this.slotFromX[var9] = this.flyX;
               this.slotFromY[var9] = this.flyY;
               this.flyItem = null;
            }
         }

         this.slotSeen[var9] = var12;
      }

      boolean var13 = !this.menu.getCarried().isEmpty();
      if (var13 && !this.wasCarrying) {
         this.carryAt = var2;
      }

      this.wasCarrying = var13;
   }

   private void poseSlotItem(PoseStack var1, int var2, float var3, float var4, float var5) {
      float var6 = 1.0F;
      float var7 = 0.0F;
      float var8 = 0.0F;
      float var9 = 100.0F;
      if (var2 >= 0 && var2 < this.slotHover.length) {
         var6 += 0.14F * this.slotHover[var2];
         long var10 = System.currentTimeMillis() - this.slotPopAt[var2];
         boolean var12 = !Float.isNaN(this.slotFromX[var2]);
         float var13 = var12 ? 170.0F : 130.0F;
         if ((float)var10 < var13) {
            float var14 = 1.0F - (float)var10 / var13;
            var14 = var14 * var14 * var14;
            if (var12) {
               var7 = (this.slotFromX[var2] - var3) * var14;
               var8 = (this.slotFromY[var2] - var4) * var14;
               var9 = 200.0F;
            } else {
               var6 *= 1.0F - 0.35F * var14;
            }
         }
      }

      var1.translate(var3 + var7, var4 + var8, var9);
      var1.scale(var5 * var6, var5 * var6, 1.0F);
   }

   public boolean isHoveringSlot(Slot var1, double var2, double var4) {
      return this.isMouseOverSlot(var1, var2, var4);
   }

   private static boolean inRect(int var0, int var1, int var2, int var3, int var4, int var5) {
      return var0 >= var2 && var0 < var2 + var4 && var1 >= var3 && var1 < var3 + var5;
   }

   private ReforgerInventoryScreen.BodyPartTarget findBodyPart(double var1, double var3) {
      if (this.minecraft != null && this.minecraft.player != null) {
         int var5 = this.getCenterPlayerScale();
         int var6 = this.getCenterPlayerX();
         int var7 = this.getCenterPlayerY();

         for (ReforgerInventoryScreen.BodyPartTarget var11 : ReforgerInventoryScreen.BodyPartTarget.values()) {
            int var12 = var6 + (int)(var11.relX * var5);
            int var13 = var7 + (int)(var11.relY * var5);
            byte var14 = 15;
            if (var1 >= var12 - var14 && var1 <= var12 + var14 && var3 >= var13 - var14 && var3 <= var13 + var14) {
               return var11;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private boolean hasHealingItem() {
      if (this.minecraft != null && this.minecraft.player != null) {
         ItemStack var1 = this.menu.getCarried();
         if (FLPVUtils.isHealingItem(var1)) {
            return true;
         } else {
            LocalPlayer var2 = this.minecraft.player;

            for (ItemStack var4 : var2.getInventory().items) {
               if (FLPVUtils.isHealingItem(var4)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private void applyBandageToPart(ReforgerInventoryScreen.BodyPartTarget var1) {
      if (this.minecraft != null && this.minecraft.player != null) {
         LocalPlayer var2 = this.minecraft.player;
         ReforgerInventoryScreen.PartHealthInfo var3 = getPartHealthInfo(var2, var1);
         if (var3.isDamaged && !var3.isHealing) {
            ItemStack var4 = this.menu.getCarried();
            boolean var5 = false;
            int var6 = -1;
            if (FLPVUtils.isHealingItem(var4)) {
               var5 = true;
            } else {
               for (int var7 = 0; var7 < var2.getInventory().items.size(); var7++) {
                  ItemStack var8 = (ItemStack)var2.getInventory().items.get(var7);
                  if (FLPVUtils.isHealingItem(var8)) {
                     if (var8.hasTag() && var8.getTag().getInt("flpv_uses") >= 1) {
                        var6 = var7;
                        break;
                     }

                     if (var6 < 0 || MedicalItem.isKit((ItemStack)var2.getInventory().items.get(var6))) {
                        var6 = var7;
                     }
                  }
               }
            }

            if (!var5 && var6 < 0) {
               var2.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.5F, 0.7F);
            } else {
               HEALING_START_TIMES.computeIfAbsent(var2.getUUID(), var0 -> new long[8])[var1.id] = System.currentTimeMillis();
               FLPVNetwork.sendToServerSafe(new HealBodyPartPacket(var1.id, var5, var6));
               var2.playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 1.0F, 1.0F);
            }
         }
      }
   }

   private void renderArmaBodyPartBadges(GuiGraphics var1, int var2, int var3, float var4) {
      if (this.minecraft != null && this.minecraft.player != null) {
         LocalPlayer var5 = this.minecraft.player;
         int var6 = this.getCenterPlayerScale();
         int var7 = this.getCenterPlayerX();
         int var8 = this.getCenterPlayerY();
         long var9 = System.currentTimeMillis();
         float var11 = 0.7F + 0.3F * Mth.sin((float)(var9 % 1500L) / 1500.0F * (float) Math.PI * 2.0F);
         PoseStack var12 = var1.pose();
         var12.pushPose();
         var12.translate(0.0F, 0.0F, 300.0F);

         for (ReforgerInventoryScreen.BodyPartTarget var16 : ReforgerInventoryScreen.BodyPartTarget.values()) {
            ReforgerInventoryScreen.PartHealthInfo var17 = getPartHealthInfo(var5, var16);
            if (var17.isDamaged || var17.isHealing) {
               int var18 = var7 + (int)(var16.relX * var6);
               int var19 = var8 + (int)(var16.relY * var6);
               byte var20 = 22;
               boolean var21 = var2 >= var18 - var20 / 2 - 3 && var2 <= var18 + var20 / 2 + 3 && var3 >= var19 - var20 / 2 - 3 && var3 <= var19 + var20 / 2 + 3;
               this.drawArmaHexBadge(var1, var18, var19, var20, var17.isHealing, var17.isDamaged, var21, var4, var11);
            }
         }

         var12.popPose();
      }
   }

   private void drawArmaHexBadge(GuiGraphics var1, int var2, int var3, int var4, boolean var5, boolean var6, boolean var7, float var8, float var9) {
      int var10 = var4 / 2;
      int var11;
      int var12;
      int var13;
      if (var5) {
         int var14 = (int)(221.0F * var8);
         int var15 = (int)(255.0F * var8 * var9);
         var11 = var14 << 24 | 3287843;
         var12 = var15 << 24 | 46296;
         var13 = (int)(68.0F * var8 * var9) << 24 | 38599;
      } else if (var6) {
         int var16 = (int)(221.0F * var8);
         int var21 = (int)(255.0F * var8 * var9);
         var11 = var16 << 24 | 4853262;
         var12 = var21 << 24 | 15680580;
         var13 = (int)(68.0F * var8 * var9) << 24 | 14427686;
      } else {
         int var17 = (int)(170.0F * var8);
         int var22 = (int)(255.0F * var8);
         var11 = var17 << 24 | 1318936;
         var12 = var22 << 24 | 2278750;
         var13 = 0;
      }

      if (var7) {
         var12 = (int)(255.0F * var8) << 24 | -2307672;
      }

      if (var13 != 0) {
         var1.fill(var2 - var10 - 2, var3 - var10 - 2, var2 + var10 + 2, var3 + var10 + 2, var13);
      }

      var1.fill(var2 - var10 + 3, var3 - var10, var2 + var10 - 3, var3 + var10, var11);
      var1.fill(var2 - var10, var3 - var10 + 3, var2 + var10, var3 + var10 - 3, var11);
      var1.fill(var2 - var10 + 3, var3 - var10, var2 + var10 - 3, var3 - var10 + 1, var12);
      var1.fill(var2 - var10 + 3, var3 + var10 - 1, var2 + var10 - 3, var3 + var10, var12);
      var1.fill(var2 - var10, var3 - var10 + 3, var2 - var10 + 1, var3 + var10 - 3, var12);
      var1.fill(var2 + var10 - 1, var3 - var10 + 3, var2 + var10, var3 + var10 - 3, var12);
      var1.fill(var2 - var10 + 1, var3 - var10 + 1, var2 - var10 + 3, var3 - var10 + 3, var12);
      var1.fill(var2 + var10 - 3, var3 - var10 + 1, var2 + var10 - 1, var3 - var10 + 3, var12);
      var1.fill(var2 - var10 + 1, var3 + var10 - 3, var2 - var10 + 3, var3 + var10 - 1, var12);
      var1.fill(var2 + var10 - 3, var3 + var10 - 3, var2 + var10 - 1, var3 + var10 - 1, var12);
      if (var5) {
         int var18 = (int)(255.0F * var8) << 24 | 15853012;
         var1.fill(var2 - 6, var3 - 1, var2 + 6, var3 + 1, var18);
         var1.fill(var2 - 2, var3 - 4, var2 + 2, var3 + 4, var18);
      } else if (var6) {
         int var19 = (int)(255.0F * var8) << 24 | 16772075;
         var1.fill(var2 - 5, var3 - 3, var2 - 1, var3 - 1, var19);
         var1.fill(var2 - 2, var3 - 1, var2 + 2, var3 + 1, var19);
         var1.fill(var2 + 1, var3 + 1, var2 + 5, var3 + 3, var19);
         var1.fill(var2 - 1, var3 - 4, var2 + 1, var3 - 2, var19);
         var1.fill(var2 - 1, var3 + 2, var2 + 1, var3 + 4, var19);
      } else {
         int var20 = (int)(136.0F * var8) << 24 | 8843180;
         var1.fill(var2 - 4, var3 - 1, var2 + 4, var3 + 1, var20);
         var1.fill(var2 - 1, var3 - 4, var2 + 1, var3 + 4, var20);
      }
   }

   private void renderArmaMedicalTooltip(
      GuiGraphics var1, int var2, int var3, ReforgerInventoryScreen.BodyPartTarget var4, ReforgerInventoryScreen.PartHealthInfo var5
   ) {
      if (this.minecraft != null && this.minecraft.player != null) {
         byte var6 = 8;
         short var7 = 168;
         float var8 = var5.currentHealth / 2.0F;
         float var9 = var5.maxHealth / 2.0F;
         String var10;
         int var11;
         if (var8 < 0.05F) {
            var10 = "Критическое ранение";
            var11 = -52429;
         } else if (var8 <= var9 * 0.4F) {
            var10 = "Тяжёлое ранение";
            var11 = -45747;
         } else if (var8 <= var9 * 0.75F) {
            var10 = "Среднее ранение";
            var11 = -18432;
         } else if (var8 < var9 - 0.05F) {
            var10 = "Лёгкое ранение";
            var11 = -139193;
         } else {
            var10 = "Без повреждений";
            var11 = -14498466;
         }

         String var12 = String.format("Сердечек: %.1f из %.1f", var8, var9);
         String var13;
         int var14;
         if (var5.isHealing) {
            var13 = String.format("Наложен жгут, ещё %.1f с", var5.healRemainingSec);
            var14 = -13058568;
         } else if (this.hasHealingItem()) {
            var13 = "Нажмите ЛКМ, чтобы наложить бинт";
            var14 = -10496;
         } else {
            var13 = "Нужен бинт или аптечка";
            var14 = -5596024;
         }

         byte var15 = 78;
         int var16 = var2 + 14;
         int var17 = var3 - 14;
         int var18 = (int)(this.width / this.uiScale());
         int var19 = (int)(this.height / this.uiScale());
         if (var16 + var7 > var18 - 10) {
            var16 = var2 - var7 - 14;
         }

         if (var17 + var15 > var19 - 10) {
            var17 = var19 - var15 - 10;
         }

         PoseStack var20 = var1.pose();
         var20.pushPose();
         var20.translate(0.0F, 0.0F, 600.0F);
         var1.fill(var16, var17, var16 + var7, var17 + var15, -435089652);
         this.drawBoxOutline(var1, var16, var17, var7, var15, 1090519039);
         InventoryCards.text(var1, var4.name, var16 + var6, var17 + 7, 9.0F, -2307672, 1.0F);
         InventoryCards.text(var1, var10, var16 + var6, var17 + 22, 7.5F, var11, 1.0F);
         InventoryCards.text(var1, var12, var16 + var6, var17 + 34, 7.5F, -1906448, 1.0F);
         if (var5.isDamaged) {
            InventoryCards.text(var1, var4.debuffName, var16 + var6, var17 + 48, 7.5F, -3418655, 1.0F);
         } else {
            InventoryCards.text(var1, "Функция в норме", var16 + var6, var17 + 48, 7.5F, -7934036, 1.0F);
         }

         InventoryCards.text(var1, var13, var16 + var6, var17 + 62, 7.5F, var14, 1.0F);
         var20.popPose();
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.isClosing) {
         return true;
      } else if (this.inspect.mouseClicked(var1, var3, var5)) {
         return true;
      } else {
         float var6 = this.uiScale();
         double var7 = var1 / var6;
         double var9 = var3 / var6;
         if (FLPVExchangeModal.isOpen) {
            float var11 = this.height / 1080.0F / var6;
            int var12 = (int)(var7 / var11);
            int var13 = (int)(var9 / var11);
            if (FLPVExchangeModal.mouseClicked(var12, var13, var5)) {
               return true;
            }
         }

         if (this.corpsePageSplit() > 0 && this.menu.getCarried().isEmpty()) {
            for (int var25 = 0; var25 < 2; var25++) {
               int[] var28 = this.corpseTab(var25);
               if (var7 >= var28[0] && var7 < var28[0] + var28[2] && var9 >= var28[1] && var9 < var28[1] + var28[3]) {
                  this.corpsePage = var25;
                  return true;
               }
            }
         }

         if (this.activeContextMenu != null) {
            if (this.activeContextMenu.mouseClicked(var7, var9, var5)) {
               this.activeContextMenu = null;
               return true;
            }

            this.activeContextMenu = null;
         }

         if (var5 == 0) {
            int var26 = this.getWalletX();
            int var29 = this.getWalletY();
            int var31 = this.getWalletW();
            int var14 = this.getWalletH();
            if (this.ownThings() && var7 >= var26 && var7 <= var26 + var31 && var9 >= var29 && var9 <= var29 + var14) {
               FLPVExchangeModal.open();
               if (this.minecraft != null && this.minecraft.player != null) {
                  this.minecraft.player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.7F, 1.0F);
               }

               return true;
            }

            ReforgerInventoryScreen.BodyPartTarget var15 = this.findCustomSlot(var7, var9) != null ? null : this.findBodyPart(var7, var9);
            if (var15 != null) {
               this.applyBandageToPart(var15);
               return true;
            }
         }

         int var27 = this.getLeftPanelX() + 10;
         int var30 = this.getLeftPanelY() + 32;
         int var32 = this.getSlotSize();
         int var33 = this.getSlotGap();
         int var34 = Math.max(1, (this.getLeftPanelH() - 42) / (var32 + var33));

         for (int var16 = 0; var16 < var34 && var5 == 0 && this.menu.getCarried().isEmpty(); var16++) {
            for (int var17 = 0; var17 < 6; var17++) {
               int var18 = var27 + var17 * (var32 + var33);
               int var19 = var30 + var16 * (var32 + var33);
               if (var7 >= var18 && var7 < var18 + var32 && var9 >= var19 && var9 < var19 + var32) {
                  int var20 = var16 * 6 + var17;
                  if (var20 >= 0 && var20 < this.vicinityItems.size()) {
                     ItemEntity var21 = this.vicinityItems.get(var20);
                     if (var21 != null && var21.isAlive()) {
                        FLPVNetwork.sendToServerSafe(new VicinityActionPacket(VicinityActionPacket.ActionType.TAKE_GROUND_ITEM, var21.getId(), 0, 0, 0));
                        if (this.minecraft != null && this.minecraft.player != null) {
                           this.minecraft.player.playSound(SoundEvents.ITEM_PICKUP, 0.7F, 1.0F);
                        }

                        return true;
                     }
                  }
               }
            }
         }

         int[] var35 = this.eqCard(3);
         if (this.ownThings() && !(this.menu instanceof ReforgerInventoryMenu) && inRect((int)var7, (int)var9, var35[0], var35[1], var35[2], var35[3])) {
            this.handleCuriosBackpackSlotClick(var5);
            return true;
         } else {
            if (this.hasBackpackEquipped() && this.menu instanceof InventoryMenu && this.minecraft != null && this.minecraft.player != null) {
               IItemHandler var36 = getBackpackItemHandler(this.minecraft.player);
               if (var36 != null) {
                  int var38 = this.getRightPanelX() + 12;
                  int var41 = this.getBackpackStartY();

                  for (int var44 = 0; var44 < 27 && var44 < var36.getSlots(); var44++) {
                     int var46 = var44 % 9;
                     int var22 = var44 / 9;
                     int var23 = var38 + var46 * (var32 + var33);
                     int var24 = var41 + var22 * (var32 + var33);
                     if (var7 >= var23 && var7 < var23 + var32 && var9 >= var24 && var9 < var24 + var32) {
                        this.handleBackpackCapabilitySlotClick(var36, var44, var5);
                        return true;
                     }
                  }
               }
            }

            Slot var37 = this.findCustomSlot(var7, var9);
            if (var37 != null) {
               if (var5 == 1 && var37.hasItem() && this.menu.getCarried().isEmpty()) {
                  this.openSlotContextMenu((int)var7, (int)var9, var37);
                  return true;
               } else {
                  boolean var40 = !this.menu.getCarried().isEmpty();
                  long var43 = System.currentTimeMillis();
                  this.dragSource = null;
                  if (var5 != 0 && var5 != 1) {
                     this.slotClicked(var37, var37.index, var5, ClickType.CLONE);
                     return true;
                  } else if (var5 == 0
                     && var40
                     && var37.index == this.lastClickSlot
                     && var43 - this.lastClickAt < 250L
                     && this.menu.getCarried().isStackable()
                     && this.menu.getCarried().getCount() < this.menu.getCarried().getMaxStackSize()) {
                     this.lastClickAt = 0L;
                     this.slotClicked(var37, var37.index, 0, ClickType.PICKUP_ALL);
                     return true;
                  } else if (Screen.hasShiftDown() && !var40) {
                     if (var37.hasItem()) {
                        this.flyFromSlot(var37);
                     }

                     this.slotClicked(var37, var37.index, var5, ClickType.QUICK_MOVE);
                     return true;
                  } else {
                     this.slotClicked(var37, var37.index, var5, ClickType.PICKUP);
                     if (var5 == 0) {
                        this.lastClickSlot = var37.index;
                        this.lastClickAt = var40 ? 0L : var43;
                        if (!var40 && !this.menu.getCarried().isEmpty()) {
                           this.dragSource = var37;
                           this.dragLeft = false;
                           this.dragItem = this.menu.getCarried().getItem();
                           this.pressX = var7;
                           this.pressY = var9;
                           this.pressAt = var43;
                        }
                     }

                     return true;
                  }
               }
            } else {
               if (!this.menu.getCarried().isEmpty()) {
                  boolean var39 = inRect((int)var7, (int)var9, this.getLeftPanelX(), this.getLeftPanelY(), this.getLeftPanelW(), this.getLeftPanelH());
                  boolean var42 = inRect((int)var7, (int)var9, this.getCenterPodX(), this.getCenterPodY(), this.getCenterPodW(), this.getCenterPodH());
                  if (var42) {
                     ReforgerInventoryScreen.BodyPartTarget var45 = this.findBodyPart(var7, var9);
                     if (var45 != null) {
                        this.applyBandageToPart(var45);
                     }

                     return true;
                  }

                  if (var39 && this.ownThings() && this.getCorpseSlotsCount() <= 0
                     || var7 < 0.0
                     || var7 > this.width / var6
                     || var9 < 0.0
                     || var9 > this.height / var6) {
                     this.slotClicked(null, -999, var5, ClickType.PICKUP);
                     return true;
                  }
               }

               return true;
            }
         }
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      if (this.isClosing) {
         return true;
      } else if (this.inspect.mouseReleased(var5)) {
         return true;
      } else {
         float var6 = this.uiScale();
         double var7 = var1 / var6;
         double var9 = var3 / var6;
         Slot var11 = this.dragSource;
         if (var5 == 0 && var11 != null) {
            this.dragSource = null;
            if (this.menu.getCarried().isEmpty()) {
               return true;
            } else {
               Slot var12 = this.findCustomSlot(var7, var9);
               double var13 = Math.abs(var7 - this.pressX) + Math.abs(var9 - this.pressY);
               boolean var15 = var12 == var11 ? !this.dragLeft : var13 < 5.0 && System.currentTimeMillis() - this.pressAt < 220L;
               if (var15) {
                  return true;
               } else if (var12 != null) {
                  if (this.fits(var12, this.menu.getCarried())) {
                     this.flyFromMouse(this.menu.getCarried());
                     this.slotClicked(var12, var12.index, 0, ClickType.PICKUP);
                  }

                  this.returnToSource(var11);
                  return true;
               } else {
                  if (inRect((int)var7, (int)var9, this.getCenterPodX(), this.getCenterPodY(), this.getCenterPodW(), this.getCenterPodH())) {
                     ReforgerInventoryScreen.BodyPartTarget var16 = this.findBodyPart(var7, var9);
                     if (var16 != null && FLPVUtils.isHealingItem(this.menu.getCarried())) {
                        this.applyBandageToPart(var16);
                        return true;
                     }
                  }

                  boolean var17 = this.ownThings()
                     && this.getCorpseSlotsCount() <= 0
                     && inRect((int)var7, (int)var9, this.getLeftPanelX(), this.getLeftPanelY(), this.getLeftPanelW(), this.getLeftPanelH());
                  if (!var17 && !(var7 < 0.0) && !(var7 > this.width / var6) && !(var9 < 0.0) && !(var9 > this.height / var6)) {
                     this.returnToSource(var11);
                     return true;
                  } else {
                     this.slotClicked(null, -999, 0, ClickType.PICKUP);
                     return true;
                  }
               }
            }
         } else {
            return true;
         }
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      return this.inspect.mouseScrolled(var5) ? true : super.mouseScrolled(var1, var3, var5);
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.inspect.mouseDragged(var1, var3)) {
         return true;
      } else {
         if (this.dragSource != null && !this.dragLeft) {
            float var10 = this.uiScale();
            if (this.findCustomSlot(var1 / var10, var3 / var10) != this.dragSource) {
               this.dragLeft = true;
            }
         }

         return false;
      }
   }

   private void handleCuriosBackpackSlotClick(int var1) {
      if (this.minecraft != null && this.minecraft.player != null) {
         LocalPlayer var2 = this.minecraft.player;
         ItemStack var3 = this.menu.getCarried();

         try {
            LazyOptional var4 = CuriosApi.getCuriosInventory(var2);
            if (var4.isPresent()) {
               ICuriosItemHandler var5 = (ICuriosItemHandler)var4.resolve().get();
               ICurioStacksHandler var6 = (ICurioStacksHandler)var5.getCurios().get("backpack");
               if (var6 == null) {
                  var6 = (ICurioStacksHandler)var5.getCurios().get("back");
               }

               if (var6 != null && var6.getStacks().getSlots() > 0) {
                  ItemStack var7 = var6.getStacks().getStackInSlot(0);
                  if (!var3.isEmpty() && isBackpackItem(var3)) {
                     var6.getStacks().setStackInSlot(0, var3.copy());
                     this.menu.setCarried(var7);
                     var2.playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 1.0F, 1.0F);
                  } else if (var3.isEmpty() && !var7.isEmpty()) {
                     this.menu.setCarried(var7.copy());
                     var6.getStacks().setStackInSlot(0, ItemStack.EMPTY);
                     var2.playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 1.0F, 1.0F);
                  }
               }
            }
         } catch (Throwable var8) {
         }
      }
   }

   private void handleBackpackCapabilitySlotClick(IItemHandler var1, int var2, int var3) {
      if (this.minecraft != null && this.minecraft.player != null) {
         ItemStack var4 = this.menu.getCarried();
         ItemStack var5 = var1.getStackInSlot(var2);
         if (var4.isEmpty() || FLPVBackpackRules.refusal(this.minecraft.player, var1, var2, var4) == null) {
            if (var3 == 0) {
               if (var4.isEmpty()) {
                  if (!var5.isEmpty()) {
                     ItemStack var6 = var1.extractItem(var2, var5.getMaxStackSize(), false);
                     this.menu.setCarried(var6);
                  }
               } else if (var5.isEmpty()) {
                  ItemStack var9 = var1.insertItem(var2, var4, false);
                  this.menu.setCarried(var9);
               } else if (ItemStack.isSameItemSameTags(var4, var5)) {
                  int var10 = var5.getMaxStackSize() - var5.getCount();
                  if (var10 > 0) {
                     int var7 = Math.min(var10, var4.getCount());
                     ItemStack var8 = var4.split(var7);
                     var1.insertItem(var2, var8, false);
                  }
               } else {
                  ItemStack var11 = var1.extractItem(var2, var5.getCount(), false);
                  ItemStack var14 = var1.insertItem(var2, var4, false);
                  if (var14.isEmpty()) {
                     this.menu.setCarried(var11);
                  } else {
                     var1.insertItem(var2, var11, false);
                  }
               }
            } else if (var3 == 1) {
               if (var4.isEmpty()) {
                  if (!var5.isEmpty()) {
                     int var12 = (var5.getCount() + 1) / 2;
                     ItemStack var15 = var1.extractItem(var2, var12, false);
                     this.menu.setCarried(var15);
                  }
               } else {
                  ItemStack var13 = var4.split(1);
                  ItemStack var16 = var1.insertItem(var2, var13, false);
                  if (!var16.isEmpty()) {
                     var4.grow(1);
                  }
               }
            }
         }
      }
   }

   private static boolean isBackpackItem(ItemStack var0) {
      if (var0.isEmpty()) {
         return false;
      } else {
         String var1 = var0.getItem().getDescriptionId().toLowerCase();
         return var1.contains("backpack") || var1.contains("rucksack") || var1.contains("bag") || var1.contains("рюкзак");
      }
   }

   private void openSlotContextMenu(int var1, int var2, Slot var3) {
      ItemStack var4 = var3.getItem();
      if (!var4.isEmpty()) {
         ArrayList var5 = new ArrayList();
         if (this.menu instanceof ReforgerInventoryMenu var6 && this.minecraft != null && this.minecraft.player != null) {
            int var11 = var6.equipKind(this.minecraft.player, var3.index);
            if (var11 == 2) {
               var5.add(new ReforgerInventoryScreen.ContextMenu.Option("Надеть", () -> this.sendEquip(var3, true), false, 2));
            } else if (var11 == 1) {
               var5.add(new ReforgerInventoryScreen.ContextMenu.Option("Экипировать", () -> this.sendEquip(var3, false), false, 1));
            }
         }

         if (InspectOverlay.inspectable(var4)) {
            ItemStack var9 = var4.copy();
            var5.add(new ReforgerInventoryScreen.ContextMenu.Option("Осмотреть", () -> this.inspect.show(var9), false, 1));
         }

         boolean var10 = this.menu instanceof ReforgerInventoryMenu var12
            && var3.index >= 69
            && var3.index < 69 + var12.getCorpseSlotsCount()
            && ReforgerInventoryMenu.isForbiddenCorpseItem(var4);
         if (!var10) {
            if (var4.getCount() > 1) {
               var5.add(new ReforgerInventoryScreen.ContextMenu.Option("Выбросить 1 шт.", () -> this.slotClicked(var3, var3.index, 0, ClickType.THROW), true, 3));
               var5.add(
                  new ReforgerInventoryScreen.ContextMenu.Option(
                     "Выбросить всё (" + var4.getCount() + ")", () -> this.slotClicked(var3, var3.index, 1, ClickType.THROW), true, 3
                  )
               );
            } else {
               var5.add(new ReforgerInventoryScreen.ContextMenu.Option("Выбросить", () -> this.slotClicked(var3, var3.index, 0, ClickType.THROW), true, 3));
            }
         }

         if (!var5.isEmpty()) {
            float var13 = this.uiScale();
            this.activeContextMenu = new ReforgerInventoryScreen.ContextMenu(
               var1, var2, var4.getHoverName().getString(), var5, (int)(this.width / var13), (int)(this.height / var13)
            );
         }
      }
   }

   private void sendEquip(Slot var1, boolean var2) {
      if (this.minecraft != null && this.minecraft.gameMode != null && this.minecraft.player != null) {
         this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, var1.index);
         if (!var2) {
            this.minecraft.player.playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 0.6F, 1.25F);
         }
      }
   }

   public static void renderPlayerReforger(GuiGraphics var0, int var1, int var2, int var3, float var4, float var5, LivingEntity var6) {
      float var7 = var2 - var3 * 1.55F;
      float var8 = var1 - var4;
      float var9 = var7 - var5;
      float var10 = Mth.clamp((float)Math.atan(var8 / 90.0F), -0.55F, 0.55F);
      float var11 = Mth.clamp((float)Math.atan(var9 / 90.0F), -0.4F, 0.4F);
      PoseStack var12 = var0.pose();
      var12.pushPose();
      var12.translate(var1, var2, 100.0);
      var12.mulPoseMatrix(new Matrix4f().scaling(var3, var3, -var3));
      Quaternionf var13 = new Quaternionf().rotateZ((float) Math.PI);
      var12.mulPose(var13);
      float var14 = var6.yBodyRotO;
      float var15 = var6.yBodyRot;
      float var16 = var6.yRotO;
      float var17 = var6.getYRot();
      float var18 = var6.xRotO;
      float var19 = var6.getXRot();
      float var20 = var6.yHeadRotO;
      float var21 = var6.yHeadRot;
      float var22 = 0.0F;
      if (var6 instanceof Player var23) {
         var22 = var23.walkAnimation.speed();
         var23.walkAnimation.setSpeed(0.0F);
      }

      var6.yBodyRotO = 180.0F;
      var6.yBodyRot = 180.0F;
      var6.yRotO = 180.0F;
      var6.setYRot(180.0F);
      var6.yHeadRot = 180.0F + var10 * 28.0F;
      var6.yHeadRotO = var6.yHeadRot;
      var6.setXRot(-var11 * 18.0F);
      var6.xRotO = var6.getXRot();
      Lighting.setupForEntityInInventory();
      EntityRenderDispatcher var28 = Minecraft.getInstance().getEntityRenderDispatcher();
      var28.overrideCameraOrientation(new Quaternionf());
      var28.setRenderShadow(false);
      BufferSource var24 = Minecraft.getInstance().renderBuffers().bufferSource();
      DollOnFoot.begin(var6);

      try {
         RenderSystem.runAsFancy(() -> var28.render(var6, 0.0, 0.0, 0.0, 0.0F, 1.0F, var12, var24, 15728880));
         var24.endBatch();
      } finally {
         DollOnFoot.end();
      }

      var28.setRenderShadow(true);
      var12.popPose();
      Lighting.setupFor3DItems();
      var6.yBodyRotO = var14;
      var6.yBodyRot = var15;
      var6.yRotO = var16;
      var6.setYRot(var17);
      var6.xRotO = var18;
      var6.setXRot(var19);
      var6.yHeadRotO = var20;
      var6.yHeadRot = var21;
      if (var6 instanceof Player var25) {
         var25.walkAnimation.setSpeed(var22);
      }
   }

   public static enum BodyPartTarget {
      HEAD(0, "Голова", 0.0F, -1.65F, "⚡ Контузия / Дезориентация"),
      BODY(1, "Торс (Тело)", 0.0F, -1.15F, "\ud83d\udc94 Одышка / Усталость"),
      RIGHT_ARM(2, "Правая рука", -0.32F, -1.15F, "\ud83c\udff9 Снижение точности"),
      LEFT_ARM(3, "Левая рука", 0.32F, -1.15F, "\ud83c\udff9 Снижение точности"),
      RIGHT_LEG(4, "Правая нога", -0.16F, -0.58F, "\ud83c\udfc3 Замедление бега"),
      LEFT_LEG(5, "Левая нога", 0.16F, -0.58F, "\ud83c\udfc3 Замедление бега"),
      RIGHT_FOOT(6, "Правая ступня", -0.16F, -0.18F, "\ud83c\udfc3 Замедление бега"),
      LEFT_FOOT(7, "Левая ступня", 0.16F, -0.18F, "\ud83c\udfc3 Замедление бега");

      public final int id;
      public final String name;
      public final float relX;
      public final float relY;
      public final String debuffName;

      private BodyPartTarget(int var3, String var4, float var5, float var6, String var7) {
         this.id = var3;
         this.name = var4;
         this.relX = var5;
         this.relY = var6;
         this.debuffName = var7;
      }

      public AbstractDamageablePart getPart(AbstractPlayerDamageModel var1) {
         if (var1 == null) {
            return null;
         } else {
            return switch (this) {
               case HEAD -> var1.HEAD;
               case BODY -> var1.BODY;
               case RIGHT_ARM -> var1.RIGHT_ARM;
               case LEFT_ARM -> var1.LEFT_ARM;
               case RIGHT_LEG -> var1.RIGHT_LEG;
               case LEFT_LEG -> var1.LEFT_LEG;
               case RIGHT_FOOT -> var1.RIGHT_FOOT;
               case LEFT_FOOT -> var1.LEFT_FOOT;
            };
         }
      }
   }

   public static final class ContextMenu {
      public static final int ICON_NONE = 0;
      public static final int ICON_HAND = 1;
      public static final int ICON_WEAR = 2;
      public static final int ICON_DROP = 3;
      private static final int ROW_H = 16;
      private static final int HEAD_H = 15;
      private static final int PAD_X = 7;
      private static final int ICON_W = 9;
      private static final int ICON_GAP = 6;
      private static final int MIN_W = 104;
      private static final int MAX_HEAD_W = 170;
      private static final float TEXT_SIZE = 8.5F;
      private static final float HEAD_SIZE = 7.0F;
      private static final int TEXT = -1779255;
      private static final int TEXT_DANGER = -875621;
      private static final int MUTED = -5596024;
      private static final int RED = -1096636;
      private static final String[] PIX_HAND = new String[]{
         "#########", ".........", "....#....", "...###...", "..#####..", "....#....", "....#....", "....#....", "....#...."
      };
      private static final String[] PIX_WEAR = new String[]{
         ".##...##.", "###...###", "####.####", "#########", "#########", "#########", "#########", ".#######.", ".#######."
      };
      private static final String[] PIX_DROP = new String[]{
         "....#....", "....#....", "....#....", "....#....", "..#####..", "...###...", "....#....", ".........", "#########"
      };
      private final int x;
      private final int y;
      private final String header;
      private final List<ReforgerInventoryScreen.ContextMenu.Option> options;
      private final int width;
      private final int height;

      public ContextMenu(int var1, int var2, List<ReforgerInventoryScreen.ContextMenu.Option> var3) {
         this(var1, var2, null, var3, 1073741823, 1073741823);
      }

      public ContextMenu(int var1, int var2, String var3, List<ReforgerInventoryScreen.ContextMenu.Option> var4, int var5, int var6) {
         this.options = var4;
         int var7 = 104;

         for (ReforgerInventoryScreen.ContextMenu.Option var9 : var4) {
            var7 = Math.max(var7, 22 + (int)Math.ceil(textWidth(var9.label, 8.5F)) + 7 + 4);
         }

         String var11 = var3 == null ? "" : var3.trim();
         if (!var11.isEmpty()) {
            var7 = Math.max(var7, Math.min(170, 14 + (int)Math.ceil(textWidth(var11, 7.0F))));
            var11 = fitText(var11, 7.0F, var7 - 14);
         }

         this.header = var11.isEmpty() ? null : var11;
         this.width = var7;
         this.height = (this.header != null ? 16 : 2) + var4.size() * 16 + 2;
         int var12 = var1 + 2;
         int var10 = var2 + 2;
         if (var12 + this.width > var5 - 2) {
            var12 = Math.max(2, var1 - this.width - 2);
         }

         if (var10 + this.height > var6 - 2) {
            var10 = Math.max(2, var6 - this.height - 2);
         }

         this.x = var12;
         this.y = var10;
      }

      private int rowsTop() {
         return this.y + (this.header != null ? 16 : 2);
      }

      public boolean isMouseOver(double var1, double var3) {
         return var1 >= this.x && var1 < this.x + this.width && var3 >= this.y && var3 < this.y + this.height;
      }

      public void render(GuiGraphics var1, Font var2, int var3, int var4) {
         PoseStack var5 = var1.pose();
         var5.pushPose();
         var5.translate(0.0F, 0.0F, 600.0F);
         var1.fill(this.x + 2, this.y + 2, this.x + this.width + 2, this.y + this.height + 2, 1342177280);
         var1.fill(this.x, this.y, this.x + this.width, this.y + this.height, -435089652);
         var1.fill(this.x, this.y, this.x + this.width, this.y + 1, 1090519039);
         var1.fill(this.x, this.y + this.height - 1, this.x + this.width, this.y + this.height, 1090519039);
         var1.fill(this.x, this.y + 1, this.x + 1, this.y + this.height - 1, 1090519039);
         var1.fill(this.x + this.width - 1, this.y + 1, this.x + this.width, this.y + this.height - 1, 1090519039);
         if (this.header != null) {
            drawText(var1, var2, this.header, this.x + 7, this.y + 1, 15, 7.0F, -5596024);
            var1.fill(this.x + 7 - 2, this.y + 15, this.x + this.width - 7 + 2, this.y + 15 + 1, 654311423);
         }

         int var6 = this.rowsTop();

         for (int var7 = 0; var7 < this.options.size(); var7++) {
            ReforgerInventoryScreen.ContextMenu.Option var8 = this.options.get(var7);
            int var9 = var6 + var7 * 16;
            boolean var10 = var3 >= this.x + 1 && var3 < this.x + this.width - 1 && var4 >= var9 && var4 < var9 + 16;
            int var11 = var8.danger ? -1096636 : -2307672;
            if (var10) {
               var1.fill(this.x + 1, var9, this.x + this.width - 1, var9 + 16, var8.danger ? 871318596 : 786221480);
               var1.fill(this.x + 1, var9, this.x + 3, var9 + 16, var11);
            }

            int var12 = var10 ? var11 : (var8.danger ? -4692900 : -5596024);

            String[] var13 = switch (var8.icon) {
               case 1 -> PIX_HAND;
               case 2 -> PIX_WEAR;
               case 3 -> PIX_DROP;
               default -> null;
            };
            if (var13 != null) {
               drawPixels(var1, var13, this.x + 7, var9 + (16 - var13.length) / 2, var12);
            }

            drawText(var1, var2, var8.label, this.x + 7 + 9 + 6, var9, 16, 8.5F, var10 ? -1 : (var8.danger ? -875621 : -1779255));
         }

         var5.popPose();
      }

      public boolean mouseClicked(double var1, double var3, int var5) {
         if (!this.isMouseOver(var1, var3)) {
            return false;
         } else {
            double var6 = var3 - this.rowsTop();
            if (var6 >= 0.0) {
               int var8 = (int)(var6 / 16.0);
               if (var8 >= 0 && var8 < this.options.size()) {
                  this.options.get(var8).action.run();
               }
            }

            return true;
         }
      }

      private static void drawPixels(GuiGraphics var0, String[] var1, int var2, int var3, int var4) {
         for (int var5 = 0; var5 < var1.length; var5++) {
            String var6 = var1[var5];
            int var7 = 0;

            while (var7 < var6.length()) {
               if (var6.charAt(var7) != '#') {
                  var7++;
               } else {
                  int var8 = var7;

                  while (var7 < var6.length() && var6.charAt(var7) == '#') {
                     var7++;
                  }

                  var0.fill(var2 + var8, var3 + var5, var2 + var7, var3 + var5 + 1, var4);
               }
            }
         }
      }

      private static void drawText(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, float var6, int var7) {
         InventoryCards.text(var0, var2, var3, var4 + (var5 - 0.7F * var6) / 2.0F, var6, var7, 1.0F);
      }

      private static float textWidth(String var0, float var1) {
         return InventoryCards.width(var0, var1);
      }

      private static String fitText(String var0, float var1, float var2) {
         if (textWidth(var0, var1) <= var2) {
            return var0;
         } else {
            String var3 = "..";
            int var4 = 0;
            int var5 = var0.length();

            while (var4 < var5) {
               int var6 = (var4 + var5 + 1) / 2;
               if (textWidth(var0.substring(0, var6) + var3, var1) <= var2) {
                  var4 = var6;
               } else {
                  var5 = var6 - 1;
               }
            }

            return var0.substring(0, var4) + var3;
         }
      }

      public record Option(String label, Runnable action, boolean danger, int icon) {
         public Option(String var1, Runnable var2) {
            this(var1, var2, false, 0);
         }
      }
   }

   public static class PartHealthInfo {
      public final float currentHealth;
      public final float maxHealth;
      public final boolean isHealing;
      public final float healRemainingSec;
      public final boolean isDamaged;

      public PartHealthInfo(float var1, float var2, boolean var3, float var4, boolean var5) {
         this.currentHealth = var1;
         this.maxHealth = var2;
         this.isHealing = var3;
         this.healRemainingSec = var4;
         this.isDamaged = var5;
      }
   }
}
