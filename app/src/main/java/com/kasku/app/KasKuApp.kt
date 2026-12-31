package com.kasku.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kasku.app.ui.AnggaranScreen
import com.kasku.app.ui.CurrentLatar
import com.kasku.app.ui.HomeScreen
import com.kasku.app.ui.IsiSaldoScreen
import com.kasku.app.ui.LocalKasKuTheme
import com.kasku.app.ui.LoginScreen
import com.kasku.app.ui.NavMengambang
import com.kasku.app.ui.PengingatScreen
import com.kasku.app.ui.ProfilScreen
import com.kasku.app.ui.RegisterScreen
import com.kasku.app.ui.RubahAnimatedBackground
import com.kasku.app.ui.SplashScreen
import com.kasku.app.ui.TambahScreen
import com.kasku.app.ui.TransferScreen

@Composable
fun KasKuApp(vm: KasViewModel) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val utama = listOf("home", "anggaran", "pengingat", "profil")
    val isReady by vm.isDataReady.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }

    val isRubahTheme = LocalKasKuTheme.current.id == "Rubah"

    Box(Modifier.fillMaxSize().background(CurrentLatar)) {
        if (isRubahTheme) {
            RubahAnimatedBackground(
                modifier = Modifier.fillMaxSize(),
                showTreeAndFox = route != "home"
            )
        }
        NavHost(
            navController = nav,
            startDestination = if (vm.prefs.sudahLogin) "home" else "login",
            modifier = Modifier.fillMaxSize(),
        ) {
            composable("login") {
                LoginScreen(
                    vm = vm,
                    onMasuk = { nav.navigate("home") { popUpTo("login") { inclusive = true } } },
                    onKeDaftar = { nav.navigate("register") }
                )
            }
            composable("register") {
                RegisterScreen(
                    vm = vm,
                    onDaftarSukses = { nav.navigate("home") { popUpTo("login") { inclusive = true } } },
                    onKeLogin = { nav.popBackStack() }
                )
            }
            composable("home") { HomeScreen(vm) { nav.navigate("isi_saldo") } }
            composable("anggaran") { AnggaranScreen(vm) }
            composable("pengingat") { PengingatScreen(vm) }
            composable("profil") {
                ProfilScreen(vm) { nav.navigate("login") { popUpTo(0) } }
            }
            composable("isi_saldo") { IsiSaldoScreen(vm, onTransfer = { nav.navigate("transfer") }) { nav.popBackStack() } }
            composable("transfer") { TransferScreen(vm) { nav.popBackStack() } }
            composable("tambah") { TambahScreen(vm) { nav.popBackStack() } }
        }
        if (route in utama) {
            NavMengambang(
                route = route,
                onNav = { r ->
                    nav.navigate(r) {
                        popUpTo("home") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onTambah = { nav.navigate("tambah") },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            )
        }
        if (showSplash) {
            SplashScreen(
                isReady = isReady,
                onSplashFinished = {
                    showSplash = false
                },
            )
        }
    }
}
