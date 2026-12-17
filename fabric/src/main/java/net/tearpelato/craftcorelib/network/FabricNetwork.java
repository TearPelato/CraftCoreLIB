package net.tearpelato.craftcorelib.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.tearpelato.craftcorelib.api.network.*;
import org.jetbrains.annotations.Nullable;

public final class FabricNetwork {
    private FabricNetwork() {}

    public static void init() {
        Network.setSender(new Network.Sender() {
            @Override
            public void sendToServer(CustomPacketPayload payload) {
                FabricClientNetwork.send(payload);
            }

            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                ServerPlayNetworking.send(player, payload);
            }
        });

        NetworkBuilder.bind(new NetworkRegistrar() {
            @Override
            public <T extends CustomPacketPayload> void register(
                    CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                    NetworkDirection dir, @Nullable PayloadHandler<T> client, @Nullable PayloadHandler<T> server) {

                if (dir != NetworkDirection.S2C) PayloadTypeRegistry.serverboundPlay().register(type, codec);
                if (dir != NetworkDirection.C2S) PayloadTypeRegistry.clientboundPlay().register(type, codec);

                if (server != null) {
                    ServerPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> server.handle(payload, new ServerCtx(ctx)));
                }
                if (client != null && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
                    FabricClientNetwork.registerReceiver(type, client);
                }
            }
        });
    }

    private record ServerCtx(ServerPlayNetworking.Context ctx) implements NetworkContext {
        @Override
        public void enqueue(Runnable task) {
            ctx.server().execute(task);
        }

        @Override public boolean isServer() {
            return true;
        }

        @Override public Player player() {
            return ctx.player();
        }

        @Override
        public @Nullable ServerPlayer serverPlayer() {
            return ctx.player();
        }

        @Override
        public void reply(CustomPacketPayload payload) {
            ServerPlayNetworking.send(ctx.player(), payload);
        }
    }
}