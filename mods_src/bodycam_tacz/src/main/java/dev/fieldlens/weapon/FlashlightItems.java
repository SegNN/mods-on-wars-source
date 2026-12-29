package dev.fieldlens.weapon;

import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import dev.fieldlens.ModPresence;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public final class FlashlightItems {
    public static void register(IEventBus bus) {
        if (ModPresence.loaded("tacz")) {
            DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "bodycam_experimental");
            tabs.register(
                "flashlights",
                () -> CreativeModeTab.builder()
                    .title(Component.translatable("bodycam.flashlight_tab"))
                    .icon(() -> new ItemStack(Items.LANTERN))
                    .displayItems((parameters, output) -> FlashlightItems.Equipment.fill(output))
                    .build()
            );
            tabs.register(bus);
        }
    }

    private static final class Equipment {
        static void fill(Output output) {
            ItemStack gun = GunItemBuilder.create()
                .setId(new ResourceLocation("tacz", "m4a1"))
                .setAmmoCount(30)
                .setAmmoInBarrel(true)
                .putAttachment(AttachmentType.LASER, new ResourceLocation("tacz", "laser_peq15"))
                .build();
            gun.setHoverName(Component.translatable("bodycam.flashlight_rifle"));
            output.accept(gun);

            for (String id : new String[]{"laser_peq15", "laser_peq6", "laser_nightstick"}) {
                ItemStack item = AttachmentItemBuilder.create().setId(new ResourceLocation("tacz", id)).build();
                item.setHoverName(Component.translatable("bodycam.flashlight_" + id));
                output.accept(item);
            }
        }
    }
}
