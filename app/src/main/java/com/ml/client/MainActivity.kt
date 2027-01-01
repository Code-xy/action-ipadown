package com.ml.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ml.client.im.IM
import com.ml.client.ui.AppViewModel
import com.ml.client.ui.ChatScreen
import com.ml.client.ui.LoginScreen
import com.ml.client.ui.SessionScreen
import com.ml.client.ui.BottleScreen
import com.ml.client.ui.DiscoverScreen
import com.ml.client.ui.SettingsScreen
import com.ml.client.ui.PublishScreen
import com.ml.client.ui.WalletScreen
import com.ml.client.ui.theme.MlTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        IM.init(this)
        setContent {
            MlTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Root()
                }
            }
        }
    }
}

@Composable
private fun Root() {
    val vm: AppViewModel = viewModel()
    when {
        !vm.loggedIn -> LoginScreen(vm)
        vm.showSettings -> SettingsScreen(vm)
        vm.showBottle -> BottleScreen(vm)
        vm.showDiscover -> DiscoverScreen(vm)
        vm.showWallet -> WalletScreen(vm)
        vm.showPublish -> PublishScreen(vm)
        vm.peer.isNotEmpty() -> ChatScreen(vm)
        else -> SessionScreen(vm)
    }
}
