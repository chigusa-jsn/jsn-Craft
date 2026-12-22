package com.chigusa.jsncraft.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 職業1つ分の設定。data/jsn_craft/jsn_jobs/*.json から読み込まれる。
 * 職業を増やすときは、Javaを書かずにJSONファイルを1つ足すだけでOK。
 */
public record JobDefinition(
        Component name,
        JobType type,
        JobTier tier,
        int maxLevel,
        List<Requirement> requires,
        List<XpRule> xp,
        int skillPointsPerLevel,
        List<BoardNode> board,
        List<SkillUnlock> skills,
        String boardStyle,
        java.util.Optional<com.chigusa.jsncraft.secret.Secret> secret
) {
    public static final Codec<JobDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            ComponentSerialization.CODEC.fieldOf("name").forGetter(JobDefinition::name),
            JobType.CODEC.fieldOf("type").forGetter(JobDefinition::type),
            JobTier.CODEC.optionalFieldOf("tier", JobTier.BASIC).forGetter(JobDefinition::tier),
            Codec.intRange(1, 1000).optionalFieldOf("max_level", 50).forGetter(JobDefinition::maxLevel),
            Requirement.CODEC.listOf().optionalFieldOf("requires", List.of()).forGetter(JobDefinition::requires),
            XpRule.CODEC.listOf().optionalFieldOf("xp", List.of()).forGetter(JobDefinition::xp),
            Codec.intRange(0, 100).optionalFieldOf("skill_points_per_level", 1).forGetter(JobDefinition::skillPointsPerLevel),
            BoardNode.CODEC.listOf().optionalFieldOf("board", List.of()).forGetter(JobDefinition::board),
            SkillUnlock.CODEC.listOf().optionalFieldOf("skills", List.of()).forGetter(JobDefinition::skills),
            Codec.STRING.optionalFieldOf("board_style", "tree").forGetter(JobDefinition::boardStyle),
            com.chigusa.jsncraft.secret.Secret.CODEC.optionalFieldOf("secret").forGetter(JobDefinition::secret)
    ).apply(i, JobDefinition::new));

    /** スキルを覚えるレベル。skill は data/<名前空間>/jsn_skills/ のスキルID。 */
    public record SkillUnlock(ResourceLocation skill, int level) {
        public static final Codec<SkillUnlock> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("skill").forGetter(SkillUnlock::skill),
                Codec.INT.optionalFieldOf("level", 1).forGetter(SkillUnlock::level)
        ).apply(i, SkillUnlock::new));
    }

    /** かくし職業（条件を満たして解放するまで、一覧にもコマンドにも出ない） */
    public boolean hidden() {
        return secret.isPresent();
    }

    public java.util.Optional<BoardNode> node(String id) {
        return board.stream().filter(n -> n.id().equals(id)).findFirst();
    }

    /** 転職条件：「この職業がこのレベル以上」。合体職なら2つ書けばいい。 */
    public record Requirement(ResourceLocation job, int level) {
        public static final Codec<Requirement> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("job").forGetter(Requirement::job),
                Codec.INT.fieldOf("level").forGetter(Requirement::level)
        ).apply(i, Requirement::new));
    }

    /**
     * 経験値のもらえる行動。
     * action: "break_block"（ブロックを壊す） / "place_block"（置く） / "kill_entity"（モブを倒す） / "fish"（釣る） / "harvest"（実った作物を収穫する）
     *         / "heal"（回復の魔法で回復した量10ごと。target は "ally"＝味方 / "self"＝自分）
     * target: "minecraft:stone" のようなID、"#minecraft:logs" のようなタグ、"*" で何でも
     */
    public record XpRule(String action, String target, int xp) {
        public static final Codec<XpRule> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("action").forGetter(XpRule::action),
                Codec.STRING.fieldOf("target").forGetter(XpRule::target),
                Codec.INT.fieldOf("xp").forGetter(XpRule::xp)
        ).apply(i, XpRule::new));

        public boolean matchesBlock(BlockState state) {
            if (target.equals("*")) return true;
            if (target.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(target.substring(1));
                return tag != null && state.is(TagKey.create(Registries.BLOCK, tag));
            }
            ResourceLocation id = ResourceLocation.tryParse(target);
            return id != null && id.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
        }

        /**
         * 釣った物に当てはまるか。category は "fish" / "junk" / "treasure" / "lord"。
         * target に "@treasure" のように書くと、その種類ぜんぶに当てはまる。
         */
        public boolean matchesItem(net.minecraft.world.item.ItemStack stack, String category) {
            if (target.equals("*")) return true;
            if (target.startsWith("@")) return target.substring(1).equals(category);
            if (target.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(target.substring(1));
                return tag != null && stack.is(TagKey.create(Registries.ITEM, tag));
            }
            ResourceLocation id = ResourceLocation.tryParse(target);
            return id != null && id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        }

        public boolean matchesEntity(Entity entity) {
            if (target.equals("*")) return true;
            if (target.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(target.substring(1));
                return tag != null && entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, tag));
            }
            ResourceLocation id = ResourceLocation.tryParse(target);
            return id != null && id.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
        }
    }
}
