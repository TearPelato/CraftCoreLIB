package net.tearpelato.craftcorelib.api.registry;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.StatFormatter;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.tearpelato.craftcorelib.platform.Services;
import org.apache.commons.lang3.function.TriFunction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

public class ObjectRegistries<T> implements Supplier<T> {

    private static final Map<String, List<ObjectRegistries<?>>> ENTRIES = new HashMap<>();

    protected final Identifier id;
    protected final Supplier<T> supplier;
    protected final Registry<? super T> registry;
    private ResourceKey<? super T> key;
    public T instance;

    protected ObjectRegistries(Registry<? super T> registry, Identifier id, Supplier<T> supplier) {
        this.id = id;
        this.supplier = supplier;
        this.registry = registry;
        track(this);
    }

    private static void track(ObjectRegistries<?> entry) {
        ENTRIES.computeIfAbsent(entry.id.getNamespace(), k -> new ArrayList<>())
                .add(entry);
    }

    @Override
    public T get() {
        if (this.instance == null)
            throw new IllegalStateException("Entry " + id + " has not been created yet");
        return this.instance;
    }

    protected T create() {
        if (this.instance != null) {
            throw new IllegalStateException(
                    "Entry " + String.valueOf(this.id) + " has already been created"
            );
        }

        this.key = ResourceKey.create(this.registry.key(), this.id);
        this.instance = this.registerEntry();
        this.register();

        return this.instance;
    }

    protected T registerEntry() {
        return (T) Registry.register(
                this.registry,
                this.id,
                this.supplier.get()
        );
    }

    protected void register() {}

    public ResourceKey<? super T> getKey() {
        return this.key;
    }

    public Identifier getId() {
        return this.id;
    }

    public static Identifier coloredId(Identifier id, DyeColor color) {
        return Identifier.fromNamespaceAndPath(id.getNamespace(), color.getName() + "_"+ id.getPath());
    }

    protected boolean matches(Registry<?> r) {
        return this.registry == r;
    }

    /**
     * Creating a custom block with proper Item, getting the Id, and the supplier function to define the Block Properties
     * */

    public static <T extends Block> ObjectRegistries<T> registerBlock(Identifier id, Function<BlockBehaviour.Properties, T> function) {
        return new BlockRegistry<>(BuiltInRegistries.BLOCK, id, ()-> {
                return function.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id)));
        },
           t-> new BlockItem(t, new Item.Properties().useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, id))));
    }

    public static <T extends Block> ObjectRegistries<T> registerBlockWithoutItem(Identifier id, Function<BlockBehaviour.Properties, T> function) {
        return new BlockRegistry<>(BuiltInRegistries.BLOCK, id,()-> {
            return function.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id)));
        }, blockItem -> null);
    }

    /**
     * Creating a custom Item with the Id and the supplier for the Item Properties
     * */

    public static <T extends Item> ObjectRegistries<T> registerItem(Identifier id, Function<Item.Properties, T> function, Supplier<Item.Properties> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.ITEM, id, ()-> {
            Item.Properties properties = supplier.get();
            return function.apply(properties.setId(ResourceKey.create(Registries.ITEM, id)));
        });
    }

    public static <T extends Block> ObjectRegistries<Item> registerBlockItem(Identifier id, Supplier<T> block, BiFunction<T,Item.Properties, Item> function) {
        return new ObjectRegistries<>(BuiltInRegistries.ITEM, id, ()->  function.apply(block.get(),new Item.Properties().useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM,id))));
    }

    public static ObjectRegistries<CreativeModeTab> registerCreativeTab(Identifier id, Supplier<CreativeModeTab> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.CREATIVE_MODE_TAB, id, supplier);
    }

    public static <T extends BlockEntity> ObjectRegistries<BlockEntityType<T>> registerBlockEntity(Identifier id, BiFunction<BlockPos, BlockState, T> factory, Supplier<Block[]> blocks) {
        return new ObjectRegistries<>(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, ()-> Services.REGISTRIES.createBlockEntity(factory, blocks));
    }

    public static <T extends EntityType<?>> ObjectRegistries<T> registerEntity(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.ENTITY_TYPE, id, supplier);
    }

    public static <T extends AbstractContainerMenu> ObjectRegistries<MenuType<T>> registerMenu(Identifier id, BiFunction<Integer, Inventory, T> function) {
        return new ObjectRegistries<>(BuiltInRegistries.MENU, id, ()-> Services.REGISTRIES.createMenu(function));
    }

    public static <T extends AbstractContainerMenu> ObjectRegistries<MenuType<T>> registerMenuData(Identifier id, TriFunction<Integer, Inventory, FriendlyByteBuf, T> function) {
        return new ObjectRegistries<>(BuiltInRegistries.MENU, id, ()-> Services.REGISTRIES.createMenuData(function));
    }

    public static <T extends ParticleType<?>> ObjectRegistries<T> registerParticleType(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.PARTICLE_TYPE, id, supplier);
    }

    public static <T extends Recipe<?>> ObjectRegistries<RecipeType<T>> registerRecipeType(Identifier id) {
        return new ObjectRegistries<>(BuiltInRegistries.RECIPE_TYPE, id, ()-> new RecipeType<>() {
            @Override
            public String toString() {
                return id.toString();
            }
        });
    }

    public static <T extends RecipeSerializer<?>> ObjectRegistries<T> registerRecipeSerializer(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.RECIPE_SERIALIZER, id, supplier);
    }

    public static StatRegistry registerStat(Identifier id, StatFormatter formatter) {
        return new StatRegistry(BuiltInRegistries.CUSTOM_STAT, id, formatter);
    }

    public static ObjectRegistries<SoundEvent> registerSound(Identifier id, Function<Identifier, Supplier<SoundEvent>> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.SOUND_EVENT, id, supplier.apply(id));
    }

    public static <T> ObjectRegistries<T> registerCustom(Registry<? super T> registry, Identifier id, Supplier<T> supplier){
        return new ObjectRegistries<>(registry, id, supplier);
    }

    public static <T extends DataComponentType<?>> ObjectRegistries<T> registerEnchantmentComponentEffect(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, id, supplier);
    }

    public static <T extends MapCodec<EnchantmentEntityEffect>> ObjectRegistries<T> registerEnchantmentEffect(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE, id, supplier);
    }

    public static <T extends TreeDecoratorType<?>> ObjectRegistries<T> registerTreeDecoratorType(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.TREE_DECORATOR_TYPE, id, supplier);
    }

    public static <T extends FoliagePlacerType<?>> ObjectRegistries<T> registerFoliagePlacer(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.FOLIAGE_PLACER_TYPE, id, supplier);
    }

    public static <T extends TrunkPlacerType<?>> ObjectRegistries<T> registerTrunkPlacer(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.TRUNK_PLACER_TYPE, id, supplier);
    }

    public static <T extends MapDecorationType> ObjectRegistries<T> registerMapDecoration(Identifier id, Supplier<T> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.MAP_DECORATION_TYPE, id, supplier);
    }

    public static HolderRegistry<MapDecorationType> registerHolderMapDecoration(Identifier id, Supplier<MapDecorationType> supplier) {
        return new HolderRegistry<>(BuiltInRegistries.MAP_DECORATION_TYPE, id,supplier);
    }

    public static <T> ObjectRegistries<EntityDataSerializer<T>> registerEntityDataSerializer(Identifier id, Supplier<EntityDataSerializer<T>> supplier) {
        return new EntityDataSerializersRegistry<>(id,supplier);
    }

    public static <T> HolderRegistry<T> registerHolder(Registry<? super T> registry, Identifier id, Supplier<T> supplier) {
        return new HolderRegistry<>(registry, id, supplier);
    }

    public static HolderRegistry<MobEffect> registerModEffect(Identifier id, Supplier<MobEffect> effect) {
        return new HolderRegistry<>(BuiltInRegistries.MOB_EFFECT,id, effect);
    }

    public static ObjectRegistries<MapCodec<? extends Feature>> registerFeature(Identifier id, Supplier<MapCodec<? extends Feature>> supplier) {
        return new ObjectRegistries<>(BuiltInRegistries.FEATURE_TYPE,id,supplier);
    }

    public static ObjectRegistries<MapCodec<? extends MaterialCondition>> registerMaterialCondition(Identifier id, MapCodec<? extends MaterialCondition> codec) {
        return new ObjectRegistries<>(BuiltInRegistries.MATERIAL_CONDITION_TYPE,id,()->codec);
    }

    public static HolderRegistry<Potion> registerPotion(Identifier id, Supplier<Potion> supplier) {
        return new HolderRegistry<>(BuiltInRegistries.POTION,id,supplier);
    }

    /**
     * Registries for coloured objects using the new Colour API minecraft implemented
     * */
    public static <T extends Item> ColorCollection<ObjectRegistries<T>> registerColoredItems(Identifier baseId, BiFunction<DyeColor, Item.Properties, T> factory, Supplier<Item.Properties> properties) {
        return ColorCollection.VALUES.map(color ->
                registerItem(coloredId(baseId, color), props -> factory.apply(color, props), properties));
    }

    public static <T extends Block> ColorCollection<ObjectRegistries<T>> registerColoredBlocks(Identifier baseId, BiFunction<DyeColor, BlockBehaviour.Properties, T> factory) {
        return ColorCollection.VALUES.map(color ->
                registerBlock(coloredId(baseId, color), props -> factory.apply(color, props)));
    }

    public static <T extends Block> ColorCollection<ObjectRegistries<T>> registerColoredBlocksWithoutItem(Identifier baseId, BiFunction<DyeColor, BlockBehaviour.Properties, T> factory) {
        return ColorCollection.VALUES.map(color -> registerBlockWithoutItem(coloredId(baseId, color), props -> factory.apply(color, props)));
    }

    public static HolderRegistry<RecipeBookCategory> registerRecipeBookCategory(Identifier id) {
        return new HolderRegistry<>(BuiltInRegistries.RECIPE_BOOK_CATEGORY,id,RecipeBookCategory::new);
    }

    //REGISTRATION HANDLER
    //Fabric Side
    public static void createAll(String modId) {
        List<ObjectRegistries<?>> entries = ENTRIES.get(modId);
        if (entries != null) {
            entries.forEach(ObjectRegistries::create);
        }
    }

    //NeoForge Side
    public static void createAll(String modId, Registry<?> registry) {
        List<ObjectRegistries<?>> entries = ENTRIES.get(modId);
        if (entries == null) return;

        entries.stream()
                .filter(e -> e.matches(registry))
                .forEach(ObjectRegistries::create);
    }
}