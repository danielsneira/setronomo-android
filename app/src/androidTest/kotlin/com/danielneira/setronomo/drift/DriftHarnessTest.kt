package com.danielneira.setronomo.drift

import android.util.Log
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T16's instrumentation tests: the statistics (1-3) and the device run (4-6). Run on the Mac. */
class DriftHarnessTest {
    @Test
    fun summarizeOfNoErrorsIsZero() {
        assertEquals(0.0 to 0.0, DriftHarness.summarize(emptyList()))
    }

    @Test
    fun summarizeReportsTheLastErrorAsDrift() {
        assertEquals(3.0, DriftHarness.summarize(listOf(0.0, 1.0, 3.0)).first, 0.0)
    }

    @Test
    fun summarizeP95IsTheNinetyFifthPercentileOfAbsoluteError() {
        val errors = (1..100).map { if (it % 2 == 0) it.toDouble() else -it.toDouble() }
        assertEquals(95.0, DriftHarness.summarize(errors).second, 0.0)
    }

    @Test
    fun sixtySecondsAt120BpmDeliversAll121Beats() {
        val report = DriftHarness.run()
        Log.i(TAG, report.toString())
        assertEquals(121, report.beatCount)
    }

    @Test
    fun driftAndJitterStayInsideTheSection8Thresholds() {
        val report = DriftHarness.run()
        Log.i(TAG, report.toString())
        assertTrue("drift ${report.driftMs} ms", kotlin.math.abs(report.driftMs) <= DriftReport.MAX_DRIFT_MS)
        assertTrue("p95 ${report.p95JitterMs} ms", report.p95JitterMs <= DriftReport.MAX_P95_MS)
    }

    @Test
    fun droppedBeatsAndUnderrunsAreReportedNotHidden() {
        val report = DriftHarness.run(seconds = 10)
        Log.i(TAG, "performanceMode=${report.performanceMode} lowLatency=${DriftHarness.isLowLatency(report.performanceMode)} " +
            "dropped=${report.droppedBeats} underruns=${report.underruns}")
        assertEquals(0, report.droppedBeats)
    }

    private companion object {
        const val TAG = "DriftHarness"
    }
}
