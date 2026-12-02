package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Flyweight khối quặng cấu hình theo bậc Đồng, Sắt, Vàng. */
public final class OreBlock extends Block {
    /** Mã khối của ba tầng quặng trong bảng đăng ký. */
    public static final byte COPPER_ID = 6, IRON_ID = 7, GOLD_ID = 8;

    private final byte id, lootItemId;
    private final int requiredPower;

    /** Khởi tạo khối quặng với mã khối, sức mạnh cuốc tối thiểu và mã quặng rơi ra. */
    OreBlock(byte id, int requiredPower, byte lootItemId) {
        this.id = id;
        this.requiredPower = requiredPower;
        this.lootItemId = lootItemId;
    }

    @Override
    public boolean isSolid() { return true; }

    @Override
    public boolean isBreakable() { return true; }

    @Override
    public int requiredPower() { return requiredPower; }

    @Override
    public byte lootItemId() { return lootItemId; }

    @Override
    public int lootCount() { return 1; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, id, mask, x, y);
    }

    @Override
    public BufferedImage icon(AssetManager assets) { return assets.itemIcon(lootItemId); }
}
