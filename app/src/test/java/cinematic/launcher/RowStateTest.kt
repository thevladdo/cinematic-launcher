package cinematic.launcher

import cinematic.launcher.ui.RowState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RowStateTest {
    private val row = listOf("a", "b", "c")

    @Test fun railBlurFollowsTheCardPassingUnderIt() = runBlocking<Unit> {
        val s = RowState()
        val steps = (0..200).map { s.pos.snapTo(it / 100f); s.under(row) }
        assertEquals(0f, steps.first(), 0f)
        steps.zipWithNext { a, b -> assertTrue("$a -> $b", b - a in 0f..0.04f) }
        steps.drop(100).forEach { assertEquals(1f, it, 0f) }
    }
}
