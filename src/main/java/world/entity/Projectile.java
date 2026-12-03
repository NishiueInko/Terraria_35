package world.entity;

import world.World;

/** Đạn tái sử dụng được, lưu vị trí hitbox và trạng thái va chạm. */
public final class Projectile {
    /** Mã mũi tên và các loại đạn phép khớp bảng sprite. */
    public static final byte TYPE_WOODEN_ARROW = 0, TYPE_AMETHYST_BOLT = 1,
        TYPE_RUBY_BOLT = 2, TYPE_DARK_CASTER_BOLT = 3,
        TYPE_ICE_SPIKE = 4, TYPE_DEERCLOPS_ICE = 5, TYPE_SAND_BLAST = 6;

    private byte type;
    private boolean fromPlayer, noclip;
    private float x, y, vx, vy, gravity, knockback;
    private int width, height, damage, lifeTicks, pierceLeft;
    private Mob lastHitTarget;

    /** Đặt lại toàn bộ trạng thái khi lấy một slot từ pool. */
    void reset(byte type, boolean fromPlayer, boolean noclip, float cx, float cy,
            float vx, float vy, float gravity, int width, int height, int damage,
            float knockback, int lifeTicks, int pierce) {
        this.type = type;
        this.fromPlayer = fromPlayer;
        this.noclip = noclip;
        this.x = cx - width * 0.5f;
        this.y = cy - height * 0.5f;
        this.vx = vx;
        this.vy = vy;
        this.gravity = gravity;
        this.width = width;
        this.height = height;
        this.damage = damage;
        this.knockback = knockback;
        this.lifeTicks = lifeTicks;
        this.pierceLeft = pierce;
        lastHitTarget = null;
    }

    /** Di chuyển một tick và xử lý va chạm theo phe của đạn. */
    void update(World world, Player player) {
        x += vx;
        vy = Math.min(vy + gravity, 14f);
        y += vy;
        float cx = x + width * 0.5f, cy = y + height * 0.5f;
        if (--lifeTicks == 0 || cx < 0 || cx >= World.PIXEL_WIDTH || cy < 0 || cy >= World.PIXEL_HEIGHT
                || (!noclip && world.isSolid((int) (cx / World.TILE_SIZE), (int) (cy / World.TILE_SIZE)))) {
            lifeTicks = 0;
            return;
        }
        float kx = vx < 0 ? -knockback : knockback;
        if (!fromPlayer) {
            if (player.overlapsBox(x, y, width, height)) {
                world.damagePlayer(player, damage, kx, -3f);
                lifeTicks = 0;
            }
            return;
        }
        for (int i = 0; i < world.mobCapacity(); i++) {
            Mob mob = world.mobAt(i);
            if (mob != lastHitTarget && mob.isActive() && mob.overlapsBox(x, y, width, height)
                    && world.damageMob(mob, damage, kx, -2.5f)) {
                lastHitTarget = mob;
                if (--pierceLeft <= 0) {
                    lifeTicks = 0;
                    return;
                }
            }
        }
        BossMob boss = world.activeBoss();
        if (boss != null && boss != lastHitTarget && boss.overlapsAttackBox(x, y, width, height)
                && world.damageBoss(damage, kx, -2.5f, !player.isDead())) {
            lastHitTarget = boss;
            if (--pierceLeft <= 0) {
                lifeTicks = 0;
            }
        }
    }

    /** Thu hồi ngay đạn về pool. */
    void deactivate() { lifeTicks = 0; lastHitTarget = null; }

    /** Cho biết đạn còn tồn tại trong thế giới. */
    public boolean isActive() { return lifeTicks > 0; }

    /** Trả thời gian còn lại để pool chọn đạn cần thu hồi. */
    int lifeTicks() { return lifeTicks; }

    /** Trả mã loại đạn. */
    public byte type() { return type; }

    /** Cho biết đạn do người chơi bắn. */
    public boolean fromPlayer() { return fromPlayer; }

    /** Trả hoành độ góc trái hitbox. */
    public float x() { return x; }

    /** Trả tung độ mép trên hitbox. */
    public float y() { return y; }

    /** Trả vận tốc ngang. */
    public float vx() { return vx; }

    /** Trả vận tốc dọc. */
    public float vy() { return vy; }

    /** Trả chiều rộng hitbox. */
    public int width() { return width; }

    /** Trả chiều cao hitbox. */
    public int height() { return height; }
}
