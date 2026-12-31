package me.armorhud;

import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

/** Свои плащи. Видны только тебе. */
public class Capes {
    public static final String[] NAMES = {"Выкл", "Око", "Руны", "Портал", "Затмение", "Глаз дракона", "Ночной лес", "Кровавая луна", "Призрак", "Бездна", "Печать"};
    private static final String[] KEYS = {"eye", "runes", "portal", "eclipse", "dragon", "forest", "bloodmoon", "wraith", "abyss", "sigil"};
    public static int cape = 0;

    private static final AssetInfo.TextureAssetInfo[] CACHE = new AssetInfo.TextureAssetInfo[KEYS.length];

    public static AssetInfo.TextureAssetInfo texture() {
        int i = cape - 1;
        if (CACHE[i] == null) {
            CACHE[i] = new AssetInfo.TextureAssetInfo(Identifier.of("armorhud", "cape/" + KEYS[i]));
        }
        return CACHE[i];
    }
}
