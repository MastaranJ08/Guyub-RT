package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OrgRole
import com.example.data.model.Resident
import com.example.data.model.VerificationStatus
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.KtpImagePreview
import com.example.ui.components.StatusBadge
import com.example.util.KtpImageProcessor
import com.example.util.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VerificationAndProfileScreen(
  profile: Resident?,
  isAdmin: Boolean,
  isSubmitting: Boolean,
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  onSelectThemeMode: (ThemeMode) -> Unit = {},
  onSubmitVerification: (
    fullName: String,
    nik: String,
    kkNumber: String,
    houseBlock: String,
    streetAddress: String,
    houseNumber: String,
    occupancyStatus: String,
    occupation: String,
    familyCount: Int,
    phone: String,
    orgRole: OrgRole,
    ktpPhotoBase64: String?,
    isExistingProfile: Boolean,
  ) -> Unit,
  onUpdateVerifiedProfile: (
    houseBlock: String,
    streetAddress: String,
    houseNumber: String,
    occupancyStatus: String,
    occupation: String,
    familyCount: Int,
    phone: String,
  ) -> Unit,
  onSignOut: () -> Unit,
  onBack: (() -> Unit)? = null,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val authUser = Firebase.auth.currentUser
  val emailDisplay = profile?.email?.takeIf { it.isNotBlank() } ?: authUser?.email ?: "Akun Google"

  var fullName by remember(profile?.userId, profile?.fullName) {
    mutableStateOf(profile?.fullName?.takeIf { it.isNotBlank() } ?: authUser?.displayName.orEmpty())
  }
  var phone by remember(profile?.userId, profile?.phone) {
    mutableStateOf(profile?.phone.orEmpty())
  }
  var occupation by remember(profile?.userId, profile?.occupation) {
    mutableStateOf(profile?.occupation.orEmpty())
  }
  var streetAddress by remember(profile?.userId, profile?.streetAddress) {
    mutableStateOf(profile?.streetAddress.orEmpty())
  }
  var houseBlock by remember(profile?.userId, profile?.houseBlock) {
    mutableStateOf(profile?.houseBlock.orEmpty())
  }
  var houseNumber by remember(profile?.userId, profile?.houseNumber) {
    mutableStateOf(profile?.houseNumber.orEmpty())
  }
  var occupancyStatus by remember(profile?.userId, profile?.occupancyStatus) {
    mutableStateOf(profile?.occupancyStatus?.takeIf { it.isNotBlank() } ?: "Milik Sendiri")
  }
  var familyCount by remember(profile?.userId, profile?.familyCount) {
    mutableIntStateOf((profile?.familyCount ?: 1L).toInt().coerceIn(1, 25))
  }
  var nik by remember(profile?.userId, profile?.nik) {
    mutableStateOf(profile?.nik.orEmpty())
  }
  var kkNumber by remember(profile?.userId, profile?.kkNumber) {
    mutableStateOf(profile?.kkNumber.orEmpty())
  }
  var selectedRole by remember(profile?.userId, profile?.orgRole) {
    mutableStateOf(
      if (profile?.roleEnum == OrgRole.KARANG_TARUNA) OrgRole.KARANG_TARUNA else OrgRole.WARGA
    )
  }
  var ktpBase64 by remember(profile?.userId, profile?.ktpPhotoBase64) {
    mutableStateOf(profile?.ktpPhotoBase64)
  }
  var isCompressingPhoto by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri != null) {
      isCompressingPhoto = true
      localError = null
      scope.launch {
        val result = KtpImageProcessor.compressUriToBase64(context, uri)
        isCompressingPhoto = false
        result.fold(
          onSuccess = { encoded -> ktpBase64 = encoded },
          onFailure = { err -> localError = err.localizedMessage ?: "Gagal memproses foto KTP." },
        )
      }
    }
  }

  val isVerified = profile?.statusEnum == VerificationStatus.VERIFIED
  val occupancyOptions = listOf("Milik Sendiri", "Kontrak / Kos", "Bersama Keluarga")

  val content: @Composable (Modifier) -> Unit = { containerModifier ->
    Box(
      modifier = containerModifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // 1. Profile Summary Card
        item {
          ResidentIdentityHeaderCard(
            displayName = fullName.ifBlank { "Warga RT 10" },
            email = emailDisplay,
            phone = phone.ifBlank { "Belum diisi" },
            addressSummary = buildAddressSummary(streetAddress, houseBlock, houseNumber),
            roleLabel = if (isAdmin) "Pengurus / Admin RT 10" else (profile?.roleEnum?.label ?: selectedRole.label),
            status = profile?.statusEnum,
            rejectionReason = profile?.rejectionReason,
          )
        }

        // 1b. Pengaturan Tema Aplikasi (Terang / Gelap / Sistem)
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ProfileSectionTitle(
                icon = Icons.Rounded.Palette,
                title = "Tampilan Tema Aplikasi",
                subtitle = "Pilih mode terang, mode gelap, atau ikuti pengaturan sistem perangkat",
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ThemeMode.entries.forEach { mode ->
                  val modeIcon = when (mode) {
                    ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                  }
                  FilterChip(
                    selected = themeMode == mode,
                    onClick = { onSelectThemeMode(mode) },
                    leadingIcon = {
                      Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("theme_mode_${mode.raw}"),
                  )
                }
              }
            }
          }
        }

        // 2. Data Diri & Kontak
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ProfileSectionTitle(
                icon = Icons.Rounded.Person,
                title = "Data Diri & Kontak",
                subtitle = "Informasi pribadi warga untuk koordinasi RT 10",
              )

              InfoDisplayRow(
                icon = Icons.Rounded.Email,
                label = "Email Terdaftar (Google)",
                value = emailDisplay,
              )

              if (isVerified && profile != null) {
                InfoDisplayRow(
                  icon = Icons.Rounded.Badge,
                  label = "Nama Lengkap (Sesuai KTP)",
                  value = profile.fullName,
                )
              } else {
                OutlinedTextField(
                  value = fullName,
                  onValueChange = { fullName = it },
                  label = { Text("Nama Lengkap Sesuai KTP") },
                  modifier = Modifier.fillMaxWidth().testTag("input_full_name"),
                  singleLine = true,
                )
              }

              OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16) },
                label = { Text("Nomor Telepon / WhatsApp Aktif") },
                placeholder = { Text("Contoh: 081234567890") },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth().testTag("input_phone"),
                singleLine = true,
              )

              OutlinedTextField(
                value = occupation,
                onValueChange = { occupation = it.take(80) },
                label = { Text("Pekerjaan / Kesibukan") },
                placeholder = { Text("Contoh: Karyawan Swasta, Wiraswasta, Mahasiswa") },
                leadingIcon = { Icon(Icons.Rounded.WorkOutline, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().testTag("input_occupation"),
                singleLine = true,
              )
            }
          }
        }

        // 3. Alamat Rumah & Domisili RT 10
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ProfileSectionTitle(
                icon = Icons.Rounded.Home,
                title = "Alamat Rumah & Domisili RT 10",
                subtitle = "Alamat tempat tinggal, blok, dan nomor rumah saat ini",
              )

              OutlinedTextField(
                value = streetAddress,
                onValueChange = { streetAddress = it.take(150) },
                label = { Text("Alamat Jalan / Gang") },
                placeholder = { Text("Contoh: Jl. Melati Gang 2") },
                modifier = Modifier.fillMaxWidth().testTag("input_street_address"),
                singleLine = true,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedTextField(
                  value = houseBlock,
                  onValueChange = { houseBlock = it.take(60) },
                  label = { Text("Blok / Wilayah") },
                  placeholder = { Text("Blok B") },
                  modifier = Modifier.weight(1f).testTag("input_house_block"),
                  singleLine = true,
                )
                OutlinedTextField(
                  value = houseNumber,
                  onValueChange = { houseNumber = it.take(30) },
                  label = { Text("Nomor Rumah") },
                  placeholder = { Text("12A") },
                  modifier = Modifier.weight(0.9f).testTag("input_house_number"),
                  singleLine = true,
                )
              }

              Text(
                text = "Status Hunian",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                occupancyOptions.forEach { option ->
                  FilterChip(
                    selected = occupancyStatus == option,
                    onClick = { occupancyStatus = option },
                    label = { Text(option) },
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.FamilyRestroom,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.width(8.dp))
                  Column {
                    Text(
                      text = "Jumlah Anggota Keluarga",
                      style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                      text = "Penghuni dalam satu rumah",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  OutlinedIconButton(
                    onClick = { if (familyCount > 1) familyCount-- },
                    enabled = familyCount > 1,
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Kurangi jumlah anggota keluarga")
                  }
                  Text(
                    text = "$familyCount",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp),
                  )
                  OutlinedIconButton(
                    onClick = { if (familyCount < 25) familyCount++ },
                    enabled = familyCount < 25,
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah jumlah anggota keluarga")
                  }
                }
              }

              if (isVerified) {
                if (localError != null) {
                  Text(
                    text = localError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
                Button(
                  onClick = {
                    localError = when {
                      houseBlock.trim().isEmpty() -> "Blok / Wilayah rumah wajib diisi."
                      phone.trim().length < 6 -> "Nomor telepon / WhatsApp minimal 6 digit."
                      else -> null
                    }
                    if (localError == null) {
                      onUpdateVerifiedProfile(
                        houseBlock,
                        streetAddress,
                        houseNumber,
                        occupancyStatus,
                        occupation,
                        familyCount,
                        phone,
                      )
                    }
                  },
                  enabled = !isSubmitting,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("update_contact_button"),
                ) {
                  if (isSubmitting) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(20.dp),
                      color = MaterialTheme.colorScheme.onPrimary,
                      strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                  }
                  Text("Simpan Perubahan Profil & Alamat")
                }
              }
            }
          }
        }

        // 4. Verifikasi Identitas KTP
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ProfileSectionTitle(
                icon = Icons.Rounded.VerifiedUser,
                title = "Verifikasi Identitas KTP",
                subtitle = "Foto KTP & NIK hanya dapat diakses oleh Anda dan Pengurus RT 10",
              )

              AsyncDrawableImage(
                resId = R.drawable.img_ktp_verification,
                contentDescription = stringResource(R.string.cd_ktp_illustration),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(132.dp)
                  .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop,
              )

              if (isVerified && profile != null) {
                InfoDisplayRow(
                  icon = Icons.Rounded.Badge,
                  label = "NIK Terverifikasi",
                  value = profile.nik.take(6) + "••••••••••",
                )
                InfoDisplayRow(
                  icon = Icons.Rounded.Badge,
                  label = "Nomor KK",
                  value = profile.kkNumber.take(6) + "••••••••••",
                )
                if (!profile.verifiedBy.isNullOrBlank()) {
                  InfoDisplayRow(
                    icon = Icons.Rounded.CheckCircle,
                    label = "Disetujui Oleh",
                    value = profile.verifiedBy,
                  )
                }
                if (!profile.ktpPhotoBase64.isNullOrBlank()) {
                  KtpImagePreview(
                    base64 = profile.ktpPhotoBase64,
                    contentDescription = "Foto KTP terverifikasi",
                  )
                }
              } else {
                OutlinedTextField(
                  value = nik,
                  onValueChange = { nik = it.filter(Char::isDigit).take(16) },
                  label = { Text("NIK (16 Digit Sesuai KTP)") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier.fillMaxWidth().testTag("input_nik"),
                  singleLine = true,
                )
                OutlinedTextField(
                  value = kkNumber,
                  onValueChange = { kkNumber = it.filter(Char::isDigit).take(16) },
                  label = { Text("Nomor Kartu Keluarga (KK)") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier.fillMaxWidth().testTag("input_kk"),
                  singleLine = true,
                )

                Text(
                  text = "Peran di RT 10",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Pilihan peran menyesuaikan tampilan beranda & fitur Anda (khusus Pemuda Karang Taruna atau Warga RT 10).",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  FilterChip(
                    selected = selectedRole == OrgRole.WARGA,
                    onClick = { selectedRole = OrgRole.WARGA },
                    label = { Text("Warga RT 10") },
                  )
                  FilterChip(
                    selected = selectedRole == OrgRole.KARANG_TARUNA,
                    onClick = { selectedRole = OrgRole.KARANG_TARUNA },
                    label = { Text("Pemuda Karang Taruna") },
                  )
                }

                Text(
                  text = "Foto KTP (Wajib untuk Verifikasi)",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )

                if (!ktpBase64.isNullOrBlank()) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KtpImagePreview(
                      base64 = ktpBase64,
                      contentDescription = "Pratinjau foto KTP warga",
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text(
                        text = "Foto KTP siap dikirim untuk verifikasi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }

                Button(
                  onClick = {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  enabled = !isCompressingPhoto,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  ),
                  shape = MaterialTheme.shapes.medium,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .border(
                      width = 1.dp,
                      color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                      shape = MaterialTheme.shapes.medium,
                    )
                    .testTag("pick_ktp_photo_button"),
                ) {
                  if (isCompressingPhoto) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Mengompresi Foto KTP...", fontWeight = FontWeight.SemiBold)
                  } else {
                    Icon(
                      Icons.Rounded.AddAPhoto,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                      text = if (ktpBase64.isNullOrBlank()) {
                        "Unggah Foto KTP dari Galeri"
                      } else {
                        "Ganti Foto KTP"
                      },
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }

                if (localError != null) {
                  Text(
                    text = localError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium,
                  )
                }

                Button(
                  onClick = {
                    localError = when {
                      fullName.trim().length < 2 -> "Nama lengkap minimal 2 karakter."
                      phone.trim().length < 6 -> "Nomor HP/WhatsApp wajib diisi minimal 6 digit."
                      houseBlock.trim().isEmpty() -> "Blok / Wilayah rumah wajib diisi."
                      nik.trim().length < 8 -> "NIK harus diisi minimal 8 digit (16 digit KTP)."
                      kkNumber.trim().length < 8 -> "Nomor KK harus diisi minimal 8 digit."
                      ktpBase64.isNullOrBlank() -> "Silakan unggah foto KTP terlebih dahulu."
                      else -> null
                    }
                    if (localError == null) {
                      onSubmitVerification(
                        fullName,
                        nik,
                        kkNumber,
                        houseBlock,
                        streetAddress,
                        houseNumber,
                        occupancyStatus,
                        occupation,
                        familyCount,
                        phone,
                        selectedRole,
                        ktpBase64,
                        profile != null,
                      )
                    }
                  },
                  enabled = !isSubmitting && !isCompressingPhoto,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_verification_button"),
                ) {
                  if (isSubmitting) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(20.dp),
                      color = MaterialTheme.colorScheme.onPrimary,
                      strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                  }
                  Text(
                    text = "Simpan Profil & Kirim Verifikasi KTP",
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        // 5. Keluar Akun
        item {
          OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("sign_out_button"),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.error,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
          ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.sign_out), fontWeight = FontWeight.SemiBold)
          }
        }

        item { Spacer(Modifier.height(12.dp)) }
      }
    }
  }

  if (onBack != null) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Profil Warga & Verifikasi KTP") },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
        )
      },
      containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
      content(Modifier.padding(innerPadding))
    }
  } else {
    content(Modifier)
  }
}

@Composable
private fun ResidentIdentityHeaderCard(
  displayName: String,
  email: String,
  phone: String,
  addressSummary: String,
  roleLabel: String,
  status: VerificationStatus?,
  rejectionReason: String?,
) {
  val initials = remember(displayName) {
    displayName.trim()
      .split(" ")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifEmpty { "W" }
  }

  val (badgeBg, badgeFg, badgeText) = when (status) {
    VerificationStatus.VERIFIED -> Triple(Color(0xFF1B4332), Color.White, "KTP Terverifikasi")
    VerificationStatus.REJECTED -> Triple(Color(0xFFB91C1C), Color.White, "KTP Perlu Perbaikan")
    VerificationStatus.PENDING -> Triple(Color(0xFFB45309), Color.White, "Menunggu Persetujuan KTP")
    null -> Triple(Color(0xFF92400E), Color.White, "Belum Verifikasi KTP")
  }

  Card(
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = initials,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = displayName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = email,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusBadge(
              text = roleLabel,
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            StatusBadge(
              text = badgeText,
              containerColor = badgeBg,
              contentColor = badgeFg,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Nomor Telepon",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = phone,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Column(modifier = Modifier.weight(1.3f)) {
          Text(
            text = "Alamat Rumah",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = addressSummary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (status == VerificationStatus.REJECTED && !rejectionReason.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = MaterialTheme.shapes.small,
        ) {
          Text(
            text = "Catatan Pengurus RT 10: $rejectionReason",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ProfileSectionTitle(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun InfoDisplayRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    shape = MaterialTheme.shapes.small,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

private fun buildAddressSummary(street: String, block: String, number: String): String {
  val parts = buildList {
    if (street.isNotBlank()) add(street.trim())
    if (block.isNotBlank()) add(block.trim())
    if (number.isNotBlank()) add("No. ${number.trim()}")
  }
  return if (parts.isEmpty()) "Belum diisi" else parts.joinToString(", ")
}
