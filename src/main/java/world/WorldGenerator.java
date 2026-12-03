package world;

import java.util.Arrays;
import world.block.AirBlock;
import world.block.CactusBlock;
import world.block.DirtBlock;
import world.block.GrassBlock;
import world.block.HardenedSandBlock;
import world.block.IceBlock;
import world.block.OreBlock;
import world.block.SandBlock;
import world.block.SandstoneBlock;
import world.block.SnowBlock;
import world.block.SnowTreeTrunkBlock;
import world.block.StoneBlock;
import world.block.TreeTrunkBlock;
import world.wall.AirWall;
import world.wall.DirtWall;
import world.wall.HardenedSandWall;
import world.wall.IceWall;
import world.wall.SandstoneWall;
import world.wall.SnowWall;
import world.wall.StoneWall;

/** Bộ sinh địa hình theo hạt giống: mặt cỏ, hang động ngầm, quặng phân tầng và cây gỗ. */
final class WorldGenerator {
    private static final int[] ENTRANCE_OFFSETS = {-55, 45, 110};
    private static final long DEFAULT_GEN_SEED = 0x517cc1b727220a95L;
    private long seed;
    private final boolean useDefaultLayout;

    private WorldGenerator(long worldSeed) {
        this.useDefaultLayout = worldSeed == World.DEFAULT_SEED;
        long s = useDefaultLayout ? DEFAULT_GEN_SEED : (worldSeed ^ DEFAULT_GEN_SEED);
        this.seed = s == 0L ? DEFAULT_GEN_SEED : s;
    }

    /** Sinh toàn bộ lưới khối và tường nền từ hạt giống của thế giới. */
    static void generate(byte[] tiles, byte[] walls, World world) {
        new WorldGenerator(world.rngSeed()).run(tiles, walls, world);
    }

    private void run(byte[] tiles, byte[] walls, World world) {
        int w = World.WIDTH, h = World.HEIGHT;
        Arrays.fill(tiles, AirBlock.ID);
        Arrays.fill(walls, AirWall.ID);
        double depthPhase = useDefaultLayout ? 1.2 : nextInt(628) / 100.0;
        int[] surface = new int[w];
        for (int x = 0; x < w; x++) {
            int s = world.surfaceY(x);
            surface[x] = s;
            int depth = 4 + (int) (2 + 1.9 * Math.sin(x * 0.081 + depthPhase));
            byte biome = world.biomeAt(x);
            byte top = GrassBlock.ID, shallow = DirtBlock.ID, deep = StoneBlock.ID;
            byte shallowWall = DirtWall.ID, deepWall = StoneWall.ID;
            if (biome == World.BIOME_SNOW) {
                top = shallow = SnowBlock.ID;
                deep = IceBlock.ID;
                shallowWall = SnowWall.ID;
                deepWall = IceWall.ID;
            } else if (biome == World.BIOME_DESERT) {
                top = shallow = SandBlock.ID;
                deep = SandstoneBlock.ID;
                shallowWall = HardenedSandWall.ID;
                deepWall = SandstoneWall.ID;
            }
            tiles[s * w + x] = top;
            for (int y = s + 1; y < h; y++) {
                int index = y * w + x;
                if (y <= s + depth) {
                    tiles[index] = shallow;
                    walls[index] = shallowWall;
                } else if (biome == World.BIOME_DESERT && y <= s + depth + 10) {
                    tiles[index] = HardenedSandBlock.ID;
                    walls[index] = shallowWall;
                } else {
                    tiles[index] = deep;
                    walls[index] = deepWall;
                }
            }
        }
        carveCaves(tiles, surface);
        scatterOre(tiles, surface, OreBlock.COPPER_ID, 6, 140, 3, 6);
        scatterOre(tiles, surface, OreBlock.IRON_ID, 24, 100, 3, 5);
        scatterOre(tiles, surface, OreBlock.GOLD_ID, 50, 65, 2, 5);
        growTrees(tiles, surface);
        scatterOre(tiles, surface, OreBlock.AMETHYST_ID, 14, 70, 2, 4);
        scatterOre(tiles, surface, OreBlock.RUBY_ID, 40, 55, 2, 4);
    }

    /** Đục túi hang ngầm bằng 3 bước cellular automata và 3 cửa hang thông mặt đất. */
    private void carveCaves(byte[] tiles, int[] surface) {
        int w = World.WIDTH, h = World.HEIGHT, spawnX = w / 2;
        boolean[] cave = new boolean[w * h];
        boolean[] next = new boolean[w * h];
        for (int x = 6; x < w - 6; x++) {
            int minY = surface[x] + 9;
            for (int y = minY; y < h - 5; y++) {
                if (Math.abs(x - spawnX) <= 6 && y < surface[x] + 18) {
                    continue;
                }
                cave[y * w + x] = nextInt(100) < 46;
            }
        }
        for (int pass = 0; pass < 3; pass++) {
            for (int x = 6; x < w - 6; x++) {
                int minY = surface[x] + 9;
                for (int y = minY; y < h - 5; y++) {
                    if (Math.abs(x - spawnX) <= 6 && y < surface[x] + 18) {
                        next[y * w + x] = false;
                        continue;
                    }
                    int count = 0;
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if ((dx != 0 || dy != 0) && cave[(y + dy) * w + (x + dx)]) {
                                count++;
                            }
                        }
                    }
                    next[y * w + x] = count >= 4;
                }
            }
            boolean[] tmp = cave;
            cave = next;
            next = tmp;
        }
        for (int i = 0; i < cave.length; i++) {
            if (cave[i]) {
                tiles[i] = AirBlock.ID;
            }
        }
        for (int offset : ENTRANCE_OFFSETS) {
            int shifted = useDefaultLayout ? offset : offset + nextInt(41) - 20;
            int startX = Math.max(16, Math.min(w - 17, spawnX + shifted));
            if (Math.abs(startX - spawnX) < 16) {
                startX = spawnX + (shifted < 0 ? -16 : 16);
            }
            int dir = shifted < 0 ? -1 : 1;
            int startY = surface[startX];
            for (int step = 0; step < 16; step++) {
                int cx = startX + dir * (step / 2);
                int cy = startY + step;
                if (cx > 5 && cx < w - 6 && cy < h - 6) {
                    tiles[cy * w + cx] = AirBlock.ID;
                    tiles[cy * w + cx + 1] = AirBlock.ID;
                }
            }
        }
    }

    /** Rải cụm quặng theo độ sâu từng cột, riêng Ruby chỉ thay khối đá. */
    private void scatterOre(byte[] tiles, int[] surface, byte oreId, int minDepth, int veins, int minSize, int maxSize) {
        int w = World.WIDTH, h = World.HEIGHT;
        for (int v = 0; v < veins; v++) {
            int x = 4 + nextInt(w - 8);
            int minY = surface[x] + minDepth;
            if (minY >= h - 5) {
                continue;
            }
            int y = minY + nextInt(h - 5 - minY);
            int size = minSize + nextInt(maxSize - minSize + 1);
            for (int s = 0; s < size; s++) {
                if (x >= 2 && x < w - 2 && y >= surface[x] + minDepth && y < h - 4) {
                    byte cur = tiles[y * w + x];
                    if (cur == StoneBlock.ID || (oreId != OreBlock.RUBY_ID
                            && (cur == DirtBlock.ID || cur == IceBlock.ID || cur == SandstoneBlock.ID))) {
                        tiles[y * w + x] = oreId;
                    }
                }
                int dir = nextInt(4);
                x += dir == 0 ? 1 : dir == 1 ? -1 : 0;
                y += dir == 2 ? 1 : dir == 3 ? -1 : 0;
            }
        }
    }

    /** Sinh cây gỗ cao 4..7 ô trên mặt cỏ, tránh vùng spawn và cách nhau tối thiểu 5 ô. */
    private void growTrees(byte[] tiles, int[] surface) {
        int w = World.WIDTH, spawnX = w / 2, lastTreeX = -10;
        for (int x = 6; x <= w - 6; x++) {
            if (Math.abs(x - spawnX) <= 4 || x - lastTreeX < 5) {
                continue;
            }
            int s = surface[x];
            byte vegetation = switch (tiles[s * w + x]) {
                case GrassBlock.ID -> TreeTrunkBlock.ID;
                case SnowBlock.ID -> SnowTreeTrunkBlock.ID;
                case SandBlock.ID -> CactusBlock.ID;
                default -> AirBlock.ID;
            };
            if (vegetation == SnowTreeTrunkBlock.ID && x > World.SNOW_END - 4) continue;
            if (vegetation == CactusBlock.ID && (x < World.DESERT_START + 4 || x - lastTreeX < 6)) continue;
            if (vegetation != AirBlock.ID && tiles[(s - 1) * w + x] == AirBlock.ID && nextInt(100) < 22) {
                int height = vegetation == CactusBlock.ID ? 2 + nextInt(3) : 4 + nextInt(4);
                for (int dy = 1; dy <= height && s - dy > 1; dy++) {
                    tiles[(s - dy) * w + x] = vegetation;
                }
                lastTreeX = x;
            }
        }
    }

    /** Bộ sinh số giả ngẫu nhiên xorshift64 xác định. */
    private int nextInt(int bound) {
        long z = seed;
        z ^= z << 13;
        z ^= z >>> 7;
        z ^= z << 17;
        seed = z;
        return Math.floorMod((int) z, bound);
    }
}
