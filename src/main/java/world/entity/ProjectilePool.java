package world.entity;

import world.World;

/** Pool đạn cấp phát một lần khi tạo thế giới. */
public final class ProjectilePool {
    /** Số slot đạn có thể hoạt động đồng thời. */
    public static final int CAPACITY = 128;

    private final Projectile[] projectiles = new Projectile[CAPACITY];

    /** Tạo trước toàn bộ slot để không cấp phát khi bắn. */
    public ProjectilePool() {
        for (int i = 0; i < CAPACITY; i++) {
            projectiles[i] = new Projectile();
        }
    }

    /** Bắn vào slot trống đầu tiên hoặc thu hồi đạn sắp hết hạn nhất. */
    public void spawn(byte type, boolean fromPlayer, boolean noclip, float cx, float cy,
            float vx, float vy, float gravity, int width, int height, int damage,
            float knockback, int lifeTicks, int pierce) {
        Projectile selected = projectiles[0];
        for (int i = 0; i < CAPACITY; i++) {
            Projectile projectile = projectiles[i];
            if (!projectile.isActive()) {
                selected = projectile;
                break;
            }
            if (projectile.lifeTicks() < selected.lifeTicks()) {
                selected = projectile;
            }
        }
        selected.reset(type, fromPlayer, noclip, cx, cy, vx, vy, gravity,
            width, height, damage, knockback, lifeTicks, pierce);
    }

    /** Cập nhật đạn đang hoạt động mà không cấp phát bộ nhớ. */
    public void updateAll(World world, Player player) {
        for (int i = 0; i < CAPACITY; i++) {
            Projectile projectile = projectiles[i];
            if (projectile.isActive()) {
                projectile.update(world, player);
            }
        }
    }

    /** Thu hồi toàn bộ đạn đang bay khi nạp lại hoặc tạo thế giới mới. */
    public void clear() {
        for (int i = 0; i < CAPACITY; i++) {
            projectiles[i].deactivate();
        }
    }

    /** Trả tổng số slot cố định. */
    public int capacity() { return CAPACITY; }

    /** Đọc slot tại chỉ số cho trước. */
    public Projectile at(int index) { return projectiles[index]; }
}
