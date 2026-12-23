package tech.sharko.vpn

import android.content.Intent
import android.graphics.Color
import android.net.VpnService
import android.os.Bundle
import android.widget.Toast
import android.app.Activity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import tech.sharko.vpn.service.SharkoVpnService
import tech.sharko.vpn.ui.nav.SharkoApp
import tech.sharko.vpn.ui.theme.SharkoTechTheme

class MainActivity : AppCompatActivity() {

    private val consentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            SharkoVpnService.connect(this)
        } else {
            Toast.makeText(this, R.string.vpn_permission_denied, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SharkoTechTheme {
                SideEffect {
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    window.statusBarColor = Color.TRANSPARENT
                    window.navigationBarColor = Color.TRANSPARENT
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightStatusBars = false
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightNavigationBars = false
                }
                SharkoApp(
                    onConnectRequested = ::requestTunnelConsent,
                    onDisconnectRequested = { SharkoVpnService.disconnect(this) }
                )
            }
        }
    }

    private fun requestTunnelConsent() {
        val consent: Intent? = try {
            VpnService.prepare(this)
        } catch (error: RuntimeException) {
            Toast.makeText(
                this,
                getString(R.string.vpn_permission_error, error.message ?: error.javaClass.simpleName),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        if (consent == null) {
            SharkoVpnService.connect(this)
        } else {
            try {
                consentLauncher.launch(consent)
            } catch (error: RuntimeException) {
                Toast.makeText(
                    this,
                    getString(R.string.vpn_permission_error, error.message ?: error.javaClass.simpleName),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
