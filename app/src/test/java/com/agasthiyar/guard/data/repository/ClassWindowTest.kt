package com.agasthiyar.guard.data.repository

import com.agasthiyar.guard.data.local.ClassScheduleEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassWindowTest {
    private val monday9to1030 = ClassScheduleEntity(dayOfWeek = 2, startMinuteOfDay = 540, endMinuteOfDay = 630, className = "Data Structures")

    @Test
    fun `inside the window on the right day is true`() {
        assertTrue(isWithinClassWindow(listOf(monday9to1030), dayOfWeek = 2, nowMinuteOfDay = 600))
    }

    @Test
    fun `at the exact start minute is true, at the exact end minute is false`() {
        assertTrue(isWithinClassWindow(listOf(monday9to1030), dayOfWeek = 2, nowMinuteOfDay = 540))
        assertFalse(isWithinClassWindow(listOf(monday9to1030), dayOfWeek = 2, nowMinuteOfDay = 630))
    }

    @Test
    fun `right time but wrong day is false`() {
        assertFalse(isWithinClassWindow(listOf(monday9to1030), dayOfWeek = 3, nowMinuteOfDay = 600))
    }

    @Test
    fun `outside the window is false`() {
        assertFalse(isWithinClassWindow(listOf(monday9to1030), dayOfWeek = 2, nowMinuteOfDay = 539))
        assertFalse(isWithinClassWindow(listOf(monday9to1030), dayOfWeek = 2, nowMinuteOfDay = 631))
    }

    @Test
    fun `empty schedule is always false`() {
        assertFalse(isWithinClassWindow(emptyList(), dayOfWeek = 2, nowMinuteOfDay = 600))
    }
}
