package dev.fieldlens.weapon.compat;

import java.io.IOException;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.service.IClassBytecodeProvider;
import org.spongepowered.asm.service.MixinService;

public final class TaczApiLayout {
    private static final boolean MODERN = detect();

    private TaczApiLayout() {
    }

    public static boolean modern() {
        return MODERN;
    }

    private static boolean detect() {
        try {
            IClassBytecodeProvider provider = MixinService.getService().getBytecodeProvider();
            ClassNode holder = provider.getClassNode("com.tacz.guns.client.gameplay.LocalPlayerDataHolder");
            return holder.fields.stream().anyMatch(f -> f.name.equals("clientReloadStarting") && f.desc.equals("Z"));
        } catch (ClassNotFoundException | IOException var2) {
            throw new IllegalStateException("Cannot resolve the installed TaCZ client API", var2);
        }
    }
}
