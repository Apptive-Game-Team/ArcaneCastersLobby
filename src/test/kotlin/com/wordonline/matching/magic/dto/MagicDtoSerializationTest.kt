package com.wordonline.matching.magic.dto

import com.fasterxml.jackson.databind.ObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder

/**
 * `indicator` carries a jsonb document from `MagicQueryRepository` as a plain `String`
 * (selected with `m.indicator::text`). The lobby must not parse or validate that document,
 * only pass it through to the client inline as a JSON object, so `MagicDto.indicator` is
 * annotated `@JsonRawValue`. This confirms Jackson emits the string's content verbatim
 * instead of a quoted, escaped string, and that a null indicator still serializes as a
 * JSON `null` rather than the quoted text `"null"`.
 */
class MagicDtoSerializationTest {
    private val objectMapper = Jackson2ObjectMapperBuilder.json().build<ObjectMapper>()

    @Test
    fun `indicator document is emitted inline, not as an escaped string`() {
        val dto = MagicDto(
            34L,
            "leafair",
            listOf("Nature"),
            10,
            """{"version":1,"layers":[{"shape":"circle","origin":"target","radius":{"parameter":"radius"}}]}""",
            "Explosion",
            """{"calculations":{"largeFlame":["mul","$(dragon_flame:damage)",2]}}""",
        )

        val json = objectMapper.readTree(objectMapper.writeValueAsString(dto))

        assertThat(json.at("/displayStats/calculations/largeFlame/2").asInt()).isEqualTo(2)
        assertThat(json.get("indicator").isObject)
                .`as`("indicator must decode back as a JSON object, not a string")
                .isTrue()
        assertThat(json.get("indicator").get("version").asInt()).isEqualTo(1)
        assertThat(json.get("indicator").get("layers").get(0).get("shape").asText()).isEqualTo("circle")
    }

    @Test
    fun `null indicator serializes as JSON null, not the literal text null`() {
        val dto = MagicDto(1L, "fireball", listOf("Fire"), 15, null, "Shot", null)

        val json = objectMapper.readTree(objectMapper.writeValueAsString(dto))

        assertThat(json.get("displayStats").isNull).isTrue()
        assertThat(json.has("indicator")).isTrue()
        assertThat(json.get("indicator").isNull)
                .`as`("a missing document must round-trip as JSON null, never a quoted \"null\" string")
                .isTrue()
    }
}
