package com.michaelsebero.embeddiumlegacy.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Developer aid, enabled with {@code -Dembeddiumlegacy.devAutoWorld=<save name>}: joins (creating it on first use as a
 * creative world with a fixed seed) a singleplayer world as soon as the main menu shows, and exits the game after
 * {@code -Dembeddiumlegacy.devAutoWorld.ticks=N} client ticks in the world (default 600, i.e. 30 s; 0 never exits).
 * For repeatable screenshots, {@code .pitch=<degrees>} / {@code .yaw=<degrees>} pin where the player looks and
 * {@code .time=<ticks>} freezes the time of day (6000 is noon) and the weather (clear). {@code .view=<0|1|2>} picks the
 * camera (1 is third person, so the player model shows) and {@code .fly=<blocks per tick>} flies sideways at a steady speed, {@code .water=<depth>} floods the area around the player, {@code .ocean=<y>} moves them to the nearest ocean, {@code .home=1} returns them to the spawn point, {@code .spin=<degrees per tick>} turns them slowly, {@code .gui=<inventory|creative|video|class:fully.qualified.Screen>} opens that screen once
 * the world has settled. {@code .spawn=cow,pig,zombie} puts those mobs (AI off) a few blocks in front of the player.
 * Lets a script launch, look at the log or the window, and tear down without anyone clicking.
 */
public final class DevAutoWorld {
    private static final Logger LOGGER = LogManager.getLogger("EmbeddiumLegacyDev");

    private final String saveName;
    private final int ticksInWorld;
    private boolean launched;
    private int ticks;

    private DevAutoWorld(String saveName, int ticksInWorld) {
        this.saveName = saveName;
        this.ticksInWorld = ticksInWorld;
    }

    public static void registerIfRequested() {
        String name = System.getProperty("embeddiumlegacy.devAutoWorld");
        if (name != null && !name.isEmpty()) {
            MinecraftForge.EVENT_BUS.register(new DevAutoWorld(name, Integer.getInteger("embeddiumlegacy.devAutoWorld.ticks", 600)));
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();

        if (!this.launched) {
            if (mc.world == null && mc.currentScreen instanceof GuiMainMenu) {
                this.launched = true;
                LOGGER.info("Auto-joining world '{}'", this.saveName);
                mc.launchIntegratedServer(this.saveName, this.saveName,
                        new WorldSettings(12345L, GameType.CREATIVE, true, false, WorldType.DEFAULT));
            }
            return;
        }

        if (mc.world != null && mc.player != null) {
            this.applyPinnedView(mc);
            if (this.ticks == 0) {
                LOGGER.info("In world; running for {} ticks", this.ticksInWorld);
            }
            if (++this.ticks == this.ticksInWorld) {
                LOGGER.info("Auto world finished, exiting");
                FMLCommonHandler.instance().exitJava(0, true);
            }
        }
    }

    private boolean guiOpened;
    private boolean spawned;
    private boolean watered;
    private boolean oceaned;
    private boolean homed;
    private boolean bordered;

    private void applyPinnedView(Minecraft mc) {
        // The window is usually behind whatever the developer is doing; do not let losing focus open the pause menu.
        mc.gameSettings.pauseOnLostFocus = false;

        String view = System.getProperty("embeddiumlegacy.devAutoWorld.view");
        if (view != null) {
            mc.gameSettings.thirdPersonView = Integer.parseInt(view);
        }

        String spawn = System.getProperty("embeddiumlegacy.devAutoWorld.spawn");
        if (spawn != null && !this.spawned && this.ticks > 60 && mc.getIntegratedServer() != null) {
            this.spawned = true;
            final double px = mc.player.posX, py = mc.player.posY, pz = mc.player.posZ;
            final String[] names = spawn.split(",");
            mc.getIntegratedServer().addScheduledTask(() -> {
                net.minecraft.world.WorldServer world = mc.getIntegratedServer().worlds[0];
                for (int i = 0; i < names.length; i++) {
                    net.minecraft.entity.Entity entity = net.minecraft.entity.EntityList.createEntityByIDFromName(new net.minecraft.util.ResourceLocation(names[i].trim()), world);
                    if (entity == null) {
                        continue;
                    }
                    entity.setLocationAndAngles(px + (i - (names.length - 1) / 2.0) * 2.0, py, pz + 4.0, 180.0F, 0.0F);
                    if (entity instanceof net.minecraft.entity.monster.EntityEnderman) {
                        // Endermen draw their carried block through the held-block layer, a path nothing else exercises.
                        ((net.minecraft.entity.monster.EntityEnderman) entity).setHeldBlockState(net.minecraft.init.Blocks.DIRT.getDefaultState());
                    }
                    if (entity instanceof net.minecraft.entity.EntityLiving) {
                        ((net.minecraft.entity.EntityLiving) entity).setNoAI(true);
                    }
                    world.spawnEntity(entity);
                }
            });
        }

        // .fly=<blocks per tick> flies sideways (creative flight) at a steady speed, for checking motion artifacts.
        String fly = System.getProperty("embeddiumlegacy.devAutoWorld.fly");
        if (fly != null && this.ticks > 150) {
            if (this.ticks == 151) {
                // Leave the ground: standing on it switches creative flight back off every tick.
                mc.player.setPosition(mc.player.posX, mc.player.posY + Double.parseDouble(System.getProperty("embeddiumlegacy.devAutoWorld.flyHeight", "8")), mc.player.posZ);
            }
            mc.player.capabilities.allowFlying = true;
            mc.player.capabilities.isFlying = true;
            mc.player.motionX = Double.parseDouble(fly);
            mc.player.motionY = 0.0;
            mc.player.motionZ = 0.0;
        }

        // .water=<depth> fills the area around the player with water that deep above their feet, to look at underwater rendering.
        String water = System.getProperty("embeddiumlegacy.devAutoWorld.water");
        if (water != null && !this.watered && this.ticks > 90 && mc.getIntegratedServer() != null) {
            this.watered = true;
            final net.minecraft.util.math.BlockPos base = new net.minecraft.util.math.BlockPos(mc.player.posX, mc.player.posY, mc.player.posZ);
            final int depth = Integer.parseInt(water);
            mc.getIntegratedServer().addScheduledTask(() -> {
                net.minecraft.world.WorldServer world = mc.getIntegratedServer().worlds[0];
                for (int dx = -10; dx <= 10; dx++) {
                    for (int dz = -10; dz <= 10; dz++) {
                        for (int dy = 0; dy <= depth; dy++) {
                            world.setBlockState(base.add(dx, dy, dz), net.minecraft.init.Blocks.WATER.getDefaultState(), 2);
                        }
                    }
                }
            });
        }

        // .ocean=<y> moves the player to the nearest ocean, at that height (58 is a few blocks under the surface).
        String ocean = System.getProperty("embeddiumlegacy.devAutoWorld.ocean");
        if (ocean != null && !this.oceaned && this.ticks > 60 && mc.getIntegratedServer() != null) {
            this.oceaned = true;
            final double y = Double.parseDouble(ocean);
            mc.getIntegratedServer().addScheduledTask(() -> {
                net.minecraft.world.WorldServer world = mc.getIntegratedServer().worlds[0];
                net.minecraft.util.math.BlockPos found = world.getBiomeProvider().findBiomePosition(0, 0, 3000,
                        java.util.Arrays.asList(net.minecraft.init.Biomes.OCEAN, net.minecraft.init.Biomes.DEEP_OCEAN),
                        new java.util.Random(1L));
                if (found != null) {
                    LOGGER.info("Moving to the ocean at {}", found);
                    net.minecraft.entity.player.EntityPlayerMP player = mc.getIntegratedServer().getPlayerList().getPlayers().get(0);
                    player.setPositionAndUpdate(found.getX() + 0.5, y, found.getZ() + 0.5);
                } else {
                    LOGGER.warn("No ocean found");
                }
            });
        }

        // .home=1 puts the player back on the world spawn point (a saved world keeps wherever the last run left them).
        if (System.getProperty("embeddiumlegacy.devAutoWorld.home") != null && !this.homed && this.ticks > 30 && mc.getIntegratedServer() != null) {
            this.homed = true;
            mc.getIntegratedServer().addScheduledTask(() -> {
                net.minecraft.world.WorldServer world = mc.getIntegratedServer().worlds[0];
                net.minecraft.util.math.BlockPos homePos = world.getTopSolidOrLiquidBlock(world.getSpawnPoint());
                mc.getIntegratedServer().getPlayerList().getPlayers().get(0).setPositionAndUpdate(homePos.getX() + 0.5, homePos.getY(), homePos.getZ() + 0.5);
            });
        }


        // .border=1 moves the player to the nearest place where the grass colour changes sharply between two biomes.
        if (System.getProperty("embeddiumlegacy.devAutoWorld.border") != null && !this.bordered && this.ticks > 60 && mc.getIntegratedServer() != null) {
            this.bordered = true;
            mc.getIntegratedServer().addScheduledTask(() -> {
                net.minecraft.world.WorldServer world = mc.getIntegratedServer().worlds[0];
                net.minecraft.util.math.BlockPos spawnPos = world.getSpawnPoint();
                for (int d = 0; d < 1500; d += 2) {
                    for (int sign = -1; sign <= 1; sign += 2) {
                        int x = spawnPos.getX() + d * sign;
                        net.minecraft.util.math.BlockPos a = new net.minecraft.util.math.BlockPos(x, 64, spawnPos.getZ());
                        net.minecraft.util.math.BlockPos b = a.east(2);
                        int ca = world.getBiome(a).getGrassColorAtPos(a), cb = world.getBiome(b).getGrassColorAtPos(b);
                        int diff = Math.abs((ca >> 16 & 255) - (cb >> 16 & 255)) + Math.abs((ca >> 8 & 255) - (cb >> 8 & 255));
                        if (diff > 60) {
                            LOGGER.info("Biome border at {} (colour difference {})", a, diff);
                            net.minecraft.entity.player.EntityPlayerMP player = mc.getIntegratedServer().getPlayerList().getPlayers().get(0);
                            net.minecraft.util.math.BlockPos top = world.getTopSolidOrLiquidBlock(a);
                            player.setPositionAndUpdate(a.getX() + 1.0, top.getY(), a.getZ() + 0.5);
                            return;
                        }
                    }
                }
                LOGGER.warn("No biome border found");
            });
        }

        // .shaders=off|on switches shaders at tick 200 the way the in-game toggle does (through Oculus, by reflection).
        String shaders = System.getProperty("embeddiumlegacy.devAutoWorld.shaders");
        if (shaders != null && this.ticks == 200) {
            try {
                Class.forName("net.coderbot.iris.Iris").getMethod("toggleShaders", Minecraft.class, boolean.class).invoke(null, mc, "on".equals(shaders));
                LOGGER.info("Toggled shaders {}", shaders);
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("Could not toggle shaders", e);
            }
        }

        String gui = System.getProperty("embeddiumlegacy.devAutoWorld.gui");
        if (gui != null && !this.guiOpened && this.ticks > 120) {
            this.guiOpened = true;
            if (gui.startsWith("class:")) {
                // Any screen with a (GuiScreen parent) constructor, e.g. class:net.coderbot.iris.gui.screen.ShaderPackScreen.
                try {
                    mc.displayGuiScreen((net.minecraft.client.gui.GuiScreen) Class.forName(gui.substring(6))
                            .getConstructor(net.minecraft.client.gui.GuiScreen.class).newInstance(new net.minecraft.client.gui.GuiIngameMenu()));
                } catch (ReflectiveOperationException e) {
                    LOGGER.warn("Could not open {}", gui, e);
                }
            } else if ("video".equals(gui)) {
                mc.displayGuiScreen(new org.taumc.celeritas.impl.gui.CeleritasVideoOptionsScreen(new net.minecraft.client.gui.GuiIngameMenu()));
            } else
            mc.displayGuiScreen("creative".equals(gui)
                    ? new net.minecraft.client.gui.inventory.GuiContainerCreative(mc.player)
                    : new net.minecraft.client.gui.inventory.GuiInventory(mc.player));
        }

        String pitch = System.getProperty("embeddiumlegacy.devAutoWorld.pitch");
        String yaw = System.getProperty("embeddiumlegacy.devAutoWorld.yaw");
        String time = System.getProperty("embeddiumlegacy.devAutoWorld.time");

        if (pitch != null) {
            mc.player.rotationPitch = mc.player.prevRotationPitch = Float.parseFloat(pitch);
        }
        String spin = System.getProperty("embeddiumlegacy.devAutoWorld.spin");
        if (spin != null && this.ticks > 100) {
            // .spin=<degrees per tick> turns the player slowly, so a burst of screenshots covers a range of directions.
            mc.player.rotationYaw += Float.parseFloat(spin);
            mc.player.prevRotationYaw = mc.player.rotationYaw;
        } else if (yaw != null) {
            mc.player.rotationYaw = mc.player.prevRotationYaw = Float.parseFloat(yaw);
        }
        if (time != null && mc.getIntegratedServer() != null) {
            for (net.minecraft.world.WorldServer world : mc.getIntegratedServer().worlds) {
                if (world != null) {
                    world.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
                    world.getGameRules().setOrCreateGameRule("doWeatherCycle", "false");
                    world.getWorldInfo().setRaining(false);
                    world.getWorldInfo().setThundering(false);
                    world.setWorldTime(Long.parseLong(time));
                }
            }
        }
    }
}
