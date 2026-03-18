package de.matthiasklenz.kma.simulator.log

import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import kotlin.collections.set

class ParticipantLog {
    val dbFactory: DocumentBuilderFactory = DocumentBuilderFactory.newInstance()
    val dBuilder: DocumentBuilder = dbFactory.newDocumentBuilder()
    val doc: Document = dBuilder.newDocument()
    val rootElement: Element = doc.createElement("log")

    val traces = ConcurrentHashMap<String, Element>()

    init {
        rootElement.apply {
            setAttribute("xes.version", "1849-2016")
            setAttribute("xes.features", "nested-attributes")
            setAttribute("xmlns", "http://www.xes-standard.org/")
        }

        val timeExtension = doc.createElement("extension").apply {
            setAttribute("name", "Time")
            setAttribute("prefix", "time")
            setAttribute("uri", "http://www.xes-standard.org/time.xesext")
        }
        val conceptExtension = doc.createElement("extension").apply {
            setAttribute("name", "Concept")
            setAttribute("prefix", "concept")
            setAttribute("uri", "http://www.xes-standard.org/concept.xesext")
        }
        val origin = doc.createElement("string").apply {
            setAttribute("key", "origin")
            setAttribute("value", "csv")
        }
        rootElement.appendChild(timeExtension)
        rootElement.appendChild(conceptExtension)
        rootElement.appendChild(origin)

        doc.appendChild(rootElement)
    }

    fun createTrace(name: String) {
        val ele = doc.createElement("trace")
        val nameElement = doc.createElement("string").apply {
            setAttribute("key", "concept:name")
            setAttribute("value", name)
        }
        ele.appendChild(nameElement)
        traces[name] = ele
        synchronized(this) {
            rootElement.appendChild(ele)
        }
    }

    fun addEventToTrace(trace: String, eventName: String, date: Instant, source: String, value: Number) {
        val eventElement = doc.createElement("event")
        val nameElement = doc.createElement("string").apply {
            setAttribute("key", "concept:name")
            setAttribute("value", eventName)
        }
        val dateElement = doc.createElement("date").apply {
            setAttribute("key", "time:timestamp")
            setAttribute(
                "value",
                LocalDateTime.ofInstant(date, ZoneId.systemDefault()).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            )
        }
        val sourceElement = doc.createElement("string").apply {
            setAttribute("key", "source")
            setAttribute("value", source)
        }
        val valueElement = doc.createElement("float").apply {
            setAttribute("key", "value")
            setAttribute("value", value.toString())
        }
        eventElement.appendChild(nameElement)
        eventElement.appendChild(dateElement)
        eventElement.appendChild(sourceElement)
        eventElement.appendChild(valueElement)
        if (traces[trace] == null) {
            createTrace(trace)
        }
        synchronized(this) {
            traces[trace]?.apply { appendChild(eventElement) }
                ?: throw IllegalStateException("No trace with that name found, create the trace '$trace' first before adding events!")
        }
    }

    fun writeToFile(file: File) {
        file.parentFile.mkdirs()
        if (file.exists()) {
            file.delete()
        }
        file.createNewFile()

        val transformer = TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes")
        }
        transformer.transform(DOMSource(doc), StreamResult(file))
    }
}