package es.dam.psp.ut2.practicas

import kotlin.random.Random

const val DISTANCIA = 100
const val PODIO = 3

class Meta {
    private val llegadas = mutableListOf<String>()

    fun llegar(nombre: String): Int {
        synchronized(this) {
            llegadas.add(nombre)
            return llegadas.size
        }
    }

    fun llegados(): Int {
        synchronized(this) {
            return llegadas.size
        }
    }

    fun clasificacion(): List<String> = synchronized(this) { llegadas.toList() }
}

class Corredor(nombre: String, private val meta: Meta) : Thread(nombre) {
    @Volatile
    var metros = 0
        private set

    override fun run() {
        try {
            while (metros < DISTANCIA) {
                sleep(Random.nextLong(100, 301))
                metros = minOf(metros + Random.nextInt(1, 11), DISTANCIA)
            }
            val puesto = meta.llegar(name)
            println("$name llega en el puesto $puesto")
        } catch (e: InterruptedException) {
            println("$name se retira en $metros m")
        }
    }
}

fun main() {
    val meta = Meta()
    val corredores = listOf("Ana", "Bruno", "Carla", "David", "Elena", "Fran").map { Corredor(it, meta) }

    corredores.forEach { it.start() }

    while (true) {
        Thread.sleep(500)
        println(corredores.joinToString(" | ") { "${it.name}: ${it.metros} m ${it.state}" })
        if (meta.llegados() >= PODIO) {
            corredores.filter { it.isAlive }.forEach { it.interrupt() }
            break
        }
    }

    corredores.forEach { it.join() }

    println("Clasificación final:")
    meta.clasificacion().forEachIndexed { i, nombre -> println("${i + 1}. $nombre") }
}
