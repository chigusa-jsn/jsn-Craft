package com.chigusa.jsncraft.compat;

/**
 * JEI が入っているときだけ、JEI 側（compat/jei）がここに処理を入れる。
 * ほかの場所からは JEI のクラスを直接さわらないように、ここを通す。
 */
public final class JeiHook {
    /** 調理台・酒樽のレシピがサーバーから届いたとき、JEI の一覧を入れ替える */
    public static Runnable refreshCooking;

    public static void cookingChanged() {
        Runnable r = refreshCooking;
        if (r != null) {
            try {
                r.run();
            } catch (Throwable t) {
                com.chigusa.jsncraft.JsnCraft.LOGGER.warn("JEI のレシピ更新に失敗しました", t);
            }
        }
    }

    private JeiHook() {}
}
