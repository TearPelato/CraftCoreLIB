package net.tearpelato.craftcorelib.api.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class NetworkBuilder<T extends CustomPacketPayload> {

    private static final Object LOCK = new Object();
    private static final List<Consumer<NetworkRegistrar>> PENDING = new ArrayList<>();
    private static final Set<ResourceLocation> IDS = new HashSet<>();
    private static @Nullable NetworkRegistrar registrar;
    private static boolean closed;
    private static String networkVersion = "1";

    public static void setNetworkVersion(String version) {
        synchronized (LOCK) { networkVersion = version; }
    }

    public static String networkVersion() {
        synchronized (LOCK) { return networkVersion; }
    }

    @ApiStatus.Internal
    public static void bind(NetworkRegistrar r) {
        synchronized (LOCK) {
            registrar = r;
            PENDING.forEach(a -> a.accept(r));
            PENDING.clear();
        }
    }

    @ApiStatus.Internal
    public static void close() {
        synchronized (LOCK) { closed = true; registrar = null; }
    }

    private final CustomPacketPayload.Type<T> type;
    private final StreamCodec<? super RegistryFriendlyByteBuf, T> codec;
    private @Nullable PayloadHandler<T> clientHandler;
    private @Nullable PayloadHandler<T> serverHandler;

    private NetworkBuilder(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        this.type = type;
        this.codec = codec;
    }

    public static <T extends CustomPacketPayload> NetworkBuilder<T> create(
            CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        return new NetworkBuilder<>(type, codec);
    }

    public NetworkBuilder<T> handleServer(PayloadHandler<T> handler) { this.serverHandler = handler; return this; }
    public NetworkBuilder<T> handleClient(PayloadHandler<T> handler) { this.clientHandler = handler; return this; }

    public void register() {
        final NetworkDirection direction;
        if (clientHandler != null && serverHandler != null) direction = NetworkDirection.BOTH;
        else if (serverHandler != null) direction = NetworkDirection.C2S;
        else if (clientHandler != null) direction = NetworkDirection.S2C;
        else throw new IllegalStateException("Packet needs at least one handler: " + type.id());

        final PayloadHandler<T> c = clientHandler, s = serverHandler;
        Consumer<NetworkRegistrar> action = r -> r.register(type, codec, direction, c, s);

        synchronized (LOCK) {
            if (!IDS.add(type.id())) throw new IllegalStateException("Duplicate packet id: " + type.id());
            if (closed) throw new IllegalStateException(
                    "Too late to register " + type.id() + ": register packets in the mod constructor / initializer");
            if (registrar != null) action.accept(registrar);
            else PENDING.add(action);
        }
    }
}