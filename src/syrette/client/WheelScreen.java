package syrette.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import syrette.CaseInjection;

import java.util.List;

/**
 * 케이스 휠(원형). 휠 키를 꾹 누르면 열리고, 마우스를 움직인 방향의 칸을 고름 → 키를 떼거나 클릭하면 그 주사를 놓기 시작.
 * 가운데에서 떼면 그냥 닫힘(주사 중이었으면 취소). 게임은 멈추지 않음.
 * (모양·고르는 방식은 thecity_compat 0.5.1 탄 고르기 휠과 같은 코드, 같은 저자)
 */
public class WheelScreen extends Screen {
    private static final float INNER = 34f, OUTER = 92f, DEAD = 18f;
    private final List<ItemStack> contents;
    private final List<Integer> slots;
    private final boolean busy;
    private int hover = -1;

    WheelScreen(List<ItemStack> contents, List<Integer> slots, boolean busy) {
        super(Component.translatable("screen.syrette.wheel"));
        this.contents = contents;
        this.slots = slots;
        this.busy = busy;
    }

    /** 0.9.1(D 12-05): 칸 수 = 케이스 칸 수로 고정(6 또는 9), 방향 = 케이스 창의 칸 자리와 같음. 빈 칸은 '빈 칸'으로 보임 */
    private int n() { return contents.size(); }
    private boolean empty(int i) { return contents.get(i).isEmpty(); }
    private double angleOf(int i) { return -Math.PI / 2 + i * 2 * Math.PI / n(); }

    private int pick(double mx, double my) {
        if (n() == 0) return -1;
        double dx = mx - this.width / 2.0, dy = my - this.height / 2.0;
        if (dx * dx + dy * dy < DEAD * DEAD) return -1;
        double a = Math.atan2(dy, dx) + Math.PI / 2 + Math.PI / n();
        a = ((a % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
        return (int) (a / (2 * Math.PI / n())) % n();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, this.width, this.height, 0x40000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        float cx = this.width / 2f, cy = this.height / 2f;
        hover = pick(mx, my);
        int n = n();
        if (n > 0) {
            double step = 2 * Math.PI / n;
            Matrix4f m = g.pose().last().pose();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            for (int i = 0; i < n; i++) {
                double a0 = angleOf(i) - step / 2 + 0.015, a1 = angleOf(i) + step / 2 - 0.015;
                boolean hv = i == hover && !empty(i);
                sector(m, cx, cy, INNER, hv ? OUTER + 6 : OUTER, a0, a1, hv ? 0xB0E8E8E8 : empty(i) ? 0x60181C22 : 0xA0181C22);
            }
            RenderSystem.disableBlend();
            for (int i = 0; i < n; i++) {
                double a = angleOf(i);
                float r = (INNER + OUTER) / 2f + (i == hover && !empty(i) ? 3 : 0);
                int ix = (int) (cx + Math.cos(a) * r) - 8, iy = (int) (cy + Math.sin(a) * r) - 12;
                if (empty(i)) {
                    g.drawCenteredString(this.font, Component.translatable("screen.syrette.wheel.empty"), ix + 8, iy + 8, 0x90FFFFFF);
                    continue;
                }
                ItemStack s = contents.get(i);
                g.renderItem(s, ix, iy);
                PotionBadge.draw(g, s, ix, iy); // 포션 주사기면 버프 아이콘 + 병(휠은 칸 장식 호출을 안 거쳐서 직접)
                String cnt = String.valueOf(s.getCount());
                g.drawString(this.font, cnt, ix + 8 - this.font.width(cnt) / 2, iy + 18, i == hover ? 0xFF202020 : 0xFFFFFFFF, i != hover);
            }
        }
        if (hover >= 0 && !empty(hover)) {
            ItemStack s = contents.get(hover);
            int ty = (int) (cy + OUTER + 12);
            g.drawCenteredString(this.font, this.font.plainSubstrByWidth(s.getHoverName().getString(), 180), (int) cx, ty, 0xFFFFFFFF);
            // 0.9.1(D 12-05): 이름 아래에 효과 줄(설명칸과 같은 내용, 이름 줄은 빼고). 화면 아래로 넘치면 거기까지만
            if (this.minecraft != null && this.minecraft.player != null) {
                // 우리 아이템 설명만(다른 모드가 설명칸에 붙이는 줄 — 예: 영어 원래 이름 — 은 빼려고 getTooltipLines를 안 씀)
                java.util.List<Component> tip = new java.util.ArrayList<>();
                s.getItem().appendHoverText(s, net.minecraft.world.item.Item.TooltipContext.of(this.minecraft.level), tip,
                        net.minecraft.world.item.TooltipFlag.NORMAL);
                int y = ty + 12;
                for (int k = 0; k < tip.size() && y + 9 <= this.height - 2; k++, y += 10) {
                    Component c = tip.get(k);
                    int w = this.font.width(c);
                    g.fill((int) cx - w / 2 - 2, y - 1, (int) cx + w / 2 + 2, y + 9, 0x90000000);
                    g.drawCenteredString(this.font, c, (int) cx, y, 0xFFFFFFFF);
                }
            }
        } else if (busy) {
            g.drawCenteredString(this.font, Component.translatable("screen.syrette.wheel.cancel"), (int) cx, (int) cy - 4, 0xFFFF9090);
        }
    }

    private static void sector(Matrix4f m, float cx, float cy, float r0, float r1, double a0, double a1, int argb) {
        int segs = Math.max(4, (int) Math.ceil((a1 - a0) / 0.08));
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int s = 0; s <= segs; s++) {
            double a = a0 + (a1 - a0) * s / segs;
            float c = (float) Math.cos(a), sn = (float) Math.sin(a);
            b.addVertex(m, cx + c * r1, cy + sn * r1, 0).setColor(argb);
            b.addVertex(m, cx + c * r0, cy + sn * r0, 0).setColor(argb);
        }
        MeshData md = b.build();
        if (md != null) BufferUploader.drawWithShader(md);
    }

    private void choose() {
        int h = hover;
        onClose();
        if (h >= 0 && !empty(h)) PacketDistributor.sendToServer(new CaseInjection.UseSlot(h));
        else if (busy) PacketDistributor.sendToServer(new CaseInjection.UseSlot(-1));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (ClientSetup.WHEEL.matchesMouse(button)) return true;
        hover = pick(mx, my);
        choose();
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (ClientSetup.WHEEL.matchesMouse(button)) { hover = pick(mx, my); choose(); return true; }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (ClientSetup.WHEEL.matches(key, scan)) { choose(); return true; }
        return super.keyReleased(key, scan, mods);
    }

    @Override public boolean isPauseScreen() { return false; }
}
