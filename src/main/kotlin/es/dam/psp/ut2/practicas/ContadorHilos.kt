package es.dam.psp.ut2.practicas

import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.time.measureTime

data class Recuento(val fichero: String, val lineas: Long, val palabras: Long)

private val ESPACIOS = Regex("\\s+")

fun contar(fichero: File, frecuencias: ConcurrentHashMap<String, Long>): Recuento {
    var lineas = 0L
    var palabras = 0L
    fichero.forEachLine { linea ->
        lineas++
        for (palabra in linea.trim().split(ESPACIOS)) {
            if (palabra.isEmpty()) continue
            palabras++
            frecuencias.merge(palabra.lowercase(), 1L) { a, b -> a + b }
        }
    }
    return Recuento(fichero.name, lineas, palabras)
}

fun procesar(ficheros: List<File>, hilos: Int, frecuencias: ConcurrentHashMap<String, Long>): List<Recuento> {
    val pool = Executors.newFixedThreadPool(hilos)
    try {
        val tareas = ficheros.map { f -> Callable { contar(f, frecuencias) } }
        return pool.invokeAll(tareas).map { it.get() }
    } finally {
        pool.shutdown()
    }
}

fun main() {
    val ficheros = File("datos").listFiles { f -> f.extension == "txt" }?.sortedBy { it.name }
    if (ficheros.isNullOrEmpty()) { println("Ejecuta antes GeneradorDatos.kt"); return }
    println("Núcleos: ${Runtime.getRuntime().availableProcessors()}")

    for (n in listOf(1, 2, 4, 8)) {
        val frecuencias = ConcurrentHashMap<String, Long>()
        lateinit var r: List<Recuento>
        val t = measureTime { r = procesar(ficheros, n, frecuencias) }
        val total = r.sumOf { it.palabras }
        val top3 = frecuencias.entries.sortedByDescending { it.value }.take(3)
            .joinToString { "${it.key}=${it.value}" }
        println("$n hilos | tiempo: $t | palabras: $total | top 3: $top3")
    }
}