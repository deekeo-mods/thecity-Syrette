package syrette.client;

import net.minecraft.client.gui.GuiGraphics;

/** 0.9.2(D 12-13): 둥근 창·칸·버튼 그리기 (그림 파일 없이 fill로) */
public final class Ui {
    private Ui() {}

    /** 모서리 반지름 r인 둥근 사각형 */
    public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int d = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(x + d, y + i, x + w - d, y + i + 1, c);
            g.fill(x + d, y + h - 1 - i, x + w - d, y + h - i, c);
        }
        g.fill(x, y + r, x + w, y + h - r, c);
    }

    /** 바닐라 색 창: 검은 테두리 + 흰 위·왼쪽 + 짙은 아래·오른쪽 + 밝은 회색 판, 둥근 모서리 */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int r) {
        round(g, x, y, w, h, r, 0xFF000000);
        round(g, x + 1, y + 1, w - 2, h - 2, r - 1, 0xFF555555);
        round(g, x + 1, y + 1, w - 3, h - 3, r - 1, 0xFFFFFFFF);
        round(g, x + 3, y + 3, w - 6, h - 6, Math.max(1, r - 2), 0xFFC6C6C6);
    }

    /** 칸(아이템 자리) — size 18 = 보통, 26 = 결과 칸 */
    public static void slot(GuiGraphics g, int x, int y, int size) {
        round(g, x, y, size, size, 4, 0xFFFFFFFF);
        round(g, x, y, size - 1, size - 1, 4, 0xFF373737);
        round(g, x + 1, y + 1, size - 2, size - 2, 3, 0xFF8B8B8B);
    }

    /** 바닐라 네모 칸 18×18 (플레이어 인벤토리) */
    public static void squareSlot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        g.fill(x, y, x + 17, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 17, 0xFF373737);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }

    /** 둥근 버튼 판. 글씨는 부르는 쪽에서 */
    public static void button(GuiGraphics g, int x, int y, int w, int h, boolean active, boolean hover) {
        round(g, x, y, w, h, 5, 0xFF000000);
        round(g, x + 1, y + 1, w - 2, h - 2, 4, !active ? 0xFF6E6E6E : hover ? 0xFF6F93C8 : 0xFF7A7A7A);
        if (active) round(g, x + 2, y + 1, w - 4, 3, 1, hover ? 0xFF9DB8E0 : 0xFFA8A8A8);
    }
}
