package com.chigusa.jsncraft.skill;

/**
 * 「今のダメージはスキルによるもの／会心」という目印。ダメージの数字の色を決めるのに使う。
 * ダメージの処理は同じ流れの中で続けて起きるので、その間だけ立てておく。
 */
public final class HitFlags {
    public static final ThreadLocal<Boolean> SKILL = ThreadLocal.withInitial(() -> false);
    public static final ThreadLocal<Boolean> CRIT = ThreadLocal.withInitial(() -> false);
    /** 会心で上がった分（＋0.5 なら 1.5倍）。博徒の強化と足し算にするのに使う */
    public static final ThreadLocal<Double> CRIT_BONUS = ThreadLocal.withInitial(() -> 0.0);

    private HitFlags() {}
}
