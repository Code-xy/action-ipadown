package com.ml.client

import android.app.Application
import com.ml.client.data.Store
import com.ml.client.im.IM
import com.ml.client.net.Api

class App : Application() {
    companion object {
        lateinit var instance: App
        lateinit var store: Store
        lateinit var api: Api
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        store = Store(this)
        api = Api(store)
    }
}
