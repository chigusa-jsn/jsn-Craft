package com.chigusa.jsncraft.airship;

/** 飛空艇・潜水艦のアタッチメントの種類。group が同じものは1つまで（ブースターⅠ〜Ⅲ） */
public enum VehicleAttachment {
    BOOSTER_1("booster_1", "ブースターⅠ", "booster", true, true, "ブーストキーで一時的に速くなる（×1.5・燃料3倍）"),
    BOOSTER_2("booster_2", "ブースターⅡ", "booster", true, true, "ブーストキーで一時的に速くなる（×1.8・燃料4倍）"),
    BOOSTER_3("booster_3", "ブースターⅢ", "booster", true, true, "ブーストキーで一時的に速くなる（×2.2・燃料5倍）"),
    SEARCHLIGHT("searchlight", "探照灯", "searchlight", true, true, "乗っている人に暗視がつく"),
    ANCHOR("anchor", "錨", "anchor", true, true, "止まっている間は燃料を使わない"),
    TANK("tank", "予備タンク", "tank", true, true, "燃料の上限が2倍"),
    CARGO("cargo", "拡張貨物庫", "cargo", true, true, "荷物入れが1段（9枠）増える"),
    NET("net", "回収ネット", "net", true, true, "近くに落ちているアイテムを荷物入れに拾う"),
    SOLAR("solar", "ソーラー帆", "solar", true, false, "晴れた昼間、空の下なら燃料が少しずつ回復する"),
    PARACHUTE("parachute", "落下傘", "parachute", true, false, "飛空艇から降りると、ゆっくり落ちる"),
    AUTOPILOT("autopilot", "自動操縦装置", "autopilot", true, false, "画面で選んだワープ地点まで自動で飛ぶ"),
    CANNON("cannon", "大砲", "cannon", true, true, "大砲キーで撃つ（飛空艇は火の玉・潜水艦は魚雷）。燃料5秒ぶん"),
    FISH_FINDER("fish_finder", "魚群探知機", "fish_finder", false, true, "近くの魚の数を表示。乗ったまま釣ると、かかりやすく良い魚が出やすい");

    public final String id, label, group, desc;
    public final boolean airship, submarine;

    VehicleAttachment(String id, String label, String group, boolean airship, boolean submarine, String desc) {
        this.id = id;
        this.label = label;
        this.group = group;
        this.airship = airship;
        this.submarine = submarine;
        this.desc = desc;
    }

    public boolean fits(boolean sub) {
        return sub ? submarine : airship;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public int boosterLevel() {
        return this == BOOSTER_1 ? 1 : this == BOOSTER_2 ? 2 : this == BOOSTER_3 ? 3 : 0;
    }
}
