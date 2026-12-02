package syrette.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import syrette.ModItems;
import syrette.Syrette;

/** JEI가 있을 때만 읽힘: 포션 주사기를 포션 종류마다 따로 보이게(같은 아이템 + 다른 포션 성분) */
@JeiPlugin
public class JeiCompat implements IModPlugin {
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath(Syrette.ID, "jei"); }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration reg) {
        reg.registerSubtypeInterpreter(ModItems.POTION_INJECTOR.get(), new ISubtypeInterpreter<ItemStack>() {
            @Override public Object getSubtypeData(ItemStack s, UidContext ctx) { return key(s); }
            @Override public String getLegacyStringSubtypeInfo(ItemStack s, UidContext ctx) { return key(s); }
        });
    }

    private static String key(ItemStack s) {
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        if (pc == null) return "";
        String base = pc.potion().flatMap(h -> h.unwrapKey()).map(k -> k.location().toString()).orElse("none");
        return pc.customEffects().isEmpty() ? base : base + "+" + pc.customEffects().hashCode();
    }
}
