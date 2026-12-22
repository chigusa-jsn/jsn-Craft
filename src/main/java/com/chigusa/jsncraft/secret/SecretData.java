package com.chigusa.jsncraft.secret;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * かくし職業の記録（プレイヤーごと・死んでも消えない）。
 *  unlocked：解放した職業ID / counts：条件の数（"kill|職業ID" など） / flags：一度だけ出すささやき等の印
 *  graves：ネクロマンサーの墓標（"dim|x|y|z"） / souls：ネクロマンサーの魂
 */
public class SecretData {
    public static final Codec<SecretData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("unlocked", List.of()).forGetter(d -> new ArrayList<>(d.unlocked)),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("counts", Map.of()).forGetter(d -> d.counts),
            Codec.STRING.listOf().optionalFieldOf("flags", List.of()).forGetter(d -> new ArrayList<>(d.flags)),
            Codec.STRING.listOf().optionalFieldOf("graves", List.of()).forGetter(d -> d.graves),
            Codec.INT.optionalFieldOf("souls", 0).forGetter(d -> d.souls),
            Codec.INT.optionalFieldOf("grave_pick", 0).forGetter(d -> d.gravePick)
    ).apply(i, SecretData::new));

    final Set<String> unlocked;
    final Map<String, Integer> counts;
    final Set<String> flags;
    public final List<String> graves;
    public int souls;
    public int gravePick;

    public SecretData() {
        this(List.of(), Map.of(), List.of(), List.of(), 0, 0);
    }

    private SecretData(List<String> unlocked, Map<String, Integer> counts, List<String> flags, List<String> graves, int souls, int gravePick) {
        this.unlocked = new HashSet<>(unlocked);
        this.counts = new HashMap<>(counts);
        this.flags = new HashSet<>(flags);
        this.graves = new ArrayList<>(graves);
        this.souls = souls;
        this.gravePick = gravePick;
    }

    public boolean unlocked(String job) {
        return unlocked.contains(job);
    }

    public boolean unlock(String job) {
        return unlocked.add(job);
    }

    public boolean lock(String job) {
        return unlocked.remove(job);
    }

    public Set<String> unlockedSet() {
        return unlocked;
    }

    public int count(String key) {
        return counts.getOrDefault(key, 0);
    }

    public int add(String key, int n) {
        return counts.merge(key, n, Integer::sum);
    }

    public void setCount(String key, int n) {
        counts.put(key, n);
    }

    /** 印をつける。初めてなら true */
    public boolean flag(String key) {
        return flags.add(key);
    }
}
