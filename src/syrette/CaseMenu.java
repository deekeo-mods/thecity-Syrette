package syrette;

import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 케이스 창(손에 든 케이스를 우클릭하면 열림). 6칸 = 3×2, 9칸 = 3×3, 칸마다 주사기만 16개까지.
 * 바꾼 내용은 바로 케이스 아이템(minecraft:container 성분)에 씀. 케이스가 손에서 바뀌면 창이 닫힘.
 * 들고 있는 케이스 칸은 창 안에서 못 집음(케이스를 케이스에 넣는 사고 방지).
 * 시프트 클릭: 인벤토리 주사기 → 케이스 / 케이스 → 인벤토리.
 */
public class CaseMenu extends AbstractContainerMenu {
    public static final DeferredRegister<MenuType<?>> REG = DeferredRegister.create(Registries.MENU, Syrette.ID);
    public static final DeferredHolder<MenuType<?>, MenuType<CaseMenu>> TYPE = REG.register("injector_case",
            () -> IMenuTypeExtension.create(CaseMenu::fromNetwork));

    public final int size;
    private final InteractionHand hand;
    private final ItemStack caseStack; // 서버: 실제 손의 케이스 / 클라이언트: 빈 것
    private final SimpleContainer box;
    private final int lockedSlot; // 창 슬롯 번호(들고 있는 케이스), 없으면 -1

    static CaseMenu fromNetwork(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        InteractionHand hand = buf.readBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        return new CaseMenu(id, inv, size, hand, ItemStack.EMPTY);
    }

    /** 창 크기(케이스 칸이 원으로 놓여서 바닐라 상자 창보다 큼) */
    public static final int WIDTH = 176, HEIGHT = 194, INV_Y = 112, RING_CX = 88, RING_CY = 56, RING_R = 31;

    /** i번 칸의 왼쪽 위(아이템 16×16 자리). 0번 = 12시, 시계 방향으로 size등분 — WheelScreen과 같은 각도 */
    /** 이 창을 연 손(클라이언트에서 가운데 케이스 그림용) */
    public InteractionHand hand() { return hand; }

    public static int[] ringPos(int i, int size) {
        double a = -Math.PI / 2 + i * 2 * Math.PI / size;
        return new int[]{(int) Math.round(RING_CX + Math.cos(a) * RING_R) - 8, (int) Math.round(RING_CY + Math.sin(a) * RING_R) - 8};
    }

    public CaseMenu(int id, Inventory inv, int size, InteractionHand hand, ItemStack caseStack) {
        super(TYPE.get(), id);
        this.size = size;
        this.hand = hand;
        this.caseStack = caseStack;
        this.box = new SimpleContainer(size) {
            @Override public int getMaxStackSize() { return CaseItem.PER_SLOT; }
            @Override public void setChanged() { super.setChanged(); save(); }
        };
        if (!caseStack.isEmpty()) {
            NonNullList<ItemStack> l = CaseItem.read(caseStack);
            for (int i = 0; i < size; i++) box.setItem(i, l.get(i));
        }
        for (int i = 0; i < size; i++) {
            int[] xy = ringPos(i, size); // 0.9.1(D 12-05): 칸을 원 둘레에(6칸 = 6방향, 9칸 = 9방향) — H 휠과 같은 방향
            addSlot(new Slot(box, i, xy[0], xy[1]) {
                @Override public boolean mayPlace(ItemStack s) { return Inject.isInjector(s); }
                @Override public int getMaxStackSize(ItemStack s) { return Math.min(CaseItem.PER_SLOT, s.getMaxStackSize()); }
            });
        }
        int locked = -1;
        int held = hand == InteractionHand.MAIN_HAND ? inv.selected : -1;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) {
            if (c == held) {
                locked = slots.size();
                addSlot(new Slot(inv, c, 8 + c * 18, INV_Y + 58) {
                    @Override public boolean mayPickup(Player p) { return false; }
                    @Override public boolean mayPlace(ItemStack s) { return false; }
                });
            } else addSlot(new Slot(inv, c, 8 + c * 18, INV_Y + 58));
        }
        this.lockedSlot = locked;
    }

    private void save() {
        if (caseStack.isEmpty()) return;
        NonNullList<ItemStack> l = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < size; i++) l.set(i, box.getItem(i).copy());
        CaseItem.write(caseStack, l);
    }

    @Override
    public boolean stillValid(Player p) {
        if (caseStack.isEmpty()) return true; // 클라이언트
        return p.getItemInHand(hand) == caseStack;
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player p) {
        if (slotId == lockedSlot) return;
        if (type == ClickType.SWAP && hand == InteractionHand.MAIN_HAND && button == p.getInventory().selected) return; // 숫자키로 케이스 칸 바꾸기 막음
        super.clicked(slotId, button, type, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot s = slots.get(index);
        if (!s.hasItem() || index == lockedSlot) return ItemStack.EMPTY;
        ItemStack st = s.getItem(), copy = st.copy();
        if (index < size) {
            if (!moveItemStackTo(st, size, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!Inject.isInjector(st) || !moveItemStackTo(st, 0, size, false)) return ItemStack.EMPTY;
        }
        if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged();
        return copy;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        save();
    }
}
