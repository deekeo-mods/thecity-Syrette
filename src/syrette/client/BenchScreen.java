package syrette.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import syrette.ModItems;
import syrette.bench.BenchMenu;
import net.minecraft.client.gui.components.Button;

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

    private Button tabCraft, tabPotion, make;

    @Override
    protected void init() {
        super.init();
        // 0.9.2(D 12-13): 탭 두 개(조제 / 포션) + 포션 탭의 "만들기" 버튼
        tabCraft = addRenderableWidget(Button.builder(Component.translatable("gui.syrette.bench.tab_craft"), b -> setTab(BenchMenu.BTN_TAB_CRAFT))
                .bounds(leftPos + imageWidth - 92, topPos + 4, 42, 14).build());
        tabPotion = addRenderableWidget(Button.builder(Component.translatable("gui.syrette.bench.tab_potion"), b -> setTab(BenchMenu.BTN_TAB_POTION))
                .bounds(leftPos + imageWidth - 48, topPos + 4, 42, 14).build());
        make = addRenderableWidget(Button.builder(Component.translatable("gui.syrette.bench.make", 0), b -> {
            if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BenchMenu.BTN_MAKE_POTIONS);
        }).bounds(leftPos + imageWidth / 2 - 50, topPos + 56, 100, 18).build());
        refresh();
    }

    private void setTab(int t) {
        menu.tab = t;
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, t);
        refresh();
    }

    private int[] counts() { return minecraft != null && minecraft.player != null ? BenchMenu.potionCounts(minecraft.player.getInventory()) : new int[]{0, 0}; }

    private void refresh() {
        tabCraft.active = menu.tab != 0;
        tabPotion.active = menu.tab != 1;
        make.visible = menu.tab == 1;
        int[] c = counts();
        int n = Math.min(c[0], c[1]);
        make.active = n > 0;
        make.setMessage(Component.translatable("gui.syrette.bench.make", n));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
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
            if (!s.isActive()) continue;
            if (i == 4) bigSlot(g, x + s.x - 5, y + s.y - 5); else slot(g, x + s.x - 1, y + s.y - 1);
        }
        if (menu.tab == 1) { potionTab(g, x, y); return; }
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

    /** 포션 탭: 빈 주사기 수 + 바꿀 수 있는 포션 수, 아래에 "만들기 (N개)" 버튼 */
    private void potionTab(GuiGraphics g, int x, int y) {
        int[] c = counts();
        int ry = y + 30;
        g.renderItem(new ItemStack(ModItems.EMPTY_SYRINGE.get()), x + 30, ry);
        g.drawString(font, "× " + c[0], x + 49, ry + 4, 0xFF404040, false);
        ItemStack pot = new ItemStack(net.minecraft.world.item.Items.POTION);
        if (minecraft != null && minecraft.player != null)
            for (ItemStack s : minecraft.player.getInventory().items) if (BenchMenu.convertible(s)) { pot = s; break; }
        g.renderItem(pot, x + 98, ry);
        g.drawString(font, "× " + c[1], x + 117, ry + 4, 0xFF404040, false);
        g.drawCenteredString(font, Component.translatable("gui.syrette.bench.potion_hint"), x + imageWidth / 2, y + 20, 0xFF606060);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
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
