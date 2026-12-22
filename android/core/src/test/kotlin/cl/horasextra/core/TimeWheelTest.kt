package cl.horasextra.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeWheelTest {

    @Test
    fun wrapKeepsTimesInsideTheDay() {
        assertEquals(23 * 60 + 55, TimeWheel.wrap(10 - 15))
        assertEquals(5, TimeWheel.wrap(23 * 60 + 50 + 15))
        assertEquals(540, TimeWheel.wrap(540))
    }

    @Test
    fun minuteStepIsFiveUnlessATimeDoesNotFit() {
        assertEquals(5, TimeWheel.minuteStep(540, 1080))
        assertEquals(5, TimeWheel.minuteStep(null, 545))
        assertEquals(1, TimeWheel.minuteStep(8 * 60 + 47, 540))
    }

    @Test
    fun nearestIndexTakesTheShortWay() {
        // Rueda de horas (24 valores) centrada en una fila que muestra 23.
        val center = 24 * 500 + 23
        assertEquals(center + 1, TimeWheel.nearestIndex(center, 24, 0))
        assertEquals(center - 2, TimeWheel.nearestIndex(center, 24, 21))
        assertEquals(center, TimeWheel.nearestIndex(center, 24, 23))
        assertEquals(0, TimeWheel.nearestIndex(center, 24, 9) % 24 - 9)
    }

    @Test
    fun lengthBetweenHandlesNightShifts() {
        assertEquals(540, TimeWheel.lengthBetween(540, 1080))
        assertEquals(8 * 60, TimeWheel.lengthBetween(22 * 60, 6 * 60))
        assertEquals("9h 00m", TimeWheel.lengthLabel(540))
        assertEquals("7h 05m", TimeWheel.lengthLabel(425))
    }
}
