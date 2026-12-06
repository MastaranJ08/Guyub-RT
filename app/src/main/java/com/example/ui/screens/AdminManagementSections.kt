package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminUser
import com.example.data.model.AdminViewMode
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.OrgRole
import com.example.data.model.Resident
import com.example.data.model.VerificationStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KtpImagePreview
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBarRow
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.PortalSnapshot
import com.example.util.AdminExportHelper
import com.example.util.DateFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminViewpointSwitcherCard(
  currentMode: AdminViewMode,
  onSelectMode: (AdminViewMode) -> Unit,
  onPreviewHome: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.SwitchAccount,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(8.dp))
          Column {
            Text(
              text = "Sudut Pandang Admin Utama",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = currentMode.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
          }
        }
        if (currentMode != AdminViewMode.ADMIN_UTAMA) {
          FilledTonalButton(
            onClick = onPreviewHome,
            modifier = Modifier.height(48.dp).testTag("admin_open_preview_home_button"),
          ) {
            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Lihat Beranda", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AdminViewMode.entries.forEach { mode ->
          FilterChip(
            selected = currentMode == mode,
            onClick = { onSelectMode(mode) },
            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.testTag("admin_view_mode_${mode.name.lowercase()}"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminOverviewSection(
  snapshot: PortalSnapshot,
  adminName: String,
  onSeedStarterData: (String) -> Unit,
) {
  val st = snapshot.stats
  val demo = snapshot.demographics

  item {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      AdminKpiTile(
        label = "Total Warga",
        value = st.totalResidents.toString(),
        caption = "${st.verifiedResidents} terverifikasi • ${demo.totalFamilyMembers} jiwa",
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.weight(1f),
      )
      AdminKpiTile(
        label = "Antrean KTP",
        value = st.pendingVerifications.toString(),
        caption = "${st.rejectedVerifications} perlu perbaikan",
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.weight(1f),
      )
    }
  }
  item {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      AdminKpiTile(
        label = "Hadir Kegiatan",
        value = st.totalRsvpHadir.toString(),
        caption = "${st.kerjaBaktiCount} agenda kerja bakti",
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.weight(1f),
      )
      AdminKpiTile(
        label = "Surat & Aduan",
        value = "${st.pendingLetters}/${st.activeReports}",
        caption = "Surat pending / Aduan aktif",
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
      )
    }
  }

  item {
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Statistik Aktivitas RT 10 Real-Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        StatBarRow("Warga Terverifikasi KTP", st.verifiedResidents, maxOf(st.totalResidents, 1), MaterialTheme.colorScheme.primary)
        StatBarRow("Unsur Pemuda Karang Taruna", st.karangTarunaCount, maxOf(st.totalResidents, 1), MaterialTheme.colorScheme.secondary)
        StatBarRow("Tugas Pemuda Selesai", st.youthTasksDone, maxOf(st.youthTasksDone + st.youthTasksOpen, 1), MaterialTheme.colorScheme.primary)
        StatBarRow("Surat Pengantar Disetujui", st.approvedLetters, maxOf(st.approvedLetters + st.pendingLetters + st.rejectedLetters, 1), MaterialTheme.colorScheme.primary)
        StatBarRow("Aduan Lingkungan Selesai", st.resolvedReports, maxOf(st.activeReports + st.resolvedReports, 1), MaterialTheme.colorScheme.tertiary)
        Text(
          text = "${st.totalEvents} agenda • ${st.patrolCheckinsCount} presensi ronda • ${st.activePollCount} polling aktif • ${st.galleryCount} foto galeri • ${st.inventoryCount} alat",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  item {
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Demografi Warga & Pemuda RT 10", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text = "Total Kepala Keluarga terdaftar: ${snapshot.allResidents.size} KK (${demo.totalFamilyMembers} jiwa terdata)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        if (demo.blockBreakdown.isNotEmpty()) {
          Text("Sebaran Blok / Gang:", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            demo.blockBreakdown.forEach { (block, count) ->
              StatusBadge(
                text = "$block: $count KK",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        if (demo.occupancyBreakdown.isNotEmpty()) {
          Text("Status Hunian:", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            demo.occupancyBreakdown.forEach { (status, count) ->
              StatusBadge(
                text = "$status: $count",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
        Text("Komposisi Peran:", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          demo.roleBreakdown.filter { it.second > 0 || it.first == OrgRole.WARGA || it.first == OrgRole.KARANG_TARUNA }.forEach { (role, count) ->
            StatusBadge(
              text = "${role.label}: $count",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }
    }
  }

  item {
    val context = LocalContext.current
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ekspor & Bagikan Laporan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text = "Bagikan ringkasan warga terverifikasi atau rekap kegiatan RT 10 ke WhatsApp pengurus, email, atau catatan dokumen.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilledTonalButton(
            onClick = { AdminExportHelper.shareResidentsRecap(context, snapshot) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("export_residents_button"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Rekap Warga", style = MaterialTheme.typography.labelMedium)
          }
          OutlinedButton(
            onClick = { AdminExportHelper.shareActivityRecap(context, snapshot) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("export_activities_button"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Rekap Kegiatan", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }

  if (snapshot.events.isEmpty() && snapshot.meetings.isEmpty()) {
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Portal RT 10 Masih Kosong?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            text = "Muat contoh jadwal kerja bakti, notulen rapat, broadcast, ronda, tugas pemuda, polling, dan inventaris awal.",
            style = MaterialTheme.typography.bodySmall,
          )
          Button(
            onClick = { onSeedStarterData(adminName) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("seed_starter_data_button"),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Muat Contoh Jadwal Awal RT 10")
          }
        }
      }
    }
  }
}

fun LazyListScope.adminLeadershipAndResidentsSection(
  snapshot: PortalSnapshot,
  searchQuery: String,
  onSearchChange: (String) -> Unit,
  statusFilter: VerificationStatus?,
  onStatusFilterChange: (VerificationStatus?) -> Unit,
  roleFilter: OrgRole?,
  onRoleFilterChange: (OrgRole?) -> Unit,
  onReviewResident: (Resident) -> Unit,
  onAssignRoleClick: (Resident) -> Unit,
  onRevokeAdminClick: (AdminUser) -> Unit,
) {
  item {
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Struktur Pengurus & Akses Admin (${snapshot.admins.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (snapshot.admins.isEmpty()) {
          Text(
            text = "Belum ada pengurus tambahan selain Admin Utama pendiri.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          snapshot.admins.forEach { admin ->
            val isBootstrap = admin.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
            val isSelf = admin.uid == snapshot.currentUserId
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.medium,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(admin.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text("${admin.roleTitle} • ${admin.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isBootstrap) {
                  StatusBadge("Pendiri", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                } else if (isSelf) {
                  StatusBadge("Akun Anda", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                } else {
                  OutlinedButton(
                    onClick = { onRevokeAdminClick(admin) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.height(48.dp).testTag("revoke_admin_${admin.uid}"),
                  ) {
                    Icon(Icons.Rounded.PersonRemove, contentDescription = "Cabut akses admin", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cabut", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  item {
    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchChange,
      label = { Text("Cari nama warga, blok/gang, alamat, atau NIK") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("admin_resident_search_input"),
    )
  }

  item {
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = statusFilter == null && roleFilter == null,
        onClick = {
          onStatusFilterChange(null)
          onRoleFilterChange(null)
        },
        label = { Text("Semua (${snapshot.allResidents.size})") },
      )
      VerificationStatus.entries.forEach { st ->
        val count = snapshot.allResidents.count { it.statusEnum == st }
        FilterChip(
          selected = statusFilter == st,
          onClick = { onStatusFilterChange(if (statusFilter == st) null else st) },
          label = { Text("${st.label} ($count)") },
        )
      }
      OrgRole.entries.forEach { role ->
        val count = snapshot.allResidents.count { it.roleEnum == role }
        FilterChip(
          selected = roleFilter == role,
          onClick = { onRoleFilterChange(if (roleFilter == role) null else role) },
          label = { Text("${role.label} ($count)") },
        )
      }
    }
  }

  val filteredResidents = snapshot.allResidents.filter { r ->
    val matchStatus = statusFilter == null || r.statusEnum == statusFilter
    val matchRole = roleFilter == null || r.roleEnum == roleFilter
    val q = searchQuery.trim().lowercase()
    val matchSearch = q.isEmpty() ||
      r.fullName.lowercase().contains(q) ||
      r.houseBlock.lowercase().contains(q) ||
      r.streetAddress.lowercase().contains(q) ||
      r.houseNumber.lowercase().contains(q) ||
      r.nik.contains(q)
    matchStatus && matchRole && matchSearch
  }

  if (filteredResidents.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.People,
        title = "Belum Ada Warga Sesuai Filter",
        description = "Ubah kata kunci pencarian atau pilih filter status/peran lainnya.",
      )
    }
  } else {
    val adminUids = snapshot.admins.map { it.uid }.toSet()
    items(filteredResidents, key = { it.userId }) { resident ->
      val (bg, fg) = when (resident.statusEnum) {
        VerificationStatus.VERIFIED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        VerificationStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        VerificationStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
      }
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(resident.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("${resident.fullAddressLabel} • ${resident.roleEnum.label}", style = MaterialTheme.typography.bodySmall)
            }
            StatusBadge(text = resident.statusEnum.label, containerColor = bg, contentColor = fg)
          }
          if (resident.userId in adminUids) {
            StatusBadge("Memiliki Akses Admin", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
          }
          Text("Email: ${resident.email} • HP: ${resident.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            text = "NIK: ${resident.nik} • KK: ${resident.kkNumber} • ${resident.occupancyStatus} (${resident.familyCount} jiwa)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (!resident.ktpPhotoBase64.isNullOrBlank()) {
            KtpImagePreview(base64 = resident.ktpPhotoBase64, contentDescription = "Foto KTP ${resident.fullName}")
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onReviewResident(resident) },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Tinjau KTP")
            }
            OutlinedButton(
              onClick = { onAssignRoleClick(resident) },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(Icons.Rounded.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Atur Jabatan")
            }
          }
        }
      }
    }
  }
}

fun LazyListScope.adminSettingsAndLogsSection(
  snapshot: PortalSnapshot,
  adminName: String,
  onSaveGlobalSettings: (String, String, String, String, String, String, String, String, String, Boolean, String) -> Unit,
) {
  item {
    val cur = snapshot.communitySettings
    var rtIdentity by remember(cur?.rtIdentityTitle) { mutableStateOf(cur?.rtIdentityTitle ?: "RT 10 • Guyub Rukun") }
    var secretariat by remember(cur?.secretariatAddress) { mutableStateOf(cur?.secretariatAddress ?: "Balai Warga RT 10") }
    var pinned by remember(cur?.pinnedAnnouncement) { mutableStateOf(cur?.pinnedAnnouncement.orEmpty()) }
    var requireVerifiedReport by remember(cur?.requireVerifiedForReport) { mutableStateOf(cur?.requireVerifiedForReport ?: false) }

    var ketuaName by remember(cur?.ketuaRtName) { mutableStateOf(cur?.ketuaRtName ?: "Pengurus Inti RT 10") }
    var ketuaPhone by remember(cur?.ketuaRtPhone) { mutableStateOf(cur?.ketuaRtPhone ?: "0812-1010-0010") }
    var ketuaNote by remember(cur?.ketuaRtNote) { mutableStateOf(cur?.ketuaRtNote ?: "Koordinasi warga, aduan lingkungan & surat pengantar") }
    var ktName by remember(cur?.karangTarunaName) { mutableStateOf(cur?.karangTarunaName ?: "Koordinator Pemuda") }
    var ktPhone by remember(cur?.karangTarunaPhone) { mutableStateOf(cur?.karangTarunaPhone ?: "0813-1010-2026") }
    var ktNote by remember(cur?.karangTarunaNote) { mutableStateOf(cur?.karangTarunaNote ?: "Kerja bakti, ronda malam & kegiatan kepemudaan") }
    var formError by remember { mutableStateOf<String?>(null) }

    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pengaturan Identitas, Pinned Info & Kontak RT 10", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = rtIdentity, onValueChange = { rtIdentity = it }, label = { Text("Identitas / Nama Lingkungan RT") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = secretariat, onValueChange = { secretariat = it }, label = { Text("Alamat Sekretariat / Balai Warga") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = pinned,
          onValueChange = { pinned = it },
          label = { Text("Pengumuman Tersemat di Beranda (Pinned)") },
          placeholder = { Text("Kosongkan jika tidak ada banner penting") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("pinned_announcement_input"),
        )

        Text("Kontak Resmi Ketua RT 10", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(value = ketuaName, onValueChange = { ketuaName = it }, label = { Text("Nama Ketua RT 10") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = ketuaPhone, onValueChange = { ketuaPhone = it }, label = { Text("HP / WhatsApp Ketua RT 10") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = ketuaNote, onValueChange = { ketuaNote = it }, label = { Text("Keterangan Layanan RT") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Text("Kontak Resmi Karang Taruna (Pemuda)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(value = ktName, onValueChange = { ktName = it }, label = { Text("Nama Koordinator Pemuda") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = ktPhone, onValueChange = { ktPhone = it }, label = { Text("HP / WhatsApp Karang Taruna") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = ktNote, onValueChange = { ktNote = it }, label = { Text("Keterangan Layanan Pemuda") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Wajib KTP Terverifikasi untuk Kirim Aduan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(
              text = "Jika aktif, hanya warga berstatus KTP Terverifikasi yang bisa membuat aduan/usulan baru.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = requireVerifiedReport, onCheckedChange = { requireVerifiedReport = it })
        }

        if (formError != null) {
          Text(formError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Button(
          onClick = {
            if (ketuaName.trim().length < 2 || ketuaPhone.trim().length < 4 || ktName.trim().length < 2 || ktPhone.trim().length < 4) {
              formError = "Nama dan nomor HP Ketua RT 10 serta Karang Taruna wajib valid."
            } else {
              formError = null
              onSaveGlobalSettings(
                ketuaName,
                ketuaPhone,
                ketuaNote,
                ktName,
                ktPhone,
                ktNote,
                rtIdentity,
                secretariat,
                pinned,
                requireVerifiedReport,
                adminName,
              )
            }
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_global_settings_button"),
        ) {
          Text("Simpan Pengaturan RT 10")
        }
      }
    }
  }

  item {
    SectionHeader(
      title = "Log Aktivitas Pengurus (Audit Trail)",
      subtitle = "Catatan aksi verifikasi, jabatan, konten & pengaturan RT 10",
    )
  }

  if (snapshot.activityLogs.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.History,
        title = "Belum Ada Catatan Audit",
        description = "Setiap aksi admin seperti menyetujui KTP, mengubah jabatan, atau mengedit agenda akan terekam di sini.",
      )
    }
  } else {
    items(snapshot.activityLogs.take(30), key = { it.id }) { log ->
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(log.actionType, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            Text(DateFormatters.formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Text(log.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
          Text("Oleh ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

@Composable
fun AdminKpiTile(
  label: String,
  value: String,
  caption: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = containerColor),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(text = label, style = MaterialTheme.typography.labelMedium, color = contentColor.copy(alpha = 0.85f))
      Text(text = value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = contentColor)
      Text(text = caption, style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.85f))
    }
  }
}
