package de.matthiasklenz.kma.simulator.factory

import com.sun.org.apache.xalan.internal.lib.ExsltDatetime.date
import de.matthiasklenz.kma.simulator.factory.error.ErrorExecutionPath
import de.matthiasklenz.kma.simulator.log.EvaluationRefLog
import de.matthiasklenz.kma.simulator.log.ParticipantLog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.Instant
import kotlin.math.roundToLong
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

class ExecutionPathState(private val participant: String, private val state: String) {
    private data class Time(
        val normalTime: Number,
        val addedTime: Number,
        val minScaleAddedTime: Number,
        val maxScaleAddedTime: Number,
    )

    private data class ErrorProbabilities(
        val errorProbability: Number,
        val burstProbability: Number,
        val burstMin: Int,
        val burstMax: Int,
    )

    private var timeData = Time(
        normalTime = 1.0,
        addedTime = 1.0,
        minScaleAddedTime = 0,
        maxScaleAddedTime = 0,
    )

    private val logger: Logger = LoggerFactory.getLogger("Participant $participant State $state")
    private val errorPaths = mutableSetOf<Pair<ErrorProbabilities, ErrorExecutionPath>>()
    private val notifyPart = mutableListOf<String>()
    private val onExecFinish = mutableListOf<(trace: String) -> Unit>()

    /**
     * @param normalTime the normal time this state needs to execute.
     * @param addedTime the added time each state gets while execution, is scaled by minScaleAddedTime, maxScaleAddedTime and correlationTime.
     * @param minScaleAddedTime the minimum the addedTime is scaled.
     * @param maxScaleAddedTime the maximum the addedTime is scaled.
     */
    fun executionTime(
        normalTime: Number,
        addedTime: Number,
        minScaleAddedTime: Number,
        maxScaleAddedTime: Number,
    ) {
        timeData = Time(
            normalTime = normalTime,
            addedTime = addedTime,
            minScaleAddedTime = minScaleAddedTime,
            maxScaleAddedTime = maxScaleAddedTime,
        )
    }

    /**
     * Execute code when this state is finished executing.
     */
    fun onExecuteFinish(exec: (trace: String) -> Unit) {
        onExecFinish.add(exec)
    }

    /**
     * @param notifyParticipants participant ids that are started after this state.
     */
    fun notifyParticipants(vararg notifyParticipants: String) {
        notifyPart.addAll(notifyParticipants.toList())
    }

    /**
     * The transition to the state that is not expected.
     * @param probability the probability to do so, should be between 0 and 1.
     * @param burstErrorProbability the probability that the error occur more than once - in a "burst"
     * @param burstMin the min count the error is repeated when the burstErrorProbability is entered
     * @param burstMax the max count the error is repeated when the burstErrorProbability is entered
     */
    fun errorPath(
        probability: Number,
        burstErrorProbability: Number,
        burstMin: Int,
        burstMax: Int,
        path: ErrorExecutionPath.() -> Unit
    ) {
        errorPaths.add(
            ErrorProbabilities(probability, burstErrorProbability, burstMin, burstMax) to ErrorExecutionPath(
                participant
            ).apply(path)
        )
    }

    internal suspend fun executeState(
        trace: String,
        correlation: Number,
        notifications: MutableSharedFlow<String>,
        log: ParticipantLog,
        evalRefLog: EvaluationRefLog,
        isHappyPath: Boolean,
    ) {
        val scale = Random.nextDouble(
            timeData.minScaleAddedTime.toDouble(),
            this@ExecutionPathState.timeData.maxScaleAddedTime.toDouble()
        ) * (correlation.toDouble() + 0.5)
        val time = ((timeData.normalTime.toDouble() + timeData.addedTime.toDouble() * scale) * 1000).roundToLong()
        logger.info("Started execution, takes: $time ms!")
        delay(time.milliseconds)
        onExecFinish.forEach { it(trace) }

        val roll = Random.nextDouble(1.0)
        var sum = 0.0

        if(!isHappyPath) {  // if not happy path deviate sometimes
            run loop@{
                errorPaths.forEach { (probability, path) ->
                    sum += probability.errorProbability.toDouble()
                    if (roll < sum) {
                        val rollBurst = Random.nextDouble(1.0)
                        if (rollBurst < probability.burstProbability.toDouble()) {
                            val times = Random.nextInt(probability.burstMin, probability.burstMax)
                            for (i in 0 until times) {
                                path.execute(trace, log, evalRefLog, true, i)
                                // also execute this state again
                                logger.info("Started execution, takes: $time ms!")
                                val date = Instant.now()
                                log.addEventToTrace(trace, state, date, "log", 0)
                                evalRefLog.addEventToTrace(trace, state, date, "0",
                                    isError = true,
                                    isCycle = true,
                                    cycleIer = i
                                )
                                delay(time.milliseconds)
                            }
                        } else {
                            path.execute(trace, log, evalRefLog, false, 0)
                            // also execute this state again
                            val date = Instant.now()
                            log.addEventToTrace(trace, state, date, "log", 0)
                            evalRefLog.addEventToTrace(trace, state, date, "0",
                                isError = true,
                                isCycle = false,
                                cycleIer = 0
                            )
                            delay(time.milliseconds)
                        }
                        return@loop
                    }
                }
            }
        }

        if (notifyPart.isNotEmpty()) {
            logger.info("Notifications to: $notifyPart")
        }
        notifyPart.forEach {
            notifications.emit(it)
        }
    }
}