package com.danielneira.setronomo.platform.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BeatQueueTest {
    private val click = ShortArray(4) { (it + 1).toShort() }

    @Test
    fun `a new queue has written no frames, dropped nothing and owes nothing`() {
        val queue = BeatQueue()

        assertEquals(0L, queue.framesWritten)
        assertEquals(0, queue.droppedBeats)
        assertEquals(0, queue.pendingCount)
    }

    @Test
    fun `filling a block advances the frame cursor by the block size`() {
        val queue = BeatQueue()

        queue.fillNextBlock(ShortArray(100))
        queue.fillNextBlock(ShortArray(100))

        assertEquals(200L, queue.framesWritten)
    }

    @Test
    fun `a scheduled beat sounds at its frame in the block that holds it`() {
        val queue = BeatQueue()
        queue.schedule(103, click)

        val first = ShortArray(100)
        queue.fillNextBlock(first)
        assertTrue(first.all { it.toInt() == 0 })
        assertEquals(1, queue.pendingCount)

        val second = ShortArray(100)
        queue.fillNextBlock(second)
        assertEquals(listOf<Short>(1, 2, 3, 4), second.copyOfRange(3, 7).toList())
        assertEquals(0, queue.pendingCount)
    }

    @Test
    fun `a beat whose frame has already passed is dropped and counted`() {
        val queue = BeatQueue()
        queue.fillNextBlock(ShortArray(100))
        queue.schedule(50, click)

        val block = ShortArray(100)
        queue.fillNextBlock(block)

        assertEquals(1, queue.droppedBeats)
        assertEquals(0, queue.pendingCount)
        assertTrue(block.all { it.toInt() == 0 })
    }

    @Test
    fun `cancel clears what is owed without counting it as dropped and keeps the cursor`() {
        val queue = BeatQueue()
        queue.fillNextBlock(ShortArray(100))
        queue.schedule(150, click)
        queue.schedule(500, click)

        queue.cancel()
        queue.fillNextBlock(ShortArray(100))

        assertEquals(0, queue.pendingCount)
        assertEquals(0, queue.droppedBeats)
        assertEquals(200L, queue.framesWritten)
    }

    @Test
    fun `a beat spanning two blocks is finished in the second`() {
        val queue = BeatQueue()
        queue.schedule(2, click)

        val first = ShortArray(4)
        queue.fillNextBlock(first)
        assertEquals(listOf<Short>(0, 0, 1, 2), first.toList())
        assertEquals(1, queue.pendingCount)

        val second = ShortArray(4)
        queue.fillNextBlock(second)
        assertEquals(listOf<Short>(3, 4, 0, 0), second.toList())
        assertEquals(0, queue.droppedBeats)
    }
}
