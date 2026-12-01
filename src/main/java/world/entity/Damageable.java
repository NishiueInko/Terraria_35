package world.entity;

/** Hợp đồng nhận sát thương, đẩy lùi và kiểm tra trạng thái tử vong. */
public interface Damageable {
    /** Áp dụng sát thương và lực đẩy lùi; trả true nếu thực thể thực sự bị trúng đòn. */
    boolean takeDamage(int amount, float knockbackX, float knockbackY);

    /** Cho biết thực thể đã hết máu hay chưa. */
    boolean isDead();
}
