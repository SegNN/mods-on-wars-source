package ivf.forge.launcher;

import java.util.List;
import java.util.function.Supplier;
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

public class TowedGunItem extends Item {
   private final TowedGunEntity.Kind kind;
   private final Supplier<EntityType<TowedGunEntity>> type;

   public TowedGunItem(TowedGunEntity.Kind kind, Supplier<EntityType<TowedGunEntity>> type) {
      super(new Properties().stacksTo(1));
      this.kind = kind;
      this.type = type;
   }

   public Component getName(ItemStack stack) {
      return Component.literal(switch (this.kind) {
         case TOW -> "ПТРК BGM-71 TOW (M220)";
         case MORTAR_82 -> "Миномёт 2Б14 «Поднос» 82 мм";
         case MORTAR_120 -> "Миномёт 2Б11 «Сани» 120 мм";
      });
   }

   public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
      Player player = context.getPlayer();
      return player != null && !player.mayBuild() && !player.isSpectator() ? this.useOn(context) : InteractionResult.PASS;
   }

   public InteractionResult useOn(UseOnContext context) {
      if (context.getClickedFace() != Direction.UP) {
         return InteractionResult.PASS;
      } else {
         Level level = context.getLevel();
         Vec3 at = context.getClickLocation();
         TowedGunEntity gun = (TowedGunEntity)this.type.get().create(level);
         if (gun == null) {
            return InteractionResult.FAIL;
         } else {
            gun.setPos(at.x, at.y, at.z);

            for (int i = 1; i <= 10 && !level.noCollision(gun, gun.getBoundingBox().deflate(0.05)); i++) {
               gun.setPos(at.x, at.y + i * 0.0625, at.z);
            }

            if (level.noCollision(gun, gun.getBoundingBox().deflate(0.05))
               && level.getEntities(gun, gun.getBoundingBox(), e -> e instanceof TowedGunEntity || e instanceof Zu23Entity).isEmpty()) {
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
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      if (this.kind == TowedGunEntity.Kind.TOW) {
         boolean loaded = stack.hasTag() && stack.getTag().getInt("Ammo") > 0;
         lines.add(Component.literal("Переносная ПУ M220 на треноге, ракета по проводам").withStyle(ChatFormatting.GRAY));
         lines.add(Component.literal(loaded ? "Ракета в трубе" : "Не заряжена").withStyle(loaded ? ChatFormatting.GREEN : ChatFormatting.RED));
         lines.add(
            Component.literal(
                  "ПКМ по земле — поставить; ПКМ — сесть; ЛКМ — пуск, держите прицел на цели до попадания; R — зарядить ракетой TOW; ПКМ — оптика"
               )
               .withStyle(ChatFormatting.DARK_GRAY)
         );
      } else {
         lines.add(
            Component.literal(
                  this.kind == TowedGunEntity.Kind.MORTAR_82 ? "Батальонный миномёт: мины 82 мм, ящик на 10 мин" : "Полковой миномёт: мины 120 мм"
               )
               .withStyle(ChatFormatting.GRAY)
         );
         lines.add(
            Component.literal(
                  "ПКМ по земле — поставить; ПКМ — встать к миномёту; взгляд вверх — выше ствол (ближе), вниз — дальше; R — заряд; ЛКМ — опустить мину"
               )
               .withStyle(ChatFormatting.DARK_GRAY)
         );
      }

      lines.add(Component.literal("Shift+ПКМ пустой рукой — снять").withStyle(ChatFormatting.DARK_GRAY));
   }
}
