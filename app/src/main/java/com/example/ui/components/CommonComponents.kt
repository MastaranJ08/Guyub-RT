package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Resident
import com.example.data.model.VerificationStatus
import com.example.util.KtpImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StatusBadge(
  text: String,
  containerColor: Color,
  contentColor: Color,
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
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (actionLabel != null && onAction != null) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(50),
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .clickable(onClick = onAction),
      ) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  description: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(4.dp))
        Button(onClick = onAction) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun VerificationStatusBanner(
  profile: Resident?,
  onOpenVerification: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val status = profile?.statusEnum
  val spec = when {
    profile == null -> BannerSpec(
      bg = MaterialTheme.colorScheme.tertiaryContainer,
      fg = MaterialTheme.colorScheme.onTertiaryContainer,
      buttonBg = Color(0xFF92400E),
      buttonFg = Color.White,
      icon = Icons.Rounded.VerifiedUser,
      title = "Lengkapi Profil & Verifikasi KTP",
      body = "Isi data diri, alamat rumah, nomor HP, dan unggah foto KTP agar akun Anda terverifikasi untuk surat pengantar.",
      cta = "Verifikasi KTP Sekarang",
    )
    status == VerificationStatus.PENDING -> BannerSpec(
      bg = MaterialTheme.colorScheme.tertiaryContainer,
      fg = MaterialTheme.colorScheme.onTertiaryContainer,
      buttonBg = Color(0xFFB45309),
      buttonFg = Color.White,
      icon = Icons.Rounded.HourglassTop,
      title = "Verifikasi KTP Sedang Ditinjau",
      body = "Pengurus RT 10 sedang memeriksa data dan foto KTP Anda. Anda dapat meninjau atau memperbarui profil kapan saja.",
      cta = "Lihat Profil & KTP",
    )
    status == VerificationStatus.REJECTED -> BannerSpec(
      bg = MaterialTheme.colorScheme.errorContainer,
      fg = MaterialTheme.colorScheme.onErrorContainer,
      buttonBg = Color(0xFFB91C1C),
      buttonFg = Color.White,
      icon = Icons.Rounded.ErrorOutline,
      title = "Verifikasi KTP Perlu Diperbaiki",
      body = profile.rejectionReason?.takeIf { it.isNotBlank() }
        ?: "Foto atau data KTP belum sesuai. Mohon perbarui di halaman Profil.",
      cta = "Perbaiki Data KTP",
    )
    else -> BannerSpec(
      bg = MaterialTheme.colorScheme.primaryContainer,
      fg = MaterialTheme.colorScheme.onPrimaryContainer,
      buttonBg = MaterialTheme.colorScheme.primary,
      buttonFg = MaterialTheme.colorScheme.onPrimary,
      icon = Icons.Rounded.CheckCircle,
      title = "Warga Terverifikasi • ${profile.fullAddressLabel}",
      body = "${profile.roleEnum.label} • HP: ${profile.phone}. Seluruh layanan kalender, rapat, dan surat pengantar aktif.",
      cta = "Buka Profil Warga",
    )
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("verification_status_banner"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = spec.bg),
    border = androidx.compose.foundation.BorderStroke(1.dp, spec.fg.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = spec.icon,
        contentDescription = null,
        tint = spec.fg,
        modifier = Modifier.size(32.dp),
      )
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = spec.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = spec.fg,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = spec.body,
          style = MaterialTheme.typography.bodySmall,
          color = spec.fg,
        )
        Spacer(Modifier.height(10.dp))
        Button(
          onClick = onOpenVerification,
          colors = ButtonDefaults.buttonColors(
            containerColor = spec.buttonBg,
            contentColor = spec.buttonFg,
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .height(48.dp)
            .testTag("open_verification_button"),
        ) {
          Text(
            text = spec.cta,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

private object DrawableBitmapCache {
  private const val MAX_DRAWABLE_PX = 960
  private val cache = LruCache<Int, ImageBitmap>(8)

  fun get(resId: Int): ImageBitmap? = cache.get(resId)

  fun decodeAndCache(context: android.content.Context, resId: Int): ImageBitmap? {
    cache.get(resId)?.let { return it }
    val appResources = context.applicationContext.resources
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(appResources, resId, bounds)
    var sampleSize = 1
    if (bounds.outHeight > MAX_DRAWABLE_PX || bounds.outWidth > MAX_DRAWABLE_PX) {
      val halfH = bounds.outHeight / 2
      val halfW = bounds.outWidth / 2
      while (halfH / sampleSize >= MAX_DRAWABLE_PX && halfW / sampleSize >= MAX_DRAWABLE_PX) {
        sampleSize *= 2
      }
    }
    val decodeOptions = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
      inPreferredConfig = Bitmap.Config.RGB_565
    }
    val decoded = BitmapFactory.decodeResource(appResources, resId, decodeOptions) ?: return null
    decoded.prepareToDraw()
    return decoded.asImageBitmap().also { cache.put(resId, it) }
  }
}

@Composable
fun AsyncDrawableImage(
  @DrawableRes resId: Int,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val context = LocalContext.current
  val cached = remember(resId) { DrawableBitmapCache.get(resId) }
  val bitmap by produceState<ImageBitmap?>(initialValue = cached, resId) {
    if (value == null) {
      value = withContext(Dispatchers.IO) {
        try {
          DrawableBitmapCache.decodeAndCache(context, resId)
        } catch (_: Exception) {
          null
        }
      }
    }
  }
  val loaded = bitmap
  if (loaded != null) {
    Image(
      bitmap = loaded,
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale,
    )
  } else {
    Box(
      modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
    )
  }
}

@Composable
fun KtpImagePreview(
  base64: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val cached = remember(base64) { KtpImageProcessor.getCachedBitmap(base64) }
  val bitmap by produceState<ImageBitmap?>(initialValue = cached, base64) {
    if (base64.isNullOrBlank()) {
      value = null
    } else if (value == null) {
      value = withContext(Dispatchers.IO) {
        KtpImageProcessor.decodeBase64ToImageBitmap(base64)
      }
    }
  }
  val loaded = bitmap
  if (loaded != null) {
    Image(
      bitmap = loaded,
      contentDescription = contentDescription,
      modifier = modifier
        .fillMaxWidth()
        .height(175.dp)
        .clip(MaterialTheme.shapes.medium),
      contentScale = ContentScale.Crop,
    )
  }
}

@Composable
fun StatBarRow(
  label: String,
  value: Int,
  total: Int,
  barColor: Color,
  modifier: Modifier = Modifier,
) {
  val ratio = if (total > 0) (value.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
      Text(
        text = "$value / $total",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = barColor,
      )
    }
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(10.dp),
    ) {
      drawRoundRect(
        color = trackColor,
        size = size,
        cornerRadius = CornerRadius(20f, 20f),
      )
      if (ratio > 0f) {
        drawRoundRect(
          color = barColor,
          size = Size(width = size.width * ratio, height = size.height),
          cornerRadius = CornerRadius(20f, 20f),
        )
      }
    }
  }
}

private data class BannerSpec(
  val bg: Color,
  val fg: Color,
  val buttonBg: Color,
  val buttonFg: Color,
  val icon: ImageVector,
  val title: String,
  val body: String,
  val cta: String,
)
