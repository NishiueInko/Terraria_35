package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.World;
import world.entity.Player;

/** Rương gỗ không cản di chuyển, gắn một ô lưu trữ ChestStorage trong pool và mở bằng chuột phải. */
public final class ChestBlock extends Block implements Interactable {
    /** Mã định danh khối rương trong bảng đăng ký. */
    public static final byte ID = 15;

    ChestBlock() {}

    @Override
    public boolean isSolid() { return false; }

    @Override
    public boolean isBreakable() { return true; }

    @Override
    public int requiredPower() { return 5; }

    @Override
    public byte lootItemId() { return ITEM_CHEST; }

    @Override
    public int lootCount() { return 1; }

    @Override
    public boolean interact(World world, Player player, int tx, int ty) {
        return world.toggleChest(tx, ty);
    }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, 0, x, y);
    }

    @Override
    public BufferedImage icon(AssetManager assets) { return assets.itemIcon(ITEM_CHEST); }
}
