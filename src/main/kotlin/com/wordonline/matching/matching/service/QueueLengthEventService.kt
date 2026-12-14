package com.wordonline.matching.matching.service

import com.wordonline.matching.matching.config.MatchEventStreamProperties
import com.wordonline.matching.matching.repository.MatchTicketRepository
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.shareIn
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Duration

private val log = LoggerFactory.getLogger(QueueLengthEventService::class.java)

@Service
class QueueLengthEventService(
    repository: MatchTicketRepository,
    properties: MatchEventStreamProperties,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, error ->
        log.error("매칭 대기 인원 전송 중 오류가 발생했습니다.", error)
    })
    private val lengths = queueLengths(repository, properties.heartbeatInterval, scope)

    fun events(): Flow<Long> = lengths

    @PreDestroy
    fun stop() = scope.cancel()
}

internal fun queueLengths(
    repository: MatchTicketRepository,
    heartbeatInterval: Duration,
    scope: CoroutineScope,
): Flow<Long> {
    val subscriptions = MutableSharedFlow<Unit>(replay = 1)
    // Redis가 재연결되거나 이전 버전의 로비가 큐를 수정하면 알림을 놓칠 수 있다.
    val reconciliation = flow {
        while (true) {
            delay(heartbeatInterval.toMillis())
            emit(Unit)
        }
    }

    // 구독자가 있는 동안 로비마다 한 번만 구독한다. 알림이 겹치면 최종 인원을 다시 읽는다.
    val lengths = merge(subscriptions, repository.queueChanges(), reconciliation)
        .conflate()
        .map { repository.size() }
        .retryWhen { cause, attempt ->
            log.warn("매칭 대기 인원 구독을 다시 시도합니다.", cause)
            delay(1_000L shl attempt.coerceAtMost(4).toInt())
            true
        }
        .shareIn(scope, SharingStarted.WhileSubscribed())

    // 재접속할 때 이전 값을 먼저 보내지 않도록 구독을 등록한 뒤 새 조회를 요청한다.
    return lengths.onSubscription { subscriptions.emit(Unit) }.conflate().distinctUntilChanged()
}
