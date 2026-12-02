package syrette.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import syrette.CaseMenu;

/**
 * 케이스 창 그림. 바닐라 발사기 창 배경(3×3 칸)을 그대로 쓰고, 6칸 케이스는 맨 아래 줄을 바탕색으로 덮음.
 * (바닐라 그림은 jar에 넣지 않고 게임에 있는 것을 불러 씀)
 */
public class CaseScreen extends AbstractContainerScreen<CaseMenu> {
    private static final ResourceLocation BG = ResourceLocation.withDefaultNamespace("textures/gui/container/dispenser.png");

    public CaseScreen(CaseMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
        g.blit(BG, x, y, 0, 0, imageWidth, imageHeight);
        if (menu.size <= 6) g.fill(x + 61, y + 52, x + 61 + 54, y + 52 + 18, 0xFFC6C6C6);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
