package com.flpv.server;

import com.flpv.network.FLPVNetwork;
import com.flpv.network.OpenCaseResponsePacket;
import com.flpv.network.SyncCustomPatchS2CPacket;
import java.io.File;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVCaseOpener {
   private static final SecureRandom SECURE = new SecureRandom();
   private static final List<FLPVCaseOpener.AttachmentDrop> ATTACHMENT_DROPS = List.of(
      new FLPVCaseOpener.AttachmentDrop("Увеличенный магазин 3", "COVERT", 2.0),
      new FLPVCaseOpener.AttachmentDrop("Прицел ELCAN 4x", "CLASSIFIED", 5.0),
      new FLPVCaseOpener.AttachmentDrop("Прицел Retro 2x", "CLASSIFIED", 5.0),
      new FLPVCaseOpener.AttachmentDrop("Глушитель Heknah", "CLASSIFIED", 5.0),
      new FLPVCaseOpener.AttachmentDrop("Снайперский увел. магазин 3", "CLASSIFIED", 5.0),
      new FLPVCaseOpener.AttachmentDrop("Дробовой увел. магазин 3", "CLASSIFIED", 5.0),
      new FLPVCaseOpener.AttachmentDrop("Коллиматор 552", "RARE", 10.0),
      new FLPVCaseOpener.AttachmentDrop("Коллиматор Coyote", "RARE", 10.0),
      new FLPVCaseOpener.AttachmentDrop("Глушитель Ursus", "RARE", 10.0),
      new FLPVCaseOpener.AttachmentDrop("Тактический приклад", "RARE", 10.0),
      new FLPVCaseOpener.AttachmentDrop("Рукоятка TD", "RARE", 10.0),
      new FLPVCaseOpener.AttachmentDrop("Рукоятка Осовец (Черная)", "RARE", 10.0),
      new FLPVCaseOpener.AttachmentDrop("Рукоятка SE-5", "RARE", 10.0),
      new FLPVCaseOpener.AttachmentDrop("Легкий приклад OEM", "UNCOMMON", 15.0),
      new FLPVCaseOpener.AttachmentDrop("Снайперский увел. магазин 2", "UNCOMMON", 15.0),
      new FLPVCaseOpener.AttachmentDrop("Дробовой увел. магазин 2", "UNCOMMON", 15.0),
      new FLPVCaseOpener.AttachmentDrop("Увеличенный магазин 2", "UNCOMMON", 15.0)
   );
   public static final List<String> KNIFE_POOL = Arrays.asList(
      "Керамбит", "Нож-бабочка", "Штык-нож", "Стилет", "Скелетный нож", "Тактический нож", "Нож CSS", "Тычковые ножи"
   );
   public static final List<String> VEHICLE_POOL = Arrays.asList("Броня БМД", "Кустарная защита БМД", "Маскировочная сеть", "Бревно самовытаскивания", "Мангал");
   public static final List<String> SECONDARY_POOL = Arrays.asList("РПО-А Шмель", "РПГ-27", "РПГ-26", "РПГ-18", "М72 LAW");

   private FLPVCaseOpener() {
   }

   public static String getKnifeIdByName(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         if (var1.contains("талон") || var1.contains("talon")) {
            return "talon";
         } else if (var1.contains("м9") || var1.contains("m9")) {
            return "m9";
         } else if (var1.contains("штык") || var1.contains("bayonet")) {
            return "bayonet";
         } else if (var1.contains("стилет") || var1.contains("stiletto")) {
            return "stiletto";
         } else if (var1.contains("бабочк") || var1.contains("butterfly")) {
            return "butterfly";
         } else if (var1.contains("скелет") || var1.contains("skeleton")) {
            return "skeleton";
         } else if (var1.contains("керамбит") || var1.contains("karambit")) {
            return "karambit";
         } else if (var1.contains("тактическ") || var1.contains("tactical")) {
            return "tactical";
         } else if (var1.contains("охотнич") || var1.contains("hunting")) {
            return "tactical";
         } else if (var1.contains("боуи") || var1.contains("bowie")) {
            return "bowie";
         } else if (var1.contains("выживан") || var1.contains("survival")) {
            return "survival";
         } else if (var1.contains("css")) {
            return "css";
         } else if (var1.contains("тычков") || var1.contains("push")) {
            return "push";
         } else {
            return !var1.contains("нож") && !var1.contains("dagger") && !var1.contains("кинжал") ? null : "bayonet";
         }
      }
   }

   public static List<FLPVCaseOpener.CaseDropItem> getPossibleDropsForCase(String var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         String var2 = var0.toLowerCase(Locale.ROOT);
         if (!var2.contains("коррекц") && !var2.contains("нож")) {
            if (var2.contains("перезагрузк") || var2.contains("тех")) {
               var1.add(new FLPVCaseOpener.CaseDropItem("Броня БМД", "COVERT", "Тех. обвес", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("Кустарная защита БМД", "COVERT", "Тех. обвес", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("Маскировочная сеть", "CLASSIFIED", "Тех. обвес", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("Бревно самовытаскивания", "CLASSIFIED", "Тех. обвес", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("Мангал", "RARE", "Тех. обвес", null, 0));
            } else if (var2.contains("пустын") || var2.contains("доп") || var2.contains("оружи")) {
               var1.add(new FLPVCaseOpener.CaseDropItem("РПО-А Шмель", "COVERT", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("РПГ-27", "CLASSIFIED", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("РПГ-26", "CLASSIFIED", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("РПГ-18", "CLASSIFIED", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("М72 LAW", "CLASSIFIED", "Огнестрельное", null, 0));
            } else if (!var2.contains("импульс") && !var2.contains("скин")) {
               for (FLPVCaseOpener.AttachmentDrop var6 : ATTACHMENT_DROPS) {
                  var1.add(new FLPVCaseOpener.CaseDropItem(var6.name, var6.rarity, "Обвес", null, 0));
               }
            } else {
               var1.add(new FLPVCaseOpener.CaseDropItem("AWP | История о драконе", "COVERT", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("M4A4 | Вой", "COVERT", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("AK-47 | Вулкан", "COVERT", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("Desert Eagle | Пламя", "CLASSIFIED", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("Glock-18 | Градиент", "CLASSIFIED", "Огнестрельное", null, 0));
               var1.add(new FLPVCaseOpener.CaseDropItem("USP-S | Подтвержденное убийство", "CLASSIFIED", "Огнестрельное", null, 0));
            }
         } else {
            for (String var4 : KNIFE_POOL) {
               var1.add(new FLPVCaseOpener.CaseDropItem(var4, "COVERT", "Нож", getKnifeIdByName(var4), 0));
            }
         }

         return var1;
      }
   }

   public static synchronized void handleOpenCase(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null) {
         String var2 = var0.getGameProfile().getName();
         FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var2);
         if (var3 != null) {
            FLPVUserDataManager.ItemData var4 = null;

            for (FLPVUserDataManager.ItemData var6 : var3.inventory) {
               if (var6.name != null
                  && var6.type != null
                  && var6.type.equals("Контейнер")
                  && (
                     var6.name.equalsIgnoreCase(var1)
                        || var1.toLowerCase(Locale.ROOT).contains("нож") && var6.name.toLowerCase(Locale.ROOT).contains("нож")
                        || var1.toLowerCase(Locale.ROOT).contains("коррекц") && var6.name.toLowerCase(Locale.ROOT).contains("коррекц")
                        || var1.toLowerCase(Locale.ROOT).contains("перезагрузк") && var6.name.toLowerCase(Locale.ROOT).contains("перезагрузк")
                        || var1.toLowerCase(Locale.ROOT).contains("жнец") && var6.name.toLowerCase(Locale.ROOT).contains("жнец")
                        || var1.toLowerCase(Locale.ROOT).contains("пустын") && var6.name.toLowerCase(Locale.ROOT).contains("пустын")
                        || var1.toLowerCase(Locale.ROOT).contains("импульс") && var6.name.toLowerCase(Locale.ROOT).contains("импульс")
                        || var1.toLowerCase(Locale.ROOT).contains("тех") && var6.name.toLowerCase(Locale.ROOT).contains("тех")
                        || var1.toLowerCase(Locale.ROOT).contains("доп") && var6.name.toLowerCase(Locale.ROOT).contains("доп")
                        || var1.toLowerCase(Locale.ROOT).contains("обвес")
                           && !var1.toLowerCase(Locale.ROOT).contains("тех")
                           && var6.name.toLowerCase(Locale.ROOT).contains("обвес")
                           && !var6.name.toLowerCase(Locale.ROOT).contains("тех")
                  )) {
                  var4 = var6;
                  break;
               }
            }

            if (var4 != null && var4.count > 0) {
               if (var4.count > 1) {
                  var4.count--;
               } else {
                  var3.inventory.remove(var4);
               }

               String var20 = "";
               String var22 = "COMMON";
               String var7 = "Обвес";
               String var8 = null;
               int var9 = 0;
               String var10 = var4.name.toLowerCase(Locale.ROOT);
               if (var10.contains("коррекц") || var10.contains("нож")) {
                  var7 = "Нож";
                  var22 = "COVERT";
                  int var28 = (int)(SECURE.nextDouble() * KNIFE_POOL.size());
                  var20 = KNIFE_POOL.get(var28);
                  var8 = getKnifeIdByName(var20);
               } else if (var10.contains("перезагрузк") || var10.contains("тех")) {
                  var7 = "Тех. обвес";
                  double var27 = SECURE.nextDouble() * 100.0;
                  if (var27 < 15.0) {
                     var20 = "Броня БМД";
                     var22 = "COVERT";
                  } else if (var27 < 30.0) {
                     var20 = "Кустарная защита БМД";
                     var22 = "COVERT";
                  } else if (var27 < 55.0) {
                     var20 = "Маскировочная сеть";
                     var22 = "CLASSIFIED";
                  } else if (var27 < 80.0) {
                     var20 = "Бревно самовытаскивания";
                     var22 = "CLASSIFIED";
                  } else {
                     var20 = "Мангал";
                     var22 = "RARE";
                  }
               } else if (!var10.contains("пустын") && !var10.contains("доп") && !var10.contains("оружи")) {
                  var7 = "Обвес";
                  double var26 = 0.0;

                  for (FLPVCaseOpener.AttachmentDrop var14 : ATTACHMENT_DROPS) {
                     var26 += var14.weight;
                  }

                  double var30 = SECURE.nextDouble() * var26;
                  double var15 = 0.0;
                  FLPVCaseOpener.AttachmentDrop var17 = ATTACHMENT_DROPS.get(ATTACHMENT_DROPS.size() - 1);

                  for (FLPVCaseOpener.AttachmentDrop var19 : ATTACHMENT_DROPS) {
                     var15 += var19.weight;
                     if (var30 <= var15) {
                        var17 = var19;
                        break;
                     }
                  }

                  var20 = var17.name;
                  var22 = var17.rarity;
               } else {
                  var7 = "Огнестрельное";
                  double var11 = SECURE.nextDouble() * 100.0;
                  if (var11 < 20.0) {
                     var20 = "РПО-А Шмель";
                     var22 = "COVERT";
                  } else if (var11 < 32.5) {
                     var20 = "РПГ-27";
                     var22 = "CLASSIFIED";
                  } else if (var11 < 55.0) {
                     var20 = "РПГ-26";
                     var22 = "CLASSIFIED";
                  } else if (var11 < 77.5) {
                     var20 = "РПГ-18";
                     var22 = "CLASSIFIED";
                  } else {
                     var20 = "М72 LAW";
                     var22 = "CLASSIFIED";
                  }
               }

               var9 = !var7.equals("Нож") && !var7.equals("Патч") ? 30 : 0;
               boolean var29 = false;

               for (FLPVUserDataManager.ItemData var31 : var3.inventory) {
                  if (var31.name != null && var31.name.equals(var20) && var31.type != null && var31.type.equals(var7) && var31.durationDays == var9) {
                     var31.count++;
                     var29 = true;
                     break;
                  }
               }

               if (!var29) {
                  var3.inventory.add(new FLPVUserDataManager.ItemData(var20, var22, var7, null, var8, 1, var9));
               }

               FLPVUserDataManager.saveUserData(var2, var3);
               FLPVUserDataManager.triggerSync(var0);
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new OpenCaseResponsePacket(var20, var22, var7, null, var8, var9, var1));
            }
         }
      }
   }

   public static boolean isSecondaryWeapon(String var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         return var1.contains("рпо") || var1.contains("шмель") || var1.contains("law") || var1.contains("рпг");
      }
   }

   private static String getItemCategory(String var0, FLPVUserDataManager.UserData var1) {
      if (var0 == null) {
         return "unknown";
      } else if ("Дефолтный нож".equalsIgnoreCase(var0)) {
         return "knife";
      } else {
         for (FLPVUserDataManager.ItemData var3 : var1.inventory) {
            if (var0.equals(var3.name)) {
               String var4 = var3.type != null ? var3.type : "";
               boolean var5 = var4.equals("Огнестрельное") || var4.equals("Снайперская винтовка");
               if (var5) {
                  if (isSecondaryWeapon(var0)) {
                     return "secondary";
                  }

                  return "primary";
               }

               if (!var4.equals("Нож") && !var4.equals("Перчатки")) {
                  if (var4.equals("Обвес")) {
                     return "attachment";
                  }

                  if (!var4.equals("Патч")
                     && !var4.contains("нашив")
                     && !var4.contains("шеврон")
                     && !var3.name.contains("нашив")
                     && !var3.name.contains("шеврон")
                     && !var3.name.contains("патч")
                     && !var3.name.contains("флаг")
                     && (var3.patchId == null || var3.patchId.isEmpty())) {
                     if (var4.equals("Тех. обвес")) {
                        return "vehicle_att";
                     }
                     continue;
                  }

                  return "patch";
               }

               return "knife";
            }
         }

         if (getPatchIdByName(var0) != null
            || var0.toLowerCase(Locale.ROOT).contains("нашив")
            || var0.toLowerCase(Locale.ROOT).contains("шеврон")
            || var0.toLowerCase(Locale.ROOT).contains("патч")
            || var0.toLowerCase(Locale.ROOT).contains("флаг")) {
            return "patch";
         } else {
            return getKnifeIdByName(var0) != null ? "knife" : "unknown";
         }
      }
   }

   public static synchronized void handleEquipItem(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null && !var1.isBlank()) {
         String var2 = var0.getGameProfile().getName();
         FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var2);
         if (var3 != null) {
            FLPVUserDataManager.ItemData var4 = null;

            for (FLPVUserDataManager.ItemData var6 : var3.inventory) {
               if (var6.name != null && var6.name.equalsIgnoreCase(var1)) {
                  var4 = var6;
                  break;
               }
            }

            if (var4 != null || "Дефолтный нож".equals(var1)) {
               String var14 = getItemCategory(var1, var3);
               if (!"unknown".equals(var14)) {
                  boolean var15 = var3.equippedItems.contains(var1);
                  if ("patch".equals(var14)) {
                     String var7 = var4 != null && var4.patchId != null && !var4.patchId.isEmpty() ? var4.patchId : getPatchIdByName(var1);
                     if (var7 != null && var7.equals(var3.equippedPatch)) {
                        var15 = true;
                     }
                  }

                  if (var15) {
                     var3.equippedItems.remove(var1);
                     if ("knife".equals(var14)) {
                        var3.equippedKnife = "";
                        FLPVServerEvents.EQUIPPED_KNIVES.remove(var0.getUUID());
                     } else if ("patch".equals(var14)) {
                        var3.equippedPatch = "";
                        var3.equippedItems.removeIf(var1x -> getItemCategory(var1x, var3).equals("patch"));
                        FLPVServerEvents.EQUIPPED_PATCHES.remove(var0.getUUID());
                        ItemStack var16 = var0.getItemBySlot(EquipmentSlot.CHEST);
                        if (!var16.isEmpty() && var16.hasTag()) {
                           var16.getTag().remove("WarbornPatches");
                           var0.setItemSlot(EquipmentSlot.CHEST, var16.copy());
                           var0.inventoryMenu.broadcastChanges();
                        }
                     }
                  } else {
                     byte var17 = 1;
                     if ("attachment".equals(var14)) {
                        var17 = 4;
                     } else if ("secondary".equals(var14)) {
                        var17 = 2;
                     } else if ("vehicle_att".equals(var14)) {
                        var17 = 3;
                     }

                     ArrayList var8 = new ArrayList();

                     for (String var10 : var3.equippedItems) {
                        if (getItemCategory(var10, var3).equals(var14)) {
                           var8.add(var10);
                        }
                     }

                     while (var8.size() >= var17) {
                        String var18 = (String)var8.remove(0);
                        var3.equippedItems.remove(var18);
                        if ("knife".equals(var14)) {
                           var3.equippedKnife = "";
                           FLPVServerEvents.EQUIPPED_KNIVES.remove(var0.getUUID());
                        } else if ("patch".equals(var14)) {
                           var3.equippedPatch = "";
                           FLPVServerEvents.EQUIPPED_PATCHES.remove(var0.getUUID());
                        }
                     }

                     var3.equippedItems.add(var1);
                     if ("knife".equals(var14)) {
                        var3.equippedKnife = var4 != null && var4.knifeId != null ? var4.knifeId : getKnifeIdByName(var1);
                        if (var3.equippedKnife != null && !var3.equippedKnife.isEmpty()) {
                           FLPVServerEvents.EQUIPPED_KNIVES.put(var0.getUUID(), var3.equippedKnife);
                        }
                     } else if ("patch".equals(var14)) {
                        String var19 = var4 != null && var4.patchId != null && !var4.patchId.isEmpty() ? var4.patchId : getPatchIdByName(var1);
                        if (var19 == null || var19.isEmpty()) {
                           var19 = "russian_flag_patch";
                        }

                        var3.equippedPatch = var19;
                        var3.equippedItems.removeIf(var1x -> getItemCategory(var1x, var3).equals("patch"));
                        var3.equippedItems.add(var1);
                        FLPVServerEvents.EQUIPPED_PATCHES.put(var0.getUUID(), var19);
                        ItemStack var20 = var0.getItemBySlot(EquipmentSlot.CHEST);
                        if (!var20.isEmpty()) {
                           ListTag var11 = new ListTag();
                           var11.add(StringTag.valueOf(var19));
                           var20.getOrCreateTag().put("WarbornPatches", var11);
                           var0.setItemSlot(EquipmentSlot.CHEST, var20.copy());
                           var0.inventoryMenu.broadcastChanges();
                        }

                        try {
                           File var21 = new File("config/flpv/custom_patches/" + var0.getUUID() + "/" + var19 + ".png");
                           if (!var21.exists()) {
                              var21 = new File("config/flpv/custom_patches/" + var19 + ".png");
                           }

                           if (var21.exists()) {
                              byte[] var12 = Files.readAllBytes(var21.toPath());
                              FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new SyncCustomPatchS2CPacket(var0.getUUID(), var19, var12));
                           }
                        } catch (Throwable var13) {
                        }
                     }
                  }

                  FLPVUserDataManager.saveUserData(var2, var3);
                  FLPVUserDataManager.triggerSync(var0);
               }
            }
         }
      }
   }

   public static void attachPatchToPlayerArmor(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null) {
         ItemStack var2 = var0.getItemBySlot(EquipmentSlot.CHEST);
         if (!var2.isEmpty()) {
            String var3 = getPatchIdByName(var1);
            if (var3 != null && !var3.isEmpty()) {
               ListTag var4 = new ListTag();
               var4.add(StringTag.valueOf(var3));
               var2.getOrCreateTag().put("WarbornPatches", var4);
               var0.setItemSlot(EquipmentSlot.CHEST, var2.copy());
               var0.inventoryMenu.broadcastChanges();
            }
         }
      }
   }

   public static String getPatchIdByName(String var0) {
      if (var0 == null) {
         return null;
      } else if (!var0.startsWith("custom_patch_") && !var0.startsWith("russian_flag_") && !var0.endsWith("_patch")) {
         String var1 = var0.toLowerCase(Locale.ROOT);
         if (var1.contains("росси") || var1.contains("рф") || var1.contains("russian")) {
            return "russian_flag_patch";
         } else if (var1.contains("беларус") || var1.contains("belorussian")) {
            return "belorussian_flag_patch";
         } else if (var1.contains("сша") || var1.contains("american")) {
            return "american_flag_patch";
         } else if (var1.contains("британи") || var1.contains("british")) {
            return "british_flag_patch";
         } else if (var1.contains("герман") || var1.contains("немец") || var1.contains("german")) {
            return "german_flag_patch";
         } else if (var1.contains("франц") || var1.contains("french")) {
            return "french_flag_patch";
         } else if (var1.contains("италь") || var1.contains("italian")) {
            return "italian_flag_patch";
         } else if (var1.contains("япон") || var1.contains("japanese")) {
            return "japanese_flag_patch";
         } else if (var1.contains("китай") || var1.contains("chinese")) {
            return "chinese_flag_patch";
         } else if (var1.contains("польш") || var1.contains("polish")) {
            return "polish_flag_patch";
         } else if (var1.contains("австри") || var1.contains("austrian")) {
            return "austrian_flag_patch";
         } else if (var1.contains("бельги") || var1.contains("belgian")) {
            return "belgian_flag_patch";
         } else if (var1.contains("египет") || var1.contains("egyptian")) {
            return "egyptian_flag_patch";
         } else if (var1.contains("пакистан") || var1.contains("pakistani")) {
            return "pakistani_flag_patch";
         } else if (var1.contains("центурион") || var1.contains("centurion")) {
            return "centurion_patch";
         } else if (var1.contains("ковенант") || var1.contains("covenant")) {
            return "covenant_patch";
         } else if (var1.contains("багровый") || var1.contains("crimson")) {
            return "crimson_patch";
         } else if (var1.contains("корона") || var1.contains("crown")) {
            return "crown_patch";
         } else if (var1.contains("шрам") || var1.contains("battle_scarred")) {
            return "battle_scarred_patch";
         } else if (var1.contains("килл-джой") || var1.contains("kill_joy")) {
            return "kill_joy_patch";
         } else if (var1.contains("нью-йорк") || var1.contains("new_york")) {
            return "new_york_patch";
         } else if (var1.contains("омикрон") || var1.contains("omicron")) {
            return "omicron_patch";
         } else if (var1.contains("оперативник") || var1.contains("operative")) {
            return "operative_patch";
         } else if (var1.contains("преториан") || var1.contains("praetorian")) {
            return "praetorian_patch";
         } else if (var1.contains("стойкий") || var1.contains("stalwart")) {
            return "stalwart_patch";
         } else if (var1.contains("титан ii") || var1.contains("titan_ii")) {
            return "titan_ii_patch";
         } else {
            return !var1.contains("титан") && !var1.contains("titan") ? var0 : "titan_patch";
         }
      } else {
         return var0;
      }
   }

   public static class AttachmentDrop {
      public final String name;
      public final String rarity;
      public final double weight;

      public AttachmentDrop(String var1, String var2, double var3) {
         this.name = var1;
         this.rarity = var2;
         this.weight = var3;
      }
   }

   public static class CaseDropItem {
      public final String name;
      public final String rarity;
      public final String type;
      public final String knifeId;
      public final int durationDays;

      public CaseDropItem(String var1, String var2, String var3, String var4, int var5) {
         this.name = var1;
         this.rarity = var2;
         this.type = var3;
         this.knifeId = var4;
         this.durationDays = var5;
      }
   }
}
