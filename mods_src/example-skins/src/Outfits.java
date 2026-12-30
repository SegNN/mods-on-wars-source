package example.skins;

public final class Outfits {
    private Outfits() {}
    public static String select(String uniform, boolean female) {
        if (uniform == null || uniform.isEmpty()) return female ? "chvk_w" : "chvk_1";
        if (uniform.startsWith("love_")) return female ? "love_1" : "love_2";
        if (uniform.startsWith("adm_")) return female ? "adm_w" : "adm_m";
        for (String prefix : new String[]{"pendos_", "igil_", "chvk_"}) {
            if (!uniform.startsWith(prefix)) continue;
            String woman = prefix + (prefix.equals("chvk_") ? "w" : "5");
            return female ? woman : uniform.equals(woman) ? prefix+"1" : uniform;
        }
        return uniform;
    }
}
