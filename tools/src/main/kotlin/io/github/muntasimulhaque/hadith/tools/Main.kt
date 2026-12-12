package io.github.muntasimulhaque.hadith.tools

import java.io.File
import kotlin.system.exitProcess

/**
 * The pipeline, one command at a time. It always runs from the repository root
 * and it says what it did and what failed; the exit code is the verdict.
 */
fun main(args: Array<String>) {
    val root = File(System.getProperty("user.dir"))
    val command = args.firstOrNull() ?: "help"
    val rest = args.drop(1)
    val exit = when (command) {
        "fetch" -> if ("--dev" in rest) Fetch(root).dev() else Fetch(root).api(force = "--full" in rest)
        "build" -> {
            val version = rest.firstOrNull { it.startsWith("--version=") }
                ?.substringAfter('=')
            when {
                "--fixture" in rest -> Build.run(root, Build.Mode.Fixture, version)
                "--dev" in rest -> Build.run(root, Build.Mode.Dev, version)
                else -> Build.run(root, Build.Mode.Api, version)
            }
        }
        "verify" -> Verify(root).run()
        "pin" -> if ("--check" in rest) Pin(root).check() else Pin(root).print()
        "checkdb" -> CheckDb(root, release = "--release" in rest).run()
        "search" -> SearchCheck(root).run()
        "explanations" -> Explanations.fetch(root)
        "icon" -> Icon(root).run(checkOnly = "--check" in rest)
        "graphic" -> Graphic(root).run(checkOnly = "--check" in rest)
        "cards" -> Cards(root).run(checkOnly = "--check" in rest)
        "help", "--help" -> {
            println("usage: tools <fetch|build|verify|pin|checkdb|search|explanations|icon|graphic|cards>")
            println("       tools fetch [--full|--dev]")
            println("       tools build [--fixture|--dev] [--version=yyyy.MM.dd.n]")
            println("       tools verify")
            println("       tools pin [--check]")
            println("       tools checkdb [--release]")
            println("       tools search")
            println("       tools explanations")
            println("       tools icon [--check]")
            println("       tools graphic [--check]")
            println("       tools cards [--check]")
            0
        }
        else -> {
            println("unknown command: " + command)
            2
        }
    }
    exitProcess(exit)
}
