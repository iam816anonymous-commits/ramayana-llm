package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppDestination {
    @Serializable
    data object Workbench : AppDestination

    @Serializable
    data object Corpus : AppDestination

    @Serializable
    data object Sources : AppDestination

    @Serializable
    data object ModelLab : AppDestination
}
