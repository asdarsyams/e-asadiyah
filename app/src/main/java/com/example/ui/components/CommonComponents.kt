package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AssessmentDomain
import com.example.data.AttendanceStatus
import com.example.data.SchoolClass
import com.example.util.PhotoUtils
import com.example.ui.theme.ClassAccentColors
import com.example.ui.theme.ClassAccentContainerColors
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusAbsentBgDark
import com.example.ui.theme.StatusAbsentDark
import com.example.ui.theme.StatusPermission
import com.example.ui.theme.StatusPermissionBg
import com.example.ui.theme.StatusPermissionBgDark
import com.example.ui.theme.StatusPermissionDark
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusPresentBgDark
import com.example.ui.theme.StatusPresentDark
import com.example.ui.theme.StatusSick
import com.example.ui.theme.StatusSickBg
import com.example.ui.theme.StatusSickBgDark
import com.example.ui.theme.StatusSickDark

fun classAccentColor(colorIndex: Long): Color =
    ClassAccentColors.getOrElse(colorIndex.toInt().coerceIn(0, ClassAccentColors.lastIndex)) { ClassAccentColors.first() }

fun classAccentContainer(colorIndex: Long): Color =
    ClassAccentContainerColors.getOrElse(colorIndex.toInt().coerceIn(0, ClassAccentContainerColors.lastIndex)) { ClassAccentContainerColors.first() }

@Composable
fun attendanceStatusColor(status: AttendanceStatus): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (status) {
        AttendanceStatus.HADIR -> if (isDark) StatusPresentDark else StatusPresent
        AttendanceStatus.IZIN -> if (isDark) StatusPermissionDark else StatusPermission
        AttendanceStatus.SAKIT -> if (isDark) StatusSickDark else StatusSick
        AttendanceStatus.ALPHA -> if (isDark) StatusAbsentDark else StatusAbsent
    }
}

@Composable
fun attendanceStatusBgColor(status: AttendanceStatus): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (status) {
        AttendanceStatus.HADIR -> if (isDark) StatusPresentBgDark else StatusPresentBg
        AttendanceStatus.IZIN -> if (isDark) StatusPermissionBgDark else StatusPermissionBg
        AttendanceStatus.SAKIT -> if (isDark) StatusSickBgDark else StatusSickBg
        AttendanceStatus.ALPHA -> if (isDark) StatusAbsentBgDark else StatusAbsentBg
    }
}

fun sharePlainText(context: Context, title: String, content: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    val chooser = Intent.createChooser(intent, "Bagikan $title")
    context.startActivity(chooser)
}

fun copyToClipboard(context: Context, label: String, text: String, toastMessage: String = "Teks berhasil disalin") {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

@Composable
fun domainAccentColor(domain: AssessmentDomain): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (domain) {
        AssessmentDomain.KOGNITIF -> if (isDark) Color(0xFF9EC0FF) else Color(0xFF1A438A)
        AssessmentDomain.PSIKOMOTORIK -> if (isDark) Color(0xFFFFB48A) else Color(0xFF9E3B0C)
        AssessmentDomain.SIKAP -> if (isDark) Color(0xFF69DFB4) else Color(0xFF0A5C41)
    }
}

@Composable
fun domainBgColor(domain: AssessmentDomain): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (domain) {
        AssessmentDomain.KOGNITIF -> if (isDark) Color(0xFF15294C) else Color(0xFFE3ECFF)
        AssessmentDomain.PSIKOMOTORIK -> if (isDark) Color(0xFF47200D) else Color(0xFFFDE6D7)
        AssessmentDomain.SIKAP -> if (isDark) Color(0xFF0E3528) else Color(0xFFD6F5E8)
    }
}

@Composable
fun TeacherAvatar(
    name: String,
    photoBase64: String,
    size: Dp = 48.dp,
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(photoBase64) { PhotoUtils.decodeBase64ToBitmap(photoBase64) }
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "G" }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Foto profil $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.36f).sp,
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.merge(MonoNumberStyle),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun ClassSelectorRow(
    classes: List<SchoolClass>,
    selectedClassId: String?,
    onSelectClass: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(classes, key = { it.id }) { schoolClass ->
            val selected = schoolClass.id == selectedClassId
            val accent = classAccentColor(schoolClass.colorIndex)
            FilterChip(
                selected = selected,
                onClick = { onSelectClass(schoolClass.id) },
                label = {
                    Text(
                        text = "${schoolClass.name} • ${schoolClass.subject}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.onPrimaryContainer else accent)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                    borderWidth = 1.2.dp,
                    selectedBorderWidth = 1.5.dp,
                ),
            )
        }
    }
}

@Composable
fun AttendanceStackedBar(
    hadir: Int,
    izin: Int,
    sakit: Int,
    alpha: Int,
    modifier: Modifier = Modifier,
) {
    val total = (hadir + izin + sakit + alpha).coerceAtLeast(1)
    val presentColor = attendanceStatusColor(AttendanceStatus.HADIR)
    val izinColor = attendanceStatusColor(AttendanceStatus.IZIN)
    val sakitColor = attendanceStatusColor(AttendanceStatus.SAKIT)
    val alphaColor = attendanceStatusColor(AttendanceStatus.ALPHA)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (hadir > 0) Box(Modifier.weight(hadir.toFloat() / total).fillMaxHeight().background(presentColor))
        if (izin > 0) Box(Modifier.weight(izin.toFloat() / total).fillMaxHeight().background(izinColor))
        if (sakit > 0) Box(Modifier.weight(sakit.toFloat() / total).fillMaxHeight().background(sakitColor))
        if (alpha > 0) Box(Modifier.weight(alpha.toFloat() / total).fillMaxHeight().background(alphaColor))
    }
}

@Composable
fun EmptyStateView(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showIllustration: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showIllustration) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_classroom_1797645607802),
                contentDescription = stringResource(R.string.cd_empty_illustration),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(160.dp)
                    .clip(RoundedCornerShape(22.dp)),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun LoadingStateView(message: String = "Memuat data...", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(strokeWidth = 3.dp)
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ErrorStateBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}
