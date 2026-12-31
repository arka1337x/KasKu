package com.kasku.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

enum class ArahPanah { ATAS, BAWAH }

data class StepSpotlight(
    val index: Int,
    val total: Int,
    val judul: String,
    val deskripsi: String,
    val labelTarget: String,
    val ikonTarget: ImageVector,
    val arahPanah: ArahPanah,
    val targetYFraction: Float, // 0.0 top, 1.0 bottom
    val targetXFraction: Float, // 0.0 left, 0.5 center, 1.0 right
    val targetWidthFraction: Float,
    val targetHeightDp: Float,
    val isCircleSpotlight: Boolean = false,
    val tips: String
)

private val daftarStepTour = listOf(
    StepSpotlight(
        index = 1,
        total = 6,
        judul = "1. Tombol Catat Transaksi (+)",
        deskripsi = "Setiap kali ada pengeluaran (makan, jajan) atau pemasukan, tekan tombol + di tengah bawah ini untuk mencatatnya.",
        labelTarget = "PETUNJUK: TOMBOL TAMBAH (+)",
        ikonTarget = Icons.Outlined.AddCircle,
        arahPanah = ArahPanah.BAWAH,
        targetYFraction = 0.88f,
        targetXFraction = 0.5f,
        targetWidthFraction = 0.16f,
        targetHeightDp = 56f,
        isCircleSpotlight = true,
        tips = "💡 Cukup 5 detik untuk mencatat transaksi harianmu!"
    ),
    StepSpotlight(
        index = 2,
        total = 6,
        judul = "2. Sisa Uang & Tombol 'Isi Saldo'",
        deskripsi = "Kartu ini menampilkan sisa uang bulan ini. Tekan tombol 'Isi Saldo' saat menerima kiriman bulanan atau gaji.",
        labelTarget = "PETUNJUK: SISA UANG & ISI SALDO",
        ikonTarget = Icons.Outlined.AccountBalanceWallet,
        arahPanah = ArahPanah.ATAS,
        targetYFraction = 0.22f,
        targetXFraction = 0.5f,
        targetWidthFraction = 0.90f,
        targetHeightDp = 150f,
        isCircleSpotlight = false,
        tips = "💡 Update saldo masuk agar sisa uang bulanan tetap pas."
    ),
    StepSpotlight(
        index = 3,
        total = 6,
        judul = "3. Saldo Tunai, M-Banking, & E-Wallet",
        deskripsi = "KasKu memisahkan dompet Tunai, Mobile Banking, & E-Wallet. Kamu juga bisa Transfer antar dompet jika tarik tunai di ATM!",
        labelTarget = "PETUNJUK: DOMPET TUNAI, BANK & E-WALLET",
        ikonTarget = Icons.Outlined.AccountBalance,
        arahPanah = ArahPanah.ATAS,
        targetYFraction = 0.40f,
        targetXFraction = 0.5f,
        targetWidthFraction = 0.90f,
        targetHeightDp = 86f,
         isCircleSpotlight = false,
        tips = "💡 Saldo dompet tunai dan e-wallet dipisah agar catatan HP pas dengan uang di dompet."
    ),
    StepSpotlight(
        index = 4,
        total = 6,
        judul = "4. Menu Anggaran & Batas Hemat 🛑",
        deskripsi = "Di menu 'Anggaran', kamu bisa membatasi pengeluaran per kategori (misal: Jajan max 300rb). Ada notif otomatis saat mencapai 80%!",
        labelTarget = "PETUNJUK: MENU ANGGARAN (BAWAH)",
        ikonTarget = Icons.Outlined.PieChart,
        arahPanah = ArahPanah.BAWAH,
        targetYFraction = 0.88f,
        targetXFraction = 0.28f,
        targetWidthFraction = 0.20f,
        targetHeightDp = 50f,
        isCircleSpotlight = true,
        tips = "💡 Pasang batas jajan agar uang kos tidak habis sebelum pertengahan bulan!"
    ),
    StepSpotlight(
        index = 5,
        total = 6,
        judul = "5. Menu Pengingat Harian 🔔",
        deskripsi = "Di menu 'Pengingat', kamu bisa mengatur jam pengingat harian agar KasKu memberikan notifikasi malam hari supaya tidak lupa mencatat.",
        labelTarget = "PETUNJUK: MENU PENGINGAT (BAWAH)",
        ikonTarget = Icons.Outlined.Notifications,
        arahPanah = ArahPanah.BAWAH,
        targetYFraction = 0.88f,
        targetXFraction = 0.72f,
        targetWidthFraction = 0.20f,
        targetHeightDp = 50f,
        isCircleSpotlight = true,
        tips = "💡 Pasang pengingat harian tiap jam 8 malam agar selalu teratur."
    ),
    StepSpotlight(
        index = 6,
        total = 6,
        judul = "6. Menu Profil & Target Tabungan 🎯",
        deskripsi = "Di menu 'Profil', kamu bisa menyetel target tabungan (seperti Laptop/HP baru), melihat grafik pengeluaran, & membuka petunjuk ini lagi!",
        labelTarget = "PETUNJUK: MENU PROFIL (BAWAH)",
        ikonTarget = Icons.Outlined.Person,
        arahPanah = ArahPanah.BAWAH,
        targetYFraction = 0.88f,
        targetXFraction = 0.88f,
        targetWidthFraction = 0.20f,
        targetHeightDp = 50f,
        isCircleSpotlight = true,
        tips = "💡 Kamu bisa membuka petunjuk ini kapan pun lewat menu Profil!"
    )
)

@Composable
fun PanduanDialog(
    onSelesai: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val stepSekarang = daftarStepTour[stepIndex]

    Dialog(
        onDismissRequest = onSelesai,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable {
                    if (stepIndex < daftarStepTour.size - 1) {
                        stepIndex++
                    } else {
                        onSelesai()
                    }
                }
        ) {
            // Overlay Gelap dengan Spotlight Cutout Transparan
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.99f }
            ) {
                val canvasWidth = size.width
                val canvasHeight = size.height

                // Background gelap transparan
                drawRect(color = Color.Black.copy(alpha = 0.82f))

                // Lubang spotlight transparan
                val spotCenterX = canvasWidth * stepSekarang.targetXFraction
                val spotCenterY = canvasHeight * stepSekarang.targetYFraction
                val spotWidth = canvasWidth * stepSekarang.targetWidthFraction
                val spotHeight = stepSekarang.targetHeightDp * density

                if (stepSekarang.isCircleSpotlight) {
                    val radius = (maxOf(spotWidth, spotHeight) / 2f) + (14 * density)
                    drawCircle(
                        color = Color.Transparent,
                        center = Offset(spotCenterX, spotCenterY),
                        radius = radius,
                        blendMode = BlendMode.Clear
                    )
                } else {
                    val left = (spotCenterX - spotWidth / 2f).coerceAtLeast(8f)
                    val top = (spotCenterY - spotHeight / 2f).coerceAtLeast(8f)
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(left, top),
                        size = Size(spotWidth, spotHeight),
                        cornerRadius = CornerRadius(20 * density, 20 * density),
                        blendMode = BlendMode.Clear
                    )
                }
            }

            // Ring Sorotan & Konten Petunjuk
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val screenW = this.maxWidth
                val screenH = this.maxHeight

                val targetX = screenW * stepSekarang.targetXFraction
                val targetY = screenH * stepSekarang.targetYFraction
                val targetW = screenW * stepSekarang.targetWidthFraction
                val targetH = stepSekarang.targetHeightDp.dp

                // Ring Sorotan Lime
                if (stepSekarang.isCircleSpotlight) {
                    val sizeCircle = if (targetW > targetH) targetW + 20.dp else targetH + 20.dp
                    Box(
                        modifier = Modifier
                            .size(sizeCircle)
                            .offset(x = targetX - sizeCircle / 2, y = targetY - sizeCircle / 2)
                            .border(3.dp, Lime, CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(targetW)
                            .height(targetH + 16.dp)
                            .offset(x = targetX - targetW / 2, y = targetY - (targetH + 16.dp) / 2)
                            .border(3.dp, Lime, RoundedCornerShape(22.dp))
                    )
                }

                // Top Bar Controls (Badge Langkah & Tombol Lewati)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Lime
                    ) {
                        Text(
                            text = "Petunjuk ${stepSekarang.index} dari ${stepSekarang.total}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        onClick = onSelesai,
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Lewati Tour", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Outlined.Close, "Lewati", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Kartu Petunjuk Interaktif
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .align(Alignment.Center)
                        .offset(
                            y = if (stepSekarang.arahPanah == ArahPanah.BAWAH) (-40).dp else (40).dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Kartu Penjelasan Fitur
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = Color.White,
                        shadowElevation = 12.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            // Badge Target
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HijauMuda
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(stepSekarang.ikonTarget, null, tint = Hijau, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stepSekarang.labelTarget,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Hijau
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            AnimatedContent(
                                targetState = stepSekarang,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "card_content"
                            ) { step ->
                                Column {
                                    Text(
                                        text = step.judul,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Ink
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = step.deskripsi,
                                        fontSize = 13.sp,
                                        color = CurrentAbu,
                                        lineHeight = 18.sp
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CurrentLatar,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = step.tips,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CurrentInk,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            // Tombol Konten (Kembali, Dot Progress, Lanjut/Selesai)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(stepSekarang.total) { idx ->
                                        Box(
                                            modifier = Modifier
                                                .size(if (idx == stepIndex) 10.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(if (idx == stepIndex) Hijau else Color(0xFFC0C7C3))
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (stepIndex > 0) {
                                        OutlinedButton(
                                            onClick = { stepIndex-- },
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (stepIndex < daftarStepTour.size - 1) {
                                                stepIndex++
                                            } else {
                                                onSelesai()
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Lime),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (stepIndex == daftarStepTour.size - 1) "Selesai 🎉" else "Lanjut ➔",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
