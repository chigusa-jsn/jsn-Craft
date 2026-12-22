package com.chigusa.jsncraft.secret;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

/**
 * かくし職業の解放条件（職業の json の "secret"）。書いた条件をぜんぶ満たして、鍵のアイテムを使うと解放される。
 * <pre>
 * "secret": {
 *   "kill":    { "target": "#minecraft:undead", "count": 100, "label": "アンデッドを倒す", "hidden_label": "？？？を倒す" },
 *   "item":    "jsn_craft:necro_tome",                       … 鍵のアイテム（右クリックで進み具合を見る・そろったら解放）
 *   "job_any": { "jobs": ["jsn_craft:mage", …], "level": 30, "label": "魔法の心得", "reveal_level": 20 },
 *   "whispers": [ { "kills": 30, "text": "…どこかで、死者がささやいている" } ],
 *   "unlock_text": "…契約は成された",
 *   "gift": "jsn_craft:rusty_scythe",                        … 解放したときにもらえる物
 *   "first_gift": ["jsn_craft:necro_1_head", …]               … 初めてその職業に転職したときにもらえる物
 * }
 * </pre>
 * label は条件の名前。job_any の label は、どれかの職業が reveal_level に届くまで「？？？」で出す。
 */
public record Secret(Optional<Kill> kill, Optional<ResourceLocation> item, Optional<JobAny> jobAny, List<Whisper> whispers,
                     String unlockText, Optional<ResourceLocation> gift, List<ResourceLocation> firstGift) {

    public static final Codec<Secret> CODEC = RecordCodecBuilder.create(i -> i.group(
            Kill.CODEC.optionalFieldOf("kill").forGetter(Secret::kill),
            ResourceLocation.CODEC.optionalFieldOf("item").forGetter(Secret::item),
            JobAny.CODEC.optionalFieldOf("job_any").forGetter(Secret::jobAny),
            Whisper.CODEC.listOf().optionalFieldOf("whispers", List.of()).forGetter(Secret::whispers),
            Codec.STRING.optionalFieldOf("unlock_text", "…封印が解かれた").forGetter(Secret::unlockText),
            ResourceLocation.CODEC.optionalFieldOf("gift").forGetter(Secret::gift),
            ResourceLocation.CODEC.listOf().optionalFieldOf("first_gift", List.of()).forGetter(Secret::firstGift)
    ).apply(i, Secret::new));

    /** 決まった敵を倒した数。target は "minecraft:zombie" / "#minecraft:undead" / "*" */
    public record Kill(String target, int count, String label, String hiddenLabel) {
        public static final Codec<Kill> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("target").forGetter(Kill::target),
                Codec.INT.fieldOf("count").forGetter(Kill::count),
                Codec.STRING.optionalFieldOf("label", "敵を倒す").forGetter(Kill::label),
                Codec.STRING.optionalFieldOf("hidden_label", "").forGetter(Kill::hiddenLabel)
        ).apply(i, Kill::new));
    }

    /** どれかの職業が level 以上 */
    public record JobAny(List<ResourceLocation> jobs, int level, String label, int revealLevel) {
        public static final Codec<JobAny> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.listOf().fieldOf("jobs").forGetter(JobAny::jobs),
                Codec.INT.fieldOf("level").forGetter(JobAny::level),
                Codec.STRING.optionalFieldOf("label", "職業の心得").forGetter(JobAny::label),
                Codec.INT.optionalFieldOf("reveal_level", 0).forGetter(JobAny::revealLevel)
        ).apply(i, JobAny::new));
    }

    /** 倒した数が kills になったとき、本人にだけ出す一言 */
    public record Whisper(int kills, String text) {
        public static final Codec<Whisper> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("kills").forGetter(Whisper::kills),
                Codec.STRING.fieldOf("text").forGetter(Whisper::text)
        ).apply(i, Whisper::new));
    }
}
