package dev.mcsrts.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.mcsrts.McsRts;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

final class Binds {
    private static final IKeyConflictContext RTS_VIEW_CONTEXT = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return Minecraft.getInstance().screen instanceof RtsScreen;
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other == this;
        }
    };

    private Binds() {
    }

    static Bind findMatch(int keyCode, int scanCode) {
        Bind plainMatch = null;
        for (Bind bind : Bind.values()) {
            if (bind.matches(keyCode, scanCode)) {
                if (bind.key.getKeyModifier() != KeyModifier.NONE) {
                    return bind;
                }
                if (plainMatch == null) {
                    plainMatch = bind;
                }
            }
        }
        return plainMatch;
    }

    static String formatKey(KeyMapping mapping) {
        if (mapping.isUnbound()) {
            return "-";
        }
        InputConstants.Key key = mapping.getKey();
        int code = key.getValue();
        String keyLabel;
        if (key.getType() == Type.KEYSYM && ((code >= 'A' && code <= 'Z') || (code >= '0' && code <= '9'))) {
            keyLabel = String.valueOf((char) code);
        } else {
            keyLabel = switch (key.getType() == Type.KEYSYM ? code : -1) {
                case 96 -> "Ё";
                case 258 -> "Tab";
                case 261 -> "Del";
                case 266 -> "PgUp";
                case 267 -> "PgDn";
                default -> key.getDisplayName().getString();
            };
        }
        return switch (mapping.getKeyModifier()) {
            case CONTROL -> "Ctrl+" + keyLabel;
            case SHIFT -> "Shift+" + keyLabel;
            case ALT -> "Alt+" + keyLabel;
            default -> keyLabel;
        };
    }

    enum Group {
        CAMERA,
        ORDERS,
        BUILD
    }

    enum Bind {
        ROTATE_LEFT(Group.CAMERA, 81),
        ROTATE_RIGHT(Group.CAMERA, 69),
        FOCUS(Group.CAMERA, 70),
        CUT(Group.CAMERA, 258),
        CUT_UP(Group.CAMERA, 266),
        CUT_DOWN(Group.CAMERA, 267),
        LIGHT(Group.CAMERA, 79),
        SETTINGS(Group.CAMERA, -1),
        STOP(Group.ORDERS, 72),
        STANCE_AUTO(Group.ORDERS, 86),
        STAND(Group.ORDERS, 90),
        KNEEL(Group.ORDERS, 88),
        PRONE(Group.ORDERS, 67),
        NEXT_TACTIC(Group.ORDERS, 85),
        SELECT_ALL(Group.ORDERS, 65, KeyModifier.CONTROL),
        TRENCH(Group.BUILD, 66),
        COMM(Group.BUILD, 77),
        SANDBAGS(Group.BUILD, 71),
        WIRE(Group.BUILD, 75),
        DUGOUT(Group.BUILD, 78),
        NEST(Group.BUILD, 74),
        DZOT(Group.BUILD, 76),
        TOWER(Group.BUILD, 89),
        MEDPOST(Group.BUILD, 80),
        OUTPOST(Group.BUILD, 73),
        TURN_PLAN(Group.BUILD, 82),
        REMOVE_PLAN(Group.BUILD, 261);

        final Group group;
        final KeyMapping key;

        Bind(Group group, int keyCode) {
            this(group, keyCode, KeyModifier.NONE);
        }

        Bind(Group group, int keyCode, KeyModifier modifier) {
            this.group = group;
            this.key = new KeyMapping(
                    "key.mcsrts." + this.name().toLowerCase(Locale.ROOT),
                    RTS_VIEW_CONTEXT,
                    modifier,
                    Type.KEYSYM,
                    keyCode,
                    "key.categories.mcsrts.view");
        }

        boolean matches(int keyCode, int scanCode) {
            if (!this.key.isUnbound() && this.key.matches(keyCode, scanCode)) {
                return this.key.getKeyModifier() == KeyModifier.NONE || this.key.getKeyModifier().isActive(null);
            }
            return false;
        }

        String label() {
            return formatKey(this.key);
        }
    }

    @EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT, bus = Bus.MOD)
    public static final class ViewKeys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            for (Bind bind : Bind.values()) {
                event.register(bind.key);
            }
        }
    }
}
