package de.matthiasklenz.kma.simulator.factory.error

import kotlinx.coroutines.delay
import org.slf4j.LoggerFactory
import kotlin.math.roundToLong
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

class ErrorExecutionPathState(participant: String, name: String) {
    private data class Time(
        val normalTime: Number,
        val addedTime: Number,
        val minScaleAddedTime: Number,
        val maxScaleAddedTime: Number,
    )

    private var time = Time(
        normalTime = 1.0,
        addedTime = 1.0,
        minScaleAddedTime = 0,
        maxScaleAddedTime = 0,
    )

    private var returnToHappyPath = false
    private val logger = LoggerFactory.getLogger("Participant $participant  ErrorState $name")

    /**
     * @param normalTime the normal time this state needs to execute.
     * @param addedTime the added time each state gets while execution, is scaled by minScaleAddedTime, maxScaleAddedTime and correlationTime.
     * @param minScaleAddedTime the minimum the addedTime is scaled.
     * @param maxScaleAddedTime the maximum the addedTime is scaled.
     */
    fun executionTime(normalTime: Number, addedTime: Number, minScaleAddedTime: Number, maxScaleAddedTime: Number) {
        time = Time(normalTime, addedTime, minScaleAddedTime, maxScaleAddedTime)
    }

    fun transitionBackToHappyPath() {
        returnToHappyPath = true
    }

    suspend fun execute(): Boolean {
        val scale = Random.nextDouble(
            time.minScaleAddedTime.toDouble(),
            time.maxScaleAddedTime.toDouble()
        )
        val time = ((time.normalTime.toDouble() + time.addedTime.toDouble() * scale) * 1000).roundToLong()
        logger.info("Executing error state, takes $time ms!")
        delay(time.milliseconds)

        return returnToHappyPath
    }
}