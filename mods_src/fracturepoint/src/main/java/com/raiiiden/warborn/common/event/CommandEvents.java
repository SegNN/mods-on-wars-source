package com.raiiiden.warborn.common.event;

import com.raiiiden.warborn.client.shader.ShaderCommand;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.FORGE
)
public class CommandEvents {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      ShaderCommand.register(event.getDispatcher());
      PatchCommand.register(event.getDispatcher());
   }
}
