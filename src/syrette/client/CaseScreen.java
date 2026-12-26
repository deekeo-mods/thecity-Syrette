package syrette.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import syrette.CaseMenu;

/**
 * 케이스 창 그림. 0.9.1(D 12-05): 케이스 칸을 원 둘레에(0~3번 = 12·3·6·9시, 나머지는 그 사이 — CaseRing) — H 휠과 같은 자리.
 * 바탕·칸 테두리는 바닐라 창 색으로 직접 칠함(그림 파일 없음), 가운데에 케이스 그림.
 */
public class CaseScreen extends AbstractContainerScreen<CaseMenu> {
    public CaseScreen(CaseMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = CaseMenu.WIDTH;
        this.imageHeight = CaseMenu.HEIGHT;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
        // 바닐라 창 모양: 밝은 회색 판 + 둥근 듯한 테두리(흰 위·왼쪽, 짙은 아래·오른쪽, 검은 바깥 선)
        int w = imageWidth, h = imageHeight;
        Ui.panel(g, x, y, w, h, 8); // 0.9.2(D 12-13): 둥근 창
        // 칸 테두리(케이스 칸 + 플레이어 인벤토리)
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.slots.get(i);
            if (i < menu.size) Ui.slot(g, x + s.x - 1, y + s.y - 1, 18); else Ui.squareSlot(g, x + s.x - 1, y + s.y - 1); // 인벤토리 칸은 네모
        }
        // 가운데 케이스 그림
        net.minecraft.world.item.ItemStack c = this.minecraft != null && this.minecraft.player != null
                ? this.minecraft.player.getItemInHand(menu.hand()) : net.minecraft.world.item.ItemStack.EMPTY;
        if (!c.isEmpty()) g.renderItem(c, x + CaseMenu.RING_CX - 8, y + CaseMenu.RING_CY - 8);
    }

    /** 바닐라 칸 모양 18×18 */
    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        g.fill(x, y, x + 17, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 17, 0xFF373737);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
