package com.example.temporalkotlinstarter

import io.temporal.activity.ActivityInterface
import io.temporal.activity.ActivityMethod

@ActivityInterface
interface GreetActivities {
    @ActivityMethod
    fun greet(name: String): String
}

class GreetActivitiesImpl : GreetActivities {
    override fun greet(name: String): String = "Hello, $name!"
}
