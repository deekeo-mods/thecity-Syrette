package syrette.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import syrette.ModItems;
import syrette.bench.BenchMenu;

/**
 * 0.9.2 조제대 창: [바탕] + [재료][재료][재료] → [결과]. 그림 파일 없이 바닐라 창 색으로 칠함(CaseScreen과 같은 방식).
 * 바탕 칸이 비어 있으면 흐린 빈 주사기를 그려서 "여기에 주사기"를 알려 줌.
 */
public class BenchScreen extends AbstractContainerScreen<BenchMenu> {
    public BenchScreen(BenchMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = BenchMenu.W;
        imageHeight = BenchMenu.H;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        g.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, 0xFF555555);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.slots.get(i);
            if (i == 4) bigSlot(g, x + s.x - 5, y + s.y - 5); else slot(g, x + s.x - 1, y + s.y - 1);
        }
        int cy = y + BenchMenu.ROW_Y + 8;
        // + (바탕과 재료 사이)
        int px = x + BenchMenu.BASE_X + 23;
        g.fill(px - 3, cy - 1, px + 4, cy + 1, 0xFF555555);
        g.fill(px - 1, cy - 3, px + 1, cy + 4, 0xFF555555);
        // → (재료와 결과 사이)
        int ax = x + BenchMenu.REAGENT_X + 3 * 18 + 3, ex = x + BenchMenu.RESULT_X - 9;
        g.fill(ax, cy - 1, ex - 4, cy + 2, 0xFF555555);
        for (int k = 0; k < 5; k++) g.fill(ex - 5 + k, cy - 4 + k, ex - 4 + k, cy + 5 - k, 0xFF555555);
        // 바탕 칸 안내(흐린 빈 주사기)
        if (!menu.getSlot(0).hasItem()) {
            int sx = x + BenchMenu.BASE_X, sy = y + BenchMenu.ROW_Y;
            g.renderItem(new ItemStack(ModItems.EMPTY_SYRINGE.get()), sx, sy);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
            g.pose().popPose();
        }
    }

    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        g.fill(x, y, x + 17, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 17, 0xFF373737);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }

    private static void bigSlot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 26, y + 26, 0xFF8B8B8B);
        g.fill(x, y, x + 25, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 25, 0xFF373737);
        g.fill(x + 1, y + 25, x + 26, y + 26, 0xFFFFFFFF);
        g.fill(x + 25, y + 1, x + 26, y + 26, 0xFFFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
