package ivf.forge.launcher;

import ivf.forge.client.launcher.LauncherItemRenderer;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class LauncherItem extends Item {
   public final LauncherSpec spec;

   public LauncherItem(LauncherSpec spec) {
      super(new Properties().stacksTo(1));
      this.spec = spec;
   }

   public Component getName(ItemStack stack) {
      return Component.literal(this.spec.name);
   }

   public static LauncherSpec.Ammo loaded(ItemStack stack) {
      if (stack.getItem() instanceof LauncherItem item && !item.spec.disposable) {
         CompoundTag tag = stack.getTag();
         return tag == null ? null : LauncherSpec.Ammo.byId(tag.getString("Ammo"));
      } else {
         return null;
      }
   }

   public static boolean ready(ItemStack stack) {
      return !(stack.getItem() instanceof LauncherItem item) ? false : item.spec.disposable || loaded(stack) != null;
   }

   public static void load(ItemStack stack, LauncherSpec.Ammo ammo) {
      if (ammo == null) {
         stack.getOrCreateTag().remove("Ammo");
      } else {
         stack.getOrCreateTag().putString("Ammo", ammo.id);
         stack.getTag().remove("Battery");
      }
   }

   public static int battery(ItemStack stack) {
      if (stack.getItem() instanceof LauncherItem item && item.spec.seekerBattery()) {
         CompoundTag tag = stack.getTag();
         return tag != null && tag.contains("Battery") ? tag.getInt("Battery") : item.spec.batteryTicks();
      } else {
         return -1;
      }
   }

   public static void setBattery(ItemStack stack, int ticks) {
      stack.getOrCreateTag().putInt("Battery", Math.max(0, ticks));
   }

   public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
      if (!level.isClientSide && this.spec.seekerBattery() && loaded(stack) != null) {
         int used = this.getUseDuration(stack) - remaining - 6;
         if (used >= 0 && used % 20 == 19) {
            int left = battery(stack);
            if (left > 0) {
               setBattery(stack, left - 20);
               if (left - 20 <= 0 && entity instanceof Player p) {
                  p.displayClientMessage(Component.literal("§cБатарея ГСН села: R — поставить новую (Батарея ГСН)"), true);
               }
            }
         }
      }
   }

   public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
      return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
   }

   public static ItemStack loadedStack(LauncherItem item) {
      ItemStack s = new ItemStack(item);
      if (!item.spec.disposable) {
         load(s, item.spec.ammo);
      }

      return s;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (hand == InteractionHand.MAIN_HAND && player.getOffhandItem().isEmpty()) {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      } else {
         if (level.isClientSide) {
            player.displayClientMessage(Component.literal("§cГранатомёт держат двумя руками: освободите вторую руку."), true);
         }

         return InteractionResultHolder.fail(stack);
      }
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(LauncherItemRenderer.EXTENSIONS);
   }

   public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
      return true;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
      return false;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      if (this.spec.disposable) {
         lines.add(Component.literal("Одноразовый: после выстрела труба выбрасывается").withStyle(ChatFormatting.GRAY));
      } else {
         LauncherSpec.Ammo a = loaded(stack);
         lines.add(Component.literal(a == null ? "Не заряжен" : "Заряжен: " + a.name).withStyle(a == null ? ChatFormatting.RED : ChatFormatting.GREEN));
         lines.add(
            Component.literal("Боеприпас: " + this.spec.ammo.name + (this.spec == LauncherSpec.RPG29 ? " или " + LauncherSpec.Ammo.TBG29V.name : ""))
               .withStyle(ChatFormatting.GRAY)
         );
      }

      if (this.spec.guidance == LauncherSpec.Guidance.AIR) {
         lines.add(Component.literal("Захват: авиация и дроны (тепловая ГСН)").withStyle(ChatFormatting.AQUA));
      }

      if (this.spec.seekerBattery()) {
         lines.add(
            Component.literal("Батарея ГСН: " + (battery(stack) + 19) / 20 + " с из " + this.spec.batteryTicks() / 20 + " (новая с каждой ракетой)")
               .withStyle(ChatFormatting.GRAY)
         );
      }

      if (this.spec.guidance == LauncherSpec.Guidance.TOP_ATTACK) {
         lines.add(Component.literal("Захват: техника, удар сверху").withStyle(ChatFormatting.AQUA));
      }

      if (this.spec.penetrationMm > 0.0) {
         lines.add(Component.literal("Бронепробитие: " + (int)this.spec.penetrationMm + " мм").withStyle(ChatFormatting.DARK_GRAY));
      }

      lines.add(
         Component.literal(
               "ПКМ — прицел, ЛКМ — выстрел"
                  + (this.spec.disposable ? "" : ", R — перезарядка")
                  + (this.spec.guidance != LauncherSpec.Guidance.NONE ? "; держите цель по центру до звука захвата" : "")
            )
            .withStyle(ChatFormatting.DARK_GRAY)
      );
   }

   public static final class AmmoItem extends Item {
      public final LauncherSpec.Ammo ammo;

      public AmmoItem(LauncherSpec.Ammo ammo) {
         super(new Properties().stacksTo(4));
         this.ammo = ammo;
      }

      public Component getName(ItemStack stack) {
         return Component.literal(this.ammo.name);
      }

      public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
         StringBuilder who = new StringBuilder();

         for (LauncherSpec s : LauncherSpec.values()) {
            if (s.takes(this.ammo)) {
               who.append(who.length() == 0 ? "" : ", ").append(s.name);
            }
         }

         lines.add(Component.literal("Для: " + who).withStyle(ChatFormatting.GRAY));
      }
   }

   public static final class BatteryItem extends Item {
      public static final String NAME = "Батарея ГСН";

      public BatteryItem() {
         super(new Properties().stacksTo(8));
      }

      public Component getName(ItemStack stack) {
         return Component.literal("Батарея ГСН");
      }

      public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
         lines.add(
            Component.literal("Для: " + LauncherSpec.IGLA_S.name + ", " + LauncherSpec.STINGER.name + ", " + LauncherSpec.JAVELIN.name)
               .withStyle(ChatFormatting.GRAY)
         );
         lines.add(Component.literal("Питание и охлаждение головки: 45 с у ЗРК, 4 мин у Javelin. R — поставить").withStyle(ChatFormatting.DARK_GRAY));
      }
   }
}
