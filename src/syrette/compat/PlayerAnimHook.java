package syrette.compat;

import dev.kosmx.playerAnim.api.IPlayable;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IActualAnimation;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.SpeedModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import syrette.Log;
import syrette.Syrette;

import java.util.Map;

/**
 * Player Animator(playeranimator, Better Combat이 쓰는 라이브러리)가 있을 때만 읽힘.
 * Blockbench로 만든 플레이어 애니메이션 파일이 있으면 주사할 때 그걸 틂(1인칭·3인칭 둘 다, 펜은 손에 들린 채 따라감).
 * 파일: assets/syrette/player_animations/*.json 안의 이름에 "inject"가 들어간 애니메이션. 없으면 Syrette 기본 1인칭 모션.
 * 길이는 주사 사용 시간에 맞춰 자동으로 빠르게/느리게 틂.
 */
public final class PlayerAnimHook {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(Syrette.ID, "inject");
    private static boolean playing;

    private PlayerAnimHook() {}

    public static void init() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1500, p -> new ModifierLayer<>());
    }

    /**
     * 0.6.9: 시간을 잘게 나눠 다시 읽은 주사 애니메이션. Player Animator는 키프레임 시간을 1/20초(틱) 단위 정수로 반올림해서,
     * Blockbench의 1/24초 키프레임이 고르지 않게 밀리고(짧게 줄여 틀 때 더 티 남) 툭툭 끊겨 보였음
     * → 파일을 직접 읽어 시간 ×{@value #FINE}로 늘린 뒤(1/100초 단위) 같은 속도 조절로 틂. 모양·움직임은 파일 그대로.
     */
    static final int FINE = 5;
    private static volatile IPlayable fine;

    public static void reload(net.minecraft.server.packs.resources.ResourceManager rm) {
        IPlayable found = null;
        try {
            for (Map.Entry<ResourceLocation, net.minecraft.server.packs.resources.Resource> e
                    : rm.listResources("player_animations", id -> id.getPath().endsWith(".json")).entrySet()) {
                if (!Syrette.ID.equals(e.getKey().getNamespace())) continue;
                String text;
                try (java.io.Reader r = e.getValue().openAsReader()) {
                    StringBuilder sb = new StringBuilder(); char[] buf = new char[4096]; int n;
                    while ((n = r.read(buf)) > 0) sb.append(buf, 0, n);
                    text = sb.toString();
                }
                Object root = syrette.JsonLite.parse(text);
                Map<String, Object> anims = syrette.JsonLite.obj(root, "animations");
                if (anims == null) continue;
                for (Map.Entry<String, Object> a : anims.entrySet()) {
                    if (!a.getKey().toLowerCase().contains("inject")) continue;
                    Object scaled = scaleAnim(a.getValue());
                    Map<String, Object> out = new java.util.LinkedHashMap<>();
                    if (root instanceof Map<?, ?> rm0 && rm0.get("format_version") != null) out.put("format_version", rm0.get("format_version"));
                    out.put("animations", Map.of(a.getKey(), scaled));
                    java.util.List<KeyframeAnimation> list = dev.kosmx.playerAnim.core.data.gson.AnimationSerializing
                            .deserializeAnimation(new java.io.StringReader(syrette.JsonLite.toJson(out)));
                    if (!list.isEmpty()) { found = list.get(0); break; }
                }
                if (found != null) { Log.info("주사 애니메이션(잘게 나눔) 읽음: " + e.getKey()); break; }
            }
        } catch (Throwable t) {
            Log.error("주사 애니메이션 잘게 나눠 읽기 실패 — 원래 방식으로 틂: " + t);
            found = null;
        }
        fine = found;
    }

    /** 애니메이션 하나의 시간(animation_length, 키프레임 시간)을 FINE배로 */
    @SuppressWarnings("unchecked")
    private static Object scaleAnim(Object anim) {
        Map<String, Object> a = new java.util.LinkedHashMap<>((Map<String, Object>) anim);
        if (a.get("animation_length") instanceof Number n) a.put("animation_length", n.doubleValue() * FINE);
        if (a.get("bones") instanceof Map<?, ?> bones) {
            Map<String, Object> nb = new java.util.LinkedHashMap<>();
            for (Map.Entry<?, ?> b : bones.entrySet()) {
                if (!(b.getValue() instanceof Map<?, ?> chans)) { nb.put(String.valueOf(b.getKey()), b.getValue()); continue; }
                Map<String, Object> nc = new java.util.LinkedHashMap<>();
                for (Map.Entry<?, ?> c : chans.entrySet()) {
                    if (c.getValue() instanceof Map<?, ?> keys) {
                        Map<String, Object> nk = new java.util.LinkedHashMap<>();
                        for (Map.Entry<?, ?> k : keys.entrySet()) {
                            String key = String.valueOf(k.getKey());
                            try { key = String.valueOf(Double.parseDouble(key) * FINE); } catch (NumberFormatException ex) { /* 시간이 아닌 칸은 그대로 */ }
                            nk.put(key, smooth(k.getValue()));
                        }
                        nc.put(String.valueOf(c.getKey()), nk);
                    } else nc.put(String.valueOf(c.getKey()), c.getValue());
                }
                nb.put(String.valueOf(b.getKey()), nc);
            }
            a.put("bones", nb);
        }
        return a;
    }

    /**
     * 0.6.11: Player Animator는 Blockbench가 내보낸 "시간": [x,y,z] 꼴 키프레임을 '멈춤(CONSTANT)'으로 읽어서
     * 다음 키까지 자세가 그대로 있다가 뚝 바뀜(= 끊김의 진짜 원인). 직선(linear)으로 이어지게 바꿔 줌.
     * Blockbench에서 Catmull-Rom 등을 고른 키({"post":..., "lerp_mode":...})는 그 값 그대로.
     */
    @SuppressWarnings("unchecked")
    private static Object smooth(Object kv) {
        if (kv instanceof java.util.List<?> l) {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("vector", l); m.put("easing", "linear");
            return m;
        }
        if (kv instanceof Map<?, ?> km && !km.containsKey("lerp_mode") && !km.containsKey("easing")) {
            Map<String, Object> m = new java.util.LinkedHashMap<>((Map<String, Object>) km);
            m.put("lerp_mode", "linear");
            return m;
        }
        return kv;
    }

    /** 주사 애니메이션 찾기(이름에 inject가 들어간 것) */
    private static IPlayable find() {
        if (fine != null) return fine;
        Map<String, IPlayable> m = PlayerAnimationRegistry.getModAnimations(Syrette.ID);
        if (m == null) return null;
        for (Map.Entry<String, IPlayable> e : m.entrySet()) if (e.getKey().toLowerCase().contains("inject")) return e.getValue();
        return null;
    }

    /** Blockbench 주사 애니메이션 파일이 있나 */
    public static boolean available() {
        try { return find() != null; } catch (Throwable t) { return false; }
    }

    public static boolean playing() { return playing; }

    /** 지금 이 플레이어에게 우리 애니메이션이 실제로 돌고 있나(/syrette_anim bb 처럼 혼자 끝나는 것 포함) */
    @SuppressWarnings("unchecked")
    public static boolean active(AbstractClientPlayer p) {
        try {
            ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(p).get(LAYER);
            return layer != null && layer.isActive();
        } catch (Throwable t) { return false; }
    }

    /** 주사 시작: 애니메이션을 useTicks 동안 다 틀도록 속도 맞춤. 틀었으면 true */
    @SuppressWarnings("unchecked")
    public static boolean start(AbstractClientPlayer p, int useTicks) {
        try {
            IPlayable anim = find();
            if (anim == null) return false;
            ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(p).get(LAYER);
            if (layer == null) return false;
            int length = anim instanceof KeyframeAnimation ka ? Math.max(1, ka.endTick) : useTicks;
            IActualAnimation<?> a = anim.playAnimation();
            a.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            a.setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, false));
            while (layer.size() > 0) layer.removeModifier(0);
            layer.addModifierBefore(new ClockModifier(length, useTicks));
            layer.setAnimation(a);
            playing = true;
            Log.debug("Blockbench 주사 애니메이션 시작: 길이 " + length + "틱 → " + useTicks + "틱");
            return true;
        } catch (Throwable t) {
            Log.error("Blockbench 주사 애니메이션 틀기 실패: " + t);
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    public static void stop(AbstractClientPlayer p) {
        if (!playing) return;
        playing = false;
        try {
            ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(p).get(LAYER);
            if (layer != null) layer.setAnimation(null);
        } catch (Throwable ignored) {}
    }

    /**
     * 0.6.10: 시계로 진행하는 속도 조절. 기본 SpeedModifier는 '지난번 프레임 이후 흐른 틱'을 그리기 호출에서 받아 진행하는데,
     * 그리기 호출이 한 프레임에 여러 번·다른 값으로 오면(1인칭 몸 그리기, 그림자, 인벤토리 미리보기 등) 시간이 튀어 버벅였음.
     * 여기서는 시작한 실제 시각부터 흐른 시간으로 애니메이션 위치를 정함 → 몇 번 불려도 같은 프레임엔 같은 자세.
     */
    static final class ClockModifier extends dev.kosmx.playerAnim.api.layered.modifier.AbstractModifier {
        private final long start = System.nanoTime();
        private final double ticksPerSecond; // 애니메이션 틱(잘게 나눈 것) / 실제 초
        private final int length;            // 끝에서 멈춤(끝난 뒤 기본 자세로 되돌아가는 구간은 안 틂)
        private int done;
        private float frac;

        ClockModifier(int animLength, int useTicks) {
            this.ticksPerSecond = animLength / Math.max(0.05, useTicks / 20.0);
            this.length = animLength;
        }

        private void advance() {
            double t = Math.min((System.nanoTime() - start) / 1e9 * ticksPerSecond, length - 0.001);
            int target = (int) t;
            while (done < target && anim != null && anim.isActive()) { super.tick(); done++; }
            frac = (float) (t - target);
        }

        @Override public void tick() { advance(); }
        @Override public void setupAnim(float tickDelta) { advance(); super.setupAnim(frac); }
        @Override public dev.kosmx.playerAnim.core.util.Vec3f get3DTransform(String model, dev.kosmx.playerAnim.api.TransformType type,
                                                                               float tickDelta, dev.kosmx.playerAnim.core.util.Vec3f v) {
            return super.get3DTransform(model, type, frac, v);
        }
    }
}
