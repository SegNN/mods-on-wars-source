package net.marblednull.marbledsfirstaid.util;

import net.marblednull.marbledsfirstaid.network.FirstAidModVariables;
import net.minecraft.world.entity.player.Player;

public class VariableUtils {

    public static void setUsingFirstAidItem(Player player, boolean value) {

        {
            boolean _setval = value;
            player.getCapability(FirstAidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(capability -> {
                capability.usingFirstAidItem = _setval;
                capability.syncPlayerVariables(player);
            });
        }

    }

    public static void setEntityTargetUUID(Player player, String value) {

        {
            String _setval = value;
            player.getCapability(FirstAidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(capability -> {
                capability.entityTarget = _setval;
                capability.syncPlayerVariables(player);
            });
        }

    }

    public static boolean isUsingFirstAidItem(Player player) {

        return (player.getCapability(FirstAidModVariables.PLAYER_VARIABLES_CAPABILITY, null).orElse(new FirstAidModVariables.PlayerVariables())).usingFirstAidItem;

    }

    public static String getEntityTargetUUID(Player player) {

        return (player.getCapability(FirstAidModVariables.PLAYER_VARIABLES_CAPABILITY, null).orElse(new FirstAidModVariables.PlayerVariables())).entityTarget;

    }

}