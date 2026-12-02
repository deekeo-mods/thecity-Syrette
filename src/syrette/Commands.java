package syrette;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Map;

import static net.minecraft.commands.Commands.literal;

/**
 * /syrette tolerance — 내 내성 수치(계열별, 한도, 효과 배율)
 * /syrette tolerance reset — 내 내성 0으로(관리자)
 * /syrette rank — 제작 해금 랭크·접두사
 */
public final class Commands {
    private Commands() {}

    static void init() { NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, e -> register(e.getDispatcher())); }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(literal("syrette")
                .then(literal("tolerance")
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            Map<String, Float> m = Tolerance.of(p);
                            double cap = Tolerance.cap(p);
                            StringBuilder b = new StringBuilder("내성(한도 " + fmt(cap) + ", 1초에 -" + fmt(Cfg.num("tolerance_decay_per_second") * p.getAttributeValue(ModAttributes.TOLERANCE_DECAY)) + "): ");
                            if (m.isEmpty()) b.append("없음");
                            m.forEach((k, v) -> b.append(k).append(' ').append(fmt(v)).append(" (효과 ×").append(String.format("%.2f", Tolerance.multiplier(p, k))).append(")  "));
                            c.getSource().sendSuccess(() -> Component.literal(b.toString()), false);
                            return 1;
                        })
                        .then(literal("reset").requires(s -> s.hasPermission(2)).executes(c -> {
                            Tolerance.reset(c.getSource().getPlayerOrException());
                            c.getSource().sendSuccess(() -> Component.literal("내성 초기화"), false);
                            return 1;
                        })))
                .then(literal("rank").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String pre = Cfg.str("unlock_tag_prefix");
                    int r = Unlock.rankOf(p);
                    c.getSource().sendSuccess(() -> Component.literal(pre.isEmpty() ? "해금 표 꺼짐(전부 제작 가능)" : "접두사 " + pre + " / 랭크 " + (r >= 99 ? "전부(크리에이티브)" : r)), false);
                    return 1;
                })));
    }

    private static String fmt(double v) { return String.format("%.1f", v); }
}
