# CraftCoreLIB
A Built-In library to cross-platform projects.

## Registries
ObjectRegistries is the class providing all the utils for registries. 
How to use:

```java
// Custom Block
// Replace the modid and the blockname with your own
public static final ObjectRegistries<Block> MY_CUSTOM_BLOCK = ObjectRegistries.registerBlock(ResourceLocation.fromNamespaceAndPath("mod_id", "my_cool_block"),
  ()-> new Block(BlockBehaviour.Properties.of()));
```

```java
//Custom Item
public static final ObjectRegistries<Item> MY_ITEM = ObjectRegistries.registerItem(ResourceLocation.fromNamespaceAndPath("mod_id", "my_cool_block"),
()-> new Item(new Item.Properties());
```

```java
public class ModCreativeTabs {
//CreativeTab register example

  public static final ObjectRegistries<CreativeModeTab> MY_CREATIVE_TAB = ObjectRegistries.registerCreativeTab(ResourceLocation.fromNamespaceAndPath("your_id","my_tab"),
  ()->  CreativeModeTab.builder(CreativeModeTab.Row.TOP, 1)
                        .title(Component.translatable("tab.my_tab"))
                        .icon(() -> new ItemStack(Blocks.OAK_LOG))
                        .displayItem((parameters,output)->{
                          output.accept(Blocks.OAK_POLANKS);


        })
    .build());

//This method needs to be called on the mod initializer class
public static void init() {}

}


```

and many more registries covering menus, blockentities, entities, recipes and more!!

## Config System
Dedicated Config System built in to work perfectly on cross-platform:
- Translatable Configs -> Configs can be translated in all the languages you want
- Allow Strings, Ints, Boolean, Enum and more
- Built-In config screen for fabric

How To use:

```java
public class Configs {

    //Configs declarations -> all the configs you have must be declared here
    public static final ConfigValue<Boolean> check;
    public static final ConfigValue<Integer> integer;

    //Config Builder -> Creating a new ConfigBuilder with you MODID with the target of configs: CLIENT,COMMON, SERVER
    public static final ConfigBuilder BUILDER = new ConfigBuilder("mod_id", ConfigType.CLIENT);
    
    //Register -> with a static method, using the builder to register all the configs, configs categories and more
    static {
        //Method Start -> creating a category
        BUILDER.start("category1");
        //Defining the comment, the name and the type of the config, int, boolean, enum, long, string, even custom configs!!
        check = BUILDER.comment("checker").defineBoolean("check", true);
        //Method End -> closing a category
        BUILDER.end();

        BUILDER.start("integer");
        // Creating an Int config with a default value with the range
        integer = BUILDER.defineInt("integer",5,0,10);
        BUILDER.end();

    }

    //Entrypoint initialization
    public static void init() {
        // Building categories with configs
        BUILDER.build();
    }
}



```
## Built-In Network builder
### 1. Initialize the Network
NeoForge

```java
@Mod(MyMod.MOD_ID)
public class MyMod {

  public MyMod(IEventBus) {
    NetworkBuilder.setNetworkVersion("1"); // optional, If skipped the default version is 1
    NeoForgeNetwork.init(modEventBus);
    MyModNetwork.registerPackets();
  }

}

```
Fabric
```java
public class MyMod implements ModInitializer {

  @Override
  public void onInitialize() {
    NetworkBuilder.setNetworkVersion("1"); // optional, If skipped the default version is 1
    FabricNetwork.init();
    MyModNetwork.registerPackets();
  
  }

}

```

### 2. Creating a custom packet
```java
public record SyncPacket(int value) implements CustomPacketPayload {

    public static final Type<SyncPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("mymod", "sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPacket> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, SyncPacket::value, SyncPacket::new);

    @Override
    public Type<SyncPacket> type() {
        return TYPE;
    }
}
  ```
### 3. Create the common register
For Multiloader create a common network register class that will be called on loader-side register.

```java
public final class MyModNetwork {
    private MyModNetwork() {}

    public static void registerPackets() {
        NetworkBuilder.create(SyncPacket.TYPE, SyncPacket.CODEC)
                .handleServer((packet, ctx) -> ctx.enqueue(() -> {
                    ServerPlayer player = ctx.serverPlayer();
                    // handle on the server
                }))
                .handleClient(ClientPackets::onSync)
                .register();
    }
}
```

# What's coming next
- Custom config screen
  Creating a custom config screen but it will support the lib native config system to expand in the future to a general config menu for all the mods that     has configs.
- Registries rework:
  Reworking the system to be able to registry everythiing without calling ObejctRegistries.createAll(....) so you only need to call an INIT method
- Config registries improvement: 
  I'd like to make the system a bit easier and make the method works wihtout the static{} builder  


## Support
For any issue, request or coding/modding help feel free to open an issue on github or join the [Discord Server](https://discord.gg/335vcPRg)
