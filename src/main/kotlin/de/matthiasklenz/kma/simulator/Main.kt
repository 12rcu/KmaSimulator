package de.matthiasklenz.kma.simulator

import de.matthiasklenz.kma.simulator.factory.PartData
import de.matthiasklenz.kma.simulator.factory.configureFactory
import de.matthiasklenz.kma.simulator.log.ParticipantLog
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.newFixedThreadPoolContext
import kotlinx.coroutines.sync.Mutex
import java.io.File
import java.time.Instant
import kotlin.random.Random

suspend fun main() = coroutineScope {
    val processLog = ParticipantLog()

    val factory = configureFactory {
        for (i in 1..3) {
            participant("conveyor_$i", i == 1) {
                logFile(File("logs/conveyor_$i.xml"))

                state("idle") {
                    executionTime(0.2, 1, 0, 1)
                }
                state("transport") {
                    executionTime(3, 1, 0, 2)
                }
                state("scan") {
                    executionTime(2, 1, 0, 5)
                }
                if (i == 3) {
                    state("transport") {
                        executionTime(3, 1, 0, 2)
                        notifyParticipants("robot_1", "robot_2", "robot_3")
                        onExecuteFinish { trace ->
                            processLog.addEventToTrace(trace, "conveyor_$i", Instant.now(), "log", 0)
                        }
                    }
                } else {
                    state("transport") {
                        executionTime(3, 1, 0, 2)
                        notifyParticipants("conveyor_${i + 1}")
                        onExecuteFinish { trace ->
                            processLog.addEventToTrace(trace, "conveyor_$i", Instant.now(), "log", 0)
                        }
                    }
                }
            }
        }
        for (i in 1..3) {
            participant("robot_$i") {
                logFile(File("logs/robot_$i.xml"))
                state("idle") {
                    executionTime(0.2, 1, 0, 1)
                }
                state("pick") {
                    executionTime(0.2, 1, 0, 1)
                    errorPath(probability = 0.4, burstErrorProbability = 0.4, burstMin = 2, burstMax = 6) {
                        state("failed_pick") {
                            executionTime(0.2, 1, 0, 2)
                            transitionBackToHappyPath()
                        }
                    }
                    onExecuteFinish { trace ->
                        processLog.addEventToTrace(trace, "robot_${i}_pick", Instant.now(), "log", 0)
                    }
                }
                state("exec_task") {
                    executionTime(0.2, 1, 0, 1)
                    errorPath(probability = 0.3, burstErrorProbability = 5, burstMin = 2, burstMax = 6) {
                        state("failed_task") {
                            executionTime(0.2, 1, 0, 2)
                            transitionBackToHappyPath()
                        }
                    }
                }
                state("place") {
                    executionTime(0.2, 1, 0, 1)
                    onExecuteFinish { trace ->
                        processLog.addEventToTrace(trace, "robot_${i}_place", Instant.now(), "log", 0)
                    }
                }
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