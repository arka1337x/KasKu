package com.kasku.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasku.app.rp
import com.kasku.app.rpSingkat

val Ink = Color(0xFF0E1F19)
val Lime = Color(0xFFC8F169)
val Hijau = Color(0xFF0F7B5F)
val Latar = Color(0xFFF3F4EF)
val Abu = Color(0xFF5B6660)
val Amber = Color(0xFFB45309)
val AmberMuda = Color(0xFFFDEBD3)
val HijauMuda = Color(0xFFE3F3EC)
val BiruMuda = Color(0xFFE1EDFB)
val Biru = Color(0xFF1D5FA8)

fun getAvatarBgColor(warna: String): Color = when (warna) {
    "Hijau" -> Hijau
    "Biru" -> Biru
    "Amber" -> Amber
    "Ink" -> Ink
    else -> Lime
}

fun getAvatarFgColor(warna: String): Color = when (warna) {
    "Hijau", "Biru", "Amber", "Ink" -> Color.White
    else -> Ink
}

@Composable
fun KasKuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink, onPrimary = Lime,
            background = Latar, onBackground = Ink,
            surface = Color.White, onSurface = Ink
        ),
        content = content
    )
}

@Composable
fun Kartu(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 3.dp
    ) { Column(Modifier.padding(16.dp), content = content) }
}

@Composable
fun Progres(p: Float, warna: Color, track: Color = Color(0xFFE6E9E4)) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(track)) {
        Box(
            Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).fillMaxHeight()
                .clip(RoundedCornerShape(4.dp)).background(warna)
        )
    }
}

@Composable
fun ChipIkon(icon: ImageVector, bg: Color, fg: Color) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(bg),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = fg) }
}

fun ikonKategori(k: String): ImageVector = when (k) {
    "Makan" -> Icons.Outlined.Restaurant
    "Jajan & kopi" -> Icons.Outlined.Coffee
    "Transport" -> Icons.Outlined.DirectionsBus
    "Kuota & Pulsa" -> Icons.Outlined.Wifi
    else -> Icons.Outlined.Sell
}

@Composable
fun BarisKategori(k: String, terpakai: Long, batas: Long, onClick: (() -> Unit)? = null) {
    val p = if (batas > 0) terpakai.toFloat() / batas else 0f
    val warn = p >= 0.8f
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChipIkon(ikonKategori(k), if (warn) AmberMuda else HijauMuda, if (warn) Amber else Hijau)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("${rpSingkat(terpakai)} / ${rpSingkat(batas)}", fontSize = 13.sp, color = Abu)
            }
            Spacer(Modifier.height(7.dp))
            Progres(p, if (warn) Amber else Hijau)
        }
    }
}

@Composable
fun PilihChip(teks: String, aktif: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (aktif) Ink else Color.White,
        shadowElevation = if (aktif) 0.dp else 2.dp
    ) {
        Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(teks, color = if (aktif) Lime else Ink, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        }
    }
}

@Composable
fun BarisChip(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun TombolUtama(teks: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink, contentColor = Lime,
            disabledContainerColor = Color(0xFF9AA59E), disabledContentColor = Color.White
        )
    ) { Text(teks, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
}

@Composable
fun KolomTeks(
    nilai: String, onChange: (String) -> Unit, label: String,
    keyboard: KeyboardType = KeyboardType.Text, password: Boolean = false,
    modifier: Modifier = Modifier
) {
    TextField(
        value = nilai, onValueChange = onChange,
        label = { Text(label) }, singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(16.dp))
    )
}

@Composable
fun Judul(t: String, s: String) {
    Column(Modifier.padding(top = 16.dp, bottom = 12.dp)) {
        Text(t, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text(s, fontSize = 13.sp, color = Abu)
    }
}

@Composable
fun DialogAngka(judul: String, awal: Long, onSimpan: (Long) -> Unit, onBatal: () -> Unit) {
    var v by remember { mutableStateOf(awal.toString()) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul) },
        text = {
            OutlinedTextField(
                value = v, onValueChange = { v = it.filter(Char::isDigit) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        },
        confirmButton = {
            TextButton(onClick = { v.toLongOrNull()?.let(onSimpan) }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } }
    )
}

@Composable
fun NavMengambang(route: String?, onNav: (String) -> Unit, onTambah: () -> Unit, modifier: Modifier = Modifier) {
    val tab = listOf(
        Triple("home", "Beranda", Icons.Outlined.Home),
        Triple("anggaran", "Anggaran", Icons.Outlined.AccountBalanceWallet),
        null,
        Triple("pengingat", "Pengingat", Icons.Outlined.Notifications),
        Triple("profil", "Profil", Icons.Outlined.Person)
    )
    Surface(
        modifier = modifier.padding(16.dp).fillMaxWidth().height(68.dp),
        shape = RoundedCornerShape(34.dp), color = Ink
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            tab.forEach { t ->
                if (t == null) {
                    Surface(onClick = onTambah, shape = CircleShape, color = Lime, modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, "Tambah transaksi", tint = Ink)
                        }
                    }
                } else {
                    val (r, l, i) = t
                    if (r == route) {
                        Surface(onClick = { onNav(r) }, shape = RoundedCornerShape(22.dp), color = Lime) {
                            Row(
                                Modifier.height(44.dp).padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(i, l, tint = Ink, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(l, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                    } else {
                        IconButton(onClick = { onNav(r) }) { Icon(i, l, tint = Color(0xFFC5D0CA)) }
                    }
                }
            }
        }
    }
}
