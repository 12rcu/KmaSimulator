package de.matthiasklenz.kma.simulator

import de.matthiasklenz.kma.simulator.factory.PartData
import de.matthiasklenz.kma.simulator.factory.configureFactory
import de.matthiasklenz.kma.simulator.log.ParticipantLog
import kotlinx.coroutines.sync.Mutex
import java.io.File
import java.time.Instant
import kotlin.random.Random

suspend fun forkliftExample() {
    val processLog = ParticipantLog()
    val factory = configureFactory {
        participant("forklift", true) {
            logFile(File("logs/forklift.xml"))

            state("idle") {
                executionTime(2.5, 1, 0, 1)
            }
            state("drive") {
                executionTime(4.2, 1, 0, 2)
                errorPath(probability = 0.2, burstErrorProbability = 0.5, burstMin = 2, burstMax = 6) {
                    state("error") {
                        executionTime(12, 2, 0, 3)
                        transitionBackToHappyPath()
                    }
                    state("idle") {
                        executionTime(3, 1, 0, 1)
                    }
                }
            }
            state("pick") {
                executionTime(3.2, 1, 0, 3)
                errorPath(probability = 0.1, burstErrorProbability = 0.5, burstMin = 2, burstMax = 4) {
                    state("error") {
                        executionTime(3, 2, 0, 2)
                        transitionBackToHappyPath()
                    }
                    state("idle") {
                        executionTime(1, 1, 0, 2)
                    }
                }
                onExecuteFinish { trace ->
                    processLog.addEventToTrace(trace, "forklift_pick", Instant.now(), "log", 0)
                }
            }
            state("drive") {
                executionTime(7.2, 2, 0, 4)
                errorPath(probability = 0.1, burstErrorProbability = 0.5, burstMin = 2, burstMax = 6) {
                    state("error") {
                        executionTime(1, 2, 0, 2)
                        transitionBackToHappyPath()
                    }
                    state("idle") {
                        executionTime(1, 1, 0, 2)
                    }
                }
            }
            state("place") {
                executionTime(2.2, 1, 0, 2)
                errorPath(probability = 0.2, burstErrorProbability = 0.5, burstMin = 2, burstMax = 3) {
                    state("error") {
                        executionTime(2, 2, 0, 2)
                        transitionBackToHappyPath()
                    }
                    state("idle") {
                        executionTime(1, 1, 0, 2)
                    }
                }
                onExecuteFinish { trace ->
                    processLog.addEventToTrace(trace, "forklift_place", Instant.now(), "log", 0)
                }
                notifyParticipants("robot")
            }
        }
        participant("robot") {
            logFile(File("logs/robot.xml"))
            state("idle") {
                executionTime(0.2, 1, 0, 1)
            }
            state("pick") {
                executionTime(1.2, 1, 0, 1)
                errorPath(probability = 0.2, burstErrorProbability = 0.4, burstMin = 2, burstMax = 6) {
                    state("fail_pick") {
                        executionTime(0.2, 1, 0, 2)
                        transitionBackToHappyPath()
                    }
                }
                onExecuteFinish { trace ->
                    processLog.addEventToTrace(trace, "robot_pick", Instant.now(), "log", 0)
                }
            }
            state("exec_task") {
                executionTime(0.2, 1, 0, 1)
                errorPath(probability = 0.3, burstErrorProbability = 0.5, burstMin = 2, burstMax = 6) {
                    state("failed_task") {
                        executionTime(0.2, 1, 0, 2)
                        transitionBackToHappyPath()
                    }
                }
                errorPath(probability = 0.1, burstErrorProbability = 0.2, burstMin = 2, burstMax = 3) {
                    state("error") {
                        executionTime(1.2, 1, 0, 2)
                        transitionBackToHappyPath()
                    }
                }
            }
            state("place") {
                executionTime(0.2, 1, 0, 1)
                errorPath(probability = 0.2, burstErrorProbability = 0.1, burstMin = 2, burstMax = 3) {
                    state("error") {
                        executionTime(1.1, 1, 0, 2)
                        transitionBackToHappyPath()
                    }
                }
                onExecuteFinish { trace ->
                    processLog.addEventToTrace(trace, "robot_place", Instant.now(), "log", 0)
                }
                notifyParticipants("truck")
            }
        }
        participant("truck") {
            logFile(File("logs/truck.xml"))
            state("idle") {
                executionTime(1.2, 1, 0, 1)
                errorPath(probability = 0.2, burstErrorProbability = 0.3, burstMin = 2, burstMax = 4) {
                    state("error") {
                        executionTime(2.1, 1, 0, 2)
                        transitionBackToHappyPath()
                    }
                }
            }
            state("drive") {
                executionTime(0.2, 1, 0, 1)
            }
            state("idle") {
                executionTime(1.2, 1, 0, 1)
                errorPath(probability = 0.1, burstErrorProbability = 0.1, burstMin = 2, burstMax = 3) {
                    state("error") {
                        executionTime(1.1, 1, 0, 2)
                        transitionBackToHappyPath()
                    }
                }
            }
            state("loading") {
                executionTime(0.2, 1, 0, 1)
            }
        }
    }

    factory.startFactory(PartData(Random.nextDouble(1.0), Mutex(), "cycle_1", true))
    for (i in 2..10) {
        factory.startFactory(PartData(Random.nextDouble(1.0), Mutex(), "cycle_$i", false))
    }

    factory.destroy()

    processLog.writeToFile(File("logs/process.xml"))
}