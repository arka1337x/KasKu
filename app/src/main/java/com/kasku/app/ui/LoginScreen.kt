package com.kasku.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasku.app.KasViewModel

@Composable
fun LoginScreen(vm: KasViewModel, onMasuk: () -> Unit, onKeDaftar: () -> Unit) {
    val ctx = LocalContext.current
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }
    val segera = { Toast.makeText(ctx, "Fitur login Google segera hadir (menunggu server)", Toast.LENGTH_SHORT).show() }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(CurrentInk)
                .padding(28.dp, 40.dp, 28.dp, 36.dp)
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(CurrentLime),
                contentAlignment = Alignment.Center
            ) { Text("K", color = CurrentInk, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.height(28.dp))
            Text("Uang kos aman,", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 38.sp)
            Text("dompet tenang.", color = CurrentLime, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 38.sp)
            Spacer(Modifier.height(12.dp))
            Text("Catat, atur, dan hemat bareng KasKu.", color = Color(0xFFB9C6BF), fontSize = 14.sp)
        }
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            KolomTeks(email, { email = it }, "Email", KeyboardType.Email)
            KolomTeks(pass, { pass = it }, "Password", KeyboardType.Password, password = true)
            Text(
                "Lupa password?", color = CurrentHijau, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.End).clickable { showResetDialog = true }
            )
            TombolUtama("Masuk") {
                val trimmedEmail = email.trim().lowercase()
                if (!trimmedEmail.contains("@") || pass.length < 8) {
                    Toast.makeText(ctx, "Masukkan email ber-@ dan password min 8 karakter!", Toast.LENGTH_SHORT).show()
                } else {
                    val savedPwd = vm.prefs.getPassword(trimmedEmail)
                    if (savedPwd == null) {
                        Toast.makeText(ctx, "Akun belum terdaftar! Silakan tekan 'Daftar' di bawah.", Toast.LENGTH_LONG).show()
                    } else if (savedPwd == pass) {
                        vm.prefs.email = trimmedEmail
                        vm.prefs.sudahLogin = true
                        vm.refreshUser()
                        onMasuk()
                    } else {
                        Toast.makeText(ctx, "Password salah!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            Surface(
                onClick = { segera() }, shape = RoundedCornerShape(18.dp),
                color = Color.White, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Lanjut dengan Google", fontWeight = FontWeight.SemiBold, color = Color(0xFF0E1F19))
                }
            }
            Row(Modifier.align(Alignment.CenterHorizontally)) {
                Text("Belum punya akun? ", color = CurrentAbu, fontSize = 14.sp)
                Text(
                    "Daftar", color = CurrentHijau, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                    modifier = Modifier.clickable(onClick = onKeDaftar)
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showResetDialog) {
        var resetEmail by remember { mutableStateOf("") }
        var resetPassBaru by remember { mutableStateOf("") }
        var resetKonfirmasi by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Password", fontWeight = FontWeight.Bold, color = CurrentTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Masukkan email akunmu dan buat password baru.", fontSize = 13.sp, color = CurrentTextSecondary)
                    Spacer(Modifier.height(4.dp))
                    KolomTeks(resetEmail, { resetEmail = it }, "Email Terdaftar", KeyboardType.Email)
                    KolomTeks(resetPassBaru, { resetPassBaru = it }, "Password Baru (min 8 karakter)", KeyboardType.Password, password = true)
                    KolomTeks(resetKonfirmasi, { resetKonfirmasi = it }, "Konfirmasi Password Baru", KeyboardType.Password, password = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = resetEmail.trim().lowercase()
                    if (!trimmed.contains("@")) {
                        Toast.makeText(ctx, "Masukkan email ber-@ yang valid!", Toast.LENGTH_SHORT).show()
                    } else if (vm.prefs.getPassword(trimmed) == null) {
                        Toast.makeText(ctx, "Email tidak ditemukan di perangkat ini!", Toast.LENGTH_SHORT).show()
                    } else if (resetPassBaru.length < 8) {
                        Toast.makeText(ctx, "Password baru minimal 8 karakter!", Toast.LENGTH_SHORT).show()
                    } else if (resetPassBaru != resetKonfirmasi) {
                        Toast.makeText(ctx, "Konfirmasi password tidak sama!", Toast.LENGTH_SHORT).show()
                    } else {
                        vm.prefs.setPassword(trimmed, resetPassBaru)
                        Toast.makeText(ctx, "Password berhasil direset! Silakan masuk dengan password baru.", Toast.LENGTH_LONG).show()
                        email = trimmed
                        showResetDialog = false
                    }
                }) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
