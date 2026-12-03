package dev.anilbeesetti.nextplayer.feature.player

import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.plugin.module.dsl.startKoin

@Module
class EmbeddedImageModule {
    @Single
    fun imageLoader(context: Context): ImageLoader =
        SingletonImageLoader.get(context.applicationContext)
}

@KoinApplication(modules = [PlayerModule::class, EmbeddedImageModule::class])
private class EmbeddedPlayerGraph

/** Boots the playback libraries inside the host's process, without Next Player's app module. */
fun initializeEmbeddedPlayer(context: Context) {
    startKoin<EmbeddedPlayerGraph> {
        androidContext(context.applicationContext)
    }
}
