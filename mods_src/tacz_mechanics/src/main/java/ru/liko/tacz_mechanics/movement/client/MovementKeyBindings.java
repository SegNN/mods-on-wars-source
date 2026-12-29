package ru.liko.tacz_mechanics.movement.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "tacz_mechanics",
    value = {Dist.CLIENT},
    bus = Bus.MOD
)
public class MovementKeyBindings {
    public static final String CATEGORY = "key.categories.tacz_mechanics.movement";
    public static final KeyMapping SIT_KEY = new KeyMapping("key.tacz_mechanics.sit", Type.KEYSYM, 67, "key.categories.tacz_mechanics.movement");
    public static final KeyMapping CRAWL_KEY = new KeyMapping("key.tacz_mechanics.crawl", Type.KEYSYM, 90, "key.categories.tacz_mechanics.movement");
    public static final KeyMapping LEAN_LEFT_KEY = new KeyMapping("key.tacz_mechanics.lean_left", Type.KEYSYM, 81, "key.categories.tacz_mechanics.movement");
    public static final KeyMapping LEAN_RIGHT_KEY = new KeyMapping("key.tacz_mechanics.lean_right", Type.KEYSYM, 69, "key.categories.tacz_mechanics.movement");

    @SubscribeEvent
    public static void registerKeyBindings(RegisterKeyMappingsEvent event) {
        event.register(LEAN_LEFT_KEY);
        event.register(LEAN_RIGHT_KEY);
    }
}
