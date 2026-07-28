package com.example.bulkprocessor

import io.temporal.activity.ActivityInterface
import io.temporal.activity.ActivityMethod

@ActivityInterface
interface RowActivities {
    @ActivityMethod fun validate(row: Row): Row
    @ActivityMethod fun enrich(row: Row): Row
    @ActivityMethod fun transform(row: Row): Row
    @ActivityMethod fun persist(row: Row)
    @ActivityMethod fun sendNotification(row: Row)
    @ActivityMethod fun audit(row: Row)
}

class RowActivitiesImpl(private val simulatedLatencyMs: Long = 25L) : RowActivities {

    override fun validate(row: Row): Row { sim(); return row }
    override fun enrich(row: Row): Row { sim(); return row }
    override fun transform(row: Row): Row { sim(); return row }
    override fun persist(row: Row) { sim() }
    override fun sendNotification(row: Row) { sim() }
    override fun audit(row: Row) { sim() }

    private fun sim() {
        if (simulatedLatencyMs > 0) Thread.sleep(simulatedLatencyMs)
    }
}
