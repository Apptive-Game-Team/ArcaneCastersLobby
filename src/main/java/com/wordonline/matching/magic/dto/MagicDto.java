package com.wordonline.matching.magic.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;

import java.util.List;

public record MagicDto(
        Long id,
        String name,
        /**
         * Every element of the magic, read from {@code prefab_elements} for
         * {@code magics.prefab}. Falls back to a single-element list holding
         * {@code magics.element} when the magic has no prefab or the prefab has no rows
         * there. The single {@code element} field is gone: it held one value for magics
         * that carry several, so the list is the only element the response states.
         */
        List<String> elements,
        Integer manaCost,
        /**
         * jsonb document from {@code magics.indicator}, carried through as-is. The lobby
         * server does not parse or validate it: the query reads the column as
         * {@code m.indicator::text}. {@code @JsonRawValue} tells Jackson to emit the
         * string's content inline as a JSON object instead of an escaped string; a
         * {@code null} value still serializes as a real JSON {@code null}.
         */
        @JsonRawValue String indicator,
        /**
         * {@code magics.cast_kind}: what the card puts on the field - Spawn (unit), Summon
         * (building), Drop, Explosion or Shot. The client filters cards by it and decides whether
         * a cast snaps to a clicked unit.
         */
        String castKind,
        @JsonRawValue String displayStats
) {
}
