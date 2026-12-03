package world;

import world.block.AirBlock;
import world.block.Block;
import world.block.CactusBlock;
import world.block.ChestBlock;
import world.block.DoorClosedBlock;
import world.block.DoorOpenBlock;
import world.block.Interactable;
import world.block.PlatformBlock;
import world.block.SandBlock;
import world.block.SnowTreeTrunkBlock;
import world.block.StoneBlock;
import world.block.ToolType;
import world.block.TorchBlock;
import world.block.TreeTrunkBlock;
import world.entity.BunnyMob;
import world.entity.BossMob;
import world.entity.CaveBatMob;
import world.entity.DarkCasterMob;
import world.entity.DemonEyeMob;
import world.entity.DeerclopsBoss;
import world.entity.DesertScourgeBoss;
import world.entity.DroppedItem;
import world.entity.EyeOfCthulhuBoss;
import world.entity.IceSlimeMob;
import world.entity.Mob;
import world.entity.Player;
import world.entity.ProjectilePool;
import world.entity.SandSlimeMob;
import world.entity.SlimeMob;
import world.entity.SpikedIceSlimeMob;
import world.entity.ZombieMob;
import world.entity.WolfMob;
import world.item.Item;
import world.time.TimePhase;
import world.time.WorldTime;
import world.wall.AirWall;
import world.wall.StoneWall;
import world.wall.Wall;

/** Bản đồ cố định chứa lưới khối, tường nền, chu kỳ thời gian và Object Pool thực thể Zero-GC. */
public final class World {
    public interface EventListener {
        default void onBlockHit(int tx, int ty, byte blockId, boolean broken) {}
        default void onEntityDamaged(float x, float y, int amount, boolean isPlayer, boolean isBoss) {}
        default void onEntityHealed(float x, float y, int amount) {}
        default void onMobKilled(float x, float y, byte mobTypeId) {}
        default void onBossRoar(float x, float y) {}
        default void onBossDefeated(float x, float y) {}
        default void onDoubleJump(float x, float y) {}
        default void onHookShot(float x, float y) {}
        default void onHookLatch(float x, float y) {}
    }

    /** Số cột, số hàng và kích thước ô tính bằng pixel. */
    public static final int WIDTH = 400, HEIGHT = 150, TILE_SIZE = 32;
    public static final int SNOW_END = 96, DESERT_START = 304;
    public static final byte BIOME_FOREST = 0, BIOME_SNOW = 1, BIOME_DESERT = 2;
    public static final byte BOSS_EYE = 0, BOSS_DEERCLOPS = 1, BOSS_DESERT_SCOURGE = 2;
    /** Kích thước biên thế giới tính bằng pixel. */
    public static final int PIXEL_WIDTH = WIDTH * TILE_SIZE, PIXEL_HEIGHT = HEIGHT * TILE_SIZE;
    /** Dung lượng pool vật phẩm rơi, pool sinh vật, giới hạn sinh vật hoạt động và pool rương. */
    public static final int DROP_POOL_SIZE = 128, MOB_POOL_SIZE = 60, MAX_ACTIVE_MOBS = 14, CHEST_POOL_SIZE = 16;
    /** Chu kỳ sinh quái (tick) và khoảng cách sinh/thu hồi tính theo ô. */
    private static final int SPAWN_INTERVAL = 150, SPAWN_MIN_TILES = 24, SPAWN_MAX_TILES = 42;
    /** Khoảng cách sinh quái hang động tính theo ô. */
    private static final int CAVE_SPAWN_MIN_TILES = 16, CAVE_SPAWN_MAX_TILES = 30;
    private static final float DESPAWN_X = 65f * TILE_SIZE, DESPAWN_Y = 45f * TILE_SIZE;
    private static final float ACTIVE_HALF_W = 24f * TILE_SIZE, ACTIVE_HALF_H = 15f * TILE_SIZE;
    private static final int OFFSCREEN_DESPAWN_TICKS = 600;

    /** Bán kính mở sương mù (Fog of War) quanh người chơi tính theo ô. */
    public static final int FOG_REVEAL_RADIUS = 12;

    /** Hạt giống mặc định dùng cho khởi tạo xác định ban đầu. */
    static final long DEFAULT_SEED = 0x9e3779b97f4a7c15L;

    private final byte[] tiles = new byte[WIDTH * HEIGHT];
    private final byte[] walls = new byte[WIDTH * HEIGHT];
    private final boolean[] explored = new boolean[WIDTH * HEIGHT];
    private final WorldTime time = new WorldTime();
    private final LightMap lightMap = new LightMap();
    private final DroppedItem[] drops = new DroppedItem[DROP_POOL_SIZE];
    private final Mob[] mobPool = new Mob[MOB_POOL_SIZE];
    private final EyeOfCthulhuBoss boss = new EyeOfCthulhuBoss();
    private final DeerclopsBoss deerclopsBoss = new DeerclopsBoss();
    private final DesertScourgeBoss desertScourgeBoss = new DesertScourgeBoss();
    private final BossMob[] bosses = {boss, deerclopsBoss, desertScourgeBoss};
    private final ProjectilePool projectiles = new ProjectilePool();
    private final ChestStorage[] chests = new ChestStorage[CHEST_POOL_SIZE];
    private int activeChestIndex = -1;
    private long rngSeed = DEFAULT_SEED;
    private double surfacePhase1, surfacePhase2, surfacePhase3;
    private int spawnTimer, tileVersion;
    private int miningX = -1, miningY = -1, miningDamage, miningMaxDamage, miningIdleTicks;
    private byte miningBlockId;
    private EventListener listener;

    public void setEventListener(EventListener listener) { this.listener = listener; }

    public void notifyPlayerHealed(Player player, int amount) {
        if (listener != null) listener.onEntityHealed(player.centerX(), player.y(), amount);
    }

    public void notifyDoubleJump(Player player) {
        if (listener != null) listener.onDoubleJump(player.centerX(), player.bottom());
    }

    public void notifyHookShot(Player player) {
        if (listener != null) listener.onHookShot(player.centerX(), player.centerY());
    }

    public void notifyHookLatch(float x, float y) {
        if (listener != null) listener.onHookLatch(x, y);
    }

    /** Sinh địa hình khối, tường nền tự nhiên và khởi tạo sẵn các Object Pool. */
    public World() {
        WorldGenerator.generate(tiles, walls, this);
        for (int i = 0; i < DROP_POOL_SIZE; i++) {
            drops[i] = new DroppedItem();
        }
        for (int i = 0; i < 8; i++) {
            mobPool[i] = new BunnyMob();
            mobPool[8 + i] = new SlimeMob();
            mobPool[16 + i] = new ZombieMob();
            mobPool[24 + i] = new WolfMob();
        }
        for (int i = 32; i < 38; i++) {
            mobPool[i] = new DemonEyeMob();
        }
        for (int i = 38; i < 43; i++) {
            mobPool[i] = new CaveBatMob();
        }
        for (int i = 43; i < 48; i++) {
            mobPool[i] = new DarkCasterMob();
        }
        for (int i = 0; i < 4; i++) {
            mobPool[48 + i] = new IceSlimeMob();
            mobPool[52 + i] = new SpikedIceSlimeMob();
            mobPool[56 + i] = new SandSlimeMob();
        }
        for (int i = 0; i < CHEST_POOL_SIZE; i++) {
            chests[i] = new ChestStorage();
        }
        lightMap.updateIfNeeded(this);
    }

    /** Tính mặt đất ban đầu từ các sóng dài và ngắn chồng lên nhau theo hạt giống thế giới. */
    public int surfaceY(int x) {
        return (int) Math.round(58.5 + 8 * Math.sin(x * 0.033 + surfacePhase1)
            + 3.5 * Math.sin(x * 0.082 + 2 + surfacePhase2)
            + 2 * Math.sin(x * 0.157 + surfacePhase3));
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

    /** Tra xem ô có phải sàn xuyên một chiều hay không. */
    public boolean isPlatform(int x, int y) {
        return Block.getById(getBlockId(x, y)).isPlatform();
    }

    public boolean hitBlock(int x, int y, int power, ToolType toolType) {
        if (x != miningX || y != miningY) clearMiningProgress();
        if (!contains(x, y) || power <= 0 || toolType == null) return false;
        byte id = getBlockId(x, y);
        Block block = Block.getById(id);
        int requiredPower = block.requiredPower();
        if (!block.isBreakable() || block.requiredTool() != toolType || power < requiredPower) return false;
        if (miningX == -1 || miningBlockId != id) {
            miningX = x;
            miningY = y;
            miningBlockId = id;
            miningDamage = 0;
            miningMaxDamage = requiredPower <= 5 ? 10 : requiredPower <= 10 ? 40 : requiredPower <= 20 ? 80 : 120;
        }
        miningIdleTicks = 0;
        if (power >= miningMaxDamage - miningDamage) return mineBlock(x, y, power, toolType);
        miningDamage += power;
        if (listener != null) listener.onBlockHit(x, y, id, false);
        return true;
    }

    public int miningTileX() { return miningX; }
    public int miningTileY() { return miningY; }
    public int miningCrackStage() {
        return miningX < 0 || getBlockId(miningX, miningY) != miningBlockId
            ? -1 : (miningDamage * 4 - 1) / miningMaxDamage;
    }

    private void clearMiningProgress() {
        miningX = miningY = -1;
        miningDamage = miningMaxDamage = miningIdleTicks = 0;
    }

    /** Đào khối bằng cuốc (giữ tương thích cho các lời gọi cũ). */
    public boolean mineBlock(int x, int y, int pickaxePower) {
        return mineBlock(x, y, pickaxePower, ToolType.PICKAXE);
    }

    /** Đào khối theo loại công cụ và sức mạnh; chặt thân cây sẽ đốn dây chuyền lên ngọn. */
    public boolean mineBlock(int x, int y, int power, ToolType toolType) {
        if (!contains(x, y) || toolType == null) {
            return false;
        }
        byte id = getBlockId(x, y);
        Block block = Block.getById(id);
        if (!block.isBreakable() || block.requiredTool() != toolType || power < block.requiredPower()) {
            return false;
        }
        if (id == TreeTrunkBlock.ID || id == SnowTreeTrunkBlock.ID || id == CactusBlock.ID) {
            int cy = y;
            while (cy >= 0 && tiles[cy * WIDTH + x] == id) {
                tiles[cy * WIDTH + x] = AirBlock.ID;
                spawnDrop((x + 0.5f) * TILE_SIZE, (cy + 0.5f) * TILE_SIZE, block.lootItemId(), block.lootCount());
                cy--;
            }
            markTilesChanged();
        } else if (id == DoorClosedBlock.ID || id == DoorOpenBlock.ID) {
            breakDoorPair(x, y);
        } else if (id == ChestBlock.ID) {
            breakChest(x, y);
        } else {
            tiles[y * WIDTH + x] = AirBlock.ID;
            spawnDrop((x + 0.5f) * TILE_SIZE, (y + 0.5f) * TILE_SIZE, block.lootItemId(), block.lootCount());
            markTilesChanged();
            breakUnsupportedNeighbors(x, y);
        }
        if (listener != null) listener.onBlockHit(x, y, id, true);
        return true;
    }

    /** Đặt khối vào ô trống theo quy tắc đa hình của khối rắn, đuốc, sàn, cửa 2 ô và rương. */
    public boolean placeBlock(int x, int y, byte blockId, Player player) {
        if (!contains(x, y) || blockId <= AirBlock.ID || blockId >= Block.count()
            || getBlockId(x, y) != AirBlock.ID) {
            return false;
        }
        if (blockId == DoorClosedBlock.ID) {
            if (!contains(x, y - 1) || getBlockId(x, y - 1) != AirBlock.ID || !isSolid(x, y + 1)
                || overlapsAnyEntity(x, y, player) || overlapsAnyEntity(x, y - 1, player)) {
                return false;
            }
            tiles[y * WIDTH + x] = DoorClosedBlock.ID;
            tiles[(y - 1) * WIDTH + x] = DoorClosedBlock.ID;
            markTilesChanged();
            return true;
        }
        if (blockId == ChestBlock.ID) {
            int slot = findFreeChestSlot();
            if (!isSolid(x, y + 1) || slot < 0) {
                return false;
            }
            chests[slot].activate(x, y);
            tiles[y * WIDTH + x] = ChestBlock.ID;
            markTilesChanged();
            return true;
        }
        if (blockId == PlatformBlock.ID) {
            if (!hasPlatformSupport(x, y)) {
                return false;
            }
            tiles[y * WIDTH + x] = PlatformBlock.ID;
            markTilesChanged();
            return true;
        }
        Block block = Block.getById(blockId);
        if (block.isSolid()) {
            if (!hasBlockSupport(x, y) || overlapsAnyEntity(x, y, player)) {
                return false;
            }
        } else if (blockId == TorchBlock.ID) {
            if (!hasBlockSupport(x, y)) {
                return false;
            }
        } else if (blockId == CactusBlock.ID) {
            byte support = getBlockId(x, y + 1);
            if (support != SandBlock.ID && support != CactusBlock.ID) {
                return false;
            }
        } else {
            return false;
        }
        tiles[y * WIDTH + x] = blockId;
        markTilesChanged();
        return true;
    }

    /** Đập tường nền tại ô AirBlock bằng búa và rơi vật phẩm tường. */
    public boolean mineWall(int x, int y, int hammerPower) {
        if (!contains(x, y) || getBlockId(x, y) != AirBlock.ID) {
            return false;
        }
        Wall wall = Wall.getById(getWallId(x, y));
        if (!wall.isBreakable() || hammerPower < wall.requiredPower()) {
            return false;
        }
        walls[y * WIDTH + x] = AirWall.ID;
        spawnDrop((x + 0.5f) * TILE_SIZE, (y + 0.5f) * TILE_SIZE, wall.lootItemId(), wall.lootCount());
        markTilesChanged();
        breakUnsupportedNeighbors(x, y);
        return true;
    }

    /** Đặt tường nền vào ô thoáng (!isSolid) còn trống khi có ít nhất 1 ô kề làm điểm tựa. */
    public boolean placeWall(int x, int y, byte wallId) {
        if (!contains(x, y) || isSolid(x, y) || wallId <= AirWall.ID || wallId >= Wall.count()
            || getWallId(x, y) != AirWall.ID || !hasWallSupport(x, y)) {
            return false;
        }
        walls[y * WIDTH + x] = wallId;
        markTilesChanged();
        return true;
    }

    /** Kiểm tra một ô có đang chồng lấp lên người chơi hoặc bất kỳ Mob sống nào hay không. */
    private boolean overlapsAnyEntity(int x, int y, Player player) {
        if (player != null && player.overlapsTile(x, y)) {
            return true;
        }
        for (int i = 0; i < MOB_POOL_SIZE; i++) {
            if (mobPool[i].isActive() && mobPool[i].overlapsTile(x, y)) {
                return true;
            }
        }
        return false;
    }

    /** Tự phá các khối phụ thuộc điểm tựa (như Đuốc) quanh ô (x, y) vừa bị đào. */
    private void breakUnsupportedNeighbors(int x, int y) {
        checkSupport(x, y);
        checkSupport(x, y - 1);
        checkSupport(x + 1, y);
        checkSupport(x, y + 1);
        checkSupport(x - 1, y);
    }

    /** Kiểm tra và phá khối phụ thuộc điểm tựa (Đuốc, Cửa, Rương) tại ô (nx, ny). */
    private void checkSupport(int nx, int ny) {
        if (!contains(nx, ny)) {
            return;
        }
        byte id = tiles[ny * WIDTH + nx];
        if (id == TorchBlock.ID && !hasBlockSupport(nx, ny)) {
            tiles[ny * WIDTH + nx] = AirBlock.ID;
            spawnDrop((nx + 0.5f) * TILE_SIZE, (ny + 0.5f) * TILE_SIZE, Lootable.ITEM_TORCH, 1);
            markTilesChanged();
        } else if ((id == DoorClosedBlock.ID || id == DoorOpenBlock.ID) && !isSolid(nx, doorBottomY(nx, ny) + 1)) {
            breakDoorPair(nx, ny);
        } else if (id == ChestBlock.ID && !isSolid(nx, ny + 1)) {
            breakChest(nx, ny);
        }
    }

    /** Kích hoạt tương tác chuột phải đa hình lên khối cài đặt Interactable. */
    public boolean interactBlock(int x, int y, Player player) {
        if (!contains(x, y)) {
            return false;
        }
        Block block = Block.getById(getBlockId(x, y));
        return block instanceof Interactable interactable && interactable.interact(this, player, x, y);
    }

    /** Đóng hoặc mở cặp 2 ô cửa cùng loại; từ chối đóng nếu Player hoặc Mob đang đứng trong khung cửa. */
    public boolean toggleDoor(int x, int y, Player player) {
        if (!contains(x, y)) {
            return false;
        }
        byte id = getBlockId(x, y);
        if (id != DoorClosedBlock.ID && id != DoorOpenBlock.ID) {
            return false;
        }
        int bottomY = doorBottomY(x, y);
        int topY = bottomY - 1;
        if (!contains(x, topY) || tiles[topY * WIDTH + x] != id || tiles[bottomY * WIDTH + x] != id) {
            return false;
        }
        if (id == DoorOpenBlock.ID
            && (overlapsAnyEntity(x, bottomY, player) || overlapsAnyEntity(x, topY, player))) {
            return false;
        }
        byte nextId = id == DoorClosedBlock.ID ? DoorOpenBlock.ID : DoorClosedBlock.ID;
        tiles[bottomY * WIDTH + x] = nextId;
        tiles[topY * WIDTH + x] = nextId;
        markTilesChanged();
        return true;
    }

    /** Bật/tắt bảng rương đang mở ứng với ô rương (x, y). */
    public boolean toggleChest(int x, int y) {
        int idx = findChestIndex(x, y);
        if (idx < 0) {
            return false;
        }
        activeChestIndex = activeChestIndex == idx ? -1 : idx;
        return true;
    }

    /** Đóng bảng rương đang mở nếu có. */
    public void closeChest() { activeChestIndex = -1; }

    /** Trả chỉ số rương đang mở trong pool (0..15) hoặc -1 nếu không mở rương. */
    public int activeChestIndex() { return activeChestIndex; }

    /** Tìm chỉ số rương trong pool theo tọa độ ô (x, y), trả -1 nếu không có. */
    public int findChestIndex(int x, int y) {
        for (int i = 0; i < CHEST_POOL_SIZE; i++) {
            if (chests[i].matches(x, y)) {
                return i;
            }
        }
        return -1;
    }

    /** Trả đối tượng ChestStorage tại chỉ số index trong pool. */
    public ChestStorage chestAt(int index) { return chests[index]; }

    /** Chuyển tối đa stack từ một ô túi vào rương; phần dư giữ nguyên ở ô nguồn. */
    public boolean transferPlayerToChest(Player player, int bagSlot, int chestIndex) {
        if (player == null || bagSlot < 0 || bagSlot >= Inventory.BAG_SIZE
            || chestIndex < 0 || chestIndex >= CHEST_POOL_SIZE || !chests[chestIndex].isActive()) {
            return false;
        }
        byte id = player.bagItemId(bagSlot);
        int count = player.bagCount(bagSlot);
        if (id == Lootable.ITEM_NONE || count <= 0) {
            return false;
        }
        Item item = Item.getById(id);
        int maxStack = item != null ? item.maxStack() : Player.MAX_STACK;
        int leftover = chests[chestIndex].deposit(id, count, maxStack);
        if (leftover == count) {
            return false;
        }
        player.setBagSlot(bagSlot, id, leftover);
        return true;
    }

    /** Chuyển tối đa stack từ một ô rương sang túi; phần dư giữ nguyên trong rương. */
    public boolean transferChestToPlayer(Player player, int chestIndex, int chestSlot) {
        if (player == null || chestIndex < 0 || chestIndex >= CHEST_POOL_SIZE
            || !chests[chestIndex].isActive() || chestSlot < 0 || chestSlot >= ChestStorage.SLOT_COUNT) {
            return false;
        }
        ChestStorage chest = chests[chestIndex];
        byte id = chest.itemId(chestSlot);
        int count = chest.count(chestSlot);
        if (id == Lootable.ITEM_NONE || count <= 0) {
            return false;
        }
        Item item = Item.getById(id);
        int maxStack = item != null ? item.maxStack() : Player.MAX_STACK;
        int leftover = player.pickupItem(id, count, maxStack);
        if (leftover == count) {
            return false;
        }
        chest.setSlot(chestSlot, id, leftover);
        return true;
    }

    /** Xác định hàng y của nửa dưới cửa dựa vào ô liền kề cùng mã cửa. */
    private int doorBottomY(int x, int y) {
        byte id = tiles[y * WIDTH + x];
        return contains(x, y + 1) && tiles[(y + 1) * WIDTH + x] == id ? y + 1 : y;
    }

    /** Phá trọn cặp 2 ô cửa và rơi đúng 1 vật phẩm cửa. */
    private void breakDoorPair(int x, int y) {
        byte id = tiles[y * WIDTH + x];
        int bottomY = doorBottomY(x, y);
        int topY = bottomY - 1;
        tiles[bottomY * WIDTH + x] = AirBlock.ID;
        if (contains(x, topY) && tiles[topY * WIDTH + x] == id) {
            tiles[topY * WIDTH + x] = AirBlock.ID;
        }
        spawnDrop((x + 0.5f) * TILE_SIZE, (bottomY + 0.5f) * TILE_SIZE, Lootable.ITEM_DOOR, 1);
        markTilesChanged();
        breakUnsupportedNeighbors(x, bottomY);
        if (contains(x, topY)) {
            breakUnsupportedNeighbors(x, topY);
        }
    }

    /** Phá rương, rơi toàn bộ đồ đang chứa, thu hồi slot pool và rơi 1 vật phẩm rương. */
    private void breakChest(int x, int y) {
        float cx = (x + 0.5f) * TILE_SIZE;
        float cy = (y + 0.5f) * TILE_SIZE;
        int idx = findChestIndex(x, y);
        if (idx >= 0) {
            ChestStorage chest = chests[idx];
            for (int i = 0; i < ChestStorage.SLOT_COUNT; i++) {
                if (chest.itemId(i) != Lootable.ITEM_NONE && chest.count(i) > 0) {
                    spawnDrop(cx, cy, chest.itemId(i), chest.count(i));
                }
            }
            chest.deactivate();
            if (activeChestIndex == idx) {
                activeChestIndex = -1;
            }
        }
        tiles[y * WIDTH + x] = AirBlock.ID;
        spawnDrop(cx, cy, Lootable.ITEM_CHEST, 1);
        markTilesChanged();
        breakUnsupportedNeighbors(x, y);
    }

    /** Tìm slot rảnh đầu tiên trong pool 16 rương, trả -1 nếu đã đầy. */
    private int findFreeChestSlot() {
        for (int i = 0; i < CHEST_POOL_SIZE; i++) {
            if (!chests[i].isActive()) {
                return i;
            }
        }
        return -1;
    }

    /** Kiểm tra điểm tựa cho sàn: 4 ô kề là khối rắn hoặc sàn khác, hoặc có tường nền. */
    private boolean hasPlatformSupport(int x, int y) {
        return hasBlockSupport(x, y)
            || (y > 0 && isPlatform(x, y - 1)) || (x < WIDTH - 1 && isPlatform(x + 1, y))
            || (y < HEIGHT - 1 && isPlatform(x, y + 1)) || (x > 0 && isPlatform(x - 1, y));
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

    public boolean damagePlayer(Player player, int damage, float knockbackX, float knockbackY) {
        int hpBefore = player.hp();
        if (!player.takeDamage(damage, knockbackX, knockbackY)) return false;
        if (listener != null) {
            listener.onEntityDamaged(player.centerX(), player.y(), hpBefore - player.hp(), true, false);
        }
        return true;
    }

    /** Gây sát thương lên một Mob thường, tự rơi đồ và thu hồi về pool nếu Mob chết. */
    public boolean damageMob(Mob mob, int damage, float knockbackX, float knockbackY) {
        int hpBefore = mob.hp();
        if (!mob.takeDamage(damage, knockbackX, knockbackY)) {
            return false;
        }
        if (listener != null) {
            listener.onEntityDamaged(mob.centerX(), mob.y(), hpBefore - mob.hp(), false, false);
        }
        if (mob.isDead()) {
            if (listener != null) listener.onMobKilled(mob.centerX(), mob.centerY(), mob.mobTypeId());
            spawnDrop(mob.centerX(), mob.centerY(), mob.lootItemId(), mob.lootCount());
            mob.deactivate();
        }
        return true;
    }

    /** Gây sát thương lên Boss đang giao chiến và rơi thưởng khi Boss bị hạ. */
    public boolean damageBoss(int damage, float knockbackX, float knockbackY, boolean playerAlive) {
        BossMob boss = activeBoss();
        if (boss == null || boss.isRetreating() || !playerAlive || (boss.requiresNight() && !time.phase().isNight())) {
            return false;
        }
        int hpBefore = boss.hp();
        boolean wasPhase2 = boss.isPhase2();
        if (!boss.takeDamage(damage, knockbackX, knockbackY)) {
            return false;
        }
        if (listener != null) {
            listener.onEntityDamaged(boss.centerX(), boss.y(), hpBefore - boss.hp(), false, true);
            if (!wasPhase2 && boss.isPhase2() && !boss.isDead()) {
                listener.onBossRoar(boss.centerX(), boss.centerY());
            }
        }
        if (boss.isDead()) {
            onBossDefeated();
        }
        return true;
    }

    /** Quét vùng tấn công lên các Mob đang sống, rơi đồ và thu hồi Mob khi chết. */
    public int attackMobs(float boxX, float boxY, float boxW, float boxH,
            int damage, float knockbackX, float knockbackY) {
        int hits = 0;
        for (int i = 0; i < MOB_POOL_SIZE; i++) {
            Mob mob = mobPool[i];
            if (mob.isActive() && mob.overlapsBox(boxX, boxY, boxW, boxH)
                && damageMob(mob, damage, knockbackX, knockbackY)) {
                hits++;
            }
        }
        BossMob boss = activeBoss();
        if (boss != null && boss.overlapsAttackBox(boxX, boxY, boxW, boxH)
                && damageBoss(damage, knockbackX, knockbackY, true)) {
            hits++;
        }
        return hits;
    }

    /** Triệu hồi Boss phía trên người chơi khi trời tối và chưa có Boss hoạt động. */
    public boolean summonBoss(Player player) {
        return summonBoss(player, BOSS_EYE);
    }

    public boolean summonBoss(Player player, byte bossType) {
        if (bossType < 0 || bossType >= bosses.length || player.isDead() || isBossActive()) {
            return false;
        }
        BossMob boss = bosses[bossType];
        byte requiredBiome = boss.requiredBiome();
        if ((boss.requiresNight() && !time.phase().isNight())
                || (requiredBiome >= 0 && requiredBiome != biomeAtPlayer(player))) {
            return false;
        }
        boss.summonAt(this, player);
        if (listener != null) listener.onBossRoar(boss.centerX(), boss.centerY());
        return true;
    }

    /** Rơi phần thưởng một lần khi Boss bị hạ trong trận rồi thu hồi Boss. */
    public void onBossDefeated() {
        BossMob boss = activeBoss();
        if (boss == null || !boss.isDead() || boss.isRetreating()) {
            return;
        }
        float x = boss.centerX(), y = boss.centerY();
        int col = (int) (x / TILE_SIZE), row = (int) (y / TILE_SIZE);
        int openRow = row;
        while (openRow > 0 && isSolid(col, openRow)) openRow--;
        if (openRow != row) y = (openRow + 0.5f) * TILE_SIZE;
        spawnDrop(x, y, boss.lootItemId(), boss.lootCount());
        boss.dropBonusLoot(this, x, y);
        boss.deactivate();
        if (listener != null) listener.onBossDefeated(x, y);
    }

    /** Cập nhật thời gian, sinh/thu hồi Mob, va chạm chiến đấu và vật phẩm rơi mỗi tick. */
    public void updateWorld(Player player) {
        if (miningX >= 0 && (++miningIdleTicks >= 120 || getBlockId(miningX, miningY) != miningBlockId)) {
            clearMiningProgress();
        }
        time.tick();
        projectiles.updateAll(this, player);
        int activeMobs = 0;
        for (int i = 0; i < MOB_POOL_SIZE; i++) {
            Mob mob = mobPool[i];
            if (!mob.isActive()) {
                continue;
            }
            float dx = Math.abs(mob.centerX() - player.centerX());
            float dy = Math.abs(mob.centerY() - player.centerY());
            if (dx > DESPAWN_X || dy > DESPAWN_Y
                || mob.tickOffscreen(dx > ACTIVE_HALF_W || dy > ACTIVE_HALF_H, OFFSCREEN_DESPAWN_TICKS)) {
                mob.deactivate();
                continue;
            }
            mob.update(this, player);
            damageOnContact(mob, player);
            activeMobs++;
        }
        BossMob boss = activeBoss();
        if (boss != null) {
            if (boss.shouldRetreat(this, player)) boss.startRetreat();
            boss.update(this, player);
            if (boss.isActive() && !boss.isRetreating() && boss.overlapsPlayer(player)) {
                float kx = player.centerX() >= boss.centerX() ? 4.5f : -4.5f;
                damagePlayer(player, boss.contactDamage(player), kx, -3.5f);
                if (player.isDead()) boss.startRetreat();
            }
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
            DroppedItem drop = drops[i];
            if (drop.isActive()) {
                Item item = Item.getById(drop.itemId());
                drop.update(this, player, item != null ? item.maxStack() : Player.MAX_STACK);
            }
        }
        boolean hasTorch = player.countItem(Lootable.ITEM_TORCH) > 0
            || player.inventory().cursorItemId() == Lootable.ITEM_TORCH;
        int torchX = hasTorch ? (int) (player.centerX() / TILE_SIZE) : -1;
        int torchY = hasTorch ? (int) (player.centerY() / TILE_SIZE) : -1;
        int torchEmit = hasTorch ? Block.getById(TorchBlock.ID).lightEmission() : 0;
        lightMap.updateIfNeeded(this, torchX, torchY, torchEmit);
    }

    /** Gây sát thương và đẩy người chơi ra xa sinh vật đang chạm. */
    private void damageOnContact(Mob mob, Player player) {
        int damage = mob.effectiveContactDamage();
        if (damage > 0 && mob.overlapsEntity(player)) {
            float kx = player.centerX() >= mob.centerX() ? 4.5f : -4.5f;
            damagePlayer(player, damage, kx, -3.5f);
        }
    }

    /** Thử sinh quái hang động hoặc quái mặt đất theo độ sâu và pha thời gian. */
    private void trySpawnMob(Player player) {
        int playerCol = (int) (player.centerX() / TILE_SIZE);
        int playerRow = (int) (player.centerY() / TILE_SIZE);
        boolean inCave = playerRow > surfaceY(playerCol) + 10;
        int roll = nextInt(100);
        byte biome = biomeAt(playerCol);
        byte mobId = inCave ? (roll < 55 ? TimePhase.MOB_CAVE_BAT : TimePhase.MOB_DARK_CASTER)
            : time.phase().selectSpawnMobId(roll);
        boolean biomeSpawn = biome != BIOME_FOREST && roll < 65;
        if (biomeSpawn) {
            mobId = biome == BIOME_DESERT ? TimePhase.MOB_SAND_SLIME
                : roll < 40 ? TimePhase.MOB_ICE_SLIME : TimePhase.MOB_SPIKED_ICE_SLIME;
        }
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
        int minDist = inCave ? CAVE_SPAWN_MIN_TILES : SPAWN_MIN_TILES;
        int maxDist = inCave ? CAVE_SPAWN_MAX_TILES : SPAWN_MAX_TILES;
        int dist = minDist + nextInt(maxDist - minDist + 1);
        int col = playerCol + side * dist;
        if (col < 2 || col >= WIDTH - 2 || (biomeSpawn && biomeAt(col) != biome)) {
            col = playerCol - side * dist;
            if (col < 2 || col >= WIDTH - 2 || (biomeSpawn && biomeAt(col) != biome)) {
                return;
            }
        }
        float spawnX = col * TILE_SIZE + (TILE_SIZE - candidate.width()) * 0.5f;
        if (inCave) {
            int verticalReach = (int) Math.sqrt(maxDist * maxDist - dist * dist);
            trySpawnCaveMob(candidate, col, spawnX, playerRow, verticalReach);
            return;
        }
        if (mobId == TimePhase.MOB_DEMON_EYE) {
            int row = surfaceY(col) - 8 - nextInt(6);
            if (!isSolid(col, row)) {
                candidate.spawnAt(spawnX, row * TILE_SIZE);
            }
            return;
        }
        for (int row = 2; row < HEIGHT; row++) {
            if (isSolid(col, row) && !isSolid(col, row - 1) && !isSolid(col, row - 2)) {
                candidate.spawnAt(spawnX, row * TILE_SIZE - candidate.height());
                return;
            }
        }
    }

    /** Tìm ô vừa hitbox dưới mặt đất trong bán kính sinh quái hang. */
    private void trySpawnCaveMob(Mob candidate, int col, float spawnX, int playerRow, int verticalReach) {
        int firstRow = Math.max(surfaceY(col) + 1, playerRow - verticalReach);
        int lastRow = Math.min(HEIGHT - 2, playerRow + verticalReach);
        boolean bat = candidate.mobTypeId() == TimePhase.MOB_CAVE_BAT;
        for (int row = firstRow; row <= lastRow; row++) {
            if (isSolid(col, row)) {
                continue;
            }
            if (bat) {
                candidate.spawnAt(spawnX, row * TILE_SIZE + (TILE_SIZE - candidate.height()) * 0.5f);
                return;
            }
            if (!isSolid(col, row - 1) && isSolid(col, row + 1)) {
                candidate.spawnAt(spawnX, (row + 1) * TILE_SIZE - candidate.height());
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

    /** Trả lưới ánh sáng Zero-GC của thế giới. */
    public LightMap lightMap() { return lightMap; }

    /** Trả mức sáng (0..15) tại ô (x, y). */
    public int lightLevel(int x, int y) { return lightMap.levelAt(x, y); }

    /** Trả dung lượng pool vật phẩm rơi để duyệt chỉ số Zero-GC. */
    public int dropCapacity() { return DROP_POOL_SIZE; }

    /** Trả phần tử vật phẩm rơi tại chỉ số index. */
    public DroppedItem dropAt(int index) { return drops[index]; }

    /** Trả dung lượng pool sinh vật để duyệt chỉ số Zero-GC. */
    public int mobCapacity() { return MOB_POOL_SIZE; }

    /** Trả phần tử sinh vật tại chỉ số index. */
    public Mob mobAt(int index) { return mobPool[index]; }

    public byte biomeAt(int tileX) {
        if (tileX < SNOW_END) return BIOME_SNOW;
        return tileX >= DESERT_START ? BIOME_DESERT : BIOME_FOREST;
    }

    public byte biomeAtPlayer(Player player) { return biomeAt((int) (player.centerX() / TILE_SIZE)); }

    public static String biomeLabel(byte biome) {
        return switch (biome) {
            case BIOME_SNOW -> "Tuyết";
            case BIOME_DESERT -> "Sa mạc";
            default -> "Rừng";
        };
    }

    /** Cho biết Boss còn hoạt động, kể cả khi rút lui. */
    public boolean isBossActive() { return activeBoss() != null; }

    /** Trả Boss được quản lý riêng khỏi pool sinh vật. */
    public EyeOfCthulhuBoss boss() { return boss; }

    public BossMob activeBoss() {
        for (BossMob candidate : bosses) {
            if (candidate.isActive()) return candidate;
        }
        return null;
    }

    public DeerclopsBoss deerclopsBoss() { return deerclopsBoss; }
    public DesertScourgeBoss desertScourgeBoss() { return desertScourgeBoss; }

    /** Trả pool đạn của thế giới để bắn và vẽ. */
    public ProjectilePool projectiles() { return projectiles; }

    /** Đánh dấu lưới ánh sáng và bản đồ nhỏ cần cập nhật lại sau khi đổi khối/tường. */
    private void markTilesChanged() {
        if (miningX >= 0 && getBlockId(miningX, miningY) != miningBlockId) clearMiningProgress();
        lightMap.markDirty();
        tileVersion++;
    }

    /** Cho biết ô (x, y) đã được mở sương mù (Fog of War) hay chưa. */
    public boolean isExplored(int x, int y) {
        return contains(x, y) && explored[y * WIDTH + x];
    }

    /** Mở sương mù hình tròn bán kính FOG_REVEAL_RADIUS quanh người chơi; trả true nếu có ô mới. */
    public boolean revealAround(Player player) {
        int cx = (int) (player.centerX() / TILE_SIZE);
        int cy = (int) (player.centerY() / TILE_SIZE);
        int r = FOG_REVEAL_RADIUS, r2 = r * r;
        int minX = Math.max(0, cx - r), maxX = Math.min(WIDTH - 1, cx + r);
        int minY = Math.max(0, cy - r), maxY = Math.min(HEIGHT - 1, cy + r);
        boolean changed = false;
        for (int y = minY; y <= maxY; y++) {
            int dy = y - cy;
            int dy2 = dy * dy;
            int row = y * WIDTH;
            for (int x = minX; x <= maxX; x++) {
                int dx = x - cx;
                if (dx * dx + dy2 <= r2 && !explored[row + x]) {
                    explored[row + x] = true;
                    changed = true;
                }
            }
        }
        return changed;
    }

    /** Trả bộ đếm thay đổi khối/tường để Minimap biết khi nào cần đồng bộ lại pixel. */
    public int tileVersion() { return tileVersion; }

    /** Sinh lại một thế giới mới hoàn toàn, xóa trắng lưới khối/tường, sương mù, rương và thực thể tạm. */
    public void regenerate() {
        long next = System.nanoTime() ^ (rngSeed * 0xbf58476d1ce4e5b9L) ^ DEFAULT_SEED;
        if (next == 0L || next == rngSeed || next == DEFAULT_SEED) {
            next = rngSeed + DEFAULT_SEED;
            if (next == 0L || next == DEFAULT_SEED) {
                next = 0x517cc1b727220a95L;
            }
        }
        setRngSeed(next);
        java.util.Arrays.fill(tiles, AirBlock.ID);
        java.util.Arrays.fill(walls, AirWall.ID);
        java.util.Arrays.fill(explored, false);
        time.setTicks(0);
        clearAllChests();
        WorldGenerator.generate(tiles, walls, this);
        refreshAfterLoad();
    }

    /** Tắt toàn bộ thực thể tạm và tính lại ánh sáng sau khi tải file lưu hoặc tạo thế giới mới. */
    public void refreshAfterLoad() {
        clearMiningProgress();
        for (int i = 0; i < DROP_POOL_SIZE; i++) {
            drops[i].deactivate();
        }
        for (int i = 0; i < MOB_POOL_SIZE; i++) {
            mobPool[i].deactivate();
        }
        for (BossMob candidate : bosses) candidate.deactivate();
        projectiles.clear();
        activeChestIndex = -1;
        spawnTimer = 0;
        markTilesChanged();
        lightMap.updateIfNeeded(this);
    }

    byte[] rawTiles() { return tiles; }
    byte[] rawWalls() { return walls; }
    boolean[] rawExplored() { return explored; }
    long rngSeed() { return rngSeed; }
    void setRngSeed(long seed) {
        rngSeed = seed == 0L ? DEFAULT_SEED : seed;
        updateSurfacePhases(rngSeed);
    }

    private void updateSurfacePhases(long seed) {
        if (seed == DEFAULT_SEED) {
            surfacePhase1 = 0.0;
            surfacePhase2 = 0.0;
            surfacePhase3 = 0.0;
            return;
        }
        long z1 = mixSeed(seed ^ 0x9e3779b97f4a7c15L);
        long z2 = mixSeed(z1 ^ 0xbf58476d1ce4e5b9L);
        long z3 = mixSeed(z2 ^ 0x94d049bb133111ebL);
        double scale = (Math.PI * 2.0) / (double) (1L << 24);
        surfacePhase1 = (z1 & 0xFFFFFFL) * scale;
        surfacePhase2 = (z2 & 0xFFFFFFL) * scale;
        surfacePhase3 = (z3 & 0xFFFFFFL) * scale;
    }

    private static long mixSeed(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }
    void clearAllChests() {
        for (int i = 0; i < CHEST_POOL_SIZE; i++) {
            chests[i].deactivate();
        }
        activeChestIndex = -1;
    }

    /** Trả chiều rộng pixel cho camera. */
    public int pixelWidth() { return PIXEL_WIDTH; }

    /** Trả chiều cao pixel cho camera. */
    public int pixelHeight() { return PIXEL_HEIGHT; }
}
