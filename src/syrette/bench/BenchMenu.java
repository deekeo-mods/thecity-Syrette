package syrette.bench;

import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import syrette.Inject;
import syrette.Log;
import syrette.ModItems;
import syrette.Unlock;

import java.util.Optional;

/**
 * 조제 창. 칸 번호: 0 = 바탕(빈 주사기·주사기), 1~3 = 재료, 4 = 결과, 5~31 인벤토리, 32~40 단축 칸.
 * 결과는 서버가 계산(해금 표에서 랭크가 모자라면 결과가 안 뜨고 메시지). 결과를 집으면 칸마다 1개씩 쓰고 남는 것(빈 병·양동이)은 그 칸에.
 */
public class BenchMenu extends AbstractContainerMenu {
    public static final int W = 176, H = 166, BASE_X = 20, ROW_Y = 35, REAGENT_X = 50, RESULT_X = 134;
    private final ContainerLevelAccess access;
    private final Player player;
    private final SimpleContainer in = new SimpleContainer(4) {
        @Override public void setChanged() { super.setChanged(); slotsChanged(this); }
    };
    private final ResultContainer out = new ResultContainer();
    private RecipeHolder<Recipe<InjectingInput>> current;
    /** 0.9.2(D 12-13): 0 = 조제 탭(칸), 1 = 포션 탭(버튼 하나로 인벤토리의 빈 주사기 + 포션을 전부 포션 주사기로) */
    public int tab = 0;
    public static final int BTN_TAB_CRAFT = 0, BTN_TAB_POTION = 1;
    /** 주사기 탭 "제작" 버튼 id = BTN_MAKE + 포션 번호(레지스트리 숫자)×2 + (시프트면 1 = 될 만큼 전부) */
    public static final int BTN_MAKE = 1000;

    /** 주사기 탭에 보일 포션 종류(허용 포션만, 레지스트리 순서) — 화면과 서버가 같은 표를 씀 */
    public static java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion>> potionList() {
        java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion>> l = new java.util.ArrayList<>();
        net.minecraft.core.registries.BuiltInRegistries.POTION.holders().forEach(h -> {
            if (syrette.PotionInjectorItem.allowed(new net.minecraft.world.item.alchemy.PotionContents(h))) l.add(h);
        });
        return l;
    }

    /** 이 병이 그 포션 종류인가(효과를 덧붙인 병은 안 셈) */
    public static boolean isPotion(ItemStack s, net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> h) {
        if (!convertible(s)) return false;
        var pc = s.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        return pc != null && pc.customEffects().isEmpty() && pc.potion().map(x -> x.is(h)).orElse(false);
    }

    public static int count(Inventory inv, java.util.function.Predicate<ItemStack> f) {
        int n = 0;
        for (ItemStack s : inv.items) if (f.test(s)) n += s.getCount();
        return n;
    }
    private long lastMsg = -1000;

    public BenchMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public BenchMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(Bench.MENU.get(), id);
        this.access = access;
        this.player = inv.player;
        addSlot(new Slot(in, 0, BASE_X, ROW_Y) { @Override public boolean isActive() { return tab == 0; } });
        for (int i = 0; i < 3; i++) addSlot(new Slot(in, 1 + i, REAGENT_X + i * 18, ROW_Y) { @Override public boolean isActive() { return tab == 0; } });
        addSlot(new Slot(out, 0, RESULT_X, ROW_Y) {
            @Override public boolean isActive() { return tab == 0; }
            @Override public boolean mayPlace(ItemStack s) { return false; }
            @Override public void onTake(Player p, ItemStack s) { take(p, s); super.onTake(p, s); }
        });
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    private InjectingInput input() { return new InjectingInput(in.getItem(0), in.getItem(1), in.getItem(2), in.getItem(3)); }

    @Override
    public void slotsChanged(Container c) {
        if (c != in) return;
        access.execute((level, pos) -> update(level));
    }

    private void update(Level level) {
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) return;
        InjectingInput ii = input();
        Optional<RecipeHolder<Recipe<InjectingInput>>> r = level.getRecipeManager().getRecipeFor(Bench.INJECTING.get(), ii, level);
        ItemStack res = ItemStack.EMPTY;
        current = null;
        if (r.isPresent()) {
            ItemStack made = r.get().value().assemble(ii, level.registryAccess());
            int need = Unlock.need(made);
            if (need > 0 && Unlock.rankOf(sp) < need) {
                long now = level.getGameTime();
                if (now - lastMsg > 40) {
                    lastMsg = now;
                    sp.displayClientMessage(Component.translatable("message.syrette.locked", made.getHoverName(), need), true);
                }
                Log.debug("조제 막음 " + sp.getName().getString() + " " + made.getItem() + " 필요 " + need);
            } else {
                res = made;
                current = r.get();
            }
        }
        out.setItem(0, res);
        setRemoteSlot(4, res);
        sp.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(containerId, incrementStateId(), 4, res));
    }

    /** 결과를 집었을 때: 칸마다 1개 쓰고, 남는 것은 그 칸에(칸이 차 있으면 플레이어에게) */
    private void take(Player p, ItemStack taken) {
        InjectingInput ii = input();
        NonNullList<ItemStack> rest = current != null ? current.value().getRemainingItems(ii) : NonNullList.withSize(4, ItemStack.EMPTY);
        taken.onCraftedBy(p.level(), p, taken.getCount());
        for (int i = 0; i < 4; i++) {
            ItemStack s = in.getItem(i);
            ItemStack r = i < rest.size() ? rest.get(i) : ItemStack.EMPTY;
            if (!s.isEmpty()) { in.removeItem(i, 1); s = in.getItem(i); }
            if (r.isEmpty()) continue;
            if (s.isEmpty()) in.setItem(i, r);
            else if (ItemStack.isSameItemSameComponents(s, r)) { r.grow(s.getCount()); in.setItem(i, r); }
            else if (!p.getInventory().add(r)) p.drop(r, false);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot s = slots.get(index);
        if (!s.hasItem()) return ItemStack.EMPTY;
        ItemStack st = s.getItem(), copy = st.copy();
        if (index == 4) {
            if (!moveItemStackTo(st, 5, 41, true)) return ItemStack.EMPTY;
            s.onQuickCraft(st, copy);
        } else if (index < 4) {
            if (!moveItemStackTo(st, 5, 41, false)) return ItemStack.EMPTY;
        } else {
            boolean syringe = st.is(ModItems.EMPTY_SYRINGE.get()) || Inject.isInjector(st);
            boolean moved = syringe && moveItemStackTo(st, 0, 1, false);
            if (!moved && !moveItemStackTo(st, 1, 4, false)) {
                if (index < 32 ? !moveItemStackTo(st, 32, 41, false) : !moveItemStackTo(st, 5, 32, false)) return ItemStack.EMPTY;
            }
        }
        if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged();
        if (st.getCount() == copy.getCount()) return ItemStack.EMPTY;
        s.onTake(p, st);
        if (index == 4) p.drop(st, false);
        return copy;
    }

    // ---- 0.9.2 포션 탭
    /** 포션 주사기로 바꿀 수 있는 병인가(마시는 포션 + 허용 포션) */
    public static boolean convertible(ItemStack s) {
        return s.is(net.minecraft.world.item.Items.POTION)
                && syrette.PotionInjectorItem.allowed(s.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS));
    }

    /** 인벤토리 기준 [빈 주사기 수, 바꿀 수 있는 포션 수] (화면 표시용, 양쪽에서 씀) */
    public static int[] potionCounts(Inventory inv) {
        int syr = 0, pot = 0;
        for (ItemStack s : inv.items) {
            if (s.is(ModItems.EMPTY_SYRINGE.get())) syr += s.getCount();
            else if (convertible(s)) pot += s.getCount();
        }
        return new int[]{syr, pot};
    }

    @Override
    public boolean clickMenuButton(Player p, int id) {
        if (id == BTN_TAB_CRAFT || id == BTN_TAB_POTION) { tab = id; return true; }
        if (id >= BTN_MAKE && p instanceof ServerPlayer sp) {
            var h = net.minecraft.core.registries.BuiltInRegistries.POTION.getHolder((id - BTN_MAKE) / 2);
            if (h.isEmpty() || !syrette.PotionInjectorItem.allowed(new net.minecraft.world.item.alchemy.PotionContents(h.get()))) return false;
            var holder = h.get();
            makePotions(sp, s -> isPotion(s, holder), (id - BTN_MAKE) % 2 == 1 ? Integer.MAX_VALUE : 1);
            return true;
        }
        return false;
    }

    /** 인벤토리의 빈 주사기 + 그 포션으로 포션 주사기를 max개까지. 빈 병은 돌려줌(자리가 없으면 바닥에) */
    private void makePotions(ServerPlayer p, java.util.function.Predicate<ItemStack> which, int max) {
        ItemStack sample = new ItemStack(ModItems.POTION_INJECTOR.get());
        int need = Unlock.need(sample);
        if (need > 0 && Unlock.rankOf(p) < need) {
            p.displayClientMessage(Component.translatable("message.syrette.locked", sample.getHoverName(), need), true);
            return;
        }
        Inventory inv = p.getInventory();
        int made = 0;
        outer:
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack pot = inv.items.get(i);
            while (made < max && !pot.isEmpty() && which.test(pot)) {
                int syr = -1;
                for (int j = 0; j < inv.items.size(); j++) if (inv.items.get(j).is(ModItems.EMPTY_SYRINGE.get())) { syr = j; break; }
                if (syr < 0) break outer;
                inv.items.get(syr).shrink(1);
                ItemStack out = new ItemStack(ModItems.POTION_INJECTOR.get());
                out.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS, pot.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS));
                pot.shrink(1);
                give(p, out);
                give(p, new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE));
                made++;
            }
        }
        if (made > 0) {
            p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.BOTTLE_EMPTY, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.2f);
            p.displayClientMessage(Component.translatable("message.syrette.potions_made", made), true);
        } else p.displayClientMessage(Component.translatable("message.syrette.potions_none"), true);
        inv.setChanged();
        broadcastChanges();
    }

    private static void give(Player p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }

    @Override
    public boolean canTakeItemForPickAll(ItemStack s, Slot slot) { return slot.container != out && super.canTakeItemForPickAll(s, slot); }

    @Override
    public boolean stillValid(Player p) { return stillValid(access, p, Bench.BENCH.get()); }

    @Override
    public void removed(Player p) {
        super.removed(p);
        access.execute((level, pos) -> clearContainer(p, in));
    }
}
