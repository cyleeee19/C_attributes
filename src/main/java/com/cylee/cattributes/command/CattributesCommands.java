package com.cylee.cattributes.command;

import com.cylee.cattributes.api.AttackChannel;
import com.cylee.cattributes.api.AttackModifier;
import com.cylee.cattributes.api.AttackModifierQueue;
import com.cylee.cattributes.api.JumpCrits;
import com.cylee.cattributes.api.TimedAttributes;
import com.cylee.cattributes.api.mag.MagCondition;
import com.cylee.cattributes.api.mag.MagScope;
import com.cylee.cattributes.api.mag.MagazineModifier;
import com.cylee.cattributes.api.mag.MagazineModifierQueue;
import com.cylee.cattributes.modifier.AttributeAttackModifier;
import com.cylee.cattributes.modifier.AttributeOverrideModifier;
import com.tacz.guns.api.item.IGun;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class CattributesCommands {
    private static final SuggestionProvider<CommandSourceStack> CHANNEL_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(List.of("gun", "melee", "universal"), builder);

    private static final SuggestionProvider<CommandSourceStack> OPERATION_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(List.of("add_value", "add_multiplied_base", "add_multiplied_total"), builder);

    private static final SuggestionProvider<CommandSourceStack> QUEUE_OPERATION_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(List.of("add_value", "add_multiplied_base", "add_multiplied_total", "set"), builder);

    private static final SuggestionProvider<CommandSourceStack> SCOPE_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(List.of("current_mag", "next_mag", "next_reload"), builder);

    private static final DynamicCommandExceptionType INVALID_CHANNEL =
            new DynamicCommandExceptionType(v -> Component.literal("Invalid channel '" + v + "'. Expected: gun, melee, or universal."));

    private static final DynamicCommandExceptionType INVALID_OPERATION =
            new DynamicCommandExceptionType(v -> Component.literal("Invalid operation '" + v + "'. Expected: add_value, add_multiplied_base, or add_multiplied_total."));

    private static final DynamicCommandExceptionType INVALID_QUEUE_OPERATION =
            new DynamicCommandExceptionType(v -> Component.literal("Invalid operation '" + v + "'. Expected: add_value, add_multiplied_base, add_multiplied_total, or set."));

    private static final DynamicCommandExceptionType INVALID_SCOPE =
            new DynamicCommandExceptionType(v -> Component.literal("Invalid scope '" + v + "'. Expected: current_mag, next_mag, or next_reload."));

    private CattributesCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(
                Commands.literal("cattributes")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("queue")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .then(Commands.argument("channel", StringArgumentType.word())
                                                .suggests(CHANNEL_SUGGESTIONS)
                                                .then(Commands.argument("attribute", ResourceArgument.resource(buildContext, Registries.ATTRIBUTE))
                                                        .then(Commands.argument("operation", StringArgumentType.word())
                                                                .suggests(QUEUE_OPERATION_SUGGESTIONS)
                                                                .then(Commands.argument("value", DoubleArgumentType.doubleArg())
                                                                        .executes(ctx -> executeQueueOffset(
                                                                                ctx.getSource(),
                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                StringArgumentType.getString(ctx, "channel"),
                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                0
                                                                        ))
                                                                        .then(Commands.literal("offset")
                                                                                .then(Commands.argument("offset", IntegerArgumentType.integer(0))
                                                                                        .executes(ctx -> executeQueueOffset(
                                                                                                ctx.getSource(),
                                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                                StringArgumentType.getString(ctx, "channel"),
                                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                                IntegerArgumentType.getInteger(ctx, "offset")
                                                                                        ))
                                                                                )
                                                                        )
                                                                        .then(Commands.literal("count")
                                                                                .then(Commands.argument("count", IntegerArgumentType.integer(1))
                                                                                        .executes(ctx -> executeQueueCount(
                                                                                                ctx.getSource(),
                                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                                StringArgumentType.getString(ctx, "channel"),
                                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                                IntegerArgumentType.getInteger(ctx, "count")
                                                                                        ))
                                                                                )
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                        .then(Commands.literal("clear")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(ctx -> executeClear(
                                                ctx.getSource(),
                                                EntityArgument.getEntities(ctx, "targets")
                                        ))
                                )
                        )
                        .then(Commands.literal("mag")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .then(Commands.argument("scope", StringArgumentType.word())
                                                .suggests(SCOPE_SUGGESTIONS)
                                                .then(Commands.argument("attribute", ResourceArgument.resource(buildContext, Registries.ATTRIBUTE))
                                                        .then(Commands.argument("operation", StringArgumentType.word())
                                                                .suggests(QUEUE_OPERATION_SUGGESTIONS)
                                                                .then(Commands.argument("value", DoubleArgumentType.doubleArg())
                                                                        .executes(ctx -> executeMag(
                                                                                ctx.getSource(),
                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                StringArgumentType.getString(ctx, "scope"),
                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                MagCondition.always()
                                                                        ))
                                                                        .then(Commands.literal("first_percent")
                                                                                .then(Commands.argument("percent", DoubleArgumentType.doubleArg(0.0D, 1.0D))
                                                                                        .executes(ctx -> executeMag(
                                                                                                ctx.getSource(),
                                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                                StringArgumentType.getString(ctx, "scope"),
                                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                                MagCondition.firstPercent(DoubleArgumentType.getDouble(ctx, "percent"))
                                                                                        ))
                                                                                )
                                                                        )
                                                                        .then(Commands.literal("last_percent")
                                                                                .then(Commands.argument("percent", DoubleArgumentType.doubleArg(0.0D, 1.0D))
                                                                                        .executes(ctx -> executeMag(
                                                                                                ctx.getSource(),
                                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                                StringArgumentType.getString(ctx, "scope"),
                                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                                MagCondition.lastPercent(DoubleArgumentType.getDouble(ctx, "percent"))
                                                                                        ))
                                                                                )
                                                                        )
                                                                        .then(Commands.literal("first_rounds")
                                                                                .then(Commands.argument("rounds", IntegerArgumentType.integer(1))
                                                                                        .executes(ctx -> executeMag(
                                                                                                ctx.getSource(),
                                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                                StringArgumentType.getString(ctx, "scope"),
                                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                                MagCondition.firstNRounds(IntegerArgumentType.getInteger(ctx, "rounds"))
                                                                                        ))
                                                                                )
                                                                        )
                                                                        .then(Commands.literal("last_rounds")
                                                                                .then(Commands.argument("rounds", IntegerArgumentType.integer(1))
                                                                                        .executes(ctx -> executeMag(
                                                                                                ctx.getSource(),
                                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                                StringArgumentType.getString(ctx, "scope"),
                                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                                MagCondition.lastNRounds(IntegerArgumentType.getInteger(ctx, "rounds"))
                                                                                        ))
                                                                                )
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                        .then(Commands.literal("clear_mag")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(ctx -> executeClearMag(
                                                ctx.getSource(),
                                                EntityArgument.getEntities(ctx, "targets")
                                        ))
                                )
                        )
                        .then(Commands.literal("timed")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .then(Commands.argument("attribute", ResourceArgument.resource(buildContext, Registries.ATTRIBUTE))
                                                .then(Commands.argument("operation", StringArgumentType.word())
                                                        .suggests(OPERATION_SUGGESTIONS)
                                                        .then(Commands.argument("value", DoubleArgumentType.doubleArg())
                                                                .then(Commands.argument("seconds", DoubleArgumentType.doubleArg(0.05D))
                                                                        .executes(ctx -> executeTimed(
                                                                                ctx.getSource(),
                                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                                ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                StringArgumentType.getString(ctx, "operation"),
                                                                                DoubleArgumentType.getDouble(ctx, "value"),
                                                                                DoubleArgumentType.getDouble(ctx, "seconds"),
                                                                                null
                                                                        ))
                                                                        .then(Commands.argument("key", StringArgumentType.word())
                                                                                .executes(ctx -> executeTimed(
                                                                                        ctx.getSource(),
                                                                                        EntityArgument.getEntities(ctx, "targets"),
                                                                                        ResourceArgument.getAttribute(ctx, "attribute"),
                                                                                        StringArgumentType.getString(ctx, "operation"),
                                                                                        DoubleArgumentType.getDouble(ctx, "value"),
                                                                                        DoubleArgumentType.getDouble(ctx, "seconds"),
                                                                                        StringArgumentType.getString(ctx, "key")
                                                                                ))
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                        .then(Commands.literal("clear_timed")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(ctx -> executeClearTimed(
                                                ctx.getSource(),
                                                EntityArgument.getEntities(ctx, "targets")
                                        ))
                                )
                        )
                        .then(Commands.literal("jump_crits")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(ctx -> executeJumpCritsPermanent(
                                                        ctx.getSource(),
                                                        EntityArgument.getEntities(ctx, "targets"),
                                                        BoolArgumentType.getBool(ctx, "enabled")
                                                ))
                                                .then(Commands.argument("seconds", DoubleArgumentType.doubleArg(0.05D))
                                                        .executes(ctx -> executeJumpCritsTimed(
                                                                ctx.getSource(),
                                                                EntityArgument.getEntities(ctx, "targets"),
                                                                BoolArgumentType.getBool(ctx, "enabled"),
                                                                DoubleArgumentType.getDouble(ctx, "seconds"),
                                                                null
                                                        ))
                                                        .then(Commands.argument("key", StringArgumentType.word())
                                                                .executes(ctx -> executeJumpCritsTimed(
                                                                        ctx.getSource(),
                                                                        EntityArgument.getEntities(ctx, "targets"),
                                                                        BoolArgumentType.getBool(ctx, "enabled"),
                                                                        DoubleArgumentType.getDouble(ctx, "seconds"),
                                                                        StringArgumentType.getString(ctx, "key")
                                                                ))
                                                        )
                                                )
                                        )
                                        .then(Commands.literal("reset")
                                                .executes(ctx -> executeJumpCritsReset(
                                                        ctx.getSource(),
                                                        EntityArgument.getEntities(ctx, "targets")
                                                ))
                                        )
                                )
                        )
                        .then(Commands.literal("cleanse")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(ctx -> executeCleanse(
                                                ctx.getSource(),
                                                EntityArgument.getEntities(ctx, "targets")
                                        ))
                                )
                        )
        );
    }

    private static int executeQueueOffset(
            CommandSourceStack source,
            Collection<? extends Entity> targets,
            String channelName,
            Holder.Reference<Attribute> attributeHolder,
            String operationName,
            double value,
            int offset
    ) throws CommandSyntaxException {
        AttackChannel channel = parseChannel(channelName);
        AttackModifier modifier = createQueueModifier(attributeHolder.value(), operationName, value);

        int applied = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                AttackModifierQueue.queueAtOffset(living, channel, offset, modifier);
                applied++;
            }
        }

        final int count = applied;
        source.sendSuccess(
                () -> Component.literal("Queued " + attributeHolder.key().location() + " (" + operationName + " " + value
                        + ") on channel " + channelName + " at offset " + offset + " for " + count + " target(s)."),
                true
        );
        return applied;
    }

    private static int executeQueueCount(
            CommandSourceStack source,
            Collection<? extends Entity> targets,
            String channelName,
            Holder.Reference<Attribute> attributeHolder,
            String operationName,
            double value,
            int shotCount
    ) throws CommandSyntaxException {
        AttackChannel channel = parseChannel(channelName);
        AttackModifier modifier = createQueueModifier(attributeHolder.value(), operationName, value);

        int applied = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                AttackModifierQueue.queueForNextN(living, channel, shotCount, modifier);
                applied++;
            }
        }

        final int count = applied;
        source.sendSuccess(
                () -> Component.literal("Queued " + attributeHolder.key().location() + " (" + operationName + " " + value
                        + ") on channel " + channelName + " for next " + shotCount + " attack(s) on " + count + " target(s)."),
                true
        );
        return applied;
    }

    private static int executeClear(CommandSourceStack source, Collection<? extends Entity> targets) {
        int cleared = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                AttackModifierQueue.clear(living);
                cleared++;
            }
        }

        final int count = cleared;
        source.sendSuccess(
                () -> Component.literal("Cleared queued attack modifiers for " + count + " target(s)."),
                true
        );
        return cleared;
    }

    private static int executeMag(
            CommandSourceStack source,
            Collection<? extends Entity> targets,
            String scopeName,
            Holder.Reference<Attribute> attributeHolder,
            String operationName,
            double value,
            MagCondition condition
    ) throws CommandSyntaxException {
        MagScope scope = parseScope(scopeName);
        AttackModifier attrMod = createQueueModifier(attributeHolder.value(), operationName, value);

        int applied = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                switch (scope) {
                    case CURRENT_MAG -> {
                        if (living.getMainHandItem().getItem() instanceof IGun) {
                            MagazineModifierQueue.addCurrentMag(living.getMainHandItem(), new MagazineModifier(attrMod, condition));
                            applied++;
                        }
                    }
                    case NEXT_MAG -> {
                        MagazineModifierQueue.queueNextMag(living, new MagazineModifier(attrMod, condition));
                        applied++;
                    }
                    case NEXT_RELOAD -> {
                        MagazineModifierQueue.queueNextReload(living, attrMod);
                        applied++;
                    }
                }
            }
        }

        final int count = applied;
        source.sendSuccess(
                () -> Component.literal("Queued magazine modifier " + attributeHolder.key().location() + " (" + operationName + " " + value
                        + ") with scope " + scopeName + " on " + count + " target(s)."),
                true
        );
        return applied;
    }

    private static int executeClearMag(CommandSourceStack source, Collection<? extends Entity> targets) {
        int cleared = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                MagazineModifierQueue.clear(living);
                if (living.getMainHandItem().getItem() instanceof IGun) {
                    MagazineModifierQueue.clear(living.getMainHandItem());
                }
                cleared++;
            }
        }
        final int count = cleared;
        source.sendSuccess(
                () -> Component.literal("Cleared magazine modifiers for " + count + " target(s)."),
                true
        );
        return cleared;
    }

    private static MagScope parseScope(String raw) throws CommandSyntaxException {
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "current_mag" -> MagScope.CURRENT_MAG;
            case "next_mag" -> MagScope.NEXT_MAG;
            case "next_reload" -> MagScope.NEXT_RELOAD;
            default -> throw INVALID_SCOPE.create(raw);
        };
    }

    private static AttackChannel parseChannel(String raw) throws CommandSyntaxException {
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "gun" -> AttackChannel.GUN;
            case "melee" -> AttackChannel.MELEE;
            case "universal" -> AttackChannel.UNIVERSAL;
            default -> throw INVALID_CHANNEL.create(raw);
        };
    }

    private static int executeTimed(
            CommandSourceStack source,
            Collection<? extends Entity> targets,
            Holder.Reference<Attribute> attributeHolder,
            String operationName,
            double value,
            double seconds,
            String key
    ) throws CommandSyntaxException {
        AttributeModifier.Operation operation = parseOperation(operationName);
        Attribute attribute = attributeHolder.value();

        int applied = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living && TimedAttributes.apply(living, attribute, value, operation, seconds, key)) {
                applied++;
            }
        }

        final int count = applied;
        String keySuffix = key != null ? " [key=" + key + "]" : "";
        source.sendSuccess(
                () -> Component.literal("Applied " + attributeHolder.key().location() + " (" + operationName + " " + value
                        + ") for " + seconds + "s" + keySuffix + " to " + count + " target(s)."),
                true
        );
        return applied;
    }

    private static int executeClearTimed(CommandSourceStack source, Collection<? extends Entity> targets) {
        int cleared = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                TimedAttributes.clear(living);
                cleared++;
            }
        }
        final int count = cleared;
        source.sendSuccess(
                () -> Component.literal("Cleared timed attribute modifiers for " + count + " target(s)."),
                true
        );
        return cleared;
    }

    private static int executeJumpCritsPermanent(
            CommandSourceStack source,
            Collection<? extends Entity> targets,
            boolean enabled
    ) {
        int updated = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                JumpCrits.setPermanent(living, enabled);
                updated++;
            }
        }
        final int count = updated;
        source.sendSuccess(
                () -> Component.literal("Permanently set vanilla jump crits to " + enabled + " for " + count + " target(s)."),
                true
        );
        return updated;
    }

    private static int executeJumpCritsTimed(
            CommandSourceStack source,
            Collection<? extends Entity> targets,
            boolean enabled,
            double seconds,
            String key
    ) {
        int updated = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                JumpCrits.setTimed(living, enabled, seconds, key);
                updated++;
            }
        }
        final int count = updated;
        String keySuffix = key != null ? " [key=" + key + "]" : "";
        source.sendSuccess(
                () -> Component.literal("Set vanilla jump crits to " + enabled + " for " + seconds + "s" + keySuffix + " on " + count + " target(s)."),
                true
        );
        return updated;
    }

    private static int executeJumpCritsReset(
            CommandSourceStack source,
            Collection<? extends Entity> targets
    ) {
        int updated = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                JumpCrits.reset(living);
                updated++;
            }
        }
        final int count = updated;
        source.sendSuccess(
                () -> Component.literal("Reset vanilla jump crits override (using world gamerule) for " + count + " target(s)."),
                true
        );
        return updated;
    }

    private static int executeCleanse(CommandSourceStack source, Collection<? extends Entity> targets) {
        int totalRemoved = 0;
        int affected = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                List<MobEffect> harmful = new ArrayList<>();
                for (MobEffectInstance instance : living.getActiveEffects()) {
                    if (instance.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                        harmful.add(instance.getEffect());
                    }
                }
                boolean removedAny = false;
                for (MobEffect effect : harmful) {
                    if (living.removeEffect(effect)) {
                        totalRemoved++;
                        removedAny = true;
                    }
                }
                if (removedAny) {
                    affected++;
                }
            }
        }
        final int removedCount = totalRemoved;
        final int targetCount = affected;
        source.sendSuccess(
                () -> Component.literal("Cleansed " + removedCount + " negative effect(s) from " + targetCount + " target(s)."),
                true
        );
        return totalRemoved;
    }

    private static AttackModifier createQueueModifier(Attribute attribute, String rawOperation, double value) throws CommandSyntaxException {
        if ("set".equalsIgnoreCase(rawOperation)) {
            return new AttributeOverrideModifier(attribute, value);
        }
        return switch (rawOperation.toLowerCase(Locale.ROOT)) {
            case "add_value" -> new AttributeAttackModifier(attribute, value, AttributeModifier.Operation.ADDITION);
            case "add_multiplied_base" -> new AttributeAttackModifier(attribute, value, AttributeModifier.Operation.MULTIPLY_BASE);
            case "add_multiplied_total" -> new AttributeAttackModifier(attribute, value, AttributeModifier.Operation.MULTIPLY_TOTAL);
            default -> throw INVALID_QUEUE_OPERATION.create(rawOperation);
        };
    }

    private static AttributeModifier.Operation parseOperation(String raw) throws CommandSyntaxException {
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "add_value" -> AttributeModifier.Operation.ADDITION;
            case "add_multiplied_base" -> AttributeModifier.Operation.MULTIPLY_BASE;
            case "add_multiplied_total" -> AttributeModifier.Operation.MULTIPLY_TOTAL;
            default -> throw INVALID_OPERATION.create(raw);
        };
    }
}
