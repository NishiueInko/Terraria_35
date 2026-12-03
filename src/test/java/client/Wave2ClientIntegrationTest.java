package client;

import client.AudioManager.MusicTrack;
import core.GameEngine;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import world.Lootable;
import world.World;
import world.block.Block;
import world.entity.DeerclopsBoss;
import world.entity.Player;
import world.time.TimePhase;
import world.time.WorldTime;
import world.wall.Wall;

public final class Wave2ClientIntegrationTest {
    public static void main(String[] args) throws ReflectiveOperationException {
        AssetManager assets = new AssetManager();
        for (byte id = 1; id <= Lootable.ITEM_FORBIDDEN_FRAGMENT; id++) {
            assert assets.itemIcon(id) != null : "Thiếu icon vật phẩm " + id;
        }
        for (byte block = 1; block < Block.count(); block++) {
            assert assets.tile(block, 0) != null : "Thiếu ảnh khối " + block;
        }
        for (byte wall = 1; wall < Wall.count(); wall++) {
            assert assets.wall(wall) != null : "Thiếu ảnh tường " + wall;
        }
        assert assets.snowTreeTop() != null;
        for (byte mob = TimePhase.MOB_ICE_SLIME; mob <= TimePhase.MOB_SAND_SLIME; mob++) {
            for (int f = 0; f < 2; f++) assert assets.mobSprite(mob, f) != null;
        }
        for (byte p = 0; p < 7; p++) assert assets.projectileSprite(p) != null;
        for (int f = 0; f < 12; f++) assert hasVisiblePixels(assets.deerclopsSprite(f));
        for (int a = 0; a < 16; a++) {
            assert hasVisiblePixels(assets.scourgeHead(a));
            assert hasVisiblePixels(assets.scourgeTail(a));
            for (int v = 0; v < 4; v++) assert hasVisiblePixels(assets.scourgeBody(v, a));
        }
        assert "1500".equals(assets.numberText(DeerclopsBoss.MAX_HP));

        World world = new World();
        Player player = new Player(world);
        Camera camera = new Camera(1280, 720);
        Minimap minimap = new Minimap();
        WorldRenderer renderer = new WorldRenderer(assets, 1280, 720);
        VisualEffects effects = new VisualEffects();
        BufferedImage frame = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = frame.createGraphics();
        try {
            renderBiome(g, renderer, world, player, camera, minimap, effects, 40, World.BOSS_DEERCLOPS, false);
            world.deerclopsBoss().deactivate();
            renderBiome(g, renderer, world, player, camera, minimap, effects, 350, World.BOSS_DESERT_SCOURGE, true);
        } finally {
            g.dispose();
        }
        checkMusicPriority();
    }

    private static void renderBiome(Graphics2D g, WorldRenderer renderer, World world, Player player,
            Camera camera, Minimap minimap, VisualEffects effects, int x, byte boss, boolean fullMap) {
        int surface = world.surfaceY(x);
        movePlayer(world, player, x);
        assert world.summonBoss(player, boss);
        for (int t = 0; t < 5; t++) world.updateWorld(player);
        minimap.sync(world, player);
        assert minimap.pixelAt(x, surface) != Minimap.FOG_COLOR;
        camera.reset(player, world);
        renderer.render(g, world, player, camera, -1, -1, false, false, false, 0, -1, -1, -1, minimap, fullMap, effects);
    }

    private static void checkMusicPriority() throws ReflectiveOperationException {
        AudioManager audio = new AudioManager();
        GameEngine engine = new GameEngine(audio);
        Method update = GameEngine.class.getDeclaredMethod("update");
        update.setAccessible(true);
        audio.setMusicTrack(MusicTrack.BOSS);
        update.invoke(engine);
        assert audio.musicTrack() == MusicTrack.MENU;

        engine.getMouseListeners()[0].mousePressed(new MouseEvent(engine, MouseEvent.MOUSE_PRESSED,
            0, 0, 600, 420, 1, false, MouseEvent.BUTTON1));
        update.invoke(engine);
        assert audio.musicTrack() == MusicTrack.DAY;
        Field worldField = GameEngine.class.getDeclaredField("world");
        Field playerField = GameEngine.class.getDeclaredField("player");
        worldField.setAccessible(true);
        playerField.setAccessible(true);
        World world = (World) worldField.get(engine);
        Player player = (Player) playerField.get(engine);
        world.time().setTicks(WorldTime.NIGHT_START);
        update.invoke(engine);
        assert audio.musicTrack() == MusicTrack.NIGHT;

        movePlayer(world, player, 350);
        update.invoke(engine);
        assert audio.musicTrack() == MusicTrack.DESERT;
        movePlayer(world, player, 40);
        update.invoke(engine);
        assert audio.musicTrack() == MusicTrack.SNOW;
        assert world.summonBoss(player, World.BOSS_DEERCLOPS);
        update.invoke(engine);
        assert audio.musicTrack() == MusicTrack.BOSS;
    }

    private static void movePlayer(World world, Player player, int x) {
        player.restoreSavedState(x * World.TILE_SIZE, (world.surfaceY(x) - 2) * World.TILE_SIZE,
            Player.MAX_HP, Player.MAX_MANA, 0);
    }

    private static boolean hasVisiblePixels(BufferedImage image) {
        assert image != null;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) return true;
            }
        }
        return false;
    }
}
