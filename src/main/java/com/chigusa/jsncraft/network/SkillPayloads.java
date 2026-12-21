package com.chigusa.jsncraft.network;

import com.chigusa.jsncraft.JsnCraft;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** スキルの通信まとめ。 */
public final class SkillPayloads {

    /** スキル1つ（メニューとスキルバーの表示用） */
    public record SkillView(String id, Component name, Component description, ResourceLocation icon, boolean active,
                            int level, Component jobName, boolean learned, float stamina, float mana, float cooldown,
                            String effect, float radius, float castTime) {
        public static final Codec<SkillView> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(SkillView::id),
                ComponentSerialization.CODEC.fieldOf("name").forGetter(SkillView::name),
                ComponentSerialization.CODEC.fieldOf("description").forGetter(SkillView::description),
                ResourceLocation.CODEC.fieldOf("icon").forGetter(SkillView::icon),
                Codec.BOOL.fieldOf("active").forGetter(SkillView::active),
                Codec.INT.fieldOf("level").forGetter(SkillView::level),
                ComponentSerialization.CODEC.fieldOf("job_name").forGetter(SkillView::jobName),
                Codec.BOOL.fieldOf("learned").forGetter(SkillView::learned),
                Codec.FLOAT.fieldOf("stamina").forGetter(SkillView::stamina),
                Codec.FLOAT.fieldOf("mana").forGetter(SkillView::mana),
                Codec.FLOAT.fieldOf("cooldown").forGetter(SkillView::cooldown),
                Codec.STRING.optionalFieldOf("effect", "").forGetter(SkillView::effect),
                Codec.FLOAT.optionalFieldOf("radius", 0F).forGetter(SkillView::radius),
                Codec.FLOAT.optionalFieldOf("cast_time", 0F).forGetter(SkillView::castTime)
        ).apply(i, SkillView::new));
    }

    /**
     * サーバー → 本人：スキルの一覧、スキルバーの5枠、各枠の残り待ち時間（秒）。
     * slots の空文字は空き枠。
     */
    /** combatJob：本人の戦闘職（"shield_knight" など。見た目の切り替えに使う） */
    public record State(List<SkillView> skills, List<String> slots, List<Float> cooldownLeft, String combatJob) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(JsnCraft.id("skill_state"));
        public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                SkillView.CODEC.listOf().fieldOf("skills").forGetter(State::skills),
                Codec.STRING.listOf().fieldOf("slots").forGetter(State::slots),
                Codec.FLOAT.listOf().fieldOf("cooldown_left").forGetter(State::cooldownLeft),
                Codec.STRING.optionalFieldOf("combat_job", "").forGetter(State::combatJob)
        ).apply(i, State::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** 本人 → サーバー：スキルバーの○番を使う */
    /** aim：ねらった場所（なければ x が NaN）と、ねらった敵・仲間（なければ -1） */
    public record Cast(int slot, double x, double y, double z, int entity) implements CustomPacketPayload {
        public Cast(int slot) {
            this(slot, Double.NaN, 0, 0, -1);
        }

        public static final Type<Cast> TYPE = new Type<>(JsnCraft.id("skill_cast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cast> STREAM_CODEC = StreamCodec.of((b, c) -> {
            b.writeVarInt(c.slot());
            b.writeDouble(c.x());
            b.writeDouble(c.y());
            b.writeDouble(c.z());
            b.writeVarInt(c.entity() + 1);
        }, b -> new Cast(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readVarInt() - 1));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** 本人 → サーバー：スキルバーの○番にこのスキルをセット（空文字で外す） */
    public record Assign(int slot, String skill) implements CustomPacketPayload {
        public static final Type<Assign> TYPE = new Type<>(JsnCraft.id("skill_assign"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Assign> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Assign::slot,
                ByteBufCodecs.STRING_UTF8, Assign::skill,
                Assign::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private SkillPayloads() {}
}
