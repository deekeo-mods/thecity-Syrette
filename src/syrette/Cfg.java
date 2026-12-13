package syrette;

import net.neoforged.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * 설정 파일 config/syrette.properties. 없는 키는 기본값으로 채워 다시 씀.
 * (NeoForge TOML 대신 단순 properties — 주석은 파일 맨 위 설명 한 줄만)
 */
public final class Cfg {
    private static final Map<String, String> DEF = new LinkedHashMap<>();
    static {
        DEF.put("debug", "false");
        DEF.put("unlock_tag_prefix", "");
        DEF.put("bleed_keywords", "bleed");
        DEF.put("poison_keywords", "poison,venom,toxic,rot,decay");
        DEF.put("infection_keywords", "infect,zombif,virus,plague");
        DEF.put("drop_empty_syringe", "true");
        DEF.put("drop_empty_syringe_seconds", "1.5");
        DEF.put("refill_seconds", "2");
        DEF.put("focus_recoil_reduction", "0.25");
        DEF.put("advanced_stimulant_reload_bonus", "0.25");
        DEF.put("endurance_thirst", "true");
        DEF.put("evasion_chance", "0.15"); // 0.9.2(D 12-13): 4%는 체감이 안 됨 → 15% (5단계에서 다시)
        // D 12-06: 정식 주사기로 통합한 것과 겹치는 포션은 포션 주사기로 못 만듦
        DEF.put("potion_injector_allowed_mods", "minecraft"); // D 12-06: 포션 주사기는 바닐라 포션만
        DEF.put("potion_injector_blocked_effects", "minecraft:haste,minecraft:resistance,minecraft:absorption,minecraft:dolphins_grace,minecraft:conduit_power,minecraft:luck");
    }
    private static final Map<String, String> V = new HashMap<>(DEF);

    private Cfg() {}

    public static void load() {
        Path f = FMLPaths.CONFIGDIR.get().resolve("syrette.properties");
        Properties p = new Properties();
        boolean missing = false;
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) { p.load(r); }
            catch (Exception e) { Log.error("설정 읽기 실패: " + e); }
        }
        for (Map.Entry<String, String> e : DEF.entrySet()) {
            String v = p.getProperty(e.getKey());
            if (v == null) { missing = true; v = e.getValue(); }
            V.put(e.getKey(), v.trim());
        }
        if (missing) {
            Properties out = new Properties() {
                @Override public synchronized Set<Map.Entry<Object, Object>> entrySet() {
                    Set<Map.Entry<Object, Object>> s = new LinkedHashSet<>();
                    for (String k : DEF.keySet()) s.add(Map.entry(k, V.get(k)));
                    return s;
                }
            };
            for (String k : DEF.keySet()) out.setProperty(k, V.get(k));
            try (Writer w = Files.newBufferedWriter(f, StandardCharsets.UTF_8)) {
                out.store(w, "Syrette settings. unlock_tag_prefix: empty = everything craftable; e.g. perk_pharma_ = needs player tag perk_pharma_<rank>");
            } catch (Exception e) { Log.error("설정 쓰기 실패: " + e); }
        }
        Log.info("설정: " + V);
    }

    public static String str(String k) { return V.getOrDefault(k, DEF.get(k)); }
    public static boolean bool(String k) { return Boolean.parseBoolean(str(k)); }
    public static double num(String k) {
        try { return Double.parseDouble(str(k)); } catch (NumberFormatException e) { return Double.parseDouble(DEF.get(k)); }
    }
    private static List<String> list(String k) {
        List<String> l = new ArrayList<>();
        for (String s : str(k).split(",")) if (!s.isBlank()) l.add(s.trim().toLowerCase(Locale.ROOT));
        return l;
    }
    public static List<String> bleedKeywords() { return list("bleed_keywords"); }
    public static List<String> poisonKeywords() { return list("poison_keywords"); }
    public static List<String> potionAllowedMods() { return list("potion_injector_allowed_mods"); }
    public static List<String> potionBlockedEffects() { return list("potion_injector_blocked_effects"); }
    public static List<String> infectionKeywords() { return list("infection_keywords"); }
}
