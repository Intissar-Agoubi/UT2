package es.dam.psp.ut2.practicas

import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.time.measureTime

data class Barra(val horno: String, val numero: Int)

interface Mostrador {
    fun poner(barra: Barra)
    fun sacar(): Barra
}

class MostradorMonitor(private val capacidad: Int) : Mostrador {
    private val barras = ArrayDeque<Barra>()
    private val monitor = Object()

    override fun poner(barra: Barra) = synchronized(monitor) {
        while (barras.size == capacidad) monitor.wait()
        barras.addLast(barra)
        monitor.notifyAll()
    }

    override fun sacar(): Barra = synchronized(monitor) {
        while (barras.isEmpty()) monitor.wait()
        val barra = barras.removeFirst()
        monitor.notifyAll()
        barra
    }
}

class MostradorCola(capacidad: Int) : Mostrador {
    private val cola = ArrayBlockingQueue<Barra>(capacidad)

    override fun poner(barra: Barra) = cola.put(barra)

    override fun sacar(): Barra = cola.take()
}

const val BARRAS_POR_HORNO = 12
const val HORNOS = 2
const val CLIENTES = 3

val CERRADO = Barra("-", -1)

fun simular(mostrador: Mostrador) {
    val total = AtomicInteger()
    val hornos = List(HORNOS) { h ->
        thread(name = "horno-$h") {
            for (n in 1..BARRAS_POR_HORNO) {
                Thread.sleep(40)
                mostrador.poner(Barra("horno-$h", n))
            }
        }
    }
    val clientes = List(CLIENTES) { c ->
        thread(name = "cliente-$c") {
            var compradas = 0
            while (true) {
                val barra = mostrador.sacar()
                if (barra === CERRADO) break
                compradas++
                Thread.sleep(100)
            }
            total.addAndGet(compradas)
            println("cliente-$c ha comprado $compradas barras")
        }
    }
    hornos.forEach { it.join() }
    repeat(CLIENTES) { mostrador.poner(CERRADO) }
    clientes.forEach { it.join() }
    println("Total: ${total.get()} barras")
}

fun main() {
    for (capacidad in listOf(5, 1, 50)) {
        println("== Con monitor (wait / notifyAll), $capacidad huecos ==")
        println("Tiempo: ${measureTime { simular(MostradorMonitor(capacidad)) }}")
        println("== Con ArrayBlockingQueue, $capacidad huecos ==")
        println("Tiempo: ${measureTime { simular(MostradorCola(capacidad)) }}")
    }
}