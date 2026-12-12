package net.tearpelato.craftcorelib.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.tearpelato.craftcorelib.api.network.NetworkContext;
import net.tearpelato.craftcorelib.api.network.PayloadHandler;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
final class FabricClientNetwork {
    private FabricClientNetwork() {}

    static <T extends CustomPacketPayload> void registerReceiver(CustomPacketPayload.Type<T> type, PayloadHandler<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> handler.handle(payload, new ClientCtx(ctx)));
    }

    static void send(CustomPacketPayload payload) { ClientPlayNetworking.send(payload); }

    private record ClientCtx(ClientPlayNetworking.Context ctx) implements NetworkContext {
        @Override
        public void enqueue(Runnable task) {
            ctx.client().execute(task);
        }

        @Override
        public boolean isServer() {
            return false;
        }

        @Override
        public Player player() {
            return ctx.player();
        }

        @Override
        public @Nullable ServerPlayer serverPlayer() {
            return null;
        }

        @Override
        public void reply(CustomPacketPayload payload) {
            ClientPlayNetworking.send(payload);
        }
    }
}
