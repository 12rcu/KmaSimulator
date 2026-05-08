package de.matthiasklenz.kma.simulator.factory.error

import de.matthiasklenz.kma.simulator.log.EvaluationRefLog
import de.matthiasklenz.kma.simulator.log.ParticipantLog
import org.slf4j.LoggerFactory
import java.time.Instant


class ErrorExecutionPath(private val participant: String) {
    private data class StateData(
        val id: String,
        val data: ErrorExecutionPathState
    )

    private val states = mutableListOf<StateData>()
    private val logger = LoggerFactory.getLogger("Participant $participant ErrorPath")

    fun state(id: String, state: ErrorExecutionPathState.() -> Unit) {
        states.add(StateData(id, ErrorExecutionPathState(participant, id).apply(state)))
    }

    internal suspend fun execute(trace: String, log: ParticipantLog, evaluationRefLog: EvaluationRefLog, isCycle: Boolean, cycleIter: Int) {
        logger.info("Starting error execution path!")
        states.forEach { state ->
            log.addEventToTrace(trace, state.id, Instant.now(), "log", 0)
            evaluationRefLog.addEventToTrace(trace, state.id, Instant.now(), "0", true, isCycle, cycleIter)
            val stop = state.data.execute()
            if(stop) {
                return@execute
            }
        }
    }
}