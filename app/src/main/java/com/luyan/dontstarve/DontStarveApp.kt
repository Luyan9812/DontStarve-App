package com.luyan.dontstarve

import android.app.Application
import com.luyan.dontstarve.di.AppContainer

/** 全局容器持有者，Activity / ViewModel 都从这里取依赖 */
class DontStarveApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
