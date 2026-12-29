package dev.mcsrts;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum TeamColor implements StringRepresentable {
    NONE,
    BLUE,
    RED;

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
