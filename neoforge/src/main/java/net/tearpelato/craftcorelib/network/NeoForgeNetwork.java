package net.tearpelato.craftcorelib.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.tearpelato.craftcorelib.api.network.*;
import org.jetbrains.annotations.Nullable;

public final class NeoForgeNetwork {
    private NeoForgeNetwork() {}


    public static void init(IEventBus modBus) {
        modBus.addListener(NeoForgeNetwork::onRegister);
        Network.setSender(new Network.Sender() {
            @Override
            public void sendToServer(CustomPacketPayload payload) {
                PacketDistributor.sendToAllPlayers(payload);
            }
            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
    }

    private static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar reg = event.registrar(NetworkBuilder.networkVersion()).executesOn(HandlerThread.MAIN);

        NetworkBuilder.bind(new NetworkRegistrar() {
            @Override
            public <T extends CustomPacketPayload> void register(
                    CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                    NetworkDirection dir, @Nullable PayloadHandler<T> client, @Nullable PayloadHandler<T> server) {
                IPayloadHandler<T> c = client == null ? null : (p, ctx) -> client.handle(p, new Ctx(ctx));
                IPayloadHandler<T> s = server == null ? null : (p, ctx) -> server.handle(p, new Ctx(ctx));
                switch (dir) {
                    case C2S -> reg.playToServer(type, codec, s);
                    case S2C -> reg.playToClient(type, codec, c);
                    case BOTH -> reg.playBidirectional(type, codec, (payload,ctx)-> {
                        if (ctx.flow() == PacketFlow.SERVERBOUND) {
                            s.handle(payload, ctx);
                        } else {
                            c.handle(payload, ctx);
                        }
                    });
                }
            }
        });
        NetworkBuilder.close();
    }

    private record Ctx(IPayloadContext ctx) implements NetworkContext {
        @Override
        public void enqueue(Runnable task) {
            ctx.enqueueWork(task);
        }

        @Override
        public boolean isServer() {
            return ctx.flow() == PacketFlow.SERVERBOUND;
        }

        @Override
        public Player player() {
            return ctx.player();
        }

        @Override
        public @Nullable ServerPlayer serverPlayer() {
            return isServer() ? (ServerPlayer) ctx.player() : null;
        }

        @Override
        public void reply(CustomPacketPayload payload) {
            ctx.reply(payload);
        }
    }
}
