package com.kasku.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasku.app.*
import com.kasku.app.data.Transaksi
import java.io.File

@Composable
fun HomeScreen(vm: KasViewModel, onIsiSaldo: () -> Unit) {
    val trx by vm.transaksi.collectAsStateWithLifecycle()
    val ang by vm.anggaran.collectAsStateWithLifecycle()
    val r = remember(trx) { hitungBulan(trx) }
    val saldoAkun = remember(trx) { hitungSaldoAkun(trx) }

    val userRev by vm.userRevision.collectAsStateWithLifecycle()
    val namaLengkap = remember(userRev) { vm.prefs.namaLengkap.trim() }
    val nama = remember(userRev, namaLengkap) {
        if (namaLengkap.isNotBlank()) {
            namaLengkap
        } else {
            vm.prefs.email.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "Kamu" }
        }
    }
    val avatarWarna = remember(userRev) { vm.prefs.avatarWarna }
    val avatarPath = remember(userRev) { vm.prefs.avatarPath }

    val avatarBitmap = remember(avatarPath) {
        avatarPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else null
        }
    }

    val warn = ang.filter { it.batas > 0 }
        .maxByOrNull { (r.perKategori[it.kategori] ?: 0L).toFloat() / it.batas }
    val warnPersen = warn?.let { ((r.perKategori[it.kategori] ?: 0L) * 100 / it.batas).toInt() } ?: 0

    var showPanduan by remember { mutableStateOf(!vm.prefs.sudahLihatPanduan) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Selamat datang", fontSize = 13.sp, color = CurrentTextSecondary)
                Text(nama, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(getAvatarBgColor(avatarWarna)),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap,
                        contentDescription = "Foto Profil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Text(
                        nama.take(1).uppercase(),
                        fontWeight = FontWeight.ExtraBold,
                        color = getAvatarFgColor(avatarWarna)
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        val isRubah = LocalKasKuTheme.current.id == "Rubah"
        val isLaut = LocalKasKuTheme.current.id == "Laut"
        val isSerigala = LocalKasKuTheme.current.id == "Serigala"
        val isKoi = LocalKasKuTheme.current.id == "Koi"
        val hasAnimatedSaldo = isRubah || isLaut || isSerigala || isKoi

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = when {
                isRubah -> Color(0xFFFCDAB4)
                isLaut -> Color(0xFF071B31)
                isSerigala -> Color(0xFF14223D)
                isKoi -> Color(0xFF063026)
                else -> CurrentInk
            },
            shadowElevation = if (hasAnimatedSaldo) 4.dp else 0.dp
        ) {
            Box(Modifier.fillMaxWidth()) {
                when {
                    isRubah -> RubahSaldoCardBackground(modifier = Modifier.matchParentSize())
                    isLaut -> LautSaldoCardBackground(modifier = Modifier.matchParentSize())
                    isSerigala -> SerigalaSaldoCardBackground(modifier = Modifier.matchParentSize())
                    isKoi -> KoiSaldoCardBackground(modifier = Modifier.matchParentSize())
                }
                Column(Modifier.padding(20.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Sisa uang bulan ini",
                            color = when {
                                isRubah -> Color(0xFF4A2E1E)
                                isLaut -> Color(0xFFB5DCF2)
                                isSerigala -> Color(0xFFC4D4EE)
                                isKoi -> Color(0xFF9FD6C2)
                                else -> Color(0xFFB9C6BF)
                            },
                            fontSize = 13.sp,
                            fontWeight = if (hasAnimatedSaldo) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onIsiSaldo,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CurrentLime,
                                contentColor = when {
                                    isRubah -> Color.White
                                    isLaut -> Color(0xFF041424)
                                    isSerigala -> Color(0xFF0B1526)
                                    isKoi -> Color(0xFF04211A)
                                    else -> CurrentInk
                                }
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.height(if (hasAnimatedSaldo) 38.dp else 44.dp)
                        ) {
                            Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Isi saldo", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                    Text(
                        rp(r.sisa),
                        color = if (isRubah) Color(0xFF332018) else Color.White,
                        fontSize = if (hasAnimatedSaldo) 30.sp else 34.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(if (hasAnimatedSaldo) 46.dp else 10.dp))
                    Progres(
                        if (r.masuk > 0) r.keluar.toFloat() / r.masuk else 0f,
                        CurrentLime,
                        if (isRubah) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.2f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniStat("Masuk", rp(r.masuk), Modifier.weight(1f), isRubah = isRubah, isLaut = isLaut, isSerigala = isSerigala, isKoi = isKoi)
                        MiniStat("Keluar", rp(r.keluar), Modifier.weight(1f), isRubah = isRubah, isLaut = isLaut, isSerigala = isSerigala, isKoi = isKoi)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Breakdown Akun Saldo (Tunai, Mobile Banking, E-Wallet)
        Kartu {
            Text("Kategori Saldo Akun", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniAkun("Tunai", rp(saldoAkun.tunai), Modifier.weight(1f))
                MiniAkun("Mobile Banking", rp(saldoAkun.bank), Modifier.weight(1f))
                MiniAkun("E-Wallet", rp(saldoAkun.ewallet), Modifier.weight(1f))
            }
        }

        if (warn != null && warnPersen >= 80) {
            Spacer(Modifier.height(12.dp))
            val sisa = (warn.batas - (r.perKategori[warn.kategori] ?: 0L)).coerceAtLeast(0)
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = CurrentAmberMuda) {
                Text(
                    "${warn.kategori} sudah $warnPersen%. Sisa jatah ${rp(sisa)}, tahan dulu ya.",
                    color = if (LocalKasKuTheme.current.isDarkLatar) Color(0xFFFDEBD3) else Color(0xFF7A3A05),
                    fontSize = 13.sp, lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        Text("Kategori", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
        Kartu {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ang.forEach { BarisKategori(it.kategori, r.perKategori[it.kategori] ?: 0L, it.batas) }
            }
        }

        Text("Terbaru", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
        Kartu {
            if (trx.isEmpty()) {
                Text("Belum ada transaksi. Tekan + untuk mulai mencatat.", color = CurrentAbu, fontSize = 13.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    trx.take(4).forEach { BarisTransaksi(it) }
                }
            }
        }
        Spacer(Modifier.height(110.dp))
    }

    if (showPanduan) {
        PanduanDialog(
            onSelesai = {
                vm.prefs.sudahLihatPanduan = true
                showPanduan = false
            }
        )
    }
}

@Composable
private fun MiniStat(
    label: String,
    nilai: String,
    modifier: Modifier,
    isRubah: Boolean = false,
    isLaut: Boolean = false,
    isSerigala: Boolean = false,
    isKoi: Boolean = false,
) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isRubah -> Color(0xFF2D3F1F).copy(alpha = 0.56f)
                    isLaut -> Color(0xFF061628).copy(alpha = 0.58f)
                    isSerigala -> Color(0xFF0E182B).copy(alpha = 0.58f)
                    isKoi -> Color(0xFF04211A).copy(alpha = 0.65f)
                    isDark -> Color(0xFF27272A)
                    else -> Color.White.copy(alpha = 0.12f)
                }
            )
            .padding(12.dp, 10.dp)
    ) {
        Text(
            label,
            color = when {
                isRubah -> Color(0xFFE7F0DB)
                isLaut -> Color(0xFFA7D8F2)
                isSerigala -> Color(0xFFBDD0EE)
                isKoi -> Color(0xFF9FD6C2)
                else -> Color(0xFFB9C6BF)
            },
            fontSize = 12.sp
        )
        Text(nilai, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun MiniAkun(label: String, nilai: String, modifier: Modifier) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    val isLaut = LocalKasKuTheme.current.id == "Laut"
    val isSerigala = LocalKasKuTheme.current.id == "Serigala"
    val bg = when {
        isLaut -> Color(0xFF102E4F).copy(alpha = 0.72f)
        isSerigala -> Color(0xFF1A2844).copy(alpha = 0.72f)
        isDark -> Color(0xFF27272A)
        else -> CurrentLatar
    }
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(bg).padding(8.dp, 8.dp)) {
        Text(label, color = CurrentTextSecondary, fontSize = 10.sp, maxLines = 1)
        Text(nilai, color = CurrentTextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
fun BarisTransaksi(t: Transaksi) {
    val masuk = t.tipe == Tipe.MASUK
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (masuk) ChipIkon(Icons.Outlined.AccountBalanceWallet, CurrentHijauMuda, CurrentHijau)
        else ChipIkon(
            ikonKategori(t.kategori),
            if (t.kategori == "Jajan & kopi") CurrentAmberMuda else CurrentHijauMuda,
            if (t.kategori == "Jajan & kopi") CurrentAmber else CurrentHijau
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.catatan.ifBlank { t.kategori }, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CurrentTextPrimary)
            Text("${t.kategori} · ${labelTanggal(t.tanggal)}", fontSize = 12.sp, color = CurrentTextSecondary)
        }
        Text(
            (if (masuk) "+ " else "- ") + rp(t.jumlah),
            fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (masuk) CurrentHijau else CurrentTextPrimary
        )
    }
}
