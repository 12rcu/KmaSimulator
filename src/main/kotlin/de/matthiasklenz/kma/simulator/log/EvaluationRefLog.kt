package de.matthiasklenz.kma.simulator.log

import java.io.File
import java.time.Instant

class EvaluationRefLog {
    private class EventData(
        val trace: String,
        val eventName: String,
        val date: Instant,
        val value: String,
        val isError: Boolean,
        val isCycle: Boolean,
        val cycleIter: Int,
    )

    private val data = mutableListOf<EventData>()

    fun addEventToTrace(
        trace: String,
        eventName: String,
        date: Instant,
        value: String,
        isError: Boolean,
        isCycle: Boolean,
        cycleIer: Int
    ) {
        data.add(
            EventData(
                trace,
                eventName,
                date,
                value,
                isError,
                isCycle,
                cycleIer
            )
        )
    }

    fun writeToFile(file: File) {
        val text =
            data.joinToString("\n") { it.trace + "," + it.eventName + "," + it.date.toString() + "," + it.value + "," + it.isError + "," + it.isCycle + "," + it.cycleIter }
        file.parentFile.mkdirs()
        file.delete()
        file.createNewFile()
        file.writeText("trace,eventName,date,value,isError,isCycle,cycleIteration\n")
        file.appendText(text)
    }
}