package io.github.untalfranfernandez.pontus

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable
data object Search : NavKey

@Serializable
data class Wallet(
    val address: String,
) : NavKey

@Serializable
data class NftDetail(
    val chain: String,
    val contract: String,
    val tokenId: String,
) : NavKey

// Every route must be registered here or save/restore of the back stack fails.
val routesSavedStateConfiguration =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    subclass(Search::class)
                    subclass(Wallet::class)
                    subclass(NftDetail::class)
                }
            }
    }
