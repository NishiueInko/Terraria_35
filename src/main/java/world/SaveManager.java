package world;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import world.block.Block;
import world.entity.Player;
import world.wall.StoneWall;

/** Lưu và tải 1 bản lưu mặc định (world.dat + player.dat) bằng nhị phân nén GZIP chuẩn JDK. */
public final class SaveManager {
    /** Thư mục lưu mặc định nằm cạnh thư mục chạy game. */
    public static final Path DEFAULT_DIR = Path.of("saves");
    private static final String WORLD_FILE = "world.dat", PLAYER_FILE = "player.dat";
    private static final int MAGIC = 0x54333553, VERSION = 1, PLAYER_VERSION = 2;

    private SaveManager() {}

    /** Kiểm tra đã có đủ cả hai file lưu thế giới và nhân vật ở thư mục mặc định hay chưa. */
    public static boolean hasSave() { return hasSave(DEFAULT_DIR); }

    /** Kiểm tra đã có đủ cả hai file lưu trong thư mục chỉ định. */
    public static boolean hasSave(Path dir) {
        return Files.isRegularFile(dir.resolve(WORLD_FILE)) && Files.isRegularFile(dir.resolve(PLAYER_FILE));
    }

    /** Lưu thế giới và nhân vật vào thư mục mặc định. */
    public static boolean save(World world, Player player) { return save(DEFAULT_DIR, world, player); }

    /** Hoàn trả vật phẩm trên con trỏ về túi rồi ghi nguyên tử world.dat và player.dat. */
    public static boolean save(Path dir, World world, Player player) {
        player.inventory().returnCursor(world, player);
        try {
            Files.createDirectories(dir);
            writeWorld(dir, world);
            writePlayer(dir, player);
            return true;
        } catch (IOException e) {
            System.err.println("Không thể lưu game: " + e.getMessage());
            return false;
        }
    }

    /** Tải thế giới và nhân vật từ thư mục mặc định. */
    public static boolean load(World world, Player player) { return load(DEFAULT_DIR, world, player); }

    /** Đọc và xác thực toàn bộ dữ liệu vào bộ đệm tạm trước khi áp dụng để chống hỏng trạng thái. */
    public static boolean load(Path dir, World world, Player player) {
        if (!hasSave(dir)) {
            return false;
        }
        int cellCount = World.WIDTH * World.HEIGHT;
        byte[] tiles = new byte[cellCount];
        byte[] walls = new byte[cellCount];
        boolean[] explored = new boolean[cellCount];
        int timeTicks;
        long rngSeed;
        boolean[] chestActive = new boolean[World.CHEST_POOL_SIZE];
        int[] chestX = new int[World.CHEST_POOL_SIZE];
        int[] chestY = new int[World.CHEST_POOL_SIZE];
        byte[][] chestIds = new byte[World.CHEST_POOL_SIZE][ChestStorage.SLOT_COUNT];
        int[][] chestCounts = new int[World.CHEST_POOL_SIZE][ChestStorage.SLOT_COUNT];

        float px, py;
        int hp, mana, selectedSlot;
        byte[] bagIds = new byte[Inventory.BAG_SIZE];
        int[] bagCounts = new int[Inventory.BAG_SIZE];
        byte[] armorIds = new byte[Inventory.ARMOR_SIZE];
        byte[] accessoryIds = new byte[Inventory.ACCESSORY_SIZE];

        try (DataInputStream in = openIn(dir.resolve(WORLD_FILE))) {
            if (in.readInt() != MAGIC || in.readInt() != VERSION || in.readInt() != cellCount) {
                return false;
            }
            timeTicks = in.readInt();
            rngSeed = in.readLong();
            in.readFully(tiles);
            in.readFully(walls);
            for (int i = 0; i < cellCount; i++) {
                if (tiles[i] < 0 || tiles[i] >= Block.count()) {
                    tiles[i] = 0;
                }
                if (walls[i] < 0 || walls[i] > StoneWall.ID) {
                    walls[i] = 0;
                }
            }
            for (int i = 0; i < cellCount; i++) {
                explored[i] = in.readBoolean();
            }
            int chestCount = in.readInt();
            if (chestCount != World.CHEST_POOL_SIZE) {
                return false;
            }
            for (int c = 0; c < chestCount; c++) {
                chestActive[c] = in.readBoolean();
                if (chestActive[c]) {
                    chestX[c] = in.readInt();
                    chestY[c] = in.readInt();
                    for (int s = 0; s < ChestStorage.SLOT_COUNT; s++) {
                        chestIds[c][s] = in.readByte();
                        chestCounts[c][s] = Math.max(0, Math.min(Player.MAX_STACK, in.readInt()));
                    }
                }
            }
        } catch (IOException e) {
            return false;
        }

        try (DataInputStream in = openIn(dir.resolve(PLAYER_FILE))) {
            if (in.readInt() != MAGIC) return false;
            int playerVersion = in.readInt();
            if (playerVersion != VERSION && playerVersion != PLAYER_VERSION) {
                return false;
            }
            px = in.readFloat();
            py = in.readFloat();
            hp = in.readInt();
            mana = in.readInt();
            selectedSlot = in.readInt();
            if (in.readInt() != Inventory.BAG_SIZE) {
                return false;
            }
            for (int i = 0; i < Inventory.BAG_SIZE; i++) {
                bagIds[i] = in.readByte();
                bagCounts[i] = Math.max(0, Math.min(Player.MAX_STACK, in.readInt()));
            }
            if (in.readInt() != Inventory.ARMOR_SIZE) {
                return false;
            }
            for (int i = 0; i < Inventory.ARMOR_SIZE; i++) {
                armorIds[i] = in.readByte();
            }
            if (playerVersion == PLAYER_VERSION) {
                if (in.readInt() != Inventory.ACCESSORY_SIZE) return false;
                in.readFully(accessoryIds);
            }
        } catch (IOException e) {
            return false;
        }

        System.arraycopy(tiles, 0, world.rawTiles(), 0, cellCount);
        System.arraycopy(walls, 0, world.rawWalls(), 0, cellCount);
        System.arraycopy(explored, 0, world.rawExplored(), 0, cellCount);
        world.time().setTicks(timeTicks);
        world.setRngSeed(rngSeed);
        world.clearAllChests();
        for (int c = 0; c < World.CHEST_POOL_SIZE; c++) {
            if (chestActive[c] && world.contains(chestX[c], chestY[c])) {
                ChestStorage chest = world.chestAt(c);
                chest.activate(chestX[c], chestY[c]);
                for (int s = 0; s < ChestStorage.SLOT_COUNT; s++) {
                    chest.setSlot(s, chestIds[c][s], chestCounts[c][s]);
                }
            }
        }
        world.refreshAfterLoad();

        Inventory inv = player.inventory();
        inv.bag().clear();
        for (int i = 0; i < Inventory.BAG_SIZE; i++) {
            inv.bag().setSlot(i, bagIds[i], bagCounts[i]);
        }
        for (int i = 0; i < Inventory.ARMOR_SIZE; i++) {
            inv.setArmorSlot(i, Lootable.ITEM_NONE);
            inv.setArmorSlot(i, armorIds[i]);
        }
        for (int i = 0; i < Inventory.ACCESSORY_SIZE; i++) {
            inv.setAccessorySlot(i, Lootable.ITEM_NONE);
        }
        for (int i = 0; i < Inventory.ACCESSORY_SIZE; i++) {
            inv.setAccessorySlot(i, accessoryIds[i]);
        }
        player.restoreSavedState(px, py, hp, mana, selectedSlot);
        return true;
    }

    private static void writeWorld(Path dir, World world) throws IOException {
        Path tmp = dir.resolve(WORLD_FILE + ".tmp");
        try (DataOutputStream out = openOut(tmp)) {
            byte[] tiles = world.rawTiles();
            byte[] walls = world.rawWalls();
            boolean[] explored = world.rawExplored();
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(tiles.length);
            out.writeInt(world.time().ticks());
            out.writeLong(world.rngSeed());
            out.write(tiles);
            out.write(walls);
            for (boolean cell : explored) {
                out.writeBoolean(cell);
            }
            out.writeInt(World.CHEST_POOL_SIZE);
            for (int c = 0; c < World.CHEST_POOL_SIZE; c++) {
                ChestStorage chest = world.chestAt(c);
                out.writeBoolean(chest.isActive());
                if (chest.isActive()) {
                    out.writeInt(chest.tileX());
                    out.writeInt(chest.tileY());
                    for (int s = 0; s < ChestStorage.SLOT_COUNT; s++) {
                        out.writeByte(chest.itemId(s));
                        out.writeInt(chest.count(s));
                    }
                }
            }
        }
        Files.move(tmp, dir.resolve(WORLD_FILE), StandardCopyOption.REPLACE_EXISTING);
    }

    private static void writePlayer(Path dir, Player player) throws IOException {
        Path tmp = dir.resolve(PLAYER_FILE + ".tmp");
        try (DataOutputStream out = openOut(tmp)) {
            Inventory inv = player.inventory();
            out.writeInt(MAGIC);
            out.writeInt(PLAYER_VERSION);
            out.writeFloat(player.x());
            out.writeFloat(player.y());
            out.writeInt(player.hp());
            out.writeInt(player.mana());
            out.writeInt(player.selectedSlot());
            out.writeInt(Inventory.BAG_SIZE);
            for (int i = 0; i < Inventory.BAG_SIZE; i++) {
                out.writeByte(inv.bag().itemId(i));
                out.writeInt(inv.bag().count(i));
            }
            out.writeInt(Inventory.ARMOR_SIZE);
            for (int i = 0; i < Inventory.ARMOR_SIZE; i++) {
                out.writeByte(inv.armorItemId(i));
            }
            out.writeInt(Inventory.ACCESSORY_SIZE);
            for (int i = 0; i < Inventory.ACCESSORY_SIZE; i++) {
                out.writeByte(inv.accessoryItemId(i));
            }
        }
        Files.move(tmp, dir.resolve(PLAYER_FILE), StandardCopyOption.REPLACE_EXISTING);
    }

    private static DataOutputStream openOut(Path file) throws IOException {
        return new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(file))));
    }

    private static DataInputStream openIn(Path file) throws IOException {
        return new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file))));
    }
}
