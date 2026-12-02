package syrette.client;

import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import syrette.Inject;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * 모션 만들기용 미리보기(내 화면에서만, 서버에 아무것도 안 보냄). 주사기를 손에 든 채로:
 *  /syrette_anim play [속도]  — 주사 모션을 계속 반복(속도 0.25 = 4배 느리게). 효과는 안 들어감
 *  /syrette_anim at <t>       — t(0~1) 순간에서 멈춰 보기
 *  /syrette_anim stop         — 끄기
 * 화면 아래에 지금 t 값이 나옴. 파일을 고친 뒤 F3+T 하면 미리보기에도 바로 반영.
 */
public final class AnimPreview {
    static int mode; // 0 꺼짐, 1 반복, 2 멈춤
    static float speed = 1f, at = 0f;
    static long start;

    private AnimPreview() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, e -> e.getDispatcher().register(literal("syrette_anim")
                .then(literal("play").executes(c -> play(1f))
                        .then(argument("speed", FloatArgumentType.floatArg(0.05f, 4f)).executes(c -> play(FloatArgumentType.getFloat(c, "speed")))))
                .then(literal("at").then(argument("t", FloatArgumentType.floatArg(0f, 1f)).executes(c -> {
                    mode = 2; at = FloatArgumentType.getFloat(c, "t");
                    say("미리보기: t = " + at + " 에서 멈춤 (주사기를 손에 드세요)");
                    return 1;
                })))
                .then(literal("stop").executes(c -> { mode = 0; say("미리보기 끔"); return 1; }))));
    }

    private static int play(float s) {
        mode = 1; speed = s; start = System.currentTimeMillis();
        say("미리보기: 반복 재생, 속도 ×" + s + " (주사기를 손에 드세요)");
        return 1;
    }

    private static void say(String s) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal(s), false);
    }

    /** 미리보기 중이면 지금 t(0~1), 아니면 -1. stack = 주로 쓰는 손에 든 것 */
    static float progress(ItemStack stack) {
        if (mode == 0 || !Inject.isInjector(stack)) return -1f;
        if (mode == 2) return at;
        float durMs = Inject.baseUseTicks(stack) * 50f / speed;
        float cycle = durMs * 1.4f; // 끝난 뒤 잠깐 멈췄다가 다시
        float tt = ((System.currentTimeMillis() - start) % (long) cycle) / durMs;
        return Math.min(1f, tt);
    }
}
