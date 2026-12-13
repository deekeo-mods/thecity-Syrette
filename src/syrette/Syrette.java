package syrette;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Syrette — 주사기·의약품 모드 시작점. 등록과 각 기능의 init만 함.
 * 파일 안내는 저장소 README, 변경 기록은 CHANGELOG.
 */
@Mod(Syrette.ID)
public final class Syrette {
    public static final String ID = "syrette";
    public static final String VERSION = "0.9.2";

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> INJECT_SOUND = SOUNDS.register("inject",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ID, "inject")));

    public Syrette(IEventBus modBus, ModContainer mc) {
        Cfg.load();
        syrette.bench.Bench.init(modBus); // 0.9.2 조제대 (ModItems.init보다 먼저)
        ModItems.init(modBus);
        CaseMenu.REG.register(modBus);
        ModEffects.REG.register(modBus);
        ModAttributes.init(modBus);
        SOUNDS.register(modBus);
        Tolerance.init(modBus);
        CaseInjection.init(modBus);
        Effects.init();
        Litter.init();
        Unlock.init();
        Commands.init();
        if (FMLEnvironment.dist == Dist.CLIENT) syrette.client.ClientSetup.init(modBus);
        Log.info(VERSION + " 시작 (Curios " + (CaseFinder.curiosLoaded() ? "있음" : "없음") + ")");
    }
}
