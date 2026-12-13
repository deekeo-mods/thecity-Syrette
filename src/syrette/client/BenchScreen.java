package syrette.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import syrette.ModItems;
import syrette.bench.Bench;
import syrette.bench.BenchMenu;

import java.util.List;

/**
 * 0.9.2 조제대 창. 그림 파일 없이 바닐라 창 색으로 칠함(CaseScreen과 같은 방식).
 * 위쪽 책갈피 탭 두 개(D 12-13 그림): [조제] = 바탕 + 재료 3 → 결과 / [주사기] = 포션 종류마다 한 줄
 * (빈 주사기 + 포션 → 포션 주사기 [제작]), 마우스 휠·막대로 스크롤. 제작 = 1개, 시프트 + 제작 = 될 만큼 전부.
 */
public class BenchScreen extends AbstractContainerScreen<BenchMenu> {
    private static final int TAB_W = 62, TAB_H = 22, ROW_H = 20, LIST_X = 7, LIST_Y = 17, LIST_W = 162, ROWS = 3;
    private static final int BTN_W = 34, BTN_H = 16;
    private List<Holder<Potion>> potions = List.of();
    private int scroll;
    private boolean dragBar;

    public BenchScreen(BenchMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = BenchMenu.W;
        imageHeight = BenchMenu.H;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        potions = BenchMenu.potionList();
        scroll = Math.min(scroll, maxScroll());
    }

    private int maxScroll() { return Math.max(0, potions.size() - ROWS); }

    private void setTab(int t) {
        if (menu.tab == t) return;
        menu.tab = t;
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, t);
        if (minecraft != null) minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    // ---------------- 그리기
    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        // 뒤에 있는 탭(안 고른 것)을 먼저, 창, 고른 탭을 창 위에
        for (int t = 0; t < 2; t++) if (t != menu.tab) tab(g, t, false, mx, my);
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        g.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, 0xFF555555);
        tab(g, menu.tab, true, mx, my);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.slots.get(i);
            if (!s.isActive()) continue;
            if (i == 4) bigSlot(g, x + s.x - 5, y + s.y - 5); else slot(g, x + s.x - 1, y + s.y - 1);
        }
        if (menu.tab == 1) { potionList(g, mx, my); return; }
        int cy = y + BenchMenu.ROW_Y + 8;
        int px = x + BenchMenu.BASE_X + 23;
        plus(g, px, cy);
        int ax = x + BenchMenu.REAGENT_X + 3 * 18 + 3, ex = x + BenchMenu.RESULT_X - 9;
        arrow(g, ax, ex, cy);
        if (!menu.getSlot(0).hasItem()) {
            int sx = x + BenchMenu.BASE_X, sy = y + BenchMenu.ROW_Y;
            g.renderItem(new ItemStack(ModItems.EMPTY_SYRINGE.get()), sx, sy);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
            g.pose().popPose();
        }
    }

    private int tabX(int t) { return leftPos + 4 + t * (TAB_W + 2); }

    /** 책갈피 탭: 고른 탭은 창과 이어져 보이게 아래 테두리를 지움 */
    private void tab(GuiGraphics g, int t, boolean sel, int mx, int my) {
        int x = tabX(t), y = topPos - TAB_H + (sel ? 0 : 3), w = TAB_W, h = TAB_H + (sel ? 3 : 0);
        int fillc = sel ? 0xFFC6C6C6 : (in(mx, my, x, y, w, TAB_H - 3) ? 0xFFB4B4B4 : 0xFFA0A0A0);
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        g.fill(x, y + 1, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h, fillc);
        g.fill(x + 1, y + 1, x + w - 2, y + 3, sel ? 0xFFFFFFFF : 0xFFC0C0C0);
        g.fill(x + 1, y + 1, x + 3, y + h, sel ? 0xFFFFFFFF : 0xFFC0C0C0);
        if (sel) g.fill(x + 3, y + h - 2, x + w - 3, y + h + 1, 0xFFC6C6C6);
        ItemStack icon = t == 0 ? new ItemStack(Bench.BENCH_ITEM.get()) : new ItemStack(ModItems.POTION_INJECTOR.get());
        if (t == 1) icon.set(DataComponents.POTION_CONTENTS, new PotionContents(net.minecraft.world.item.alchemy.Potions.SWIFTNESS));
        g.renderItem(icon, x + 4, y + 3);
        Component label = Component.translatable(t == 0 ? "gui.syrette.bench.tab_craft" : "gui.syrette.bench.tab_potion");
        g.drawString(font, label, x + 22, y + 7, 0xFF404040, false);
    }

    private void potionList(GuiGraphics g, int mx, int my) {
        int x = leftPos + LIST_X, y = topPos + LIST_Y;
        Inventory inv = minecraft.player.getInventory();
        int syr = BenchMenu.count(inv, s -> s.is(ModItems.EMPTY_SYRINGE.get()));
        g.fill(x - 1, y - 1, x + LIST_W + 1, y + ROWS * ROW_H + 1, 0xFF373737);
        g.fill(x, y, x + LIST_W, y + ROWS * ROW_H, 0xFF8B8B8B);
        g.enableScissor(x, y, x + LIST_W, y + ROWS * ROW_H);
        for (int r = 0; r < ROWS && r + scroll < potions.size(); r++) {
            Holder<Potion> h = potions.get(r + scroll);
            int ry = y + r * ROW_H;
            g.fill(x, ry, x + LIST_W - 6, ry + ROW_H - 1, (r + scroll) % 2 == 0 ? 0xFF9A9A9A : 0xFF929292);
            int have = BenchMenu.count(inv, s -> BenchMenu.isPotion(s, h));
            ItemStack syrSt = new ItemStack(ModItems.EMPTY_SYRINGE.get());
            ItemStack pot = PotionContents.createItemStack(Items.POTION, h);
            ItemStack out = new ItemStack(ModItems.POTION_INJECTOR.get());
            out.set(DataComponents.POTION_CONTENTS, new PotionContents(h));
            int iy = ry + 2;
            g.renderItem(syrSt, x + 4, iy);
            g.renderItemDecorations(font, syrSt, x + 4, iy, String.valueOf(syr));
            plus(g, x + 29, iy + 8);
            g.renderItem(pot, x + 36, iy);
            g.renderItemDecorations(font, pot, x + 36, iy, String.valueOf(have));
            arrow(g, x + 57, x + 80, iy + 8);
            g.renderItem(out, x + 84, iy);
            boolean ok = syr > 0 && have > 0;
            int bx = x + LIST_W - 6 - BTN_W - 4, by = ry + 2;
            boolean hover = ok && in(mx, my, bx, by, BTN_W, BTN_H);
            g.fill(bx, by, bx + BTN_W, by + BTN_H, 0xFF000000);
            g.fill(bx + 1, by + 1, bx + BTN_W - 1, by + BTN_H - 1, !ok ? 0xFF6E6E6E : hover ? 0xFF7FA0D0 : 0xFF707070);
            g.fill(bx + 1, by + 1, bx + BTN_W - 1, by + 2, ok ? 0xFFAAAAAA : 0xFF7E7E7E);
            g.drawCenteredString(font, Component.translatable("gui.syrette.bench.make_one"), bx + BTN_W / 2, by + 4, ok ? 0xFFFFFFFF : 0xFFA0A0A0);
        }
        g.disableScissor();
        // 스크롤 막대
        int bx = x + LIST_W - 5, bh = ROWS * ROW_H;
        g.fill(bx, y, bx + 5, y + bh, 0xFF555555);
        int knobH = Math.max(8, bh * ROWS / Math.max(ROWS, potions.size()));
        int knobY = maxScroll() == 0 ? 0 : (bh - knobH) * scroll / maxScroll();
        g.fill(bx, y + knobY, bx + 5, y + knobY + knobH, 0xFFE0E0E0);
        g.fill(bx + 4, y + knobY, bx + 5, y + knobY + knobH, 0xFF9A9A9A);
    }

    private static void plus(GuiGraphics g, int cx, int cy) {
        g.fill(cx - 3, cy - 1, cx + 4, cy + 1, 0xFF555555);
        g.fill(cx - 1, cy - 3, cx + 1, cy + 4, 0xFF555555);
    }

    private static void arrow(GuiGraphics g, int ax, int ex, int cy) {
        g.fill(ax, cy - 1, ex - 4, cy + 2, 0xFF555555);
        for (int k = 0; k < 5; k++) g.fill(ex - 5 + k, cy - 4 + k, ex - 4 + k, cy + 5 - k, 0xFF555555);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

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
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        if (menu.tab == 0) g.drawString(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        if (menu.tab == 1) listTooltip(g, mx, my);
        for (int t = 0; t < 2; t++)
            if (in(mx, my, tabX(t), topPos - TAB_H, TAB_W, TAB_H))
                g.renderTooltip(font, Component.translatable(t == 0 ? "gui.syrette.bench.tab_craft_tip" : "gui.syrette.bench.tab_potion_tip"), mx, my);
    }

    /** 주사기 탭: 아이콘에 마우스를 올리면 그 아이템 설명, 제작 버튼에는 쓰는 법 */
    private void listTooltip(GuiGraphics g, int mx, int my) {
        int x = leftPos + LIST_X, y = topPos + LIST_Y;
        if (!in(mx, my, x, y, LIST_W, ROWS * ROW_H)) return;
        int r = (my - y) / ROW_H;
        if (r + scroll >= potions.size()) return;
        Holder<Potion> h = potions.get(r + scroll);
        int iy = y + r * ROW_H + 2;
        ItemStack show = ItemStack.EMPTY;
        if (in(mx, my, x + 4, iy, 16, 16)) show = new ItemStack(ModItems.EMPTY_SYRINGE.get());
        else if (in(mx, my, x + 36, iy, 16, 16)) show = PotionContents.createItemStack(Items.POTION, h);
        else if (in(mx, my, x + 84, iy, 16, 16)) {
            show = new ItemStack(ModItems.POTION_INJECTOR.get());
            show.set(DataComponents.POTION_CONTENTS, new PotionContents(h));
        }
        if (!show.isEmpty()) g.renderTooltip(font, show, mx, my);
        else if (in(mx, my, x + LIST_W - 6 - BTN_W - 4, iy, BTN_W, BTN_H))
            g.renderTooltip(font, Component.translatable("gui.syrette.bench.make_tip"), mx, my);
    }

    // ---------------- 마우스
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int t = 0; t < 2; t++)
            if (in(mx, my, tabX(t), topPos - TAB_H, TAB_W, TAB_H)) { setTab(t); return true; }
        if (menu.tab == 1 && button == 0) {
            int x = leftPos + LIST_X, y = topPos + LIST_Y;
            if (in(mx, my, x + LIST_W - 5, y, 5, ROWS * ROW_H)) { dragBar = true; dragTo(my); return true; }
            if (in(mx, my, x, y, LIST_W - 6, ROWS * ROW_H)) {
                int r = (int) (my - y) / ROW_H;
                int bx = x + LIST_W - 6 - BTN_W - 4, by = y + r * ROW_H + 2;
                if (r + scroll < potions.size() && in(mx, my, bx, by, BTN_W, BTN_H)) {
                    int id = BuiltInRegistries.POTION.getId(potions.get(r + scroll).value());
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BenchMenu.BTN_MAKE + id * 2 + (Screen.hasShiftDown() ? 1 : 0));
                    minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void dragTo(double my) {
        int y = topPos + LIST_Y, bh = ROWS * ROW_H;
        scroll = (int) Math.round(Math.max(0, Math.min(1, (my - y) / bh)) * maxScroll());
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragBar) { dragTo(my); return true; }
        return super.mouseDragged(mx, my, b, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) {
        dragBar = false;
        return super.mouseReleased(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (menu.tab == 1 && in(mx, my, leftPos + LIST_X, topPos + LIST_Y, LIST_W, ROWS * ROW_H)) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(sy)));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        if (my >= top - TAB_H && my < top && mx >= left && mx < left + 2 * TAB_W + 6) return false;
        return super.hasClickedOutside(mx, my, left, top, button);
    }
}
