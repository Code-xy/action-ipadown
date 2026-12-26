package com.ml.client

import android.app.Application
import com.ml.client.data.Store
import com.ml.client.core.AutoPilot
import com.ml.client.core.AutoReply
import com.ml.client.data.RobotStore
import com.ml.client.im.IM
import com.ml.client.net.Api

class App : Application() {
    companion object {
        lateinit var instance: App
        lateinit var store: Store
        lateinit var api: Api
        lateinit var robot: RobotStore
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        store = Store(this)
        api = Api(store)
        robot = RobotStore(this)
        AutoReply.init(robot)
        AutoPilot.init(robot) { api }
    }
}
