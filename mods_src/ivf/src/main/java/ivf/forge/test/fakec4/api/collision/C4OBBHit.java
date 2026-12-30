package ivf.forge.test.fakec4.api.collision;

import java.util.UUID;
import net.minecraft.world.phys.Vec3;

public record C4OBBHit(String providerId, UUID targetId, Vec3 position, Vec3 localOffset, Vec3 localNormal, String subTarget) {
}
