package com.cylee.cattributes.registry;

import com.cylee.cattributes.Cattributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, Cattributes.MODID);

    public static final RegistryObject<Attribute> CRIT_CHANCE = ATTRIBUTES.register(
            "crit_chance",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".crit_chance", 0.1D, 0.0D, 1.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> CRIT_DAMAGE = ATTRIBUTES.register(
            "crit_damage",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".crit_damage", 1.5D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> UNIVERSAL_DAMAGE_MULTIPLIER = ATTRIBUTES.register(
            "universal_damage_multiplier",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".universal_damage_multiplier", 1.0D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> MELEE_DAMAGE_MULTIPLIER = ATTRIBUTES.register(
            "melee_damage_multiplier",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".melee_damage_multiplier", 1.0D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> GUN_DAMAGE_MULTIPLIER = ATTRIBUTES.register(
            "gun_damage_multiplier",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".gun_damage_multiplier", 1.0D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> RPM_MULTIPLIER = ATTRIBUTES.register(
            "rpm_multiplier",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".rpm_multiplier", 1.0D, 0.1D, 1024.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> RELOAD_SPEED_MULTIPLIER = ATTRIBUTES.register(
            "reload_speed_multiplier",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".reload_speed_multiplier", 1.0D, 0.1D, 1024.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> LIFESTEAL = ATTRIBUTES.register(
            "lifesteal",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".lifesteal", 0.0D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> LIFESTEAL_CAP = ATTRIBUTES.register(
            "lifesteal_cap",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".lifesteal_cap", 1024.0D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    public static final RegistryObject<Attribute> DIRECT_HPS = ATTRIBUTES.register(
            "direct_hps",
            () -> new RangedAttribute("attribute.name." + Cattributes.MODID + ".direct_hps", 0.0D, 0.0D, Double.MAX_VALUE)
                    .setSyncable(true)
    );

    private ModAttributes() {}

    public static void register(IEventBus modEventBus) {
        ATTRIBUTES.register(modEventBus);
        modEventBus.addListener(ModAttributes::onEntityAttributeModification);
    }

    private static void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            if (!event.has(type, CRIT_CHANCE.get())) {
                event.add(type, CRIT_CHANCE.get());
            }
            if (!event.has(type, CRIT_DAMAGE.get())) {
                event.add(type, CRIT_DAMAGE.get());
            }
            if (!event.has(type, UNIVERSAL_DAMAGE_MULTIPLIER.get())) {
                event.add(type, UNIVERSAL_DAMAGE_MULTIPLIER.get());
            }
            if (!event.has(type, MELEE_DAMAGE_MULTIPLIER.get())) {
                event.add(type, MELEE_DAMAGE_MULTIPLIER.get());
            }
            if (!event.has(type, GUN_DAMAGE_MULTIPLIER.get())) {
                event.add(type, GUN_DAMAGE_MULTIPLIER.get());
            }
            if (!event.has(type, RPM_MULTIPLIER.get())) {
                event.add(type, RPM_MULTIPLIER.get());
            }
            if (!event.has(type, RELOAD_SPEED_MULTIPLIER.get())) {
                event.add(type, RELOAD_SPEED_MULTIPLIER.get());
            }
            if (!event.has(type, LIFESTEAL.get())) {
                event.add(type, LIFESTEAL.get());
            }
            if (!event.has(type, LIFESTEAL_CAP.get())) {
                event.add(type, LIFESTEAL_CAP.get());
            }
            if (!event.has(type, DIRECT_HPS.get())) {
                event.add(type, DIRECT_HPS.get());
            }
        }
    }

    public static double getRpmMultiplier(LivingEntity entity) {
        if (entity != null && entity.getAttributes().hasAttribute(RPM_MULTIPLIER.get())) {
            return Math.max(0.1D, entity.getAttributeValue(RPM_MULTIPLIER.get()));
        }
        return 1.0D;
    }

    public static double getReloadSpeedMultiplier(LivingEntity entity) {
        if (entity != null && entity.getAttributes().hasAttribute(RELOAD_SPEED_MULTIPLIER.get())) {
            return Math.max(0.1D, entity.getAttributeValue(RELOAD_SPEED_MULTIPLIER.get()));
        }
        return 1.0D;
    }
}
