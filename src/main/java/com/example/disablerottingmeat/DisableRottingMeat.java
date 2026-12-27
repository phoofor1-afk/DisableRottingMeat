package com.example.disablerottingmeat;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelChunkEvent;

/**
 * NeoForge 1.21.1 companion mod for TheBigThree.
 *
 * Prevents normal placement events and clears existing corpse blocks as
 * their chunks are loaded. See README for the important limitation about
 * direct programmatic setBlock calls inside another mod.
 */
@Mod(DisableRottingMeat.MOD_ID)
public final class DisableRottingMeat {
    public static final String MOD_ID = "disable_rotting_meat";
    private static final ResourceLocation TARGET =
            ResourceLocation.fromNamespaceAndPath("thebigthree", "corpse_block");

    public DisableRottingMeat() {
    }

    @EventBusSubscriber(modid = MOD_ID, bus = EventBusSubscriber.Bus.GAME)
    public static final class Events {
        private record Pending(ServerLevel level, ChunkPos pos, int tries) {}

        // Changing blocks inside the chunk load event can hang the server,
        // so chunks are queued and cleaned on the next server tick.
        private static final Queue<Pending> QUEUE = new ConcurrentLinkedQueue<>();

        @SubscribeEvent
        public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
            if (isTarget(event.getPlacedBlock().getBlock())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onChunkLoad(LevelChunkEvent.Load event) {
            if (event.getLevel() instanceof ServerLevel level) {
                QUEUE.add(new Pending(level, event.getChunk().getPos(), 0));
            }
        }

        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            for (int i = QUEUE.size(); i > 0; i--) {
                Pending next = QUEUE.poll();
                if (next == null) {
                    break;
                }
                LevelChunk chunk = next.level().getChunkSource().getChunkNow(next.pos().x, next.pos().z);
                if (chunk != null) {
                    clean(next.level(), chunk);
                } else if (next.tries() < 100) {
                    QUEUE.add(new Pending(next.level(), next.pos(), next.tries() + 1));
                }
            }
        }

        @SubscribeEvent
        public static void onServerStopped(ServerStoppedEvent event) {
            QUEUE.clear();
        }

        private static void clean(ServerLevel level, LevelChunk chunk) {
            LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                LevelChunkSection section = sections[i];
                if (!section.maybeHas(state -> isTarget(state.getBlock()))) {
                    continue;
                }
                int baseY = SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(i));
                for (int x = 0; x < 16; x++) {
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            if (isTarget(section.getBlockState(x, y, z).getBlock())) {
                                BlockPos pos = new BlockPos(chunk.getPos().getMinBlockX() + x,
                                        baseY + y, chunk.getPos().getMinBlockZ() + z);
                                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                            }
                        }
                    }
                }
            }
        }

        private static boolean isTarget(net.minecraft.world.level.block.Block block) {
            return TARGET.equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block));
        }
    }
}
