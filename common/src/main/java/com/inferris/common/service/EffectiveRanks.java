package com.inferris.common.service;

import com.inferris.common.domain.catalog.Group;
import com.inferris.common.domain.catalog.Rank;
import com.inferris.common.domain.catalog.RankTagSegment;
import com.inferris.common.domain.player.InferrisPlayer;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Presentation precedence only; not an authorization decision. */
public record EffectiveRanks(List<Rank> orderedRanks) {
    public EffectiveRanks {
        orderedRanks = List.copyOf(orderedRanks);
    }

    public static EffectiveRanks resolve(InferrisPlayer player, List<Group> groups, List<Rank> ranks) {
        Map<String, Group> byGroup = groups.stream().collect(Collectors.toMap(Group::key, Function.identity()));
        Map<String, Rank> byKey = ranks.stream().collect(Collectors.toMap(Rank::key, Function.identity()));
        return new EffectiveRanks(player.rankAssignments().stream()
                .map(assignment -> {
                    Rank rank = byKey.get(assignment.rankKey());
                    return rank != null && rank.isActive() && java.util.Objects.equals(rank.groupKey(), assignment.groupKey())
                            && byGroup.containsKey(rank.groupKey()) ? rank : null;
                })
                .filter(java.util.Objects::nonNull)
                .distinct()
                .sorted(Comparator.<Rank>comparingInt(rank -> byGroup.get(rank.groupKey()).priority()).reversed()
                        .thenComparing(Comparator.comparingInt(Rank::tier).reversed())
                        .thenComparing(Rank::groupKey).thenComparing(Rank::key))
                .toList());
    }

    public Optional<Rank> highestRank() {
        return orderedRanks.stream().findFirst();
    }

    public Optional<String> effectiveNameColor() {
        return highestRank().map(Rank::usernameColorHex).filter(color -> !color.isBlank());
    }

    public Optional<Rank> prefixRank() {
        return orderedRanks.stream().filter(rank -> rank.tagSegments().stream()
                .anyMatch(segment -> !segment.text().isBlank())).findFirst();
    }

    public List<RankTagSegment> prefix() {
        return prefixRank().map(Rank::tagSegments).orElseGet(List::of);
    }
}
