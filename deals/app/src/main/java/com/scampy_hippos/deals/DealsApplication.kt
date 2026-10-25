package com.scampy_hippos.deals

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

// Entry point for Hilt's dependency graph (registered in AndroidManifest.xml)
@HiltAndroidApp
class DealsApplication : Application()
