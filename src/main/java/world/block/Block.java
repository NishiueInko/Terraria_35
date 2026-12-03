package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.Lootable;
import world.World;

/** Đại diện dùng chung cho mỗi loại ô, độc lập với vị trí trên bản đồ. */
public abstract class Block implements Lootable {
    /** Thứ tự phần tử trùng với mã byte trong bản đồ. */
    private static final Block[] REGISTRY = {
        new AirBlock(), new GrassBlock(), new DirtBlock(), new StoneBlock(),
        new WorkbenchBlock(), new StoneBrickBlock(),
        new OreBlock(OreBlock.COPPER_ID, 10, ITEM_COPPER_ORE),
        new OreBlock(OreBlock.IRON_ID, 20, ITEM_IRON_ORE),
        new OreBlock(OreBlock.GOLD_ID, 30, ITEM_GOLD_ORE),
        new WoodBlock(), new TreeTrunkBlock(), new TorchBlock(),
        new PlatformBlock(), new DoorClosedBlock(), new DoorOpenBlock(), new ChestBlock(),
        new OreBlock(OreBlock.AMETHYST_ID, 10, ITEM_AMETHYST),
        new OreBlock(OreBlock.RUBY_ID, 20, ITEM_RUBY),
        new OreBlock(OreBlock.DEMONITE_ID, 30, ITEM_DEMONITE_ORE),
        new SnowBlock(), new IceBlock(), new SnowTreeTrunkBlock(), new SandBlock(),
        new HardenedSandBlock(), new SandstoneBlock(), new CactusBlock()
    };

    /** Tra đối tượng dùng chung cho mã do bản đồ quản lý. */
    public static Block getById(byte id) {
        return REGISTRY[id];
    }

    /** Trả tổng số loại khối đã đăng ký trong bảng tra. */
    public static int count() {
        return REGISTRY.length;
    }

    /** Cho biết ô có cản va chạm hay không. */
    public abstract boolean isSolid();

    /** Cho biết người chơi có thể đào ô hay không. */
    public abstract boolean isBreakable();

    /** Sức mạnh tối thiểu của công cụ để phá khối này. */
    public abstract int requiredPower();

    /** Cho biết khối có che kín ánh sáng và tường nền phía sau hay không. */
    public boolean isFullOpaque() { return isSolid(); }

    /** Cho biết khối có phải sàn xuyên một chiều hay không. */
    public boolean isPlatform() { return false; }

    /** Mức phát sáng nội tại của khối (0..15). */
    public int lightEmission() { return 0; }

    /** Loại công cụ bắt buộc để phá khối này. */
    public ToolType requiredTool() { return ToolType.PICKAXE; }

    /** Biến thể vẽ của ô tại (x, y); mặc định dùng bitmask 4 hướng. */
    public int renderVariant(World world, int x, int y) { return mask(world, x, y); }

    /** Vẽ khối theo bốn ô kề. */
    public abstract void render(Graphics2D g, AssetManager assets, int mask, int x, int y);

    /** Trả biểu tượng đã tạo trước cho thanh chọn nhanh. */
    public abstract BufferedImage icon(AssetManager assets);

    /** Vẽ một biến thể đã tạo đúng kích thước hiển thị. */
    protected final void drawTile(Graphics2D g, AssetManager assets, byte id, int mask, int x, int y) {
        g.drawImage(assets.tile(id, mask), x, y, null);
    }

    /** Gán các bit theo thứ tự trên, phải, dưới, trái. */
    public static int mask(World world, int x, int y) {
        return (world.isSolid(x, y - 1) ? 1 : 0)
            | (world.isSolid(x + 1, y) ? 2 : 0)
            | (world.isSolid(x, y + 1) ? 4 : 0)
            | (world.isSolid(x - 1, y) ? 8 : 0);
    }
}
