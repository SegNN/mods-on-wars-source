package com.irondrone.item;

import com.irondrone.entity.AirDefence;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class AmmoCrateItem extends Item {
    public AmmoCrateItem(Properties properties) {
        super(properties);
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.add(tooltip, "tooltip.irondrone.ammo_crate");
    }

    public static int load(Player player, AirDefence d, ItemStack stack, boolean all) {
        int crate = AirDefence.crateRounds(d.siteKind());
        int room = d.maxReserve() - d.reserve();
        int crates = 0;
        if (room > 0) {
            int want = all ? (room + crate - 1) / crate : 1;
            int have = player.getAbilities().instabuild
                ? want
                : (all ? Math.max(stack.getCount(), Carried.count(player, AmmoCrateItem.class)) : stack.getCount());

            for (int i = 0; i < Math.min(want, have) && d.resupply(crate) > 0; i++) {
                crates++;
            }

            if (!player.getAbilities().instabuild) {
                int left = crates;

                while (left > 0 && !stack.isEmpty()) {
                    int n = Math.min(left, stack.getCount());
                    stack.shrink(n);
                    left -= n;
                    if (left > 0) {
                        stack = Carried.find(player, AmmoCrateItem.class);
                    }
                }
            }
        }

        Entity e = d.entity();
        if (crates > 0) {
            e.level().playSound(null, e.getX(), e.getY() + 1.0, e.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
        }

        player.displayClientMessage(
            Component.translatable(
                crates > 0 ? "message.irondrone.crate.loaded" : "message.irondrone.crate.full",
                new Object[]{crates, d.ammo(), d.maxAmmo(), d.reserve(), d.maxReserve()}
            ),
            true
        );
        return crates;
    }
}
