package com.flpv.client.gui.reforger;

import com.flpv.explosives.item.GrenadeItem;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.item.FLPVKnifeItem;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.screen.FLPVMenus;
import com.flpv.server.combat.FLPVBackpackRules;
import com.flpv.server.combat.FLPVPvpMode;
import com.flpv.server.network.ServerPacketHandler;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.index.CommonGunIndex;
import java.lang.reflect.Method;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public class ReforgerInventoryMenu extends AbstractContainerMenu {
   public static final int ARMOR_START = 0;
   public static final int ARMOR_COUNT = 4;
   public static final int CURIOS_BACKPACK_SLOT = 4;
   public static final int OFFHAND_SLOT = 5;
   public static final int MAIN_INV_START = 6;
   public static final int MAIN_INV_COUNT = 27;
   public static final int BACKPACK_INV_START = 33;
   public static final int BACKPACK_INV_COUNT = 27;
   public static final int QUICK_START = 60;
   public static final int QUICK_COUNT = 9;
   public static final int CORPSE_START = 69;
   public int bodycamSlot = -1;
   private final Inventory playerInventory;
   private final Player player;
   private final Entity corpseEntity;
   private final Container corpseContainer;
   private final int corpseSlotsCount;
   private IItemHandler activeBackpackHandler = null;
   private final ItemStackHandler dummyBackpackHandler = new ItemStackHandler(27);
   private int pageSplit = -1;
   public static final int EQUIP_NONE = 0;
   public static final int EQUIP_HAND = 1;
   public static final int EQUIP_WEAR = 2;
   public static final boolean CORPSE_LOOT_ALL = true;

   public ReforgerInventoryMenu(int var1, Inventory var2, FriendlyByteBuf var3) {
      this(var1, var2, resolveClientContainer(var3), resolveCorpse(var2.player, var3));
      this.pageSplit = resolvePageSplit(var3);
   }

   public int corpsePageSplit() {
      return this.pageSplit;
   }

   public ReforgerInventoryMenu withPageSplit(int var1) {
      this.pageSplit = var1;
      return this;
   }

   public boolean isViewOnlyCorpseSlot(int var1) {
      return this.pageSplit >= 0 && var1 >= 69 + this.pageSplit && var1 < 69 + this.corpseSlotsCount;
   }

   private static int resolvePageSplit(FriendlyByteBuf var0) {
      if (var0 == null) {
         return -1;
      } else {
         var0.markReaderIndex();

         byte var1;
         try {
            var0.readInt();
            if (!var0.isReadable()) {
               return -1;
            }

            var0.readInt();
            if (var0.isReadable()) {
               var0.readUtf();
               return var0.isReadable() ? var0.readInt() : -1;
            }

            var1 = -1;
         } catch (Throwable var6) {
            return -1;
         } finally {
            var0.resetReaderIndex();
         }

         return var1;
      }
   }

   private void stripSearchedSkin(ItemStack var1) {
      if (var1 != null && !var1.isEmpty() && this.player != null && !this.player.level().isClientSide) {
         if (this.corpseEntity instanceof Player var2) {
            FLPVGunSkins.stripOwned(var1, var2.getUUID());
         }
      }
   }

   private static Container resolveClientContainer(FriendlyByteBuf var0) {
      if (var0 == null) {
         return null;
      } else {
         var0.markReaderIndex();

         SimpleContainer var3;
         try {
            int var1 = var0.readInt();
            int var2 = var0.isReadable() ? var0.readInt() : 54;
            if (var1 < 0 && var1 != -2) {
               return null;
            }

            var3 = new SimpleContainer(var2 > 0 ? var2 : 54);
         } catch (Throwable var7) {
            return null;
         } finally {
            var0.resetReaderIndex();
         }

         return var3;
      }
   }

   private static Entity resolveCorpse(Player var0, FriendlyByteBuf var1) {
      if (var1 != null && var0 != null && var0.level() != null) {
         var1.markReaderIndex();

         Entity var3;
         try {
            int var2 = var1.readInt();
            if (var2 < 0) {
               return null;
            }

            var3 = var0.level().getEntity(var2);
         } catch (Throwable var7) {
            return null;
         } finally {
            var1.resetReaderIndex();
         }

         return var3;
      } else {
         return null;
      }
   }

   public ReforgerInventoryMenu(int var1, Inventory var2, @Nullable Entity var3) {
      this(var1, var2, null, var3);
   }

   public ReforgerInventoryMenu(int var1, Inventory var2, @Nullable Container var3, @Nullable Entity var4) {
      super((MenuType)FLPVMenus.REFORGER_INVENTORY.get(), var1);
      this.playerInventory = var2;
      this.player = var2.player;
      this.corpseEntity = var4;
      EquipmentSlot[] var5 = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
      int[] var6 = new int[]{28, 56, 84, 112};

      for (int var7 = 0; var7 < 4; var7++) {
         final EquipmentSlot var8 = var5[var7];
         int var9 = 39 - var7;
         this.addSlot(new Slot(var2, var9, 252, var6[var7]) {
            public int getMaxStackSize() {
               return 1;
            }

            public boolean mayPlace(ItemStack var1) {
               return var1.canEquip(var8, ReforgerInventoryMenu.this.player);
            }

            public boolean mayPickup(Player var1) {
               return true;
            }
         });
      }

      this.addSlot(new ReforgerInventoryMenu.CuriosBackpackSlot(this.player, this, 252, 140));
      this.addSlot(new Slot(var2, 40, 252, 168) {
         public boolean mayPlace(ItemStack var1) {
            return false;
         }

         public int getMaxStackSize() {
            return 1;
         }
      });

      for (int var16 = 0; var16 < 3; var16++) {
         for (int var19 = 0; var19 < 9; var19++) {
            int var23 = var19 + (var16 + 1) * 9;
            this.addSlot(new Slot(var2, var23, 288 + var19 * 19, 36 + var16 * 19));
         }
      }

      for (int var17 = 0; var17 < 27; var17++) {
         int var20 = var17 / 9;
         int var24 = var17 % 9;
         this.addSlot(new ReforgerInventoryMenu.DynamicBackpackSlot(var17, 288 + var24 * 19, 106 + var20 * 19));
      }

      int[] var18 = new int[]{288, 330, 372, 414};
      this.addSlot(
         new Slot(var2, 0, var18[0], 186) {
            public boolean mayPlace(ItemStack var1) {
               return ReforgerInventoryMenu.isTacZMainWeapon(var1)
                  || ReforgerInventoryMenu.isTacZPistol(var1)
                  || ReforgerInventoryMenu.isRPG(var1)
                  || ReforgerInventoryMenu.isMortarItem(var1);
            }
         }
      );
      this.addSlot(
         new Slot(var2, 1, var18[1], 186) {
            public boolean mayPlace(ItemStack var1) {
               return ReforgerInventoryMenu.isTacZMainWeapon(var1)
                  || ReforgerInventoryMenu.isTacZPistol(var1)
                  || ReforgerInventoryMenu.isRPG(var1)
                  || ReforgerInventoryMenu.isMortarItem(var1);
            }
         }
      );
      this.addSlot(
         new Slot(var2, 2, var18[2], 186) {
            public boolean mayPlace(ItemStack var1) {
               return ReforgerInventoryMenu.isTacZPistol(var1)
                  || ReforgerInventoryMenu.isRPG(var1)
                  || ReforgerInventoryMenu.isMortarItem(var1)
                  || ReforgerInventoryMenu.isKnife(var1);
            }
         }
      );
      this.addSlot(new Slot(var2, 3, var18[3], 186) {
         public boolean mayPlace(ItemStack var1) {
            return ReforgerInventoryMenu.isExplosivesGrenade(var1);
         }
      });

      for (int var21 = 4; var21 < 9; var21++) {
         this.addSlot(new Slot(var2, var21, 288 + (var21 - 4) * 34, 216) {
            public boolean mayPlace(ItemStack var1) {
               return !ReforgerInventoryMenu.isAnyWeaponOrRPGOrKnife(var1) || ReforgerInventoryMenu.isKnife(var1);
            }
         });
      }

      Container var22 = var3;
      int var25 = 0;
      if (var3 == null && var4 != null) {
         try {
            if (var4 instanceof RagdollEntity var10) {
               var22 = var10.getCorpseInventory();
            } else if (var4 instanceof CorpseEntity var11) {
               var22 = var11.getInventory();
            } else {
               Method var12 = var4.getClass().getMethod("getInventory");
               if (var12.invoke(var4) instanceof Container var14) {
                  var22 = var14;
               }
            }
         } catch (Throwable var15) {
         }
      }

      this.corpseContainer = var22;
      if (var22 != null) {
         var25 = var22.getContainerSize();
         byte var26 = 6;

         for (int var27 = 0; var27 < var25; var27++) {
            int var28 = var27 / var26;
            int var29 = var27 % var26;
            this.addSlot(new Slot((Container)var22, var27, 14 + var29 * 19, 50 + var28 * 19) {
               public ItemStack remove(int var1) {
                  if (ReforgerInventoryMenu.this.isViewOnlyCorpseSlot(this.index)) {
                     return ItemStack.EMPTY;
                  } else {
                     ItemStack var2x = super.remove(var1);
                     ReforgerInventoryMenu.this.stripSearchedSkin(var2x);
                     return var2x;
                  }
               }

               public boolean mayPickup(Player var1) {
                  return !ReforgerInventoryMenu.this.isViewOnlyCorpseSlot(this.index) && !ReforgerInventoryMenu.isForbiddenCorpseItem(this.getItem());
               }

               public boolean mayPlace(ItemStack var1) {
                  return !ReforgerInventoryMenu.this.isViewOnlyCorpseSlot(this.index) && !ReforgerInventoryMenu.isForbiddenCorpseItem(var1);
               }
            });
         }
      }

      this.corpseSlotsCount = var25;
      var cameraHandler=CuriosApi.getCuriosInventory(this.player).resolve()
          .flatMap(inv->inv.getStacksHandler("bodycam")).orElse(null);
      if(cameraHandler!=null && cameraHandler.getStacks().getSlots()>0) {
          this.bodycamSlot=this.slots.size();
          this.addSlot(new net.minecraftforge.items.SlotItemHandler(cameraHandler.getStacks(),0,252,196) {
              @Override public boolean mayPlace(ItemStack stack) {
                  return ForgeRegistries.ITEMS.getKey(stack.getItem()).equals(new ResourceLocation("bodycam","g0"))
                      && super.mayPlace(stack);
              }
              @Override public int getMaxStackSize(){return 1;}
          });
      }
      this.updateBackpackHandler();
   }

   private void updateBackpackHandler() {
      ItemStack var1 = getEquippedBackpackStack(this.player);
      if (!var1.isEmpty()) {
         this.activeBackpackHandler = new ReforgerInventoryMenu.NbtBackedBackpackHandler(var1, 27);
      } else {
         this.activeBackpackHandler = null;
      }
   }

   public boolean hasBackpackEquipped() {
      return !getEquippedBackpackStack(this.player).isEmpty() ? true : this.slots.size() > 4 && !((Slot)this.slots.get(4)).getItem().isEmpty();
   }

   public static ItemStack getEquippedBackpackStack(Player var0) {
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

   public IItemHandler resolveBackpackHandler() {
      ItemStack var1 = getEquippedBackpackStack(this.player);
      if (this.activeBackpackHandler instanceof ReforgerInventoryMenu.NbtBackedBackpackHandler var2 && !var1.isEmpty() && var2.backpackStack == var1) {
         return this.activeBackpackHandler;
      } else if (var1.isEmpty()) {
         this.activeBackpackHandler = null;
         return null;
      } else if (this.activeBackpackHandler != null) {
         this.updateBackpackHandler();
         return this.activeBackpackHandler;
      } else {
         LazyOptional var4 = var1.getCapability(ForgeCapabilities.ITEM_HANDLER);
         if (var4.isPresent()) {
            return (IItemHandler)var4.resolve().get();
         } else {
            this.activeBackpackHandler = new ReforgerInventoryMenu.NbtBackedBackpackHandler(var1, 27);
            return this.activeBackpackHandler;
         }
      }
   }

   public void refreshBackpackSlots() {
      this.updateBackpackHandler();
      this.broadcastChanges();
   }

   public boolean stillValid(Player var1) {
      return this.corpseEntity == null ? true : this.corpseEntity.isAlive() && this.player.distanceToSqr(this.corpseEntity) <= 64.0;
   }

   protected boolean moveItemStackTo(ItemStack var1, int var2, int var3, boolean var4) {
      if (var2 < 60 && var3 > 33 && FLPVPvpMode.active(this.player)) {
         FLPVBackpackRules.tell(this.player, "§cPVP РЕЖИМ: в рюкзак ничего не положить");
         boolean var5 = false;
         if (var2 < 33) {
            var5 |= super.moveItemStackTo(var1, var2, 33, var4);
         }

         if (var3 > 60 && !var1.isEmpty()) {
            var5 |= super.moveItemStackTo(var1, 60, var3, var4);
         }

         return var5;
      } else {
         return super.moveItemStackTo(var1, var2, var3, var4);
      }
   }

   public ItemStack quickMoveStack(Player var1, int var2) {
      if(this.bodycamSlot>=0) {
          Slot source=this.slots.get(var2);
          if(var2==this.bodycamSlot) {
              ItemStack copy=source.getItem().copy();
              if(!this.moveItemStackTo(source.getItem(),6,33,false))return ItemStack.EMPTY;
              source.setChanged();source.onTake(var1,copy);return copy;
          }
          if(source.hasItem() && this.slots.get(this.bodycamSlot).mayPlace(source.getItem())) {
              ItemStack copy=source.getItem().copy();
              if(this.moveItemStackTo(source.getItem(),this.bodycamSlot,this.bodycamSlot+1,false)){
                  source.setChanged();source.onTake(var1,copy);return copy;
              }
          }
      }
      ItemStack var3 = ItemStack.EMPTY;
      Slot var4 = (Slot)this.slots.get(var2);
      if (var4 != null && var4.hasItem()) {
         ItemStack var5 = var4.getItem();
         var3 = var5.copy();
         if (var2 >= 69 && var2 < 69 + this.corpseSlotsCount) {
            if (isForbiddenCorpseItem(var5) || this.isViewOnlyCorpseSlot(var2)) {
               return ItemStack.EMPTY;
            }

            this.stripSearchedSkin(var5);
            var3 = var5.copy();
            if (this.hasBackpackEquipped()) {
               if (!this.moveItemStackTo(var5, 33, 60, false) && !this.moveItemStackTo(var5, 6, 33, false)) {
                  if (isTacZMainWeapon(var5)) {
                     if (!this.moveItemStackTo(var5, 60, 62, false)) {
                        return ItemStack.EMPTY;
                     }
                  } else if (isTacZPistol(var5)) {
                     if (!this.moveItemStackTo(var5, 62, 63, false)) {
                        return ItemStack.EMPTY;
                     }
                  } else if (isGrenade(var5)) {
                     if (!this.moveItemStackTo(var5, 63, 64, false)) {
                        return ItemStack.EMPTY;
                     }
                  } else if ((!isAnyWeaponOrRPGOrKnife(var5) || isKnife(var5)) && !this.moveItemStackTo(var5, 64, 69, false)) {
                     return ItemStack.EMPTY;
                  }
               }
            } else if (!this.moveItemStackTo(var5, 6, 33, false)) {
               if (isTacZMainWeapon(var5)) {
                  if (!this.moveItemStackTo(var5, 60, 62, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if (isTacZPistol(var5)) {
                  if (!this.moveItemStackTo(var5, 62, 63, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if (isGrenade(var5)) {
                  if (!this.moveItemStackTo(var5, 63, 64, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if ((!isAnyWeaponOrRPGOrKnife(var5) || isKnife(var5)) && !this.moveItemStackTo(var5, 64, 69, false)) {
                  return ItemStack.EMPTY;
               }
            }
         } else if (var2 < 6) {
            if (!this.moveItemStackTo(var5, 6, 33, false)) {
               if (isTacZMainWeapon(var5)) {
                  if (!this.moveItemStackTo(var5, 60, 62, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if (isTacZPistol(var5)) {
                  if (!this.moveItemStackTo(var5, 62, 63, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if (isGrenade(var5)) {
                  if (!this.moveItemStackTo(var5, 63, 64, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if ((!isAnyWeaponOrRPGOrKnife(var5) || isKnife(var5)) && !this.moveItemStackTo(var5, 64, 69, false)) {
                  return ItemStack.EMPTY;
               }
            }
         } else if (var2 >= 33 && var2 < 60) {
            if (isTacZMainWeapon(var5)) {
               if (this.moveItemStackTo(var5, 60, 62, false)) {
                  var4.onTake(var1, var5);
                  return var3;
               }
            } else if (isTacZPistol(var5)) {
               if (this.moveItemStackTo(var5, 62, 63, false)) {
                  var4.onTake(var1, var5);
                  return var3;
               }
            } else if (isGrenade(var5) && this.moveItemStackTo(var5, 63, 64, false)) {
               var4.onTake(var1, var5);
               return var3;
            }

            if (!this.moveItemStackTo(var5, 6, 33, false)) {
               if (isAnyWeaponOrRPGOrKnife(var5) && !isKnife(var5)) {
                  return ItemStack.EMPTY;
               }

               if (!this.moveItemStackTo(var5, 64, 69, false)) {
                  return ItemStack.EMPTY;
               }
            }
         } else {
            if (isTacZMainWeapon(var5)) {
               if (this.moveItemStackTo(var5, 60, 62, false)) {
                  var4.onTake(var1, var5);
                  return var3;
               }
            } else if (isTacZPistol(var5)) {
               if (this.moveItemStackTo(var5, 62, 63, false)) {
                  var4.onTake(var1, var5);
                  return var3;
               }
            } else if (isGrenade(var5) && this.moveItemStackTo(var5, 63, 64, false)) {
               var4.onTake(var1, var5);
               return var3;
            }

            if (var5.getItem() instanceof ArmorItem var6) {
               int var10 = 3 - var6.getEquipmentSlot().getIndex();
               if (var10 >= 0 && var10 < 4) {
                  Slot var8 = (Slot)this.slots.get(var10);
                  if (!var8.hasItem() && var8.mayPlace(var5) && this.moveItemStackTo(var5, var10, var10 + 1, false)) {
                     var4.onTake(var1, var5);
                     return var3;
                  }
               }
            }

            Slot var9 = (Slot)this.slots.get(4);
            if (!var9.hasItem() && var9.mayPlace(var5) && this.moveItemStackTo(var5, 4, 5, false)) {
               var4.onTake(var1, var5);
               this.refreshBackpackSlots();
               return var3;
            }

            if (var2 >= 6 && var2 < 33) {
               if (this.hasBackpackEquipped()) {
                  if (!this.moveItemStackTo(var5, 33, 60, false) && (!isAnyWeaponOrRPGOrKnife(var5) || isKnife(var5)) && !this.moveItemStackTo(var5, 64, 69, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if ((!isAnyWeaponOrRPGOrKnife(var5) || isKnife(var5)) && !this.moveItemStackTo(var5, 64, 69, false)) {
                  return ItemStack.EMPTY;
               }
            } else if (var2 >= 60 && var2 < 69) {
               if (this.hasBackpackEquipped()) {
                  if (!this.moveItemStackTo(var5, 33, 60, false) && !this.moveItemStackTo(var5, 6, 33, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if (!this.moveItemStackTo(var5, 6, 33, false)) {
                  return ItemStack.EMPTY;
               }
            }
         }

         if (var5.isEmpty()) {
            var4.setByPlayer(ItemStack.EMPTY);
         } else {
            var4.setChanged();
         }

         if (var5.getCount() == var3.getCount()) {
            return ItemStack.EMPTY;
         }

         var4.onTake(var1, var5);
      }

      return var3;
   }

   public static boolean accepts(int var0, ItemStack var1) {
      if (var0 != 60 && var0 != 61) {
         if (var0 == 62) {
            return isTacZPistol(var1) || isRPG(var1) || isMortarItem(var1) || isKnife(var1);
         } else if (var0 == 63) {
            return isExplosivesGrenade(var1);
         } else {
            return var0 >= 64 && var0 < 69 ? !isAnyWeaponOrRPGOrKnife(var1) || isKnife(var1) : true;
         }
      } else {
         return isTacZMainWeapon(var1) || isTacZPistol(var1) || isRPG(var1) || isMortarItem(var1);
      }
   }

   public void clicked(int var1, int var2, ClickType var3, Player var4) {
      if (var1 >= 0 && var1 < this.slots.size()) {
         Slot var5 = (Slot)this.slots.get(var1);
         ItemStack var6 = this.getCarried();
         if (this.isViewOnlyCorpseSlot(var1)) {
            return;
         }

         if (var3 == ClickType.SWAP && var1 >= 69 && var1 < 69 + this.corpseSlotsCount) {
            this.stripSearchedSkin(var5.getItem());
         }

         if (var1 >= 69 && var1 < 69 + this.corpseSlotsCount) {
            if ((var3 == ClickType.PICKUP || var3 == ClickType.QUICK_MOVE || var3 == ClickType.THROW) && isForbiddenCorpseItem(var5.getItem())) {
               return;
            }

            if (!var6.isEmpty() && isForbiddenCorpseItem(var6)) {
               return;
            }
         }

         if (!var6.isEmpty() && !accepts(var1, var6)) {
            return;
         }
      }

      if (var3 == ClickType.SWAP && var2 >= 0 && var2 < 9) {
         int var10 = 60 + var2;
         Slot var11 = (Slot)this.slots.get(var10);
         if (var1 >= 0 && var1 < this.slots.size()) {
            Slot var7 = (Slot)this.slots.get(var1);
            ItemStack var8 = var7.getItem();
            ItemStack var9 = var11.getItem();
            if (var1 >= 69 && var1 < 69 + this.corpseSlotsCount && (isForbiddenCorpseItem(var8) || isForbiddenCorpseItem(var9))) {
               return;
            }

            if (var2 != 0 && var2 != 1) {
               if (var2 == 2) {
                  if (!var8.isEmpty() && !isTacZPistol(var8) && !isRPG(var8) && !isMortarItem(var8) && !isKnife(var8)) {
                     return;
                  }
               } else if (var2 == 3) {
                  if (!var8.isEmpty() && !isExplosivesGrenade(var8)) {
                     return;
                  }
               } else if (var2 >= 4 && var2 < 9 && !var8.isEmpty() && isAnyWeaponOrRPGOrKnife(var8) && !isKnife(var8)) {
                  return;
               }
            } else if (!var8.isEmpty() && !isTacZMainWeapon(var8) && !isTacZPistol(var8) && !isRPG(var8) && !isMortarItem(var8)) {
               return;
            }
         }
      }

      super.clicked(var1, var2, var3, var4);
   }

   public static boolean isEquipSource(int var0) {
      return var0 >= 6 && var0 < 69;
   }

   private static boolean isBackpackSource(int var0) {
      return var0 >= 33 && var0 < 60;
   }

   private static boolean isQuickSource(int var0) {
      return var0 >= 60 && var0 < 69;
   }

   public int equipKind(Player var1, int var2) {
      if (var1 != null && isEquipSource(var2) && var2 < this.slots.size()) {
         Slot var3 = (Slot)this.slots.get(var2);
         if (var3.isActive() && var3.hasItem() && var3.mayPickup(var1)) {
            ItemStack var4 = var3.getItem();
            if (this.wearSlotFor(var2, var4) >= 0) {
               return 2;
            } else if (isQuickSource(var2)) {
               return var2 - 60 == var1.getInventory().selected ? 0 : 1;
            } else {
               return this.handSlotFor(var1, var2, var4) >= 0 ? 1 : 0;
            }
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public boolean clickMenuButton(Player var1, int var2) {
      if (var1 instanceof ServerPlayer var3 && !ServerPacketHandler.canUseHands(var3)) {
         return false;
      } else if (!this.getCarried().isEmpty()) {
         return false;
      } else {
         int var4 = this.equipKind(var1, var2);
         if (var4 == 2) {
            return this.wear(var1, var2);
         } else {
            return var4 == 1 ? this.takeIntoHand(var1, var2) : false;
         }
      }
   }

   private int wearSlotFor(int var1, ItemStack var2) {
      if (var2.isEmpty()) {
         return -1;
      } else if (!isBackpackSource(var1) && ((Slot)this.slots.get(4)).mayPlace(var2)) {
         return 4;
      } else {
         EquipmentSlot var3 = Mob.getEquipmentSlotForItem(var2);
         if (var3.getType() != Type.ARMOR) {
            return -1;
         } else {
            int var4 = 0 + (3 - var3.getIndex());
            return var4 >= 0 && var4 < 4 && ((Slot)this.slots.get(var4)).mayPlace(var2) ? var4 : -1;
         }
      }
   }

   private int handSlotFor(Player var1, int var2, ItemStack var3) {
      Slot var4 = (Slot)this.slots.get(var2);
      int var5 = Math.max(0, Math.min(8, var1.getInventory().selected));
      if (this.fitsQuick(var1, var4, 60 + var5, var3)) {
         return var5;
      } else {
         for (int var6 = 0; var6 < 9; var6++) {
            Slot var7 = (Slot)this.slots.get(60 + var6);
            if (!var7.hasItem() && var7.mayPlace(var3)) {
               return var6;
            }
         }

         for (int var8 = 0; var8 < 9; var8++) {
            if (this.fitsQuick(var1, var4, 60 + var8, var3)) {
               return var8;
            }
         }

         return -1;
      }
   }

   private boolean fitsQuick(Player var1, Slot var2, int var3, ItemStack var4) {
      Slot var5 = (Slot)this.slots.get(var3);
      if (!var5.mayPlace(var4)) {
         return false;
      } else {
         ItemStack var6 = var5.getItem();
         if (var6.isEmpty()) {
            return true;
         } else {
            return ItemStack.isSameItemSameTags(var6, var4) && var6.getCount() < var5.getMaxStackSize(var6) ? true : var5.mayPickup(var1) && var2.mayPlace(var6);
         }
      }
   }

   private boolean wear(Player var1, int var2) {
      Slot var3 = (Slot)this.slots.get(var2);
      ItemStack var4 = var3.getItem();
      int var5 = this.wearSlotFor(var2, var4);
      if (var5 < 0) {
         return false;
      } else {
         Slot var6 = (Slot)this.slots.get(var5);
         ItemStack var7 = var6.getItem().copy();
         if (!var7.isEmpty() && !var6.mayPickup(var1)) {
            return false;
         } else {
            ItemStack var8 = var4.copy();
            var8.setCount(1);
            ItemStack var9 = var4.copy();
            var9.shrink(1);
            if (var9.isEmpty() && !var7.isEmpty() && !var3.mayPlace(var7)) {
               return false;
            } else {
               var6.set(var8);
               if (var9.isEmpty()) {
                  var3.set(var7);
               } else {
                  var3.set(var9);
                  if (!var7.isEmpty() && !var1.getInventory().add(var7)) {
                     var1.drop(var7, false);
                  }
               }

               SoundEvent var10 = SoundEvents.ARMOR_EQUIP_GENERIC;
               Equipable var11 = Equipable.get(var8);
               if (var11 != null) {
                  var10 = var11.getEquipSound();
               }

               var1.level().playSound(null, var1.getX(), var1.getY(), var1.getZ(), var10, var1.getSoundSource(), 1.0F, 1.0F);
               if (var5 == 4) {
                  this.refreshBackpackSlots();
               }

               return true;
            }
         }
      }
   }

   private boolean takeIntoHand(Player var1, int var2) {
      if (isQuickSource(var2)) {
         select(var1, var2 - 60);
         return true;
      } else {
         Slot var3 = (Slot)this.slots.get(var2);
         ItemStack var4 = var3.getItem();
         int var5 = this.handSlotFor(var1, var2, var4);
         if (var5 < 0) {
            return false;
         } else {
            Slot var6 = (Slot)this.slots.get(60 + var5);
            ItemStack var7 = var6.getItem();
            if (var7.isEmpty()) {
               var6.set(var4.copy());
               var3.set(ItemStack.EMPTY);
            } else if (ItemStack.isSameItemSameTags(var7, var4) && var7.getCount() < var6.getMaxStackSize(var7)) {
               int var11 = Math.min(var4.getCount(), var6.getMaxStackSize(var7) - var7.getCount());
               ItemStack var12 = var7.copy();
               var12.grow(var11);
               ItemStack var10 = var4.copy();
               var10.shrink(var11);
               var6.set(var12);
               var3.set(var10.isEmpty() ? ItemStack.EMPTY : var10);
            } else {
               if (!var6.mayPickup(var1) || !var3.mayPlace(var7)) {
                  return false;
               }

               ItemStack var8 = var4.copy();
               ItemStack var9 = var7.copy();
               var6.set(var8);
               var3.set(var9);
            }

            select(var1, var5);
            return true;
         }
      }
   }

   private static void select(Player var0, int var1) {
      if (var1 >= 0 && var1 < 9) {
         var0.getInventory().selected = var1;
         if (var0 instanceof ServerPlayer var2) {
            var2.connection.send(new ClientboundSetCarriedItemPacket(var1));
         }
      }
   }

   public static boolean isForbiddenCorpseItem(ItemStack var0) {
      return var0 != null && !var0.isEmpty() ? var0.hasTag() && var0.getTag().contains("FlpvKeep") : false;
   }

   public static boolean isTacZGun(ItemStack var0) {
      return var0 != null && !var0.isEmpty() ? var0.getItem() instanceof IGun : false;
   }

   public static boolean isShovel(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var1 != null && "flpv:shovel".equals(var1.toString()) ? true : var0.getItem() instanceof ShovelItem;
      } else {
         return false;
      }
   }

   public static boolean isExplosivesGrenade(ItemStack var0) {
      if (var0 == null || var0.isEmpty()) {
         return false;
      } else if (var0.getItem() instanceof GrenadeItem) {
         return true;
      } else {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         if (var1 != null) {
            String var2 = var1.getNamespace().toLowerCase(Locale.ROOT);
            String var3 = var1.getPath().toLowerCase(Locale.ROOT);
            if (var2.equals("explosives")
               && (
                  var3.contains("grenade")
                     || var3.contains("m67")
                     || var3.contains("f1")
                     || var3.contains("f_1")
                     || var3.contains("rgd")
                     || var3.contains("rgo")
                     || var3.contains("rgn")
                     || var3.contains("flash")
                     || var3.contains("smoke")
               )) {
               return true;
            }

            if (var3.contains("grenade") || var3.contains("граната") || var3.contains("m67") || var3.contains("rgd5") || var3.contains("f1_grenade")) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean isGrenade(ItemStack var0) {
      return isExplosivesGrenade(var0);
   }

   public static boolean isRPG(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         String var2 = var1 != null ? var1.toString().toLowerCase(Locale.ROOT) : "";
         if (!var2.contains("rpg")
            && !var2.contains("law")
            && !var2.contains("m79")
            && !var2.contains("rocket")
            && !var2.contains("launcher")
            && !var2.contains("mark153")
            && !var2.contains("smaw")
            && !var2.contains("igla")
            && !var2.contains("konkurs")) {
            CompoundTag var3 = var0.getTag();
            if (var3 != null && var3.contains("GunId")) {
               String var4 = var3.getString("GunId").toLowerCase(Locale.ROOT);
               if (var4.contains("rpg")
                  || var4.contains("law")
                  || var4.contains("m79")
                  || var4.contains("rocket")
                  || var4.contains("launcher")
                  || var4.contains("smaw")
                  || var4.contains("igla")) {
                  return true;
               }
            }

            if (var0.getItem() instanceof IGun var8) {
               try {
                  ResourceLocation var9 = var8.getGunId(var0);
                  if (var9 != null) {
                     String var6 = TimelessAPI.getCommonGunIndex(var9).<String>map(CommonGunIndex::getType).orElse("");
                     if ("rpg".equalsIgnoreCase(var6) || "launcher".equalsIgnoreCase(var6)) {
                        return true;
                     }
                  }
               } catch (Throwable var7) {
               }
            }

            return false;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean isTacZPistol(ItemStack var0) {
      if (!isTacZGun(var0)) {
         return false;
      } else {
         try {
            IGun var1 = (IGun)var0.getItem();
            ResourceLocation var2 = var1.getGunId(var0);
            if (var2 == null) {
               return false;
            }

            String var3 = var2.getPath().toLowerCase(Locale.ROOT);
            String var4 = TimelessAPI.getCommonGunIndex(var2).<String>map(CommonGunIndex::getType).orElse("");
            if ("pistol".equalsIgnoreCase(var4)
               || var3.contains("pistol")
               || var3.contains("mk23")
               || var3.contains("glock")
               || var3.contains("m9")
               || var3.contains("deagle")
               || var3.contains("tt")
               || var3.contains("pm")
               || var3.contains("p99")
               || var3.contains("hk45")
               || var3.contains("m1911")
               || var3.contains("usp")
               || var3.contains("p320")) {
               return true;
            }
         } catch (Throwable var5) {
         }

         return false;
      }
   }

   public static boolean isTacZMainWeapon(ItemStack var0) {
      if (var0 == null || var0.isEmpty()) {
         return false;
      } else if (isRPG(var0)) {
         return true;
      } else if (!isTacZGun(var0)) {
         return false;
      } else {
         try {
            IGun var1 = (IGun)var0.getItem();
            ResourceLocation var2 = var1.getGunId(var0);
            if (var2 == null) {
               return false;
            } else {
               String var3 = var2.getPath().toLowerCase(Locale.ROOT);
               if (!var3.contains("knife") && !var3.contains("melee")) {
                  String var4 = TimelessAPI.getCommonGunIndex(var2).<String>map(CommonGunIndex::getType).orElse("");
                  return "pistol".equalsIgnoreCase(var4)
                        || var3.contains("pistol")
                        || var3.contains("mk23")
                        || var3.contains("glock")
                        || var3.contains("m9")
                        || var3.contains("deagle")
                        || var3.contains("tt")
                        || var3.contains("pm")
                        || var3.contains("p99")
                        || var3.contains("hk45")
                        || var3.contains("m1911")
                        || var3.contains("usp")
                        || var3.contains("p320")
                     ? false
                     : !"melee".equalsIgnoreCase(var4) && !"knife".equalsIgnoreCase(var4) && !"grenade".equalsIgnoreCase(var4);
               } else {
                  return false;
               }
            }
         } catch (Throwable var5) {
            return false;
         }
      }
   }

   public static boolean isMortarItem(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         if (var1 != null) {
            String var2 = var1.toString().toLowerCase(Locale.ROOT);
            String var3 = var1.getPath().toLowerCase(Locale.ROOT);
            if (var2.contains("2b14") || var2.contains("mortar") || var3.contains("2b14") || var3.contains("mortar")) {
               return true;
            }
         }

         String var4 = var0.getHoverName().getString().toLowerCase(Locale.ROOT);
         return var4.contains("миномет") || var4.contains("миномёт") || var4.contains("2б14") || var4.contains("2b14") || var4.contains("mortar");
      } else {
         return false;
      }
   }

   public static boolean isKnife(ItemStack var0) {
      if (var0 == null || var0.isEmpty()) {
         return false;
      } else if (var0.getItem() instanceof FLPVKnifeItem) {
         return true;
      } else {
         return !(var0.getItem() instanceof IGun) && !isRPG(var0) && !isMortarItem(var0) && !isTacZMainWeapon(var0) && !isTacZPistol(var0)
            ? isAnyWeaponOrRPGOrKnife(var0)
            : false;
      }
   }

   public static boolean isAnyWeaponOrRPGOrKnife(ItemStack var0) {
      if (var0 == null || var0.isEmpty()) {
         return false;
      } else if (isMortarItem(var0)) {
         return false;
      } else if (isTacZMainWeapon(var0) || isTacZPistol(var0) || isRPG(var0)) {
         return true;
      } else if (var0.getItem() instanceof IGun) {
         return true;
      } else if (var0.getItem() instanceof IAttachment) {
         return false;
      } else if (var0.getItem() instanceof IAmmo) {
         return false;
      } else {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         if (var1 != null) {
            String var2 = var1.getPath().toLowerCase(Locale.ROOT);
            String var3 = var1.getNamespace().toLowerCase(Locale.ROOT);
            if (var2.contains("knife") || var2.contains("sword") || var2.contains("dagger") || var2.contains("нож") || var2.contains("метеор")) {
               return true;
            }

            if (var3.equals("tacz")
               && (var2.contains("gun") || var2.contains("weapon") || var2.contains("rpg") || var2.contains("pistol") || var2.contains("rifle"))) {
               return true;
            }
         }

         return false;
      }
   }

   public Player getPlayer() {
      return this.player;
   }

   public Entity getCorpseEntity() {
      return this.corpseEntity;
   }

   public Container getCorpseContainer() {
      return this.corpseContainer;
   }

   public int getCorpseSlotsCount() {
      return this.corpseSlotsCount;
   }

   public static final class BackpackContainer implements Container {
      private final IItemHandlerModifiable h;

      public BackpackContainer(IItemHandlerModifiable var1) {
         this.h = var1;
      }

      public int getContainerSize() {
         return this.h.getSlots();
      }

      public boolean isEmpty() {
         for (int var1 = 0; var1 < this.h.getSlots(); var1++) {
            if (!this.h.getStackInSlot(var1).isEmpty()) {
               return false;
            }
         }

         return true;
      }

      public ItemStack getItem(int var1) {
         return this.h.getStackInSlot(var1).copy();
      }

      public ItemStack removeItem(int var1, int var2) {
         return ItemStack.EMPTY;
      }

      public ItemStack removeItemNoUpdate(int var1) {
         return ItemStack.EMPTY;
      }

      public void setItem(int var1, ItemStack var2) {
      }

      public void setChanged() {
      }

      public boolean stillValid(Player var1) {
         return true;
      }

      public void clearContent() {
      }
   }

   public static class CuriosBackpackSlot extends Slot {
      private final Player player;
      @Nullable
      private final ReforgerInventoryMenu menu;

      public CuriosBackpackSlot(Player var1, int var2, int var3) {
         this(var1, null, var2, var3);
      }

      public CuriosBackpackSlot(Player var1, @Nullable ReforgerInventoryMenu var2, int var3, int var4) {
         super(new SimpleContainer(1), 0, var3, var4);
         this.player = var1;
         this.menu = var2;
      }

      public ItemStack getItem() {
         return ReforgerInventoryMenu.getEquippedBackpackStack(this.player);
      }

      public void set(ItemStack var1) {
         try {
            LazyOptional var2 = CuriosApi.getCuriosInventory(this.player);
            if (var2.isPresent()) {
               ICuriosItemHandler var3 = (ICuriosItemHandler)var2.resolve().get();
               ICurioStacksHandler var4 = (ICurioStacksHandler)var3.getCurios().get("backpack");
               if (var4 == null) {
                  var4 = (ICurioStacksHandler)var3.getCurios().get("back");
               }

               if (var4 != null && var4.getStacks().getSlots() > 0) {
                  var4.getStacks().setStackInSlot(0, var1);
               }
            }
         } catch (Throwable var5) {
         }

         this.setChanged();
         if (this.menu != null && this.player != null && !this.player.level().isClientSide) {
            this.menu.refreshBackpackSlots();
         }
      }

      public ItemStack remove(int var1) {
         ItemStack var2 = this.getItem();
         if (var2.isEmpty()) {
            return ItemStack.EMPTY;
         } else {
            ItemStack var3 = var2.split(var1);
            this.set(var2);
            return var3;
         }
      }

      public boolean mayPickup(Player var1) {
         return !this.getItem().isEmpty();
      }

      public boolean mayPlace(ItemStack var1) {
         if (var1 != null && !var1.isEmpty()) {
            try {
               LazyOptional var2 = CuriosApi.getCuriosInventory(this.player);
               if (var2.isPresent()) {
                  ICuriosItemHandler var3 = (ICuriosItemHandler)var2.resolve().get();
                  ICurioStacksHandler var4 = (ICurioStacksHandler)var3.getCurios().get("backpack");
                  if (var4 == null) {
                     var4 = (ICurioStacksHandler)var3.getCurios().get("back");
                  }

                  if (var4 != null && var4.getStacks().getSlots() > 0) {
                     return var4.getStacks().isItemValid(0, var1);
                  }
               }
            } catch (Throwable var5) {
            }

            String var6 = var1.getItem().toString().toLowerCase(Locale.ROOT);
            String var7 = ForgeRegistries.ITEMS.getKey(var1.getItem()).toString().toLowerCase(Locale.ROOT);
            return var7.contains("backpack") || var7.contains("bag") || var6.contains("backpack") || var6.contains("рюкзак");
         } else {
            return false;
         }
      }

      public int getMaxStackSize() {
         return 1;
      }
   }

   public class DynamicBackpackSlot extends Slot {
      private final int bpSlotIndex;

      public DynamicBackpackSlot(int var2, int var3, int var4) {
         super(new SimpleContainer(1), 0, var3, var4);
         this.bpSlotIndex = var2;
      }

      private IItemHandler getHandler() {
         return ReforgerInventoryMenu.this.resolveBackpackHandler();
      }

      public ItemStack getItem() {
         IItemHandler var1 = this.getHandler();
         return var1 != null && this.bpSlotIndex < var1.getSlots() ? var1.getStackInSlot(this.bpSlotIndex) : ItemStack.EMPTY;
      }

      public void set(ItemStack var1) {
         if (this.getHandler() instanceof IItemHandlerModifiable var3 && this.bpSlotIndex < var3.getSlots()) {
            var3.setStackInSlot(this.bpSlotIndex, var1);
         }

         super.setChanged();
      }

      public void setChanged() {
         if (this.getHandler() instanceof IItemHandlerModifiable var2 && this.bpSlotIndex < var2.getSlots()) {
            ItemStack var3 = var2.getStackInSlot(this.bpSlotIndex);
            var2.setStackInSlot(this.bpSlotIndex, var3.isEmpty() ? ItemStack.EMPTY : var3);
         }

         super.setChanged();
      }

      public ItemStack remove(int var1) {
         IItemHandler var2 = this.getHandler();
         return var2 != null && this.bpSlotIndex < var2.getSlots() ? var2.extractItem(this.bpSlotIndex, var1, false) : ItemStack.EMPTY;
      }

      public boolean mayPlace(ItemStack var1) {
         IItemHandler var2 = this.getHandler();
         if (ReforgerInventoryMenu.this.hasBackpackEquipped() && var2 != null && this.bpSlotIndex < var2.getSlots() && var2.isItemValid(this.bpSlotIndex, var1)
            )
          {
            String var3 = FLPVBackpackRules.refusal(ReforgerInventoryMenu.this.player, var2, this.bpSlotIndex, var1);
            if (var3 != null) {
               FLPVBackpackRules.tell(ReforgerInventoryMenu.this.player, var3);
               return false;
            } else {
               return true;
            }
         } else {
            return false;
         }
      }

      public boolean mayPickup(Player var1) {
         IItemHandler var2 = this.getHandler();
         return ReforgerInventoryMenu.this.hasBackpackEquipped()
            && var2 != null
            && this.bpSlotIndex < var2.getSlots()
            && !var2.getStackInSlot(this.bpSlotIndex).isEmpty();
      }

      public boolean isActive() {
         return ReforgerInventoryMenu.this.hasBackpackEquipped();
      }

      public int getMaxStackSize(ItemStack var1) {
         IItemHandler var2 = this.getHandler();
         return var2 != null && this.bpSlotIndex < var2.getSlots() ? var2.getSlotLimit(this.bpSlotIndex) : super.getMaxStackSize(var1);
      }
   }

   public static class NbtBackedBackpackHandler extends ItemStackHandler {
      private final ItemStack backpackStack;

      public ItemStack pack() {
         return this.backpackStack;
      }

      public NbtBackedBackpackHandler(ItemStack var1, int var2) {
         super(var2);
         this.backpackStack = var1;
         if (var1.hasTag() && var1.getTag().contains("BackpackCap")) {
            this.deserializeNBT(var1.getTag().getCompound("BackpackCap"));
         }

         this.syncCapability();
      }

      protected void onContentsChanged(int var1) {
         if (!this.backpackStack.isEmpty()) {
            this.backpackStack.getOrCreateTag().put("BackpackCap", this.serializeNBT());
            this.syncCapability();
         }
      }

      private void syncCapability() {
         try {
            IItemHandler var1 = (IItemHandler)this.backpackStack.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
            if (var1 != null && var1 != this && var1 instanceof INBTSerializable var2) {
               var2.deserializeNBT(this.serializeNBT());
            }
         } catch (Throwable var3) {
         }
      }
   }
}
