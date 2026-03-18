package de.matthiasklenz.kma.simulator.factory

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.Mutex
import org.slf4j.LoggerFactory

fun configureFactory(factory: ParticipantFactory.() -> Unit): ParticipantFactory {
    return ParticipantFactory().apply(factory)
}

data class PartData(
    val correlation: Number,
    val mutex: Mutex,
    val traceName: String,
    val createHappyPath: Boolean
)

class ParticipantFactory {
    private data class Participant(
        val id: String,
        val initial: Boolean,
        val data: de.matthiasklenz.kma.simulator.factory.Participant
    )

    private val participants = mutableListOf<Participant>()
    private val logger = LoggerFactory.getLogger("Factory")

    /**
     * add a participant to the factory
     * @param id the name of the participant
     * @param initial indicates if the participant should start executing when the factory is started
     * @param path all states of the participants
     */
    fun participant(
        id: String,
        initial: Boolean = false,
        path: de.matthiasklenz.kma.simulator.factory.Participant.() -> Unit
    ) {
        participants.add(
            Participant(
                id = id,
                initial = initial,
                Participant(id).apply(path)
            )
        )
    }

    suspend fun startFactory(part: PartData) = coroutineScope {
        logger.info("Starting factory for part: ${part.traceName} with correlation: ${part.correlation}!")
        val notifications = MutableSharedFlow<String>()

        participants.map { participant ->
            participant.data.startParticipant(part, notifications, part.createHappyPath, async {
                if (participant.initial) {
                    return@async
                }
                launch {
                    notifications.collect { notification ->
                        if (notification == participant.id) {
                            cancel()
                        }
                    }
                }.join()
                return@async
            })
        }.joinAll()
    }

    fun destroy() {
        participants.forEach { it.data.destroy() }
    }
}