package world.entity;

import world.World;

/** Chiến lược AI tĩnh quyết định hành vi di chuyển của sinh vật mỗi tick. */
public interface MobBehavior {
    /** Tính và áp dụng ý định di chuyển, nhảy vượt bậc cho sinh vật. */
    void tickAI(Mob mob, World world, Player player);
}
