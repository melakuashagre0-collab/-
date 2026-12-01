package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.SchoolDatabase
import com.example.notification.FcmHelper
import com.example.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class WagSchoolApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch {
            NotificationHelper.createNotificationChannel(this@WagSchoolApplication)
            SchoolDatabase.getInstance(this@WagSchoolApplication).populateInitialData(this@WagSchoolApplication)
            // Defer non-critical background registrations until after cold-start UI settles on 2-4GB phones
            delay(1500L)
            FcmHelper.subscribeToTopics(this@WagSchoolApplication)
            com.example.notification.SchoolSyncJobService.schedulePeriodicSync(this@WagSchoolApplication)
        }
    }

    override fun newImageLoader(): ImageLoader {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true || (am?.memoryClass ?: 256) <= 192
        val memCachePercent = if (isLowRam) 0.10 else 0.16

        return ImageLoader.Builder(this)
            .allowRgb565(true)
            .crossfade(false)
            .bitmapFactoryMaxParallelism(2)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(memCachePercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(24L * 1024L * 1024L)
                    .build()
            }
            .build()
    }
}
