package com.kasku.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
fun RegisterScreen(vm: KasViewModel, onDaftarSukses: () -> Unit, onKeLogin: () -> Unit) {
    val ctx = LocalContext.current
    var nama by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var konfirmasiPass by remember { mutableStateOf("") }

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
            Text("Buat Akun Baru,", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 38.sp)
            Text("Simpan di Perangkat.", color = CurrentLime, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 38.sp)
            Spacer(Modifier.height(12.dp))
            Text("Data keuanganmu aman dan terisolasi di HP ini.", color = Color(0xFFB9C6BF), fontSize = 14.sp)
        }
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            KolomTeks(nama, { nama = it }, "Nama Lengkap")
            KolomTeks(email, { email = it }, "Email", KeyboardType.Email)
            KolomTeks(pass, { pass = it }, "Password (min 8 karakter)", KeyboardType.Password, password = true)
            KolomTeks(konfirmasiPass, { konfirmasiPass = it }, "Konfirmasi Password", KeyboardType.Password, password = true)

            Spacer(Modifier.height(8.dp))
            TombolUtama("Daftar Akun") {
                val trimmedEmail = email.trim().lowercase()
                if (nama.isBlank()) {
                    Toast.makeText(ctx, "Masukkan nama lengkap!", Toast.LENGTH_SHORT).show()
                } else if (!trimmedEmail.contains("@")) {
                    Toast.makeText(ctx, "Masukkan email ber-@ yang valid!", Toast.LENGTH_SHORT).show()
                } else if (pass.length < 8) {
                    Toast.makeText(ctx, "Password minimal 8 karakter!", Toast.LENGTH_SHORT).show()
                } else if (pass != konfirmasiPass) {
                    Toast.makeText(ctx, "Konfirmasi password tidak sama!", Toast.LENGTH_SHORT).show()
                } else {
                    val savedPwd = vm.prefs.getPassword(trimmedEmail)
                    if (savedPwd != null) {
                        Toast.makeText(ctx, "Email sudah terdaftar! Silakan langsung masuk.", Toast.LENGTH_SHORT).show()
                    } else {
                        vm.prefs.setPassword(trimmedEmail, pass)
                        vm.prefs.email = trimmedEmail
                        vm.prefs.namaLengkap = nama.trim()
                        vm.prefs.sudahLogin = true
                        vm.prefs.setPanduanSelesai(trimmedEmail, false)
                        vm.refreshUser()
                        Toast.makeText(ctx, "Pendaftaran berhasil! Akun tersimpan di perangkat.", Toast.LENGTH_SHORT).show()
                        onDaftarSukses()
                    }
                }
            }

            Row(Modifier.align(Alignment.CenterHorizontally)) {
                Text("Sudah punya akun? ", color = CurrentAbu, fontSize = 14.sp)
                Text(
                    "Masuk di sini", color = CurrentHijau, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                    modifier = Modifier.clickable(onClick = onKeLogin)
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
