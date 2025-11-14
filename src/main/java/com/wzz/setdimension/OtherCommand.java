package com.wzz.setdimension;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceKeyArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Function;

@Mod.EventBusSubscriber
public class OtherCommand {
    @SubscribeEvent
    public static void registerCommand(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        register(dispatcher);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("setdimension")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("dimension", ResourceKeyArgument.key(Registries.DIMENSION))
                                .executes(ctx -> {
                                    ResourceKey<Level> dim = getDimensionKey(ctx, "dimension");
                                    return execute(ctx.getSource(), dim, new BlockPos(0, 120, 0));
                                })
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> {
                                            ResourceKey<Level> dim = getDimensionKey(ctx, "dimension");
                                            BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
                                            return execute(ctx.getSource(), dim, pos);
                                        })
                                )
                        )
        );
    }

    public static ResourceKey<Level> getDimensionKey(CommandContext<CommandSourceStack> ctx, String name)
            throws CommandSyntaxException {
        return ResourceKeyArgument.getRegistryKey(
                ctx,
                name,
                Registries.DIMENSION,
                new DynamicCommandExceptionType(id ->
                        Component.literal("Invalid dimension: " + id))
        );
    }

    private static int execute(CommandSourceStack source, ResourceKey<Level> dimension, BlockPos pos) {
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (Exception e) {
            source.sendFailure(Component.literal("Only players can use this."));
            return 0;
        }

        ServerLevel level = source.getServer().getLevel(dimension);
        if (level == null) {
            source.sendFailure(Component.literal("Invalid dimension: " + dimension.location()));
            return 0;
        }

        teleportTo(player, level, pos);
        source.sendSuccess(() ->
                Component.literal("Teleported to " + dimension.location() + " at " + pos), false);

        return 1;
    }

    public static void teleportTo(ServerPlayer player, ServerLevel targetLevel, BlockPos pos) {
        player.changeDimension(targetLevel, new ITeleporter() {

            @Override
            public PortalInfo getPortalInfo(Entity entity, ServerLevel destWorld, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                return new PortalInfo(new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5),
                        Vec3.ZERO, entity.getYRot(), entity.getXRot());
            }
        });
    }
}