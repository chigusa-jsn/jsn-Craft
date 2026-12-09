package com.chigusa.jsncraft.rare;

/**
 * レアなクリーパーたち。
 * XP：倒すと職業経験値（戦闘・生活の両方）。どの攻撃も1ダメージ（メタルスライム枠）
 * CARRY：宝運び。叩くと小物をこぼし、倒すと未鑑定の装備を1〜3個（トレジャーゴブリン枠）
 */
public enum RareKind {
    GOLDEN("golden_creeper", "ゴールデンクリーパー", true, "overworld", 500, 30),
    SILVER("silver_creeper", "シルバークリーパー", true, "nether", 800, 30),
    CRYSTAL("crystal_creeper", "クリスタルクリーパー", true, "end", 1000, 30),
    TREASURE("treasure_creeper", "宝運びクリーパー", false, "overworld", 0, 20),
    GOLD_CARRIER("gold_carrier_creeper", "金貨運びクリーパー", false, "nether", 0, 20),
    SHULKER_CARRIER("shulker_carrier_creeper", "シュルカー運びクリーパー", false, "end", 0, 20);

    public final String id, name, place;
    public final boolean xp;
    public final int jobXp, seconds;

    RareKind(String id, String name, boolean xp, String place, int jobXp, int seconds) {
        this.id = id;
        this.name = name;
        this.xp = xp;
        this.place = place;
        this.jobXp = jobXp;
        this.seconds = seconds;
    }
}
