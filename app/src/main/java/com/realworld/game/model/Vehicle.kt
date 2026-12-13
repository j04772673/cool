package com.realworld.game.model

enum class Vehicle(val label: String) {
    WALKING("Walking"),
    RUNNING("Running"),
    BICYCLE("Bicycle"),
    ATV("ATV / Four-wheeler"),
    MOTORCYCLE("Motorcycle"),
    CAR("Car"),
    TRUCK("Truck"),
    OTHER("Other / Custom");

    companion object {
        fun from(name: String?): Vehicle =
            values().firstOrNull { it.name == name } ?: OTHER
    }
}
