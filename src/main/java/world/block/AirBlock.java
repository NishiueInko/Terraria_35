package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Không khí trong lưới địa hình. */
public final class AirBlock extends Block {
    /** Mã ô lưu trong mảng bản đồ. */
    public static final byte ID = 0;

    /** Chỉ bảng tra trong package tạo đối tượng đại diện. */
    AirBlock() {}

    /** Cho phép đi xuyên ô. */
    @Override
    public boolean isSolid() {
        return false;
    }

    /** Ô trống không thể đào. */
    @Override
    public boolean isBreakable() {
        return false;
    }

    /** Để lộ nền qua ô trống. */
    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {}

    /** Ô trống không có biểu tượng. */
    @Override
    public BufferedImage icon(AssetManager assets) {
        return null;
    }
}
