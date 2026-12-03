package com.inferris.common.domain.catalog;

/** One literal, independently colored segment of the catalog-defined rank tag. */
public record RankTagSegment(String text, String colorHex) {
}
