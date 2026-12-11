package com.chigusa.jsncraft.airship;

/** 飛空艇・潜水艦のアタッチメントの種類。group が同じものは1つまで（ブースターⅠ〜Ⅲ） */
public enum VehicleAttachment {
    BOOSTER_1("booster_1", "ブースターⅠ", "booster", true, true, true, "ブーストキー（X）で入／切。入れている間は速くなる（×1.5・燃料3倍）"),
    BOOSTER_2("booster_2", "ブースターⅡ", "booster", true, true, true, "ブーストキー（X）で入／切。入れている間は速くなる（×1.8・燃料4倍）"),
    BOOSTER_3("booster_3", "ブースターⅢ", "booster", true, true, true, "ブーストキー（X）で入／切。入れている間は速くなる（×2.2・燃料5倍）"),
    SEARCHLIGHT("searchlight", "探照灯", "searchlight", true, true, true, "乗っている人に暗視がつく"),
    ANCHOR("anchor", "錨", "anchor", true, true, true, "止まっている間は燃料を使わない"),
    TANK("tank", "予備タンク", "tank", true, true, true, "燃料の上限が2倍"),
    CARGO("cargo", "拡張貨物庫", "cargo", true, true, true, "荷物入れが1段（9枠）増える"),
    NET("net", "回収ネット", "net", true, true, true, "近くに落ちているアイテムを荷物入れに拾う"),
    SOLAR("solar", "ソーラー帆", "solar", true, false, true, "晴れた昼間、空の下なら燃料が少しずつ回復する（飛空艇・船）"),
    PARACHUTE("parachute", "落下傘", "parachute", true, false, false, "飛空艇から降りると、ゆっくり落ちる"),
    AUTOPILOT("autopilot", "自動操縦装置", "autopilot", true, false, false, "座標・登録した場所・ワープ地点まで自動で飛ぶ"),
    CANNON("cannon", "大砲", "cannon", true, true, true, "大砲キーで撃つ（飛空艇は火の玉・潜水艦は魚雷・船は大砲弾）。見ている方向へ全方向に撃てる。燃料5秒ぶん"),
    FISH_FINDER("fish_finder", "魚群探知機", "fish_finder", false, true, true, "近くの魚の数を表示。乗ったまま釣ると、かかりやすく良い魚が出やすい"),
    FISH_NET("fish_net", "漁網", "fish_net", false, false, true, "船が進んでいる間、ときどき魚が荷物入れに入る"),
    ICEBREAKER("icebreaker", "砕氷装置", "icebreaker", false, false, true, "前にある氷を割りながら進む"),
    SHIP_LAMP("ship_lamp", "船灯", "ship_lamp", false, false, true, "船のまわりを明るく照らす"),
    SPACE_ENGINE("space_engine", "宇宙エンジン", "space_engine", true, false, false,
            "大型の飛行船（段階3）だけ。高さ320より上へ上がると大気圏を抜けて月へ行ける（燃料を満タンの半分使う）。月で高く上がると地上へ戻る");

    public final String id, label, group, desc;
    public final boolean airship, submarine, ship;

    VehicleAttachment(String id, String label, String group, boolean airship, boolean submarine, boolean ship, String desc) {
        this.id = id;
        this.label = label;
        this.group = group;
        this.airship = airship;
        this.submarine = submarine;
        this.ship = ship;
        this.desc = desc;
    }

    /** kind：0 飛空艇 / 1 潜水艦 / 2 船 */
    public boolean fits(int kind) {
        return kind == 1 ? submarine : kind == 2 ? ship : airship;
    }

    /** 段階まで見る（宇宙エンジンは大型の飛行船だけ） */
    public boolean fits(int kind, int tier) {
        if (this == SPACE_ENGINE) return kind == 0 && tier >= 3;
        return fits(kind);
    }

    public int bit() {
        return 1 << ordinal();
    }

    public int boosterLevel() {
        return this == BOOSTER_1 ? 1 : this == BOOSTER_2 ? 2 : this == BOOSTER_3 ? 3 : 0;
    }
}
