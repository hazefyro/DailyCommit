package dev.fyro.dailycommit

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
