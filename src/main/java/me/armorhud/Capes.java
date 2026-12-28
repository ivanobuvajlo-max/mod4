package me.armorhud;

import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

/** Свои плащи. Видны только тебе. */
public class Capes {
    public static final String[] NAMES = {"Выкл", "Око", "Руны", "Портал", "Затмение", "Глаз дракона", "Ночной лес", "Кровавая луна", "Призрак", "Бездна", "Печать"};
    private static final String[] KEYS = {"eye", "runes", "portal", "eclipse", "dragon", "forest", "bloodmoon", "wraith", "abyss", "sigil"};
    public static int cape = 0;

    public static AssetInfo.TextureAssetInfo texture() {
        return new AssetInfo.TextureAssetInfo(Identifier.of("armorhud", "cape/" + KEYS[cape - 1]));
    }
}
