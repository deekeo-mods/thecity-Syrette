package syrette;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 다른 모드(퍽 등)가 코드 없이 값을 올릴 수 있게 열어 둔 플레이어 속성.
 * use_speed: 주사 속도 배율(2.0 = 사용 시간 절반) / tolerance_decay: 내성이 빠지는 속도 배율 / tolerance_cap: 내성 한도(기본 100)
 */
public final class ModAttributes {
    public static final DeferredRegister<Attribute> REG = DeferredRegister.create(Registries.ATTRIBUTE, Syrette.ID);

    public static final DeferredHolder<Attribute, Attribute> USE_SPEED = REG.register("use_speed",
            () -> new RangedAttribute("attribute.syrette.use_speed", 1.0, 0.1, 10.0).setSyncable(true));
    public static final DeferredHolder<Attribute, Attribute> TOLERANCE_DECAY = REG.register("tolerance_decay",
            () -> new RangedAttribute("attribute.syrette.tolerance_decay", 1.0, 0.0, 10.0).setSyncable(true));
    public static final DeferredHolder<Attribute, Attribute> TOLERANCE_CAP = REG.register("tolerance_cap",
            () -> new RangedAttribute("attribute.syrette.tolerance_cap", 100.0, 10.0, 1000.0).setSyncable(true));

    private ModAttributes() {}

    static void init(IEventBus modBus) {
        REG.register(modBus);
        modBus.addListener(EntityAttributeModificationEvent.class, e -> {
            e.add(EntityType.PLAYER, USE_SPEED);
            e.add(EntityType.PLAYER, TOLERANCE_DECAY);
            e.add(EntityType.PLAYER, TOLERANCE_CAP);
        });
    }
}
