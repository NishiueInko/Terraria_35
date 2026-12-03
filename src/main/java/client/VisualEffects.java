package client;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Arrays;
import world.World;
import world.block.CactusBlock;
import world.block.DirtBlock;
import world.block.GrassBlock;
import world.block.HardenedSandBlock;
import world.block.IceBlock;
import world.block.OreBlock;
import world.block.SandBlock;
import world.block.SandstoneBlock;
import world.block.SnowBlock;
import world.block.SnowTreeTrunkBlock;
import world.block.TreeTrunkBlock;
import world.block.WoodBlock;

/** Pool hạt và số bay được cấp phát một lần. */
public final class VisualEffects {
    public static final int PARTICLE_POOL = 64, NUMBER_POOL = 32;
    public static final int BLOOD = 6, MAGIC = 7, CLOUD = 8, SPARK = 9;
    private static final Color[] PARTICLE_COLORS = {
        new Color(0x87939e), new Color(0x986840), new Color(0x75a743), new Color(0xbd9968),
        new Color(0xd2a250), new Color(0xb279dc), new Color(0xcc4653), new Color(0x90a6f9),
        new Color(0xe9f1f2), new Color(0xcad0d5), new Color(0x8fd2ed), new Color(0xe8cd85),
        new Color(0xb78c51), new Color(0x628d48)
    };
    private static final Color[] NUMBER_COLORS = {
        Color.WHITE, new Color(0xffda65), new Color(0xff6268), new Color(0x85ed81)
    };
    private static final Font NUMBER_FONT = new Font(Font.MONOSPACED, Font.BOLD, 14);

    private final float[] px = new float[PARTICLE_POOL], py = new float[PARTICLE_POOL];
    private final float[] pvx = new float[PARTICLE_POOL], pvy = new float[PARTICLE_POOL];
    private final int[] pLife = new int[PARTICLE_POOL], pSize = new int[PARTICLE_POOL], pColor = new int[PARTICLE_POOL];
    private final float[] nx = new float[NUMBER_POOL], ny = new float[NUMBER_POOL];
    private final int[] nLife = new int[NUMBER_POOL], nAmount = new int[NUMBER_POOL], nKind = new int[NUMBER_POOL];
    private int nextParticle, nextNumber, rng = 0x67e12cc5;

    public void spawnBlockParticles(int tx, int ty, byte blockId, int count) {
        int color = switch (blockId) {
            case DirtBlock.ID -> 1;
            case GrassBlock.ID -> 2;
            case WoodBlock.ID, TreeTrunkBlock.ID, SnowTreeTrunkBlock.ID -> 3;
            case OreBlock.COPPER_ID, OreBlock.IRON_ID, OreBlock.GOLD_ID -> 4;
            case OreBlock.AMETHYST_ID, OreBlock.RUBY_ID, OreBlock.DEMONITE_ID -> 5;
            case SnowBlock.ID -> CLOUD;
            case IceBlock.ID -> 10;
            case SandBlock.ID -> 11;
            case HardenedSandBlock.ID, SandstoneBlock.ID -> 12;
            case CactusBlock.ID -> 13;
            default -> 0;
        };
        spawnBurst((tx + 0.5f) * World.TILE_SIZE, (ty + 0.5f) * World.TILE_SIZE, color, count);
    }

    public void spawnBurst(float x, float y, int colorIdx, int count) {
        int color = Math.max(0, Math.min(PARTICLE_COLORS.length - 1, colorIdx));
        for (int n = 0; n < Math.min(count, PARTICLE_POOL); n++) {
            int i = nextParticle;
            nextParticle = (i + 1) % PARTICLE_POOL;
            px[i] = x + (nextFloat() - 0.5f) * 12f;
            py[i] = y + (nextFloat() - 0.5f) * 12f;
            pvx[i] = (nextFloat() - 0.5f) * 4f;
            pvy[i] = -0.5f - nextFloat() * 2.8f;
            pLife[i] = 15 + (int) (nextFloat() * 16);
            pSize[i] = 2 + (int) (nextFloat() * 4);
            pColor[i] = color;
        }
    }

    public void spawnDamageNumber(float x, float y, int amount, int kind) {
        if (amount <= 0 || kind < 0 || kind >= NUMBER_COLORS.length) return;
        int i = nextNumber;
        nextNumber = (i + 1) % NUMBER_POOL;
        nx[i] = x + (nextFloat() - 0.5f) * 12f;
        ny[i] = y;
        nLife[i] = 42;
        nAmount[i] = amount;
        nKind[i] = kind;
    }

    public void update() {
        for (int i = 0; i < PARTICLE_POOL; i++) {
            if (pLife[i] > 0) {
                pLife[i]--;
                px[i] += pvx[i];
                py[i] += pvy[i];
                pvy[i] += 0.12f;
            }
        }
        for (int i = 0; i < NUMBER_POOL; i++) {
            if (nLife[i] > 0) {
                nLife[i]--;
                ny[i] -= 0.65f;
            }
        }
    }

    public void clear() {
        Arrays.fill(pLife, 0);
        Arrays.fill(nLife, 0);
        nextParticle = nextNumber = 0;
    }

    public int activeParticleCount() { return activeCount(pLife); }
    public int activeNumberCount() { return activeCount(nLife); }

    private static int activeCount(int[] life) {
        int count = 0;
        for (int ticks : life) {
            if (ticks > 0) count++;
        }
        return count;
    }

    public void renderParticles(Graphics2D g, int camX, int camY) {
        for (int i = 0; i < PARTICLE_POOL; i++) {
            if (pLife[i] > 0) {
                g.setColor(PARTICLE_COLORS[pColor[i]]);
                g.fillRect((int) px[i] - camX, (int) py[i] - camY, pSize[i], pSize[i]);
            }
        }
    }

    public void renderDamageNumbers(Graphics2D g, AssetManager assets, int camX, int camY) {
        g.setFont(NUMBER_FONT);
        for (int i = 0; i < NUMBER_POOL; i++) {
            if (nLife[i] > 0) {
                int x = (int) nx[i] - camX, y = (int) ny[i] - camY;
                String text = assets.numberText(nAmount[i]);
                g.setColor(Color.BLACK);
                g.drawString(text, x + 1, y + 1);
                g.setColor(NUMBER_COLORS[nKind[i]]);
                g.drawString(text, x, y);
            }
        }
    }

    private float nextFloat() {
        rng ^= rng << 13;
        rng ^= rng >>> 17;
        rng ^= rng << 5;
        return (rng & 0xffff) / 65536f;
    }
}
