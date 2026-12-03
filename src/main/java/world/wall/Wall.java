package world.wall;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.Lootable;

/** Đại diện Flyweight dùng chung cho từng loại tường nền trên bản đồ. */
public abstract class Wall implements Lootable {
    /** Thứ tự phần tử trùng với mã byte trong mảng tường nền của World. */
    private static final Wall[] REGISTRY = {
        new AirWall(), new DirtWall(), new StoneWall(),
        new SnowWall(), new IceWall(), new HardenedSandWall(), new SandstoneWall()
    };

    /** Tra đối tượng tường dùng chung theo mã byte O(1). */
    public static Wall getById(byte id) {
        return REGISTRY[id];
    }

    public static int count() { return REGISTRY.length; }

    /** Cho biết tường có hiển thị trên màn hình hay không. */
    public abstract boolean isVisible();

    /** Cho biết búa có thể phá tường này hay không. */
    public abstract boolean isBreakable();

    /** Sức mạnh tối thiểu của búa để phá tường. */
    public abstract int requiredPower();

    /** Vẽ ô tường nền tại tọa độ màn hình. */
    public abstract void render(Graphics2D g, AssetManager assets, int x, int y);

    /** Trả biểu tượng đã tạo sẵn của tường. */
    public abstract BufferedImage icon(AssetManager assets);

    /** Vẽ ảnh tường 32x32 từ kho tài nguyên. */
    protected final void drawWall(Graphics2D g, AssetManager assets, byte id, int x, int y) {
        g.drawImage(assets.wall(id), x, y, null);
    }
}
