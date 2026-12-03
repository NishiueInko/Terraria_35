package world.entity;

import world.World;
import world.time.TimePhase;

public final class DeerclopsBoss extends BossMob {
    public static final int MAX_HP = 1500;
    static final int WALK = 0, SLAM = 1, ROAR = 2;
    int attack, attackTicks, retreatTicks;

    public DeerclopsBoss() {
        super(80, 112, MAX_HP, 3.2f, 9f, 1800f, 24, DeerclopsBehavior.INSTANCE);
    }

    @Override
    public void spawnAt(float x, float y) {
        super.spawnAt(x, y);
        attack = WALK;
        attackTicks = retreatTicks = 0;
    }

    @Override
    public void summonAt(World world, Player player) {
        int column = (int) (player.centerX() / World.TILE_SIZE);
        column += column < World.SNOW_END / 2 ? 5 : -5;
        float spawnX = (column + 0.5f) * World.TILE_SIZE - width / 2f;
        int left = (int) (spawnX / World.TILE_SIZE);
        int right = (int) Math.ceil((spawnX + width) / World.TILE_SIZE) - 1;
        int emptyRows = 0;
        // Savestates preserve tiles even when the spawn RNG has moved on.
        for (int row = 0; row < World.HEIGHT; row++) {
            boolean solid = false;
            for (int x = left; x <= right; x++) solid |= world.isSolid(x, row);
            if (solid && emptyRows * World.TILE_SIZE >= height) {
                spawnAt(spawnX, row * World.TILE_SIZE - height);
                return;
            }
            emptyRows = solid ? 0 : emptyRows + 1;
        }
        spawnAt(spawnX, Math.max(0f, player.y() - height));
    }

    @Override
    public boolean shouldRetreat(World world, Player player) {
        return super.shouldRetreat(world, player)
            || player.centerX() >= (World.SNOW_END + 70) * World.TILE_SIZE;
    }

    public int bossFrame() {
        return switch (attack) {
            case SLAM -> 6 + Math.min(2, attackTicks / 12);
            case ROAR -> 9 + Math.min(2, attackTicks / 13);
            default -> attackTicks / 6 % 6;
        };
    }

    @Override public String bossName() { return "Deerclops"; }
    @Override public byte bossTypeId() { return World.BOSS_DEERCLOPS; }
    @Override public byte requiredBiome() { return World.BIOME_SNOW; }
    @Override public byte mobTypeId() { return TimePhase.MOB_DEERCLOPS; }
    @Override public int effectiveContactDamage() { return isPhase2() ? 32 : 24; }
    @Override public byte lootItemId() { return ITEM_ICE; }
    @Override public int lootCount() { return 15; }

    @Override
    public void dropBonusLoot(World world, float x, float y) {
        world.spawnDrop(x, y, ITEM_SNOW, 15);
        world.spawnDrop(x, y, ITEM_POTION, 3);
        world.spawnDrop(x, y, ITEM_FLURRY_BOOTS, 1);
        world.spawnDrop(x, y, ITEM_BLIZZARD_IN_BOTTLE, 1);
    }
}
