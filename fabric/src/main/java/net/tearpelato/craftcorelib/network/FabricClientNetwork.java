package net.tearpelato.craftcorelib.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.tearpelato.craftcorelib.api.network.PayloadHandler;

@Environment(EnvType.CLIENT)
final class FabricClientNetwork {
    private FabricClientNetwork() {}

    static void send(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    static <T extends CustomPacketPayload> void registerReceiver(
            CustomPacketPayload.Type<T> type, PayloadHandler<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                handler.handle(payload, new FabricClientContext(context)));
    }
}