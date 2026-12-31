package com.kasku.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

 data class TemaData(
    val id: String,
    val nama: String,
    val ink: Color,
    val lime: Color,
    val hijau: Color,
    val latar: Color,
    val isDarkLatar: Boolean = false,
    val isAnimated: Boolean = false
)

object DaftarTema {
    val mint = TemaData("Mint", "Fresh Mint (Default)", Color(0xFF0E1F19), Color(0xFFC8F169), Color(0xFF0F7B5F), Color(0xFFF3F4EF))
    val ocean = TemaData("Ocean", "Ocean Aesthetic (Terang)", Color(0xFF00002A), Color(0xFF7CAAD6), Color(0xFF1A3F75), Color(0xFFE4ECF5))
    val calm = TemaData("Calm", "Calm Sage (Warm Cream)", Color(0xFF34463A), Color(0xFFA7B8A7), Color(0xFF556E5D), Color(0xFFF4EFE8))
    val plum = TemaData("Plum", "Plum System (Aesthetic Lilac)", Color(0xFF4B2E52), Color(0xFFA78CAB), Color(0xFF6E4374), Color(0xFFF7F2F6))
    val dark = TemaData("Dark", "Cyber Dark (Mode Gelap)", Color(0xFF18181B), Color(0xFF22C55E), Color(0xFF16A34A), Color(0xFF09090B), isDarkLatar = true)
    val crimson = TemaData("Crimson", "Crimson Red (Neon Coral)", Color(0xFF1F222A), Color(0xFFFF3B5C), Color(0xFFE11D48), Color(0xFF181A20), isDarkLatar = true)
    val rubah = TemaData(
        id = "Rubah",
        nama = "Rubah Senja (Animasi)",
        ink = Color(0xFF332018),
        lime = Color(0xFFE8702A),
        hijau = Color(0xFF4E7A48),
        latar = Color(0xFFFDF3E7),
        isDarkLatar = false,
        isAnimated = true
    )
    val laut = TemaData(
        id = "Laut",
        nama = "Laut Tenang (Animasi)",
        ink = Color(0xFF0A1D33),
        lime = Color(0xFF4FD1E8),
        hijau = Color(0xFF38BDF8),
        latar = Color(0xFF061629),
        isDarkLatar = true,
        isAnimated = true
    )
    val serigala = TemaData(
        id = "Serigala",
        nama = "Serigala Malam (Animasi)",
        ink = Color(0xFF0E1729),
        lime = Color(0xFFCAD8F5),
        hijau = Color(0xFF8FB4E8),
        latar = Color(0xFF091020),
        isDarkLatar = true,
        isAnimated = true
    )
    val koi = TemaData(
        id = "Koi",
        nama = "Kolam Koi (Animasi)",
        ink = Color(0xFF051F19),
        lime = Color(0xFF5EEAD4),
        hijau = Color(0xFF14B8A6),
        latar = Color(0xFF041612),
        isDarkLatar = true,
        isAnimated = true
    )

    val semua = listOf(mint, ocean, calm, plum, dark, crimson, rubah, laut, serigala, koi)

    fun get(id: String): TemaData = semua.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: mint
}

val LocalKasKuTheme = staticCompositionLocalOf { DaftarTema.mint }

val CurrentInk: Color @Composable get() = LocalKasKuTheme.current.ink
val CurrentLime: Color @Composable get() = LocalKasKuTheme.current.lime
val CurrentHijau: Color @Composable get() = LocalKasKuTheme.current.hijau
val CurrentLatar: Color @Composable get() = LocalKasKuTheme.current.latar
val CurrentHijauMuda: Color @Composable get() = LocalKasKuTheme.current.hijau.copy(alpha = 0.15f)

val CurrentTextPrimary: Color @Composable get() = if (LocalKasKuTheme.current.isDarkLatar) Color.White else LocalKasKuTheme.current.ink
val CurrentTextSecondary: Color @Composable get() = when {
    LocalKasKuTheme.current.id == "Laut" -> Color(0xFF9FBCD6)
    LocalKasKuTheme.current.id == "Serigala" -> Color(0xFF9FB0CA)
    LocalKasKuTheme.current.id == "Koi" -> Color(0xFF9FD6C2)
    LocalKasKuTheme.current.isDarkLatar -> Color(0xFFA1A1AA)
    else -> Abu
}
val CurrentAbu: Color @Composable get() = when {
    LocalKasKuTheme.current.id == "Laut" -> Color(0xFF9FBCD6)
    LocalKasKuTheme.current.id == "Serigala" -> Color(0xFF9FB0CA)
    LocalKasKuTheme.current.id == "Koi" -> Color(0xFF9FD6C2)
    LocalKasKuTheme.current.isDarkLatar -> Color(0xFFA1A1AA)
    else -> Abu
}
val CurrentCardBg: Color @Composable get() = when {
    LocalKasKuTheme.current.id == "Laut" -> Color(0xFF0C233D).copy(alpha = 0.78f)
    LocalKasKuTheme.current.id == "Serigala" -> Color(0xFF131E34).copy(alpha = 0.78f)
    LocalKasKuTheme.current.id == "Koi" -> Color(0xFF08261F).copy(alpha = 0.82f)
    LocalKasKuTheme.current.isDarkLatar -> Color(0xFF1F222A)
    LocalKasKuTheme.current.isAnimated -> Color.White.copy(alpha = 0.90f)
    else -> Color.White
}
val CurrentAmber: Color @Composable get() = if (LocalKasKuTheme.current.isDarkLatar) Color(0xFFF59E0B) else Amber
val CurrentAmberMuda: Color @Composable get() = if (LocalKasKuTheme.current.isDarkLatar) Color(0xFF78350F) else AmberMuda

@Composable
fun getAvatarBgColor(warna: String): Color = when (warna) {
    "Hijau" -> CurrentHijau
    "Biru" -> Biru
    "Amber" -> Amber
    "Ink" -> CurrentInk
    else -> CurrentLime
}

@Composable
fun getAvatarFgColor(warna: String): Color = when (warna) {
    "Hijau", "Biru", "Amber", "Ink" -> Color.White
    else -> if (LocalKasKuTheme.current.isDarkLatar) Color.White else CurrentInk
}

@Composable
fun KasKuTheme(namaTema: String = "Mint", content: @Composable () -> Unit) {
    val tema = remember(namaTema) { DaftarTema.get(namaTema) }
    val isDark = tema.isDarkLatar
    CompositionLocalProvider(
        LocalKasKuTheme provides tema,
        LocalContentColor provides (if (isDark) Color.White else tema.ink)
    ) {
        MaterialTheme(
            colorScheme = if (isDark) {
                darkColorScheme(
                    primary = tema.lime,
                    onPrimary = Color.White,
                    background = tema.latar,
                    onBackground = Color.White,
                    surface = Color(0xFF1F222A),
                    onSurface = Color.White
                )
            } else {
                lightColorScheme(
                    primary = tema.ink,
                    onPrimary = tema.lime,
                    background = tema.latar,
                    onBackground = tema.ink,
                    surface = Color.White,
                    onSurface = tema.ink
                )
            },
            content = content
        )
    }
}

@Composable
fun Kartu(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CurrentCardBg,
        shadowElevation = 3.dp
    ) { Column(Modifier.padding(16.dp), content = content) }
}

@Composable
fun Progres(p: Float, warna: Color, track: Color = if (LocalKasKuTheme.current.isDarkLatar) Color(0xFF2B2E37) else Color(0xFFE6E9E4)) {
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
        ChipIkon(ikonKategori(k), if (warn) CurrentAmberMuda else CurrentHijauMuda, if (warn) CurrentAmber else CurrentHijau)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CurrentTextPrimary)
                Text("${rpSingkat(terpakai)} / ${rpSingkat(batas)}", fontSize = 13.sp, color = CurrentTextSecondary)
            }
            Spacer(Modifier.height(7.dp))
            Progres(p, if (warn) CurrentAmber else CurrentHijau)
        }
    }
}

@Composable
fun PilihChip(teks: String, aktif: Boolean, onClick: () -> Unit) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (aktif) CurrentLime else if (isDark) Color(0xFF2B2E37) else Color.White,
        border = if (aktif || isDark) null else BorderStroke(1.dp, CurrentInk.copy(alpha = 0.08f)),
        shadowElevation = if (aktif) 0.dp else 1.dp
    ) {
        Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            val isLaut = LocalKasKuTheme.current.id == "Laut"
            val isSerigala = LocalKasKuTheme.current.id == "Serigala"
            Text(
                teks,
                color = if (aktif) (if (!isDark) CurrentInk else if (isLaut) Color(0xFF041424) else if (isSerigala) Color(0xFF0B1526) else Color.White) else CurrentTextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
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
    val isDark = LocalKasKuTheme.current.isDarkLatar
    val temaId = LocalKasKuTheme.current.id
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isDark) CurrentLime else CurrentInk,
            contentColor = if (isDark) (if (temaId == "mint" || temaId == "Laut" || temaId == "Serigala") Color(0xFF0B1526) else Color.White) else CurrentLime,
            disabledContainerColor = if (isDark) Color(0xFF3F3F46) else CurrentInk.copy(alpha = 0.28f),
            disabledContentColor = if (isDark) Color(0xFFA1A1AA) else Color.White.copy(alpha = 0.85f)
        )
    ) { Text(teks, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
}

@Composable
fun KolomTeks(
    nilai: String, onChange: (String) -> Unit, label: String,
    keyboard: KeyboardType = KeyboardType.Text, password: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    TextField(
        value = nilai, onValueChange = onChange,
        label = { Text(label, color = CurrentTextSecondary) }, singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = if (isDark) Color(0xFF2B2E37) else Color.White,
            unfocusedContainerColor = if (isDark) Color(0xFF2B2E37) else Color.White,
            focusedTextColor = CurrentTextPrimary,
            unfocusedTextColor = CurrentTextPrimary,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(16.dp))
    )
}

@Composable
fun Judul(t: String, s: String) {
    Column(Modifier.padding(top = 16.dp, bottom = 12.dp)) {
        Text(t, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = CurrentTextPrimary)
        Text(s, fontSize = 13.sp, color = CurrentTextSecondary)
    }
}

@Composable
fun DialogAngka(judul: String, awal: Long, onSimpan: (Long) -> Unit, onBatal: () -> Unit) {
    var v by remember { mutableStateOf(awal.toString()) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul, color = CurrentTextPrimary) },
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
    val isDark = LocalKasKuTheme.current.isDarkLatar
    val isLaut = LocalKasKuTheme.current.id == "Laut"
    val isSerigala = LocalKasKuTheme.current.id == "Serigala"
    val activeFg = when {
        isLaut -> Color(0xFF041424)
        isSerigala -> Color(0xFF0B1526)
        else -> Color.White
    }
    val tab = listOf(
        Triple("home", "Beranda", Icons.Outlined.Home),
        Triple("anggaran", "Anggaran", Icons.Outlined.AccountBalanceWallet),
        null,
        Triple("pengingat", "Pengingat", Icons.Outlined.Notifications),
        Triple("profil", "Profil", Icons.Outlined.Person)
    )
    Surface(
        modifier = modifier.padding(16.dp).fillMaxWidth().height(68.dp),
        shape = RoundedCornerShape(34.dp),
        color = when {
            isLaut -> Color(0xFF0C233D).copy(alpha = 0.92f)
            isSerigala -> Color(0xFF131E34).copy(alpha = 0.92f)
            isDark -> Color(0xFF1F222A)
            else -> CurrentInk
        },
        shadowElevation = 8.dp,
        border = when {
            isLaut -> BorderStroke(1.dp, Color(0xFF4FD1E8).copy(alpha = 0.25f))
            isSerigala -> BorderStroke(1.dp, Color(0xFFCAD8F5).copy(alpha = 0.25f))
            isDark -> BorderStroke(1.dp, Color(0xFF2B2E37))
            else -> null
        }
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            tab.forEach { t ->
                if (t == null) {
                    Surface(onClick = onTambah, shape = CircleShape, color = CurrentLime, modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, "Tambah transaksi", tint = activeFg)
                        }
                    }
                } else {
                    val (r, l, i) = t
                    if (r == route) {
                        Surface(onClick = { onNav(r) }, shape = RoundedCornerShape(22.dp), color = CurrentLime) {
                            Row(
                                Modifier.height(44.dp).padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(i, l, tint = activeFg, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(l, color = activeFg, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                    } else {
                        IconButton(onClick = { onNav(r) }) {
                            Icon(
                                i,
                                l,
                                tint = when {
                                    isLaut -> Color(0xFF8CB6D9)
                                    isSerigala -> Color(0xFF96A9C9)
                                    isDark -> Color(0xFFA1A1AA)
                                    else -> Color(0xFFC5D0CA)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OceanThemePreview() {
    KasKuTheme(namaTema = "Ocean") {
        Surface(modifier = Modifier.fillMaxWidth(), color = CurrentLatar) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Judul("Ocean Aesthetic", "Sample Tema Terang Estetik")
                Kartu {
                    Text("Kartu Utama KasKu", fontWeight = FontWeight.Bold, color = CurrentTextPrimary)
                    Text("Subteks tema estetik ocean blue", color = CurrentTextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Progres(p = 0.65f, warna = CurrentLime)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PilihChip("Semua", true) {}
                    PilihChip("Pengeluaran", false) {}
                }
                TombolUtama("Simpan Transaksi") {}
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CalmThemePreview() {
    KasKuTheme(namaTema = "Calm") {
        Surface(modifier = Modifier.fillMaxWidth(), color = CurrentLatar) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Judul("Calm Sage", "Warm Cream & Sage Green")
                Kartu {
                    Text("Kartu Utama KasKu", fontWeight = FontWeight.Bold, color = CurrentTextPrimary)
                    Text("Subteks tema estetik calm sage", color = CurrentTextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Progres(p = 0.72f, warna = CurrentLime)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PilihChip("Semua", true) {}
                    PilihChip("Pengeluaran", false) {}
                }
                TombolUtama("Simpan Transaksi") {}
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PlumThemePreview() {
    KasKuTheme(namaTema = "Plum") {
        Surface(modifier = Modifier.fillMaxWidth(), color = CurrentLatar) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Judul("Plum System", "Soft Lilac & Deep Plum Purple")
                Kartu {
                    Text("Kartu Utama KasKu", fontWeight = FontWeight.Bold, color = CurrentTextPrimary)
                    Text("Subteks tema estetik plum lilac", color = CurrentTextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Progres(p = 0.80f, warna = CurrentLime)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PilihChip("Semua", true) {}
                    PilihChip("Pengeluaran", false) {}
                }
                TombolUtama("Simpan Transaksi") {}
            }
        }
    }
}
