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
 * /syrette rank — 제작 해금 랭크·접두사
 */
public final class Commands {
    private Commands() {}

    static void init() { NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, e -> register(e.getDispatcher())); }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(literal("syrette")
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
