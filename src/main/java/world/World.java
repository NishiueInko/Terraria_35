package world;

import world.block.AirBlock;
import world.block.Block;
import world.block.DirtBlock;
import world.block.GrassBlock;
import world.block.StoneBlock;
import world.entity.BunnyMob;
import world.entity.DroppedItem;
import world.entity.Mob;
import world.entity.Player;
import world.entity.SlimeMob;
import world.entity.ZombieMob;
import world.entity.WolfMob;
import world.time.WorldTime;
import world.wall.AirWall;
import world.wall.DirtWall;
import world.wall.StoneWall;
import world.wall.Wall;

/** Bản đồ cố định chứa lưới khối, tường nền, chu kỳ thời gian và Object Pool thực thể Zero-GC. */
public final class World {
    /** Số cột, số hàng và kích thước ô tính bằng pixel. */
    public static final int WIDTH = 400, HEIGHT = 150, TILE_SIZE = 32;
    /** Kích thước biên thế giới tính bằng pixel. */
    public static final int PIXEL_WIDTH = WIDTH * TILE_SIZE, PIXEL_HEIGHT = HEIGHT * TILE_SIZE;
    /** Dung lượng pool vật phẩm rơi, pool sinh vật và giới hạn sinh vật hoạt động đồng thời. */
    public static final int DROP_POOL_SIZE = 128, MOB_POOL_SIZE = 32, MAX_ACTIVE_MOBS = 12;
    /** Chu kỳ sinh quái (tick) và khoảng cách sinh/thu hồi tính theo ô. */
    private static final int SPAWN_INTERVAL = 150, SPAWN_MIN_TILES = 24, SPAWN_MAX_TILES = 42;
    private static final float DESPAWN_PIXELS = 65f * TILE_SIZE;

    private final byte[] tiles = new byte[WIDTH * HEIGHT];
    private final byte[] walls = new byte[WIDTH * HEIGHT];
    private final WorldTime time = new WorldTime();
    private final DroppedItem[] drops = new DroppedItem[DROP_POOL_SIZE];
    private final Mob[] mobPool = new Mob[MOB_POOL_SIZE];
    private long rngSeed = 0x9e3779b97f4a7c15L;
    private int spawnTimer;

    /** Sinh địa hình khối, tường nền tự nhiên và khởi tạo sẵn các Object Pool. */
    public World() {
        for (int x = 0; x < WIDTH; x++) {
            int surface = surfaceY(x);
            int depth = 4 + (int) (2 + 1.9 * Math.sin(x * 0.081 + 1.2));
            tiles[surface * WIDTH + x] = GrassBlock.ID;
            for (int y = surface + 1; y < HEIGHT; y++) {
                boolean dirt = y <= surface + depth;
                tiles[y * WIDTH + x] = dirt ? DirtBlock.ID : StoneBlock.ID;
                walls[y * WIDTH + x] = dirt ? DirtWall.ID : StoneWall.ID;
            }
        }
        for (int i = 0; i < DROP_POOL_SIZE; i++) {
            drops[i] = new DroppedItem();
        }
        for (int i = 0; i < 8; i++) {
            mobPool[i] = new BunnyMob();
            mobPool[8 + i] = new SlimeMob();
            mobPool[16 + i] = new ZombieMob();
            mobPool[24 + i] = new WolfMob();
        }
    }

    /** Tính mặt đất ban đầu từ các sóng dài và ngắn chồng lên nhau. */
    public int surfaceY(int x) {
        return (int) Math.round(58.5 + 8 * Math.sin(x * 0.033)
            + 3.5 * Math.sin(x * 0.082 + 2) + 2 * Math.sin(x * 0.157));
    }

    /** Kiểm tra tọa độ hợp lệ cho truy cập và tương tác. */
    public boolean contains(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    /** Coi phần ngoài bản đồ là đá để giữ biên rắn. */
    public byte getBlockId(int x, int y) {
        return contains(x, y) ? tiles[y * WIDTH + x] : StoneBlock.ID;
    }

    /** Lấy mã tường nền; ngoài biên trả tường đá dưới mặt đất và rỗng trên cao. */
    public byte getWallId(int x, int y) {
        if (contains(x, y)) {
            return walls[y * WIDTH + x];
        }
        int clampedX = Math.max(0, Math.min(WIDTH - 1, x));
        return y > surfaceY(clampedX) ? StoneWall.ID : AirWall.ID;
    }

    /** Tra tính rắn qua mẫu đối tượng dùng chung. */
    public boolean isSolid(int x, int y) {
        return Block.getById(getBlockId(x, y)).isSolid();
    }

    /** Đào khối bằng sức mạnh cuốc và rơi vật phẩm tại tâm ô. */
    public boolean mineBlock(int x, int y, int pickaxePower) {
        if (!contains(x, y)) {
            return false;
        }
        Block block = Block.getById(getBlockId(x, y));
        if (!block.isBreakable() || pickaxePower < block.requiredPower()) {
            return false;
        }
        tiles[y * WIDTH + x] = AirBlock.ID;
        spawnDrop((x + 0.5f) * TILE_SIZE, (y + 0.5f) * TILE_SIZE, block.lootItemId(), block.lootCount());
        return true;
    }

    /** Đặt khối rắn khi có điểm tựa (4 khối kề hoặc tường nền) và không đè Player/Mob sống. */
    public boolean placeBlock(int x, int y, byte blockId, Player player) {
        if (!contains(x, y) || blockId <= AirBlock.ID || blockId >= Block.count()
            || !Block.getById(blockId).isSolid() || isSolid(x, y) || !hasBlockSupport(x, y)
            || player.overlapsTile(x, y)) {
            return false;
        }
        for (int i = 0; i < MOB_POOL_SIZE; i++) {
            if (mobPool[i].isActive() && mobPool[i].overlapsTile(x, y)) {
                return false;
            }
        }
        tiles[y * WIDTH + x] = blockId;
        return true;
    }

    /** Đập tường nền lộ sáng (!isSolid) bằng búa và rơi vật phẩm tường. */
    public boolean mineWall(int x, int y, int hammerPower) {
        if (!contains(x, y) || isSolid(x, y)) {
            return false;
        }
        Wall wall = Wall.getById(getWallId(x, y));
        if (!wall.isBreakable() || hammerPower < wall.requiredPower()) {
            return false;
        }
        walls[y * WIDTH + x] = AirWall.ID;
        spawnDrop((x + 0.5f) * TILE_SIZE, (y + 0.5f) * TILE_SIZE, wall.lootItemId(), wall.lootCount());
        return true;
    }

    /** Đặt tường nền vào ô thoáng (!isSolid) còn trống khi có ít nhất 1 ô kề làm điểm tựa. */
    public boolean placeWall(int x, int y, byte wallId) {
        if (!contains(x, y) || isSolid(x, y) || wallId <= AirWall.ID || wallId > StoneWall.ID
            || getWallId(x, y) != AirWall.ID || !hasWallSupport(x, y)) {
            return false;
        }
        walls[y * WIDTH + x] = wallId;
        return true;
    }

    /** Sinh vật phẩm rơi: ưu tiên gộp trong bán kính 28 px, hết slot thì thu hồi cụm cũ nhất. */
    public void spawnDrop(float px, float py, byte itemId, int count) {
        if (itemId == Lootable.ITEM_NONE || count <= 0) {
            return;
        }
        int remaining = count;
        float mergeSq = DroppedItem.MERGE_RADIUS * DroppedItem.MERGE_RADIUS;
        for (int i = 0; i < DROP_POOL_SIZE && remaining > 0; i++) {
            DroppedItem d = drops[i];
            if (d.isActive() && d.itemId() == itemId && d.count() < Player.MAX_STACK) {
                float dx = d.centerX() - px;
                float dy = d.centerY() - py;
                if (dx * dx + dy * dy <= mergeSq) {
                    remaining = d.addCount(remaining, Player.MAX_STACK);
                }
            }
        }
        while (remaining > 0) {
            int slot = findDropSlot();
            int chunk = Math.min(remaining, Player.MAX_STACK);
            drops[slot].spawn(px, py, itemId, chunk);
            remaining -= chunk;
        }
    }

    /** Tìm slot rảnh trong pool vật phẩm rơi hoặc slot hoạt động lâu nhất để tái sử dụng. */
    private int findDropSlot() {
        int oldestIndex = 0;
        int maxAge = -1;
        for (int i = 0; i < DROP_POOL_SIZE; i++) {
            if (!drops[i].isActive()) {
                return i;
            }
            if (drops[i].ageTicks() > maxAge) {
                maxAge = drops[i].ageTicks();
                oldestIndex = i;
            }
        }
        return oldestIndex;
    }

    /** Quét vùng tấn công lên các Mob đang sống, rơi đồ và thu hồi Mob khi chết. */
    public int attackMobs(float boxX, float boxY, float boxW, float boxH,
            int damage, float knockbackX, float knockbackY) {
        int hits = 0;
        for (int i = 0; i < MOB_POOL_SIZE; i++) {
            Mob mob = mobPool[i];
            if (mob.isActive() && mob.overlapsBox(boxX, boxY, boxW, boxH)
                && mob.takeDamage(damage, knockbackX, knockbackY)) {
                hits++;
                if (mob.isDead()) {
                    spawnDrop(mob.centerX(), mob.centerY(), mob.lootItemId(), mob.lootCount());
                    mob.deactivate();
                }
            }
        }
        return hits;
    }

    /** Cập nhật thời gian, sinh/thu hồi Mob, va chạm chiến đấu và vật phẩm rơi mỗi tick. */
    public void updateWorld(Player player) {
        time.tick();
        int activeMobs = 0;
        for (int i = 0; i < MOB_POOL_SIZE; i++) {
            Mob mob = mobPool[i];
            if (!mob.isActive()) {
                continue;
            }
            if (Math.abs(mob.centerX() - player.centerX()) > DESPAWN_PIXELS) {
                mob.deactivate();
                continue;
            }
            mob.update(this, player);
            int damage = mob.effectiveContactDamage();
            if (damage > 0 && mob.overlapsEntity(player)) {
                float kx = player.centerX() >= mob.centerX() ? 4.5f : -4.5f;
                player.takeDamage(damage, kx, -3.5f);
            }
            activeMobs++;
        }
        if (player.isDead()) {
            player.respawn(this);
        }
        if (++spawnTimer >= SPAWN_INTERVAL) {
            spawnTimer = 0;
            if (activeMobs < MAX_ACTIVE_MOBS) {
                trySpawnMob(player);
            }
        }
        for (int i = 0; i < DROP_POOL_SIZE; i++) {
            if (drops[i].isActive()) {
                drops[i].update(this, player, Player.MAX_STACK);
            }
        }
    }

    /** Thử sinh một Mob phù hợp pha thời gian trên mặt đất cách người chơi 24..42 ô. */
    private void trySpawnMob(Player player) {
        byte mobId = time.phase().selectSpawnMobId(nextInt(100));
        Mob candidate = null;
        for (int i = 0; i < MOB_POOL_SIZE; i++) {
            if (!mobPool[i].isActive() && mobPool[i].mobTypeId() == mobId) {
                candidate = mobPool[i];
                break;
            }
        }
        if (candidate == null) {
            return;
        }
        int side = nextInt(2) == 0 ? -1 : 1;
        int dist = SPAWN_MIN_TILES + nextInt(SPAWN_MAX_TILES - SPAWN_MIN_TILES + 1);
        int playerCol = (int) (player.centerX() / TILE_SIZE);
        int col = playerCol + side * dist;
        if (col < 2 || col >= WIDTH - 2) {
            col = playerCol - side * dist;
            if (col < 2 || col >= WIDTH - 2) {
                return;
            }
        }
        for (int row = 2; row < HEIGHT; row++) {
            if (isSolid(col, row) && !isSolid(col, row - 1) && !isSolid(col, row - 2)) {
                candidate.spawnAt(col * TILE_SIZE + (TILE_SIZE - candidate.width()) * 0.5f,
                    row * TILE_SIZE - candidate.height());
                return;
            }
        }
    }

    /** Kiểm tra có khối trạm blockId nằm trong bán kính radius ô quanh tâm người chơi hay không. */
    public boolean hasNearbyBlock(Player player, byte blockId, int radius) {
        int cx = (int) (player.centerX() / TILE_SIZE);
        int cy = (int) (player.centerY() / TILE_SIZE);
        int minX = Math.max(0, cx - radius), maxX = Math.min(WIDTH - 1, cx + radius);
        int minY = Math.max(0, cy - radius), maxY = Math.min(HEIGHT - 1, cy + radius);
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                if (tiles[y * WIDTH + x] == blockId) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Bộ sinh số giả ngẫu nhiên xorshift64 Zero-GC trả giá trị nguyên trong 0..bound-1. */
    private int nextInt(int bound) {
        long z = rngSeed;
        z ^= z << 13;
        z ^= z >>> 7;
        z ^= z << 17;
        rngSeed = z;
        return Math.floorMod((int) z, bound);
    }

    /** Kiểm tra điểm tựa cho khối: 4 khối rắn kề bên hoặc chính bức tường nền tại ô. */
    private boolean hasBlockSupport(int x, int y) {
        return getWallId(x, y) != AirWall.ID
            || (y > 0 && isSolid(x, y - 1)) || (x < WIDTH - 1 && isSolid(x + 1, y))
            || (y < HEIGHT - 1 && isSolid(x, y + 1)) || (x > 0 && isSolid(x - 1, y));
    }

    /** Kiểm tra điểm tựa cho tường nền từ 4 ô kề có khối rắn hoặc tường nền. */
    private boolean hasWallSupport(int x, int y) {
        return (y > 0 && (isSolid(x, y - 1) || getWallId(x, y - 1) != AirWall.ID))
            || (x < WIDTH - 1 && (isSolid(x + 1, y) || getWallId(x + 1, y) != AirWall.ID))
            || (y < HEIGHT - 1 && (isSolid(x, y + 1) || getWallId(x, y + 1) != AirWall.ID))
            || (x > 0 && (isSolid(x - 1, y) || getWallId(x - 1, y) != AirWall.ID));
    }

    /** Trả bộ đếm chu kỳ ngày/đêm của thế giới. */
    public WorldTime time() { return time; }

    /** Trả dung lượng pool vật phẩm rơi để duyệt chỉ số Zero-GC. */
    public int dropCapacity() { return DROP_POOL_SIZE; }

    /** Trả phần tử vật phẩm rơi tại chỉ số index. */
    public DroppedItem dropAt(int index) { return drops[index]; }

    /** Trả dung lượng pool sinh vật để duyệt chỉ số Zero-GC. */
    public int mobCapacity() { return MOB_POOL_SIZE; }

    /** Trả phần tử sinh vật tại chỉ số index. */
    public Mob mobAt(int index) { return mobPool[index]; }

    /** Trả chiều rộng pixel cho camera. */
    public int pixelWidth() { return PIXEL_WIDTH; }

    /** Trả chiều cao pixel cho camera. */
    public int pixelHeight() { return PIXEL_HEIGHT; }
}
