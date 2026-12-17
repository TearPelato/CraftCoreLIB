package net.tearpelato.craftcorelib.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.tearpelato.craftcorelib.api.network.NetworkDirection;
import net.tearpelato.craftcorelib.api.network.NetworkRegistrar;
import net.tearpelato.craftcorelib.api.network.PayloadHandler;
import org.jetbrains.annotations.Nullable;

public class FabricNetworkRegistrar implements NetworkRegistrar {

    @Override
    public <T extends CustomPacketPayload> void register(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            NetworkDirection direction,
            @Nullable PayloadHandler<T> clientHandler,
            @Nullable PayloadHandler<T> serverHandler
    ) {
        if (direction != NetworkDirection.S2C) PayloadTypeRegistry.serverboundPlay().register(type, codec);
        if (direction != NetworkDirection.C2S) PayloadTypeRegistry.clientboundPlay().register(type, codec);

        if (serverHandler != null) {
            ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                    serverHandler.handle(payload, new FabricServerContext(context)));
        }
        if (clientHandler != null
                && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            FabricClientNetwork.registerReceiver(type, clientHandler);
        }
    }
}