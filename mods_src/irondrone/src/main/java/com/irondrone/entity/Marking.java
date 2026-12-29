package com.irondrone.entity;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public record Marking(String text, int frame, int color, float x, float y, float z, float nx, float ny, float nz, float size, float rot, boolean mirrored) {
    public static final String LATIN = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    public static final String DIGITS = "0123456789";
    public static final String CYRILLIC = "БГДЖЗИЙЛПУФЦЧШЩЪЫЬЭЮЯ";
    public static final String SYMBOLS = "▲▼■●◆✚★⌃⌄→▬▮╱•‖︽⬢⬟◐◉⊕⊗▣✖≡⦀◢✦✳⌖⋈✠";
    public static final String[] PICTOGRAM_IDS = new String[]{
        "skull",
        "swords",
        "lightning",
        "flame",
        "parachute",
        "anchor",
        "wings",
        "crown",
        "shield",
        "eagle",
        "paw",
        "wolf",
        "tank",
        "helicopter",
        "jet",
        "quadcopter",
        "delta_drone",
        "missile",
        "bomb",
        "grenade",
        "bullseye",
        "reticle",
        "radiation",
        "gear",
        "spade",
        "heart",
        "club",
        "diamond",
        "tryzub",
        "allied_star",
        "bat",
        "snowflake"
    };
    public static final String[] EMBLEM_IDS = new String[]{
        "ua_coat",
        "ua_roundel",
        "ru_star",
        "red_star",
        "de_cross",
        "us_star",
        "us_roundel",
        "gb_roundel",
        "fr_roundel",
        "pl_checker",
        "it_roundel",
        "nl_roundel",
        "fi_roundel",
        "se_roundel",
        "no_roundel",
        "dk_roundel",
        "il_star",
        "jp_roundel",
        "tr_roundel",
        "cz_roundel",
        "ca_roundel",
        "ge_cross",
        "gr_roundel",
        "ro_roundel",
        "es_roundel",
        "lv_roundel",
        "ee_triangle",
        "nato",
        "cn_star"
    };
    public static final String[] FLAG_IDS = new String[]{
        "ua_flag",
        "ru_flag",
        "de_flag",
        "us_flag",
        "gb_flag",
        "fr_flag",
        "pl_flag",
        "it_flag",
        "nl_flag",
        "fi_flag",
        "se_flag",
        "no_flag",
        "dk_flag",
        "il_flag",
        "jp_flag",
        "cn_flag",
        "tr_flag",
        "cz_flag",
        "ca_flag",
        "ge_flag",
        "lt_flag",
        "lv_flag",
        "ee_flag",
        "ro_flag",
        "gr_flag",
        "es_flag",
        "eu_flag",
        "nato_flag",
        "pirate_flag"
    };
    public static final String PICTOGRAMS = run(57600, PICTOGRAM_IDS.length);
    public static final String EMBLEMS = run(57856, EMBLEM_IDS.length);
    public static final String FLAGS = run(58112, FLAG_IDS.length);
    public static final String GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789БГДЖЗИЙЛПУФЦЧШЩЪЫЬЭЮЯ▲▼■●◆✚★⌃⌄→▬▮╱•‖︽⬢⬟◐◉⊕⊗▣✖≡⦀◢✦✳⌖⋈✠" + PICTOGRAMS;
    public static final String COLOURED = EMBLEMS + FLAGS;
    private static final String CYRILLIC_AS = "АВЕЁКМНОРСТХ";
    private static final String LATIN_FOR = "ABEEKMHOPCTX";
    public static final int MAX_TEXT = 4;
    public static final int FRAME_NONE = 0;
    public static final int FRAME_SQUARE = 1;
    public static final int FRAME_CIRCLE = 2;
    public static final int FRAME_TRIANGLE = 3;
    public static final int FRAME_TRIANGLE_DOWN = 4;
    public static final int FRAME_DIAMOND = 5;
    public static final int FRAMES = 6;
    public static final int[] COLORS = new int[]{15921900, 1711134, 13117482, 15778841, 15233820, 2381768, 6273262, 4102714, 7039548, 13220234};
    public static final float MIN_SIZE = 3.0F;
    public static final float MAX_SIZE = 64.0F;
    public static final float DEFAULT_SIZE = 14.0F;
    private static final float REACH = 512.0F;

    public Marking(String text, int frame, int color, float x, float y, float z, float nx, float ny, float nz, float size, float rot, boolean mirrored) {
        text = clean(text);
        frame = Mth.clamp(frame, 0, 5);
        color &= 16777215;
        x = finite(x, 512.0F);
        y = finite(y, 512.0F);
        z = finite(z, 512.0F);
        float n = Mth.sqrt(finite(nx, 1.0F) * finite(nx, 1.0F) + finite(ny, 1.0F) * finite(ny, 1.0F) + finite(nz, 1.0F) * finite(nz, 1.0F));
        if (n < 1.0E-4F) {
            nx = 0.0F;
            ny = 0.0F;
            nz = -1.0F;
        } else {
            nx = finite(nx, 1.0F) / n;
            ny = finite(ny, 1.0F) / n;
            nz = finite(nz, 1.0F) / n;
        }

        size = Mth.clamp(Float.isFinite(size) ? size : 14.0F, 3.0F, 64.0F);
        rot = Float.isFinite(rot) ? Mth.wrapDegrees(rot) : 0.0F;
        this.text = text;
        this.frame = frame;
        this.color = color;
        this.x = x;
        this.y = y;
        this.z = z;
        this.nx = nx;
        this.ny = ny;
        this.nz = nz;
        this.size = size;
        this.rot = rot;
        this.mirrored = mirrored;
    }

    private static float finite(float v, float limit) {
        return Float.isFinite(v) ? Mth.clamp(v, -limit, limit) : 0.0F;
    }

    public static String clean(String text) {
        if (text == null) {
            return "";
        } else {
            StringBuilder out = new StringBuilder();
            String upper = text.toUpperCase(Locale.ROOT);

            for (int i = 0; i < upper.length() && out.length() < 4; i++) {
                char c = upper.charAt(i);
                int as = "АВЕЁКМНОРСТХ".indexOf(c);
                if (as >= 0) {
                    c = "ABEEKMHOPCTX".charAt(as);
                }

                if (GLYPHS.indexOf(c) >= 0 || COLOURED.indexOf(c) >= 0) {
                    out.append(c);
                }
            }

            return out.toString();
        }
    }

    private static String run(int first, int count) {
        StringBuilder out = new StringBuilder(count);

        for (int i = 0; i < count; i++) {
            out.append((char)(first + i));
        }

        return out.toString();
    }

    public static String nameKey(char c) {
        int i = PICTOGRAMS.indexOf(c);
        if (i >= 0) {
            return "marking.irondrone." + PICTOGRAM_IDS[i];
        } else {
            i = EMBLEMS.indexOf(c);
            if (i >= 0) {
                return "marking.irondrone." + EMBLEM_IDS[i];
            } else {
                i = FLAGS.indexOf(c);
                return i >= 0 ? "marking.irondrone." + FLAG_IDS[i] : null;
            }
        }
    }

    public boolean visible() {
        return !this.text.isEmpty() || this.frame != 0;
    }

    public Marking at(float x, float y, float z, float nx, float ny, float nz) {
        return new Marking(this.text, this.frame, this.color, x, y, z, nx, ny, nz, this.size, this.rot, this.mirrored);
    }

    public Marking withText(String text) {
        return new Marking(text, this.frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, this.rot, this.mirrored);
    }

    public Marking withFrame(int frame) {
        return new Marking(this.text, frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, this.rot, this.mirrored);
    }

    public Marking withColor(int color) {
        return new Marking(this.text, this.frame, color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, this.rot, this.mirrored);
    }

    public Marking withSize(float size) {
        return new Marking(this.text, this.frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, size, this.rot, this.mirrored);
    }

    public Marking withRot(float rot) {
        return new Marking(this.text, this.frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, rot, this.mirrored);
    }

    public Marking withMirrored(boolean mirrored) {
        return new Marking(this.text, this.frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, this.rot, mirrored);
    }

    public Marking twin() {
        return new Marking(this.text, this.frame, this.color, -this.x, this.y, this.z, -this.nx, this.ny, this.nz, this.size, -this.rot, false);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Text", this.text);
        if (this.frame != 0) {
            tag.putByte("Frame", (byte)this.frame);
        }

        tag.putInt("Color", this.color);
        tag.putFloat("X", this.x);
        tag.putFloat("Y", this.y);
        tag.putFloat("Z", this.z);
        tag.putFloat("NX", this.nx);
        tag.putFloat("NY", this.ny);
        tag.putFloat("NZ", this.nz);
        tag.putFloat("Size", this.size);
        if (this.rot != 0.0F) {
            tag.putFloat("Rot", this.rot);
        }

        if (this.mirrored) {
            tag.putBoolean("Mirrored", true);
        }

        return tag;
    }

    public static Marking load(CompoundTag tag) {
        return new Marking(
            tag.getString("Text"),
            tag.getByte("Frame"),
            tag.getInt("Color"),
            tag.getFloat("X"),
            tag.getFloat("Y"),
            tag.getFloat("Z"),
            tag.getFloat("NX"),
            tag.getFloat("NY"),
            tag.getFloat("NZ"),
            tag.contains("Size") ? tag.getFloat("Size") : 14.0F,
            tag.getFloat("Rot"),
            tag.getBoolean("Mirrored")
        );
    }
}
