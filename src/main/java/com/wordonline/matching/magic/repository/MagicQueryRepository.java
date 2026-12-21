package com.wordonline.matching.magic.repository;

import com.wordonline.matching.magic.domain.Magic;
import com.wordonline.matching.magic.dto.MagicListRow;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;

public interface MagicQueryRepository extends R2dbcRepository<Magic, Long> {

    @Query("""
select
  m.id as "id",
  m.name as "name",
  mana.value as "mana_cost",
  m.indicator::text as "indicator",
  pe.elements as "elements",
  m.cast_kind as "cast_kind",
  -- 마법서 설정 컬럼이 없는 DB에서도 마법 목록을 읽을 수 있도록 행에서 키를 찾는다.
  nullif(to_jsonb(m) -> 'display_stats', 'null'::jsonb)::text as "display_stats"
from magics m
left join game_objects go on go.name = m.name
left join parameters mp on mp.name = 'mana_cost'
left join parameter_values mana on mana.game_object_id = go.id and mana.parameter_id = mp.id
left join lateral (
  select string_agg(prefab_elements.element, ',' order by prefab_elements.element) as elements
  from prefab_elements
  where prefab_elements.prefab = m.prefab
) pe on true
where m.purpose = 'PLAYER'
order by m.id
""")
    Flux<MagicListRow> findAllWithManaCostAndIndicator();
}
