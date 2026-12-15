package com.chigusa.jsncraft.house;

/** MOD に入っている家の一覧（クリエイティブの「設計図」タブの並びと、家キットの絵の番号）。tools/house_icons.py が作る */
public final class HouseCatalog {
    public static final String[][] LIST = {
            {"guild", "和風ギルド「月灯り亭」"},
            {"casino", "竜宮楼（カジノ）"},
            {"shrine", "神社"},
            {"watchtower", "見張り櫓"},
            {"bathhouse", "銭湯"},
            {"shop_tools", "道具屋"},
            {"shop_smith", "鍛冶屋"},
            {"shop_tea", "茶屋"},
            {"shop_medicine", "薬屋"},
            {"shop_books", "本屋"},
            {"shop_kimono", "呉服屋"},
            {"shop_rice", "米屋"},
            {"shop_soba", "そば屋"},
            {"shop_antique", "骨董屋"},
            {"shop_materials", "素材屋"},
            {"house_small", "民家（小）"},
            {"house_large", "民家（大）"},
            {"house_large_earth", "民家（大）土壁"},
            {"house_large_dark", "民家（大）焼杉"},
            {"house_large_blue", "民家（大）青瓦"},
            {"house_large_red", "民家（大）赤壁"},
            {"ryugu_house_small", "竜宮の家（小）"},
            {"ryugu_house_large", "竜宮の屋敷（大）"},
            {"ryugu_pavilion", "竜宮の離れ"},
            {"stall_small", "露店（2×2）"},
            {"stall_large", "露店（3×3）"},
            {"cabin", "小さな小屋"},
            {"brick", "レンガの家"},
            {"wood", "木の家"},
            {"road_straight", "道：まっすぐ"},
            {"road_corner", "道：曲がり角"},
            {"road_t", "道：T字路"},
            {"road_cross", "道：十字路"},
            {"road_plaza", "道：広場"}
    };

    /** 家キットの絵の番号（1から。一覧にない家は 0 = ふつうの家キットの絵） */
    public static int index(String id) {
        for (int i = 0; i < LIST.length; i++) if (LIST[i][0].equals(id)) return i + 1;
        return 0;
    }

    private HouseCatalog() {}
}
