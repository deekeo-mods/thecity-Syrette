package syrette;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

/**
 * 주사기 케이스. 주사기만 들어가고, 칸마다 16개까지. 내용물은 바닐라 컨테이너 성분(minecraft:container)에 저장.
 * 넣기·빼기: 손에 들고 우클릭 = 케이스 창(CaseMenu). 인벤토리에서 꾸러미(번들)처럼 우클릭도 됨:
 *  - 케이스를 들고 주사기 칸에 우클릭 = 그 주사기를 넣음 / 빈 칸에 우클릭 = 마지막 칸을 꺼냄
 *  - 주사기를 들고 케이스에 우클릭 = 넣음 / 빈손으로 케이스에 우클릭 = 마지막 칸을 꺼냄
 * 쓰는 법: 전용 Curios 칸(또는 인벤토리 아무 데나)에 두고 휠 키 꾹 → 고르고 떼기.
 */
public class CaseItem extends Item {
    public static final int PER_SLOT = 16;
    public final int slots;

    public CaseItem(int slots, Properties props) {
        super(props.stacksTo(1));
        this.slots = slots;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack c = p.getItemInHand(hand);
        if (!level.isClientSide && p instanceof ServerPlayer sp) {
            int n = slots;
            sp.openMenu(new SimpleMenuProvider((id, inv, pl) -> new CaseMenu(id, inv, n, hand, c), c.getHoverName()),
                    buf -> { buf.writeVarInt(n); buf.writeBoolean(hand == InteractionHand.MAIN_HAND); });
        }
        return InteractionResultHolder.sidedSuccess(c, level.isClientSide);
    }

    public static int slotsOf(ItemStack c) { return c.getItem() instanceof CaseItem ci ? ci.slots : 0; }

    public static NonNullList<ItemStack> read(ItemStack c) {
        NonNullList<ItemStack> l = NonNullList.withSize(slotsOf(c), ItemStack.EMPTY);
        c.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(l);
        return l;
    }

    public static void write(ItemStack c, List<ItemStack> l) {
        ItemContainerContents old = c.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        int n = slotsOf(c);
        if (old.getSlots() > n) { // 칸 수보다 뒤에 남은 옛 주사기(0.9.4까지 대형 9칸)는 지우지 않고 그대로 둠 → inventoryTick이 돌려줌
            l = new ArrayList<>(l);
            for (int i = n; i < old.getSlots(); i++) l.add(old.getStackInSlot(i));
        }
        c.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(l));
    }

    /** 0.9.5: 대형 케이스가 9칸 → 8칸. 옛 9번째 칸에 있던 주사기는 인벤토리로 돌려줌(자리가 없으면 발밑에) */
    @Override
    public void inventoryTick(ItemStack c, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof Player p)) return;
        ItemContainerContents old = c.get(DataComponents.CONTAINER);
        if (old == null || old.getSlots() <= slots) return;
        List<ItemStack> extra = new ArrayList<>();
        for (int i = slots; i < old.getSlots(); i++) extra.add(old.getStackInSlot(i).copy());
        c.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(read(c)));
        for (ItemStack s : extra) if (!s.isEmpty()) p.getInventory().placeItemBackInInventory(s);
    }

    private static int limit(ItemStack s) { return Math.min(PER_SLOT, s.getMaxStackSize()); }

    /** 넣을 수 있는 만큼 넣고 넣은 개수를 돌려줌(s는 그만큼 줄어듦) */
    public static int insert(ItemStack c, ItemStack s) {
        if (s.isEmpty() || !Inject.isInjector(s) || slotsOf(c) == 0) return 0;
        NonNullList<ItemStack> l = read(c);
        int moved = 0;
        for (int i = 0; i < l.size() && !s.isEmpty(); i++) {
            ItemStack t = l.get(i);
            if (!t.isEmpty() && ItemStack.isSameItemSameComponents(t, s) && t.getCount() < limit(t)) {
                int n = Math.min(s.getCount(), limit(t) - t.getCount());
                t.grow(n); s.shrink(n); moved += n;
            }
        }
        for (int i = 0; i < l.size() && !s.isEmpty(); i++) {
            if (l.get(i).isEmpty()) {
                int n = Math.min(s.getCount(), limit(s));
                l.set(i, s.split(n)); moved += n;
            }
        }
        if (moved > 0) write(c, l);
        return moved;
    }

    /** 마지막으로 채워진 칸을 통째로 꺼냄 */
    public static ItemStack removeLast(ItemStack c) {
        NonNullList<ItemStack> l = read(c);
        for (int i = l.size() - 1; i >= 0; i--) {
            if (!l.get(i).isEmpty()) {
                ItemStack out = l.get(i);
                l.set(i, ItemStack.EMPTY);
                write(c, l);
                return out;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 칸 i에서 하나 꺼냄(없으면 EMPTY) */
    public static ItemStack takeOne(ItemStack c, int i) {
        NonNullList<ItemStack> l = read(c);
        if (i < 0 || i >= l.size() || l.get(i).isEmpty()) return ItemStack.EMPTY;
        ItemStack one = l.get(i).split(1);
        write(c, l);
        return one;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack c, Slot slot, ClickAction action, Player p) {
        if (action != ClickAction.SECONDARY) return false;
        ItemStack in = slot.getItem();
        if (in.isEmpty()) {
            ItemStack out = removeLast(c);
            if (!out.isEmpty()) { slot.safeInsert(out); p.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.0f); }
            return true;
        }
        if (!Inject.isInjector(in) || !slot.mayPickup(p)) return false;
        ItemStack taken = slot.safeTake(in.getCount(), in.getCount(), p);
        insert(c, taken);
        if (!taken.isEmpty()) slot.safeInsert(taken); // 남은 건 돌려놓음
        p.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1.0f);
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack c, ItemStack other, Slot slot, ClickAction action, Player p, SlotAccess carried) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(p)) return false;
        if (other.isEmpty()) {
            ItemStack out = removeLast(c);
            if (!out.isEmpty()) { carried.set(out); p.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.0f); }
            return true;
        }
        if (!Inject.isInjector(other)) return false;
        if (insert(c, other) > 0) p.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1.0f);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack c, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        NonNullList<ItemStack> l = read(c);
        int used = 0;
        for (ItemStack s : l) {
            if (s.isEmpty()) continue;
            used++;
            tip.add(Component.literal(s.getCount() + "× ").append(s.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        tip.add(Component.translatable("tooltip.syrette.case_slots", used, slots).withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.translatable("tooltip.syrette.case_help").withStyle(ChatFormatting.DARK_GRAY));
    }
}
