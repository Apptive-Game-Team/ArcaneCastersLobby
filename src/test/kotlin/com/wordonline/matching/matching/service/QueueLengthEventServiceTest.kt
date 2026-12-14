package com.wordonline.matching.matching.service

import com.wordonline.matching.matching.repository.MatchTicketRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class QueueLengthEventServiceTest {
    private val repository = mock<MatchTicketRepository>()
    private val changes = MutableSharedFlow<Unit>()
    private val heartbeat = Duration.ofSeconds(15)

    @Test
    fun `연결마다 최신 인원을 보내고 Redis 구독과 조회를 공유하다 마지막 연결이 끊기면 멈춘다`() = runTest {
        var count = 1L
        var reads = 0
        whenever(repository.queueChanges()).thenReturn(changes)
        whenever(repository.size()).thenAnswer { reads++; count }
        val events = queueLengths(repository, heartbeat, backgroundScope)
        val first = mutableListOf<Long>()
        val second = mutableListOf<Long>()

        val a = backgroundScope.launch { events.toList(first) }
        runCurrent()
        assertThat(first).containsExactly(1L)
        count = 2L
        val b = backgroundScope.launch { events.toList(second) }
        runCurrent()
        assertThat(changes.subscriptionCount.value).isEqualTo(1)
        assertThat(second).containsExactly(2L)

        val before = reads
        count = 0L
        changes.emit(Unit)
        runCurrent()
        assertThat(reads).isEqualTo(before + 1)
        changes.emit(Unit)
        runCurrent()
        assertThat(first).containsExactly(1L, 2L, 0L)
        assertThat(second).containsExactly(2L, 0L)

        a.cancelAndJoin()
        b.cancelAndJoin()
        runCurrent()
        assertThat(changes.subscriptionCount.value).isZero()
        val after = reads
        advanceTimeBy(30_000)
        assertThat(reads).isEqualTo(after)

        count = 3L
        backgroundScope.launch { events.toList(first) }
        runCurrent()
        assertThat(first).containsExactly(1L, 2L, 0L, 3L)
    }

    @Test
    fun `Redis 조회 오류를 0명으로 보내지 않고 복구 후 인원과 누락된 변동을 반영한다`() = runTest {
        whenever(repository.queueChanges()).thenReturn(changes)
        whenever(repository.size()).thenThrow(IllegalStateException("unavailable")).thenReturn(3L, 0L)
        val events = queueLengths(repository, heartbeat, backgroundScope)
        val counts = mutableListOf<Long>()
        backgroundScope.launch { events.toList(counts) }
        runCurrent()
        assertThat(counts).isEmpty()
        advanceTimeBy(1_001)
        assertThat(counts).containsExactly(3L)
        advanceTimeBy(15_000)
        assertThat(counts).containsExactly(3L, 0L)
    }

    @Test
    fun `Redis 구독을 복구하면 연결을 유지한 클라이언트도 최신 인원을 받는다`() = runTest {
        var attempts = 0
        whenever(repository.queueChanges()).thenReturn(flow {
            if (++attempts == 1) error("disconnected")
            emitAll(changes)
        })
        whenever(repository.size()).thenReturn(4L)
        val counts = mutableListOf<Long>()
        val events = queueLengths(repository, heartbeat, backgroundScope)
        backgroundScope.launch { events.toList(counts) }

        advanceTimeBy(1_001)
        assertThat(attempts).isEqualTo(2)
        assertThat(counts).containsExactly(4L)
        assertThat(changes.subscriptionCount.value).isEqualTo(1)
    }
}
