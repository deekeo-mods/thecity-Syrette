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

    /** 주사 애니메이션 찾기(이름에 inject가 들어간 것) */
    private static IPlayable find() {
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
            if (syrette.client.FpAnim.available()) {
                a.setFirstPersonMode(FirstPersonMode.DISABLED); // 1인칭은 Syrette가 1인칭 전용 애니메이션으로 그림(0.7.0)
            } else {
                a.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
                a.setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, false));
            }
            while (layer.size() > 0) layer.removeModifier(0);
            layer.addModifierBefore(new SpeedModifier(length / (float) Math.max(1, useTicks)));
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
}
