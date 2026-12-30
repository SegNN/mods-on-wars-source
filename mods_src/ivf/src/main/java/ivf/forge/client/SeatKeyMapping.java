package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;

public class SeatKeyMapping extends KeyMapping {
   public SeatKeyMapping(String name, IKeyConflictContext context, Type type, int code, String category) {
      super(name, context, type, code, category);
   }

   public boolean isConflictContextAndModifierActive() {
      IKeyConflictContext context = this.getKeyConflictContext();
      KeyModifier modifier = this.getKeyModifier();
      return context.isActive() && (modifier == KeyModifier.NONE || modifier.isActive(context));
   }

   public boolean isActiveAndMatches(Key key) {
      return key != InputConstants.UNKNOWN && key.equals(this.getKey()) && this.isConflictContextAndModifierActive();
   }
}
