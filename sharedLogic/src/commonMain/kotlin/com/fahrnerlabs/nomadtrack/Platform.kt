package com.fahrnerlabs.nomadtrack

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform