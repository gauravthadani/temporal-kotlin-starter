package com.example.temporalkotlinstarter

import kotlin.test.Test
import kotlin.test.assertEquals

class GreetActivitiesImplTest {

    @Test
    fun `greet returns expected message`() {
        val activities = GreetActivitiesImpl()
        assertEquals("Hello, world!", activities.greet("world"))
    }
}
