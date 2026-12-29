package dev.fieldlens.mixin;

import com.llamalad7.mixinextras.MixinExtrasBootstrap;
import dev.fieldlens.ModPresence;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class OptionalMixins implements IMixinConfigPlugin {
    public void onLoad(String pkg) {
        MixinExtrasBootstrap.init();
    }

    public String getRefMapperConfig() {
        return null;
    }

    public boolean shouldApplyMixin(String target, String name) {
        if (name.contains("Tacz")) {
            return ModPresence.loaded("tacz");
        } else {
            return name.contains("OpenLights") ? ModPresence.loaded("openlights") : !name.contains("Iris") || ModPresence.iris();
        }
    }

    public void acceptTargets(Set<String> mine, Set<String> others) {
    }

    public List<String> getMixins() {
        return null;
    }

    public void preApply(String name, ClassNode node, String mixin, IMixinInfo info) {
    }

    public void postApply(String name, ClassNode node, String mixin, IMixinInfo info) {
    }
}
