package ivf.forge.launcher;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Zu23Item extends Item {
   public Zu23Item() {
      super(new Properties().stacksTo(1));
   }

   public Component getName(ItemStack stack) {
      return Component.literal("ЗУ-23-2");
   }

   public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
      Player player = context.getPlayer();
      return player != null && !player.mayBuild() && !player.isSpectator() ? this.useOn(context) : InteractionResult.PASS;
   }

   public InteractionResult useOn(UseOnContext context) {
      if (context.getClickedFace() == Direction.DOWN) {
         return InteractionResult.PASS;
      } else {
         Level level = context.getLevel();
         Vec3 at = context.getClickLocation();
         Zu23Entity gun = new Zu23Entity((EntityType<? extends Zu23Entity>)LauncherRegistry.ZU23_ENTITY.get(), level);
         gun.setPos(at.x, at.y, at.z);

         for (int i = 1; i <= 17 && !level.noCollision(gun, gun.getBoundingBox().deflate(0.05)); i++) {
            gun.setPos(at.x, at.y + i * 0.0625, at.z);
         }

         if (level.noCollision(gun, gun.getBoundingBox().deflate(0.05)) && level.getEntities(gun, gun.getBoundingBox(), e -> e instanceof Zu23Entity).isEmpty()) {
            if (!level.isClientSide) {
               float yaw = context.getPlayer() != null ? context.getPlayer().getYRot() : 0.0F;
               gun.place(yaw, context.getItemInHand());
               level.addFreshEntity(gun);
               if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                  context.getItemInHand().shrink(1);
               }
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
         } else {
            if (context.getPlayer() != null && level.isClientSide) {
               context.getPlayer().displayClientMessage(Component.literal("§cЗдесь не поставить: нужно ровное свободное место"), true);
            }

            return InteractionResult.FAIL;
         }
      }
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      int ammo = stack.hasTag() ? stack.getTag().getInt("Ammo") : 0;
      lines.add(Component.literal("Спаренная 23 мм зенитная установка").withStyle(ChatFormatting.GRAY));
      lines.add(Component.literal("В магазинах: " + ammo + " / 100").withStyle(ammo > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
      lines.add(Component.literal("ПКМ по земле — поставить; ПКМ — сесть; ЛКМ — огонь; R — зарядить коробом").withStyle(ChatFormatting.DARK_GRAY));
      lines.add(Component.literal("Буксировочным тросом ПКМ по пушке — прицепить к машине рядом, ещё раз — отцепить").withStyle(ChatFormatting.DARK_GRAY));
      lines.add(Component.literal("Shift+ПКМ пустой рукой — снять").withStyle(ChatFormatting.DARK_GRAY));
   }
}
