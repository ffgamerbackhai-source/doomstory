package com.doomstory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Arrays;

/**
 * All the sets: house, half-built castle (with the cake pit inside) and statue site.
 * The house origin is the anchor; everything else is placed relative to it.
 */
public class House {
    /** 2 = send to client, 16 = don't recalculate shapes (keeps stairs and doors as saved). */
    public static final int FLAGS = 2 | 16;
    public static final int ROOF_Y = 5;

    public enum Part {
        HOUSE("house", new Vec3i(16, 12, 14)),
        CASTLE("castle", new Vec3i(33, 22, 30)),
        STATUE("statue_site", new Vec3i(32, 100, 12));

        public final String id;
        public final Vec3i size;

        Part(String id, Vec3i size) {
            this.id = id;
            this.size = size;
        }

        /** North-west bottom corner. Castle and statue sit on the ground found at /doom build. */
        public BlockPos origin(Data d) {
            return switch (this) {
                case HOUSE -> d.origin;
                case CASTLE -> new BlockPos(d.origin.getX() + CASTLE_X, d.castleGround - FLOOR, d.origin.getZ() + CASTLE_Z);
                case STATUE -> new BlockPos(d.origin.getX() + STATUE_X, d.statueGround + 1, d.origin.getZ() + STATUE_Z);
            };
        }
    }

    public static final int CASTLE_X = 400, CASTLE_Z = -8, STATUE_X = 440, STATUE_Z = -4;
    /** Height of the castle floor inside its box; the layers below hold the pit. */
    public static final int FLOOR = 3;

    public static class Data extends SavedData {
        public BlockPos origin;
        /** Where the cake (and so the trap) is. Null = in front of the throne. */
        public BlockPos pit;
        public int castleGround, statueGround;
        /** True once a scene has changed the sets, even after quitting the world. */
        public boolean dirty;
        /** True once the sets of this version exist. */
        public boolean complete;

        static Data load(CompoundTag tag) {
            Data d = new Data();
            if (tag.contains("origin")) d.origin = BlockPos.of(tag.getLong("origin"));
            if (tag.contains("pit")) d.pit = BlockPos.of(tag.getLong("pit"));
            d.castleGround = tag.getInt("castleGround");
            d.statueGround = tag.getInt("statueGround");
            d.dirty = tag.getBoolean("dirty");
            d.complete = tag.getBoolean("v4");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (origin != null) tag.putLong("origin", origin.asLong());
            if (pit != null) tag.putLong("pit", pit.asLong());
            tag.putInt("castleGround", castleGround);
            tag.putInt("statueGround", statueGround);
            tag.putBoolean("dirty", dirty);
            tag.putBoolean("v4", complete);
            return tag;
        }
    }

    public static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "doomstory_house");
    }

    // ---------------------------------------------------------------- saving

    public static boolean save(ServerLevel level, Data data) {
        StructureTemplateManager manager = level.getServer().getStructureManager();
        boolean ok = true;
        for (Part part : new Part[]{Part.HOUSE, Part.CASTLE}) {
            ResourceLocation id = new ResourceLocation(DoomStory.MODID, part.id);
            StructureTemplate template = manager.getOrCreate(id);
            template.fillFromWorld(level, part.origin(data), part.size, false, Blocks.STRUCTURE_VOID);
            ok &= manager.save(id);
        }
        return ok;
    }

    public static void restore(ServerLevel level, Data data) {
        for (Part part : new Part[]{Part.HOUSE, Part.CASTLE}) {
            BlockPos at = part.origin(data);
            level.getServer().getStructureManager().get(new ResourceLocation(DoomStory.MODID, part.id))
                    .ifPresent(t -> t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.random, FLAGS));
        }
    }

    // ---------------------------------------------------------------- building

    public static void build(ServerLevel level, Data data) {
        data.castleGround = ground(level, data.origin.offset(CASTLE_X, 0, CASTLE_Z), 33, 30);
        data.statueGround = ground(level, data.origin.offset(STATUE_X, 0, STATUE_Z), 32, 12);
        data.pit = null;
        saveStatue(level, data);
        buildHouse(level, data.origin);
        buildCastle(level, Part.CASTLE.origin(data));
        clearStatue(level, data);
        BlockPos pad = Part.STATUE.origin(data).below();
        fill(level, pad, -1, 0, -1, 32, 0, 12, Blocks.GRASS_BLOCK.defaultBlockState());
        foundation(level, pad, 32, 12);
        save(level, data);
    }

    /** Middle height of the natural ground under an area, ignoring anything built on it. */
    private static int ground(ServerLevel level, BlockPos corner, int width, int depth) {
        int[] heights = new int[25];
        for (int i = 0; i < 25; i++) {
            int x = corner.getX() + (i % 5) * (width - 1) / 4;
            int z = corner.getZ() + (i / 5) * (depth - 1) / 4;
            level.getChunk(x >> 4, z >> 4); // load it, or the height is unknown
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(
                    x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            while (p.getY() > level.getMinBuildHeight() + 3 && !natural(level.getBlockState(p))) p.move(Direction.DOWN);
            heights[i] = p.getY();
        }
        Arrays.sort(heights);
        return heights[12];
    }

    private static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.BEDROCK);
    }

    /** Fills the gap under a set when the land is lower than the set. */
    private static void foundation(ServerLevel level, BlockPos corner, int width, int depth) {
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                for (int y = 1; y <= 16; y++) {
                    BlockPos p = corner.offset(x, -y, z);
                    if (p.getY() < level.getMinBuildHeight() || !level.getBlockState(p).canBeReplaced()) break;
                    level.setBlock(p, Blocks.DIRT.defaultBlockState(), FLAGS);
                }
            }
        }
    }

    /** The first cake on the castle floor, or null. */
    public static BlockPos findCake(ServerLevel level, Data data) {
        BlockPos o = Part.CASTLE.origin(data);
        for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
            for (int x = 0; x < Part.CASTLE.size.getX(); x++) {
                for (int z = 0; z < Part.CASTLE.size.getZ(); z++) {
                    if (level.getBlockState(o.offset(x, y, z)).is(Blocks.CAKE)) return o.offset(x, y, z);
                }
            }
        }
        return null;
    }

    private static void set(ServerLevel level, BlockPos o, int x, int y, int z, BlockState state) {
        level.setBlock(o.offset(x, y, z), state, FLAGS);
    }

    private static void fill(ServerLevel level, BlockPos o, int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++) set(level, o, x, y, z, s);
    }

    private static void clear(ServerLevel level, BlockPos o, Vec3i size) {
        fill(level, o, 0, 0, 0, size.getX() - 1, size.getY() - 1, size.getZ() - 1, Blocks.AIR.defaultBlockState());
    }

    private static void buildHouse(ServerLevel level, BlockPos o) {
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState wall = Blocks.BIRCH_PLANKS.defaultBlockState();
        BlockState log = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState glass = Blocks.GLASS.defaultBlockState();

        clear(level, o, Part.HOUSE.size);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 14; z++) {
                boolean path = (x == 7 || x == 8) && z >= 11;
                set(level, o, x, 0, z, (path ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK).defaultBlockState());
            }
        }
        for (int x = 2; x <= 13; x++) {
            for (int z = 2; z <= 10; z++) {
                set(level, o, x, 0, z, planks);
                boolean edgeX = x == 2 || x == 13;
                boolean edgeZ = z == 2 || z == 10;
                if (!edgeX && !edgeZ) continue;
                for (int y = 1; y <= 4; y++) {
                    BlockState s = (edgeX && edgeZ) ? log : (y == 1 ? stone : wall);
                    boolean front = z == 10 && (x == 4 || x == 5 || x == 10 || x == 11);
                    boolean side = edgeX && (z == 5 || z == 7);
                    if ((front || side) && (y == 2 || y == 3)) s = glass;
                    set(level, o, x, y, z, s);
                }
            }
        }
        door(level, o, 7, 10, DoorHingeSide.LEFT);
        door(level, o, 8, 10, DoorHingeSide.RIGHT);
        set(level, o, 3, 1, 3, Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, o, 4, 1, 3, Blocks.FURNACE.defaultBlockState());
        set(level, o, 12, 1, 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, o, 12, 2, 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, o, 3, 1, 9, Blocks.GLOWSTONE.defaultBlockState());
        set(level, o, 12, 1, 9, Blocks.GLOWSTONE.defaultBlockState());
        for (int x : new int[]{1, 14}) {
            set(level, o, x, 1, 12, Blocks.OAK_FENCE.defaultBlockState());
            set(level, o, x, 2, 12, Blocks.LANTERN.defaultBlockState());
        }
        for (int z = 1; z <= 11; z++) {
            int y = ROOF_Y + 5 - Math.abs(z - 6);
            BlockState roof = z == 6 ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                    : Blocks.DARK_OAK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, z < 6 ? Direction.SOUTH : Direction.NORTH);
            for (int x = 1; x <= 14; x++) set(level, o, x, y, z, roof);
            if (z >= 2 && z <= 10) {
                for (int gy = ROOF_Y; gy < y; gy++) {
                    set(level, o, 2, gy, z, wall);
                    set(level, o, 13, gy, z, wall);
                }
            }
        }
    }

    private static void door(ServerLevel level, BlockPos o, int x, int z, DoorHingeSide hinge) {
        BlockState base = Blocks.OAK_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.NORTH)
                .setValue(DoorBlock.HINGE, hinge)
                .setValue(DoorBlock.OPEN, true);
        set(level, o, x, 1, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(level, o, x, 2, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Half-built castle standing on the ground. Floor blocks are at y = 3. */
    private static void buildCastle(ServerLevel level, BlockPos o) {
        BlockState brick = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState cracked = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();

        clear(level, o, Part.CASTLE.size);
        fill(level, o, 0, 0, 0, 32, 2, 29, Blocks.DIRT.defaultBlockState());
        fill(level, o, 0, 3, 0, 32, 3, 29, Blocks.GRASS_BLOCK.defaultBlockState());
        fill(level, o, 2, 3, 2, 30, 3, 24, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        fill(level, o, 13, 3, 25, 19, 3, 29, Blocks.STONE_BRICKS.defaultBlockState()); // path to the gate
        foundation(level, o, 33, 30);

        for (int x = 2; x <= 30; x++) {
            column(level, o, x, 2, 7 + (x % 7 == 0 ? 1 : 0), brick, cracked);
            if (x < 13 || x > 19) column(level, o, x, 24, 2 + (x * 3 % 4), brick, cracked);
        }
        for (int z = 3; z <= 23; z++) {
            column(level, o, 2, z, 4 + (z * 5 % 3), brick, cracked);
            column(level, o, 30, z, 2 + (z * 7 % 4), brick, cracked);
        }
        tower(level, o, 0, 0, 14, true);
        tower(level, o, 28, 0, 9, false);
        tower(level, o, 0, 22, 8, false);
        tower(level, o, 28, 22, 6, false);
        for (int y = 4; y <= 8; y++) {
            set(level, o, 27, y, 6, Blocks.SCAFFOLDING.defaultBlockState());
            set(level, o, 27, y, 9, Blocks.SCAFFOLDING.defaultBlockState());
        }

        // Throne, carpet and lights
        fill(level, o, 14, 4, 3, 18, 4, 5, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        fill(level, o, 15, 5, 3, 17, 8, 3, Blocks.RED_WOOL.defaultBlockState());
        set(level, o, 15, 5, 4, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, o, 17, 5, 4, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, o, 16, 9, 3, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int z = 6; z <= 24; z++) set(level, o, 16, 4, z, Blocks.RED_CARPET.defaultBlockState());
        for (int z = 5; z <= 21; z += 8) {
            for (int x : new int[]{6, 26}) set(level, o, x, 3, z, Blocks.SEA_LANTERN.defaultBlockState());
        }
    }

    private static void column(ServerLevel level, BlockPos o, int x, int z, int height, BlockState a, BlockState b) {
        for (int y = 4; y < 4 + height; y++) {
            set(level, o, x, y, z, (x * 31 + y * 17 + z * 13) % 6 == 0 ? b : a);
        }
    }

    private static void tower(ServerLevel level, BlockPos o, int x0, int z0, int height, boolean finished) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                if (!edge) continue;
                int top = finished ? height + 3 : height + 3 - ((x + z) % 3);
                for (int y = 4; y <= top; y++) set(level, o, x0 + x, y, z0 + z, Blocks.STONE_BRICKS.defaultBlockState());
                if (finished && (x + z) % 2 == 0) {
                    set(level, o, x0 + x, top + 1, z0 + z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
            }
        }
    }

    // ---------------------------------------------------------------- the statue you build yourself

    private static final ResourceLocation MY_STATUE = new ResourceLocation(DoomStory.MODID, "statue_mine");

    /** Smallest box {min, max} around the blocks in the statue area, or null if it is empty. */
    public static BlockPos[] statueBounds(ServerLevel level, Data data) {
        BlockPos o = Part.STATUE.origin(data);
        int x1 = 999, y1 = 999, z1 = 999, x2 = -1, y2 = -1, z2 = -1;
        for (int x = 0; x < Part.STATUE.size.getX(); x++) {
            for (int y = 0; y < Part.STATUE.size.getY(); y++) {
                for (int z = 0; z < Part.STATUE.size.getZ(); z++) {
                    if (level.getBlockState(o.offset(x, y, z)).isAir()) continue;
                    x1 = Math.min(x1, x);
                    y1 = Math.min(y1, y);
                    z1 = Math.min(z1, z);
                    x2 = Math.max(x2, x);
                    y2 = Math.max(y2, y);
                    z2 = Math.max(z2, z);
                }
            }
        }
        return x2 < 0 ? null : new BlockPos[]{o.offset(x1, y1, z1), o.offset(x2, y2, z2)};
    }

    /** Keeps a copy of your statue so the explosion can be retaken. Does nothing if the area is empty. */
    public static void saveStatue(ServerLevel level, Data data) {
        if (statueBounds(level, data) == null) return;
        StructureTemplateManager manager = level.getServer().getStructureManager();
        manager.getOrCreate(MY_STATUE)
                .fillFromWorld(level, Part.STATUE.origin(data), Part.STATUE.size, false, Blocks.STRUCTURE_VOID);
        manager.save(MY_STATUE);
    }

    public static void restoreStatue(ServerLevel level, Data data) {
        BlockPos at = Part.STATUE.origin(data);
        level.getServer().getStructureManager().get(MY_STATUE)
                .ifPresent(t -> t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.random, FLAGS));
    }

    public static void clearStatue(ServerLevel level, Data data) {
        clear(level, Part.STATUE.origin(data), Part.STATUE.size);
    }
}
