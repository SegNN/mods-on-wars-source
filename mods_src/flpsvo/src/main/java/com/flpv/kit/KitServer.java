package com.flpv.kit;

import com.flpv.block.WardrobeBlock;
import com.flpv.diag.FLPVDiag;
import com.flpv.look.FLPVLook;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.combat.FLPVBackpackRules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class KitServer {
   private static final double REACH_SQ = 64.0;
   private static final Map<UUID, KitServer.Viewing> VIEWING = new HashMap<>();
   public static final String PATCH_AT_TAG = "FlpvPatchAt";

   private KitServer() {
   }

   public static KitFaction sideOf(ServerPlayer var0) {
      try {
         return KitFaction.of(FLPVTeams.teamOf(var0));
      } catch (RuntimeException var2) {
         return KitFaction.ANY;
      }
   }

   private static boolean seesAll(ServerPlayer var0) {
      return var0.hasPermissions(2) || var0.isCreative();
   }

   static boolean pmc(ServerPlayer var0) {
      return !seesAll(var0) && FLPVPmcFaction.isMember(var0.getUUID());
   }

   private static KitCamo mayWear(ServerPlayer var0, KitCatalog.Entry var1, KitCamo var2, KitFaction var3) {
      if (!KitCatalog.uniform(var1.slot())) {
         return var2;
      } else {
         List var4 = KitCatalog.camos(var1, var3, pmc(var0));
         return !var4.isEmpty() && !var4.contains(var2) ? (KitCamo)var4.get(0) : var2;
      }
   }

   public static void open(ServerPlayer var0, BlockPos var1) {
      open(var0, var1, KitFaction.ANY);
   }

   public static boolean dressingPlace(Level var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      return var2.getBlock() instanceof KitLockerBlock || var2.getBlock() instanceof WardrobeBlock;
   }

   private static KitFaction sideAt(ServerPlayer var0, BlockPos var1) {
      if (var0.level().getBlockState(var1).getBlock() instanceof KitLockerBlock var2 && var2.faction != KitFaction.ANY) {
         return var2.faction;
      } else {
         return seesAll(var0) ? KitFaction.ANY : sideOf(var0);
      }
   }

   public static void open(ServerPlayer var0, BlockPos var1, KitFaction var2) {
      if (FLPVLook.open(var0, var1)) {
         prepare(var0, var1, true);
      }
   }

   public static void prepare(ServerPlayer var0, BlockPos var1, boolean var2) {
      if (dressingPlace(var0.level(), var1) && !(var0.distanceToSqr(var1.getCenter()) > 64.0)) {
         FLPVDiag.act(var0, "шкафчик: открыл");
         FLPVPoi.rememberDressing(var0.serverLevel(), var1);
         KitFaction var3 = KitFaction.ANY;
         if (var0.level().getBlockState(var1).getBlock() instanceof KitLockerBlock var4) {
            var3 = var4.faction;
            KitServer.Viewing var7 = VIEWING.put(var0.getUUID(), new KitServer.Viewing(var0.level().dimension(), var1.immutable()));
            if (var7 != null && !var7.at(var0.level(), var1)) {
               refresh(var0.server, var7);
            }

            setOpen(var0.serverLevel(), var1, true);
         }

         boolean var6 = var3 == KitFaction.ANY && seesAll(var0);
         KitNetwork.send(
            var0,
            new KitNetwork.Open(
               var1, var3 != KitFaction.ANY ? var3 : sideOf(var0), var6, var2, KitStock.all(var0.getUUID()), allowed(var0), pmc(var0), eyesOf(var0)
            )
         );
         KitDonate.send(var0);
      }
   }

   private static Set<String> allowed(ServerPlayer var0) {
      LinkedHashSet var1 = new LinkedHashSet();

      for (KitCatalog.Entry var3 : KitCatalog.countedLines()) {
         if (KitCatalog.restricted(var3) && (seesAll(var0) || KitShop.fpAllowed(var0, KitCatalog.fp(var3.id())))) {
            var1.add(var3.id().toString());
         }
      }

      return var1;
   }

   public static void syncStock(ServerPlayer var0) {
      KitNetwork.send(var0, new KitNetwork.Stock(KitStock.all(var0.getUUID())));
   }

   private static void close(ServerPlayer var0) {
      KitServer.Viewing var1 = VIEWING.remove(var0.getUUID());
      if (var1 != null) {
         refresh(var0.server, var1);
      }
   }

   private static void refresh(MinecraftServer var0, KitServer.Viewing var1) {
      ServerLevel var2 = var0.getLevel(var1.dim());
      if (var2 != null) {
         boolean var3 = VIEWING.values().stream().anyMatch(var1x -> var1x.equals(var1));
         setOpen(var2, var1.pos(), var3);
      }
   }

   private static void setOpen(ServerLevel var0, BlockPos var1, boolean var2) {
      BlockState var3 = var0.getBlockState(var1);
      if (var3.getBlock() instanceof KitLockerBlock && (Boolean)var3.getValue(KitLockerBlock.OPEN) != var2) {
         var0.setBlock(var1, (BlockState)var3.setValue(KitLockerBlock.OPEN, var2), 3);
         BlockState var4 = var0.getBlockState(var1.above());
         if (var4.getBlock() instanceof KitLockerBlock) {
            var0.setBlock(var1.above(), (BlockState)var4.setValue(KitLockerBlock.OPEN, var2), 3);
         }

         var0.playSound(null, var1.above(), var2 ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.55F, var2 ? 1.25F : 1.15F);
      }
   }

   static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !VIEWING.isEmpty() && var0.getServer().getTickCount() % 10 == 0) {
         for (Entry var2 : new ArrayList<>(VIEWING.entrySet())) {
            ServerPlayer var3 = var0.getServer().getPlayerList().getPlayer((UUID)var2.getKey());
            KitServer.Viewing var4 = (KitServer.Viewing)var2.getValue();
            if (var3 == null
               || !var3.isAlive()
               || !var4.at(var3.level(), var4.pos())
               || !(var3.level().getBlockState(var4.pos()).getBlock() instanceof KitLockerBlock)
               || !(var3.distanceToSqr(var4.pos().getCenter()) <= 80.0)) {
               VIEWING.remove(var2.getKey());
               refresh(var0.getServer(), var4);
            }
         }
      }
   }

   public static void act(ServerPlayer var0, KitNetwork.Action var1) {
      if (var1.op() == 5) {
         close(var0);
      } else if (dressingPlace(var0.level(), var1.pos()) && !(var0.distanceToSqr(var1.pos().getCenter()) > 64.0)) {
         KitSlot var2 = KitSlot.byName(var1.slot());
         if (var2 != null) {
            FLPVDiag.act(var0, "шкафчик: действие " + var1.op() + " " + var1.slot());
            KitFaction var3 = sideAt(var0, var1.pos());

            boolean var4 = switch (var1.op()) {
               case 0 -> equip(var0, var2, var1.id(), KitCamo.byId(var1.camo()), var3);
               case 1 -> remove(var0, var2);
               case 2 -> attach(var0, var2, var1.id(), KitCamo.byId(var1.camo()), KitAnchor.byName(var1.anchor()), var3);
               case 3 -> detach(var0, var2, KitAnchor.byName(var1.anchor()));
               case 4 -> recolour(var0, var2, KitCamo.byId(var1.camo()), var3);
               default -> false;
               case 6 -> patchAt(var0, var1.id());
               case 7 -> deposit(var0, var1.id());
               case 8 -> buy(var0, var2, var1, var3);
               case 9 -> {
                  eyesAt(var0, var1.id());
                  yield false;
               }
            };
            if (var4) {
               var0.level().playSound(null, var0.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.7F, 1.0F);
               var0.inventoryMenu.broadcastChanges();
               syncStock(var0);
            }
         }
      }
   }

   private static boolean buy(ServerPlayer var0, KitSlot var1, KitNetwork.Action var2, KitFaction var3) {
      ResourceLocation var4 = ResourceLocation.tryParse(var2.id());
      KitCatalog.Entry var5 = var4 == null ? null : KitCatalog.find(var1, var4);
      if (var5 == null || !KitDonate.is(var5.item())) {
         return false;
      } else if (!KitCatalog.openTo(var5, var3, pmc(var0))) {
         return deny(var0, "Это снаряжение другой стороны");
      } else {
         String var6 = FLPVRecruitPath.shopRefusal(var0, null);
         String var7 = var6 != null ? var6 : KitDonate.buy(var0, var4.getPath());
         if (var7 != null) {
            return deny(var0, var7);
         } else {
            KitDonate.send(var0);
            var0.displayClientMessage(Component.literal("Куплено навсегда: ").append(var5.item().getDescription()).withStyle(ChatFormatting.GREEN), true);
            if (var1.kind == KitSlot.Kind.HELMET_PART) {
               return attach(var0, var1, var2.id(), null, var1.helmetAnchor(), var3);
            } else {
               return var1.kind == KitSlot.Kind.VEST_PART
                  ? attach(var0, var1, var2.id(), null, KitAnchor.byName(var2.anchor()), var3)
                  : equip(var0, var1, var2.id(), null, var3);
            }
         }
      }
   }

   private static boolean equip(ServerPlayer var0, KitSlot var1, String var2, KitCamo var3, KitFaction var4) {
      ResourceLocation var5 = ResourceLocation.tryParse(var2);
      KitCatalog.Entry var6 = var5 == null ? null : KitCatalog.find(var1, var5);
      if (var6 == null || var6.item() == null || var1.kind == KitSlot.Kind.VEST_PART || var1.kind == KitSlot.Kind.HELMET_PART) {
         return false;
      } else if (!KitCatalog.openTo(var6, var4, pmc(var0))) {
         return deny(var0, KitCatalog.uniform(var1) ? "Эта форма не для вашей стороны" : "Это снаряжение другой стороны");
      } else {
         var3 = mayWear(var0, var6, var3, var4);
         Item var7 = var6.item();
         if (!KitDonate.may(var0, var7)) {
            return deny(var0, "Эта вещь продаётся за FP коины");
         } else {
            boolean var8 = var7 instanceof ArmorItem && var1.kind == KitSlot.Kind.ARMOR;
            Optional var9 = var8 ? Optional.empty() : curio(var0, var1);
            if (!var8 && var9.isEmpty()) {
               return deny(var0, "Слот «" + var1.title + "» ещё не подключён");
            } else {
               ItemStack var10;
               if (KitCatalog.counted(var6)) {
                  if (!seesAll(var0) && !KitShop.fpAllowed(var0, KitCatalog.fp(var6.id()))) {
                     return deny(var0, "Это снаряжение не для вас");
                  }

                  var10 = fromStock(var0, var6, var3, var4);
                  if (var10.isEmpty()) {
                     return deny(var0, "Нет на складе · купите в Военторге");
                  }
               } else if (KitRules.ownedOnly(var7) && !var0.isCreative()) {
                  var10 = KitRules.take(var0, var7);
                  if (var10.isEmpty()) {
                     return deny(var0, "Этого нет в инвентаре: броню продают в военторге");
                  }
               } else {
                  var10 = make(var7, var3);
                  KitData.markLocker(var10);
               }

               if (var8 && var7 instanceof ArmorItem var15) {
                  EquipmentSlot var12 = var15.getEquipmentSlot();
                  ItemStack var13 = var0.getItemBySlot(var12);
                  if (var12 == EquipmentSlot.CHEST) {
                     movePlates(var0, var13, var10);
                  }

                  var0.setItemSlot(var12, var10);
                  giveBack(var0, var13);
                  if (var12 == EquipmentSlot.CHEST) {
                     packApart(var0, var10);
                  }

                  return true;
               } else {
                  ItemStack var11 = ((ICurioStacksHandler)var9.get()).getStacks().getStackInSlot(0);
                  if (var1 == KitSlot.BACKPACK) {
                     repack(var11, var10);
                  }

                  if (var1 == KitSlot.EYES) {
                     KitData.setEyesAt(var10, eyesOf(var0));
                  }

                  ((ICurioStacksHandler)var9.get()).getStacks().setStackInSlot(0, var10);
                  giveBack(var0, var11);
                  return true;
               }
            }
         }
      }
   }

   static ItemStack make(Item var0, KitCamo var1) {
      return var0 instanceof KitArmorItem var3 ? var3.create(var1) : (var0 instanceof KitWearItem var2 ? var2.create(var1) : new ItemStack(var0));
   }

   private static ItemStack fromStock(ServerPlayer var0, KitCatalog.Entry var1, KitCamo var2, KitFaction var3) {
      String var4 = takeStock(var0, var1, var2);
      if (var4 != null) {
         return make(var1.item(), mayWear(var0, var1, camoOfKey(var4), var3));
      } else {
         if (!var0.isCreative()) {
            ItemStack var5 = KitRules.take(var0, var1.item());
            if (!var5.isEmpty() || !KitShop.freeFor(var0, var1)) {
               return var5;
            }
         }

         ItemStack var6 = make(var1.item(), var2);
         KitData.markLocker(var6);
         return var6;
      }
   }

   private static String takeStock(ServerPlayer var0, KitCatalog.Entry var1, KitCamo var2) {
      KitPiece var3 = var1.piece();
      KitCamo var4 = var3 != null && !var3.camos().isEmpty() ? var3.camoOr(var2) : null;
      String var5 = KitStock.key(var1.id(), var4);
      if (KitStock.take(var0.getUUID(), var5, 1)) {
         return var5;
      } else {
         if (var3 != null) {
            for (KitCamo var7 : var3.camos()) {
               String var8 = KitStock.key(var1.id(), var7);
               if (KitStock.take(var0.getUUID(), var8, 1)) {
                  return var8;
               }
            }
         }

         return null;
      }
   }

   private static KitCamo camoOfKey(String var0) {
      return KitCamo.byId(var0.substring(var0.indexOf(124) + 1));
   }

   private static void packApart(ServerPlayer var0, ItemStack var1) {
      if (KitFp.carriesPack(var1.getItem())) {
         curio(var0, KitSlot.BACKPACK).ifPresent(var0x -> {
            if (var0x.getStacks().getStackInSlot(0).isEmpty()) {
               ItemStack var1x = ((KitWearItem)FLPVKit.BACKPACK_ASSAULT.get()).create(null);
               KitData.markLocker(var1x);
               var0x.getStacks().setStackInSlot(0, var1x);
            }
         });
      }
   }

   private static boolean remove(ServerPlayer var0, KitSlot var1) {
      if (var1.kind == KitSlot.Kind.ARMOR) {
         EquipmentSlot var4 = var1.armor;
         ItemStack var5 = var0.getItemBySlot(var4);
         if (var5.isEmpty()) {
            return false;
         } else {
            if (var4 == EquipmentSlot.CHEST) {
               movePlates(var0, var5, ItemStack.EMPTY);
            }

            var0.setItemSlot(var4, ItemStack.EMPTY);
            giveBack(var0, var5);
            return true;
         }
      } else if (var1.kind == KitSlot.Kind.CURIO) {
         Optional var2 = curio(var0, var1);
         if (var2.isEmpty()) {
            return false;
         } else {
            ItemStack var3 = ((ICurioStacksHandler)var2.get()).getStacks().getStackInSlot(0);
            if (var3.isEmpty()) {
               return false;
            } else {
               ((ICurioStacksHandler)var2.get()).getStacks().setStackInSlot(0, ItemStack.EMPTY);
               giveBack(var0, var3);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean attach(ServerPlayer var0, KitSlot var1, String var2, KitCamo var3, KitAnchor var4, KitFaction var5) {
      ResourceLocation var6 = ResourceLocation.tryParse(var2);
      KitCatalog.Entry var7 = var6 == null ? null : KitCatalog.find(var1, var6);
      if (!(var7 != null && var4 != null && var7.item() instanceof KitPartItem var8)) {
         return false;
      } else if (!KitCatalog.openTo(var7, var5, pmc(var0))) {
         return deny(var0, "Это снаряжение другой стороны");
      } else if (!KitDonate.may(var0, var8)) {
         return deny(var0, "Эта вещь продаётся за FP коины");
      } else {
         KitData.Part var13 = new KitData.Part(var8, var8.piece().camoOr(var3));
         if (var1.kind != KitSlot.Kind.HELMET_PART) {
            ItemStack var14 = var0.getItemBySlot(EquipmentSlot.CHEST);
            if (!(var14.getItem() instanceof ArmorItem)) {
               return deny(var0, "Сначала надень бронежилет");
            } else if (!KitArmorItem.takesPouches(var14)) {
               return deny(var0, "На этот бронежилет подсумки не вешаются");
            } else if (!var8.piece().fits(var4)) {
               return deny(var0, "Сюда это не встаёт");
            } else {
               KitData.setAttachment(var14, var4, var13);
               return true;
            }
         } else {
            ItemStack var10 = var0.getItemBySlot(var1.carrier());
            if (!(var10.getItem() instanceof ArmorItem)) {
               return deny(var0, var1.helmetAnchor().needs());
            } else if (!var8.piece().fits(var1.helmetAnchor())) {
               return false;
            } else if (KitArmorItem.noParts(var10)) {
               return deny(var0, KitArmorItem.noPartsText(var10));
            } else if (var1.helmetAnchor() == KitAnchor.NVG && KitFpSets.vision(var10)) {
               return deny(var0, "У этого шлема уже есть свой ПНВ");
            } else {
               if (KitCatalog.counted(var7) && !var0.isCreative()) {
                  String var15 = takeStock(var0, var7, var13.camo());
                  if (var15 != null) {
                     var13 = new KitData.Part(var8, camoOfKey(var15));
                  } else {
                     ItemStack var12 = KitRules.take(var0, var8);
                     if (!var12.isEmpty()) {
                        var13 = new KitData.Part(var8, var8.piece().camoOr(KitData.camo(var12)));
                     } else {
                        if (!KitShop.freeFor(var0, var7)) {
                           return deny(var0, "Нет на складе · купите в Военторге");
                        }

                        var13 = new KitData.Part(var8, var13.camo(), true);
                     }
                  }
               } else if (KitRules.ownedOnly(var8) && !var0.isCreative()) {
                  ItemStack var11 = KitRules.take(var0, var8);
                  if (var11.isEmpty()) {
                     return deny(var0, "Нет " + var1.title + " в инвентаре");
                  }

                  var13 = new KitData.Part(var8, var8.piece().camoOr(KitData.camo(var11)));
               }

               backToInventory(var0, KitData.helmetPart(var10, var1.helmetAnchor()));
               KitData.setHelmetPart(var10, var1.helmetAnchor(), var13);
               return true;
            }
         }
      }
   }

   private static boolean detach(ServerPlayer var0, KitSlot var1, KitAnchor var2) {
      if (var1.kind == KitSlot.Kind.HELMET_PART) {
         ItemStack var5 = var0.getItemBySlot(var1.carrier());
         KitData.Part var4 = KitData.helmetPart(var5, var1.helmetAnchor());
         if (var4 == null) {
            return false;
         } else {
            KitData.setHelmetPart(var5, var1.helmetAnchor(), null);
            backToInventory(var0, var4);
            return true;
         }
      } else {
         ItemStack var3 = var0.getItemBySlot(EquipmentSlot.CHEST);
         if (var2 != null && KitData.attachments(var3).containsKey(var2)) {
            KitData.setAttachment(var3, var2, null);
            return true;
         } else {
            return false;
         }
      }
   }

   private static void backToInventory(ServerPlayer var0, KitData.Part var1) {
      if (var1 != null && !var1.free() && !var0.isCreative()) {
         if (KitCatalog.counted(var1.item())) {
            KitStock.add(var0.getUUID(), KitStock.key(var1), 1);
         } else if (KitRules.ownedOnly(var1.item())) {
            give(var0, var1.stack());
         }
      }
   }

   private static boolean deposit(ServerPlayer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1 == null ? "" : var1);
      if (var2 != null && KitCatalog.counted(var2)) {
         Item var3 = (Item)ForgeRegistries.ITEMS.getValue(var2);
         Inventory var4 = var0.getInventory();
         boolean var5 = false;

         for (int var6 = 0; var6 < var4.items.size(); var6++) {
            ItemStack var7 = (ItemStack)var4.items.get(var6);
            if (var7.is(var3)) {
               if (!stockable(var7)) {
                  var5 = true;
               } else {
                  ItemStack var8 = var4.removeItem(var6, 1);
                  if (!var8.isEmpty()) {
                     KitFp.movePlates(var8, ItemStack.EMPTY, true, var1x -> give(var0, var1x));
                     toStock(var0, var8);
                     return true;
                  }
               }
            }
         }

         return deny(var0, var5 ? "Эту вещь не сдать: она повреждена или в ней что-то лежит" : "Этого нет в инвентаре");
      } else {
         return false;
      }
   }

   static boolean stockable(ItemStack var0) {
      return !var0.isEmpty() && !KitData.fromLocker(var0) && !var0.isDamaged() && KitCatalog.counted(var0.getItem()) && !backpackHolds(var0)
         ? !var0.getCapability(ForgeCapabilities.ITEM_HANDLER).map(var0x -> {
            for (int var1 = 0; var1 < var0x.getSlots(); var1++) {
               if (!var0x.getStackInSlot(var1).isEmpty()) {
                  return true;
               }
            }

            return false;
         }).orElse(false)
         : false;
   }

   private static boolean backpackHolds(ItemStack var0) {
      CompoundTag var1 = var0.getTag();
      if (var1 != null && var1.contains("BackpackCap", 10)) {
         ListTag var2 = var1.getCompound("BackpackCap").getList("Items", 10);

         for (int var3 = 0; var3 < var2.size(); var3++) {
            String var4 = var2.getCompound(var3).getString("id");
            if (!var4.isEmpty() && !"minecraft:air".equals(var4)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static void toStock(ServerPlayer var0, ItemStack var1) {
      for (KitAnchor var5 : KitAnchor.values()) {
         if (var5.carrier() != null) {
            KitData.Part var6 = KitData.helmetPart(var1, var5);
            if (var6 != null) {
               backToInventory(var0, var6);
            }
         }
      }

      KitStock.add(var0.getUUID(), KitStock.key(var1), 1);
   }

   private static boolean patchAt(ServerPlayer var0, String var1) {
      ItemStack var2 = var0.getItemBySlot(EquipmentSlot.CHEST);
      if (var2.isEmpty() || !FLPVServerEvents.isPatchVest(var2)) {
         return deny(var0, "Нашивка ставится на бронежилет");
      } else if (var1 != null && !var1.isEmpty()) {
         String[] var3 = var1.split(";");
         if (var3.length != 4) {
            return false;
         } else {
            float var4;
            float var5;
            float var6;
            int var7;
            try {
               var4 = Float.parseFloat(var3[0]);
               var5 = Float.parseFloat(var3[1]);
               var6 = Float.parseFloat(var3[2]);
               var7 = Integer.parseInt(var3[3]);
            } catch (NumberFormatException var9) {
               return false;
            }

            if (Float.isFinite(var4) && Float.isFinite(var5) && Float.isFinite(var6) && var7 >= 0 && var7 <= 5) {
               CompoundTag var8 = new CompoundTag();
               var8.putFloat("x", Mth.clamp(var4, -9.0F, 9.0F));
               var8.putFloat("y", Mth.clamp(var5, 10.0F, 25.0F));
               var8.putFloat("z", Mth.clamp(var6, -8.0F, 8.0F));
               var8.putByte("f", (byte)var7);
               var2.getOrCreateTag().put("FlpvPatchAt", var8);
               return true;
            } else {
               return false;
            }
         }
      } else if (var2.getTag() != null && var2.getTag().contains("FlpvPatchAt")) {
         var2.getTag().remove("FlpvPatchAt");
         return true;
      } else {
         return false;
      }
   }

   private static float[] eyesOf(ServerPlayer var0) {
      return KitData.eyesAt(var0.getPersistentData().getCompound("PlayerPersisted"));
   }

   private static void eyesAt(ServerPlayer var0, String var1) {
      float[] var2 = new float[]{0.0F, 0.0F, 0.0F};
      if (var1 != null && !var1.isEmpty()) {
         String[] var3 = var1.split(";");
         if (var3.length != 3) {
            return;
         }

         try {
            var2 = KitData.eyesWithin(Float.parseFloat(var3[0]), Float.parseFloat(var3[1]), Float.parseFloat(var3[2]));
         } catch (NumberFormatException var8) {
            return;
         }

         if (var2 == null) {
            return;
         }
      }

      CompoundTag var9 = var0.getPersistentData();
      String var4 = "PlayerPersisted";
      if (!var9.contains(var4)) {
         var9.put(var4, new CompoundTag());
      }

      KitData.setEyesAt(var9.getCompound(var4), var2);
      Optional<ICurioStacksHandler> var5 = curio(var0, KitSlot.EYES);
      ItemStack var6 = var5.<ItemStack>map(var0x -> var0x.getStacks().getStackInSlot(0)).orElse(ItemStack.EMPTY);
      if (var6.getItem() instanceof KitWearItem) {
         ItemStack var7 = var6.copy();
         KitData.setEyesAt(var7, var2);
         ((ICurioStacksHandler)var5.get()).getStacks().setStackInSlot(0, var7);
      }
   }

   private static boolean swapStock(ServerPlayer var0, ItemStack var1, KitCamo var2) {
      if (KitCatalog.counted(var1.getItem()) && !KitData.fromLocker(var1)) {
         String var3 = KitStock.key(var1);
         String var4 = KitStock.key(ForgeRegistries.ITEMS.getKey(var1.getItem()), var2);
         if (var3.equals(var4)) {
            return false;
         } else {
            if (!KitStock.take(var0.getUUID(), var4, 1)) {
               if (!KitShop.freeFor(var0, KitCatalog.findCounted(ForgeRegistries.ITEMS.getKey(var1.getItem())))) {
                  return deny(var0, "Этого цвета нет на складе · купите в Военторге");
               }

               KitData.markLocker(var1);
            }

            KitStock.add(var0.getUUID(), var3, 1);
            return true;
         }
      } else {
         return true;
      }
   }

   private static boolean recolour(ServerPlayer var0, KitSlot var1, KitCamo var2, KitFaction var3) {
      if (var2 == null) {
         return false;
      } else {
         if (KitCatalog.uniform(var1)) {
            ItemStack var4 = var1.kind == KitSlot.Kind.CURIO
               ? curio(var0, var1).map(var0x -> var0x.getStacks().getStackInSlot(0)).orElse(ItemStack.EMPTY)
               : var0.getItemBySlot(var1.armor);
            KitCatalog.Entry var5 = KitCatalog.find(var1, ForgeRegistries.ITEMS.getKey(var4.getItem()));
            if (var5 != null && !KitCatalog.camos(var5, var3, pmc(var0)).contains(var2)) {
               return deny(var0, "Этот цвет формы не для вашей стороны");
            }
         }

         if (var1.kind == KitSlot.Kind.CURIO) {
            Optional<ICurioStacksHandler> var9 = curio(var0, var1);
            ItemStack var11 = var9.map(var0x -> var0x.getStacks().getStackInSlot(0)).orElse(ItemStack.EMPTY);
            if (!(var11.getItem() instanceof KitModelItem var12 && var12.piece().camos().contains(var2))) {
               return false;
            } else if (!swapStock(var0, var11, var2)) {
               return false;
            } else {
               ItemStack var13 = var11.copy();
               KitData.setCamo(var13, var2);
               ((ICurioStacksHandler)var9.get()).getStacks().setStackInSlot(0, var13);
               return true;
            }
         } else if (var1.kind != KitSlot.Kind.ARMOR) {
            return false;
         } else {
            ItemStack var8 = var0.getItemBySlot(var1.armor);
            if (!(var8.getItem() instanceof KitModelItem var10 && var10.piece().camos().contains(var2))) {
               return false;
            } else if (!swapStock(var0, var8, var2)) {
               return false;
            } else {
               KitData.setCamo(var8, var2);
               return true;
            }
         }
      }
   }

   static boolean wears(ServerPlayer var0, KitSlot var1, boolean var2) {
      return var1.kind == KitSlot.Kind.ARMOR
         ? !var0.getItemBySlot(var1.armor).isEmpty()
         : curio(var0, var1).map(var0x -> !var0x.getStacks().getStackInSlot(0).isEmpty()).orElse(var2);
   }

   static Optional<ICurioStacksHandler> curio(ServerPlayer var0, KitSlot var1) {
      String var2 = var1.curio != null ? var1.curio : "flpv_" + var1.name().toLowerCase(Locale.ROOT);
      return CuriosApi.getCuriosInventory(var0).resolve().flatMap(var1x -> {
         Optional<ICurioStacksHandler> var2x = var1x.getStacksHandler(var2);
         if (var2x.isEmpty() && "backpack".equals(var2)) {
            var2x = var1x.getStacksHandler("back");
         }

         return var2x.filter(var0xx -> var0xx.getSlots() > 0);
      });
   }

   private static void giveBack(ServerPlayer var0, ItemStack var1) {
      if (!var1.isEmpty()) {
         if (KitData.fromLocker(var1)) {
            unpack(var0, var1);
         } else if (stockable(var1)) {
            toStock(var0, var1);
         } else {
            give(var0, var1);
         }
      }
   }

   static void unpack(ServerPlayer var0, ItemStack var1) {
      IItemHandler var2 = (IItemHandler)var1.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
      if (var2 != null) {
         for (int var5 = 0; var5 < var2.getSlots(); var5++) {
            give(var0, var2.getStackInSlot(var5).copy());
         }
      } else if (backpackHolds(var1)) {
         ItemStackHandler var3 = new ItemStackHandler(27);
         var3.deserializeNBT(var1.getTag().getCompound("BackpackCap"));
         var1.getTag().remove("BackpackCap");

         for (int var4 = 0; var4 < var3.getSlots(); var4++) {
            give(var0, var3.getStackInSlot(var4).copy());
         }
      }
   }

   private static void repack(ItemStack var0, ItemStack var1) {
      if (KitData.fromLocker(var0) && var0.getItem() instanceof KitWearItem && var1.getItem() instanceof KitWearItem && backpackHolds(var0)) {
         if (FLPVBackpackRules.size(var1) >= FLPVBackpackRules.size(var0)) {
            var1.getOrCreateTag().put("BackpackCap", var0.getTag().getCompound("BackpackCap").copy());
            var0.getTag().remove("BackpackCap");
         }
      }
   }

   private static void movePlates(ServerPlayer var0, ItemStack var1, ItemStack var2) {
      KitFp.movePlates(var1, var2, KitData.fromLocker(var1) || stockable(var1), var1x -> give(var0, var1x));
   }

   private static void give(ServerPlayer var0, ItemStack var1) {
      if (!var1.isEmpty() && !var0.getInventory().add(var1)) {
         var0.drop(var1, false);
      }
   }

   private static boolean deny(ServerPlayer var0, String var1) {
      var0.displayClientMessage(Component.literal(var1).withStyle(ChatFormatting.RED), true);
      return false;
   }

   private record Viewing(ResourceKey<Level> dim, BlockPos pos) {
      boolean at(Level var1, BlockPos var2) {
         return var1.dimension() == this.dim && var2.equals(this.pos);
      }
   }
}
