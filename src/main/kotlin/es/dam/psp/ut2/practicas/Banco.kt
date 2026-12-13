package es.dam.psp.ut2.practicas

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import kotlin.random.Random
import kotlin.time.measureTime

class Cuenta(val id: Int, var saldo: Long) {
    val lock = ReentrantLock()
}

class Banco(nCuentas: Int, saldoInicial: Long) {
    val cuentas = List(nCuentas) { Cuenta(it, saldoInicial) }

    fun transferir(origen: Cuenta, destino: Cuenta, cantidad: Long) {
        if (origen.saldo >= cantidad) {
            origen.saldo -= cantidad
            destino.saldo += cantidad
        }
    }

    fun transferirAnidado(origen: Cuenta, destino: Cuenta, cantidad: Long) {
        synchronized(origen) {
            synchronized(destino) {
                transferir(origen, destino, cantidad)
            }
        }
    }

    fun transferirOrdenado(origen: Cuenta, destino: Cuenta, cantidad: Long) {
        val primera = if (origen.id < destino.id) origen else destino
        val segunda = if (origen.id < destino.id) destino else origen
        synchronized(primera) {
            synchronized(segunda) {
                transferir(origen, destino, cantidad)
            }
        }
    }

    fun transferirTryLock(origen: Cuenta, destino: Cuenta, cantidad: Long) {
        while (true) {
            origen.lock.lock()
            try {
                if (destino.lock.tryLock()) {
                    try {
                        transferir(origen, destino, cantidad)
                        return
                    } finally {
                        destino.lock.unlock()
                    }
                }
            } finally {
                origen.lock.unlock()
            }
            Thread.yield()
        }
    }

    fun total(): Long = cuentas.sumOf { it.saldo }
}

const val HILOS_BANCO = 8
const val OPERACIONES = 200_000

fun main(args: Array<String>) {
    val version = args.firstOrNull() ?: "sin"
    val banco = Banco(10, 1000)
    val operacion: (Cuenta, Cuenta, Long) -> Unit = when (version) {
        "anidado" -> banco::transferirAnidado
        "orden" -> banco::transferirOrdenado
        "trylock" -> banco::transferirTryLock
        else -> banco::transferir
    }

    println("Versión: $version")
    println("Total inicial: ${banco.total()} €")

    val tiempo = measureTime {
        List(HILOS_BANCO) {
            thread {
                repeat(OPERACIONES) {
                    val o = banco.cuentas.random()
                    var d = banco.cuentas.random()
                    while (d === o) d = banco.cuentas.random()
                    operacion(o, d, Random.nextLong(1, 50))
                }
            }
        }.forEach { it.join() }
    }

    println("Total final:   ${banco.total()} €   (tiempo: $tiempo)")
}