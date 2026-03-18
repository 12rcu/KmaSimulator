package de.matthiasklenz.kma.simulator.factory

import de.matthiasklenz.kma.simulator.log.ParticipantLog
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.withLock
import org.slf4j.LoggerFactory
import java.io.File
import java.time.Instant

class Participant(val participantId: String) {
    internal data class StateData(
        val id: String,
        val data: ExecutionPathState
    )

    private val logger = LoggerFactory.getLogger("Participant $participantId")
    private val path = mutableListOf<StateData>()
    private val scope = CoroutineScope(Dispatchers.Default)
    private val participantLog = ParticipantLog()
    private var logFile = File("logs/$participantId.log")

    fun state(id: String, data: ExecutionPathState.() -> Unit) {
        path.add(StateData(id, ExecutionPathState(participantId, id).apply(data)))
    }

    fun logFile(file: File) {
        logFile = file
    }

    fun startParticipant(
        part: PartData,
        notifications: MutableSharedFlow<String>,
        isHappyPath: Boolean,
        startExecuting: Deferred<Unit>,
    ): Job {
        return scope.launch {
            participantLog.createTrace(part.traceName)

            logger.info("Waiting for notification...")
            startExecuting.await()
            part.mutex.withLock {
                logger.info("Has lock, start executing.")
                path.forEach { state ->
                    participantLog.addEventToTrace(part.traceName, state.id, Instant.now(), participantId, 0)
                    state.data.executeState(part.traceName, part.correlation, notifications, participantLog, isHappyPath)
                }
                logger.info("Finished executing. Releasing lock!")
            }
        }
    }

    fun destroy() {
        participantLog.writeToFile(logFile)
    }
}

