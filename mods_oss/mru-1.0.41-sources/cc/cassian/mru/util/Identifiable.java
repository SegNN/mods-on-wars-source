package cc.cassian.mru.util;

import net.minecraft.resources.ResourceLocation;

public interface Identifiable {
	default ResourceLocation mru$identifier() {
		throw new AssertionError("not implemented!");
	}
}
