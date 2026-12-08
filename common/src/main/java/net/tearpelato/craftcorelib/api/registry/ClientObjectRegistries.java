package net.tearpelato.craftcorelib.api.registry;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ClientObjectRegistries<T> extends ObjectRegistries<T> {
    private static final Map<String, List<ClientObjectRegistries<?>>> CLIENT_ENTRIES = new HashMap<>();

    private ClientObjectRegistries(Registry<? super T> registry, Identifier id, Supplier<T> supplier) {
        super(registry, id, supplier, false);
        CLIENT_ENTRIES.computeIfAbsent(id.getNamespace(), k -> new ArrayList<>()).add(this);
    }

    public static <T extends BlockEntity,S extends BlockEntityRenderState> ClientObjectRegistries<BlockEntityRendererProvider<T,S>> registerBlockEntityRenderer(
            ObjectRegistries<BlockEntityType<T>> type, BlockEntityRendererProvider<T,S> provider) {
        return new ClientObjectRegistries<>(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, type.getId(), () -> provider);
    }

    public static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> ClientObjectRegistries<MenuScreens.ScreenConstructor<M, S>> registerMenuScreen(
            ObjectRegistries<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> constructor) {
        return new ClientObjectRegistries<>(BuiltInClientRegistries.MENU_SCREEN, type.getId(), () -> constructor);
    }

    public static void createAllClient(String modId) {
        List<ClientObjectRegistries<?>> entries = CLIENT_ENTRIES.get(modId);
        if (entries != null) entries.forEach(ObjectRegistries::create);
    }

}
