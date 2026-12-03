package world.entity;

import world.World;
import world.time.TimePhase;

public final class DesertScourgeBoss extends BossMob {
    public static final int MAX_HP = 1400, SEGMENTS = 12;
    private static final float SPACING = 32f, BODY_HALF = 18f;
    private final float[] segmentX = new float[SEGMENTS], segmentY = new float[SEGMENTS];
    private final int[] angles = new int[SEGMENTS];

    public DesertScourgeBoss() {
        super(44, 44, MAX_HP, 6.2f, 0f, 2350f, 22, DesertScourgeBehavior.INSTANCE);
    }

    @Override
    public void spawnAt(float x, float y) {
        super.spawnAt(x, y);
        setAiTimer(65);
        for (int i = 0; i < SEGMENTS; i++) {
            segmentX[i] = centerX();
            segmentY[i] = centerY() + i * SPACING;
            angles[i] = 12;
        }
    }

    @Override
    public void summonAt(World world, Player player) {
        int column = (int) (player.centerX() / World.TILE_SIZE);
        column += column < (World.DESERT_START + World.WIDTH) / 2 ? 6 : -6;
        spawnAt((column + 0.5f) * World.TILE_SIZE - width / 2f,
            (world.surfaceY(column) + 4) * World.TILE_SIZE);
    }

    @Override
    public boolean shouldRetreat(World world, Player player) {
        return super.shouldRetreat(world, player)
            || player.centerX() < (World.DESERT_START - 75) * World.TILE_SIZE;
    }

    @Override
    protected void move(World world) {
        if (isRetreating()) {
            y += 12f;
        } else {
            moveFlying(world, true);
        }
        segmentX[0] = centerX();
        segmentY[0] = centerY();
        if (isRetreating()) angles[0] = 4;
        else if (vx != 0f || vy != 0f) angles[0] = angle(vx, vy);
        for (int i = 1; i < SEGMENTS; i++) {
            float dx = segmentX[i - 1] - segmentX[i], dy = segmentY[i - 1] - segmentY[i];
            float distance = (float) Math.hypot(dx, dy);
            if (distance < 0.001f) {
                segmentX[i] = segmentX[i - 1];
                segmentY[i] = segmentY[i - 1] + SPACING;
                angles[i] = 12;
            } else {
                segmentX[i] = segmentX[i - 1] - dx * SPACING / distance;
                segmentY[i] = segmentY[i - 1] - dy * SPACING / distance;
                angles[i] = angle(dx, dy);
            }
        }
        if (isRetreating() && segmentY[SEGMENTS - 1] - BODY_HALF > World.PIXEL_HEIGHT) deactivate();
    }

    private static int angle(float dx, float dy) {
        return (int) Math.round(Math.atan2(dy, dx) * (8 / Math.PI)) & 15;
    }

    @Override
    public boolean overlapsAttackBox(float bx, float by, float bw, float bh) {
        if (overlapsBox(bx, by, bw, bh)) return true;
        for (int i = 1; i < SEGMENTS; i++) {
            if (bx < segmentX[i] + BODY_HALF && bx + bw > segmentX[i] - BODY_HALF
                    && by < segmentY[i] + BODY_HALF && by + bh > segmentY[i] - BODY_HALF) return true;
        }
        return false;
    }

    @Override
    public int contactDamage(Player player) {
        if (overlapsEntity(player)) return effectiveContactDamage();
        return isPhase2() ? 20 : 15;
    }

    public int segmentCount() { return SEGMENTS; }
    public float segmentX(int index) { return segmentX[index]; }
    public float segmentY(int index) { return segmentY[index]; }
    public int segmentAngle(int index) { return angles[index]; }
    public int segmentVariant(int index) { return (index - 1) & 3; }

    @Override public String bossName() { return "Desert Scourge"; }
    @Override public byte bossTypeId() { return World.BOSS_DESERT_SCOURGE; }
    @Override public byte requiredBiome() { return World.BIOME_DESERT; }
    @Override public byte mobTypeId() { return TimePhase.MOB_DESERT_SCOURGE; }
    @Override public int effectiveContactDamage() { return isPhase2() ? 30 : 22; }
    @Override public byte lootItemId() { return ITEM_SAND; }
    @Override public int lootCount() { return 20; }

    @Override
    public void dropBonusLoot(World world, float x, float y) {
        world.spawnDrop(x, y, ITEM_SANDSTONE, 15);
        world.spawnDrop(x, y, ITEM_DEMONITE_ORE, 10);
        world.spawnDrop(x, y, ITEM_POTION, 3);
        world.spawnDrop(x, y, ITEM_FORBIDDEN_FRAGMENT, 1);
    }
}
