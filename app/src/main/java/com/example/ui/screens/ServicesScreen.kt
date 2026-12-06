package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CitizenReport
import com.example.data.model.LetterRequest
import com.example.data.model.LetterStatus
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingScope
import com.example.data.model.MeetingType
import com.example.data.model.PatrolSchedule
import com.example.data.model.ReportStatus
import com.example.data.model.Resident
import com.example.data.model.TaskDivision
import com.example.data.model.VerificationStatus
import com.example.data.model.YouthInventoryItem
import com.example.data.model.YouthTaskStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.PortalSnapshot
import com.example.util.DateFormatters

@Composable
fun ServicesScreen(
  snapshot: PortalSnapshot,
  selectedSubTab: Int,
  onSelectSubTab: (Int) -> Unit,
  onOpenVerification: () -> Unit,
  onSubmitLetter: (Resident, String, String) -> Unit,
  onSubmitReport: (String, String, String, String, String, String) -> Unit,
  onCheckInPatrol: (PatrolSchedule, String, String) -> Unit,
  onCreateYouthTask: (String, String, TaskDivision, String) -> Unit,
  onUpdateYouthTaskProgress: (String, YouthTaskStatus, String) -> Unit,
  onDeleteYouthTask: (String) -> Unit,
  onAddYouthGalleryItem: (String, String, String, String, String, String) -> Unit,
  onDeleteYouthGalleryItem: (String) -> Unit,
  onCreateYouthInventoryItem: (String, Int, String) -> Unit,
  onToggleBorrowInventory: (YouthInventoryItem, String, String) -> Unit,
  onCreateYouthPoll: (String, String, String, String, String) -> Unit,
  onCastPollVote: (String, String, String) -> Unit,
  onTogglePollActive: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showLetterDialog by remember { mutableStateOf(false) }
  var showReportDialog by remember { mutableStateOf(false) }
  var showCreateTaskDialog by remember { mutableStateOf(false) }
  var showCreatePollDialog by remember { mutableStateOf(false) }
  var showAddGalleryDialog by remember { mutableStateOf(false) }
  var showCreateInventoryDialog by remember { mutableStateOf(false) }
  var checkinPatrolTarget by remember { mutableStateOf<PatrolSchedule?>(null) }
  var borrowInventoryTarget by remember { mutableStateOf<YouthInventoryItem?>(null) }

  var meetingTypeFilter by remember { mutableStateOf<MeetingType?>(null) }
  var meetingScopeFilter by remember { mutableStateOf<MeetingScope?>(null) }
  var taskDivisionFilter by remember { mutableStateOf<TaskDivision?>(null) }

  val isPemuda = snapshot.isPemudaMode
  val myName = snapshot.myProfile?.fullName?.takeIf { it.isNotBlank() }
    ?: if (isPemuda) "Pemuda RT 10" else "Warga RT 10"

  val pemudaTabs = listOf("Tugas & Ronda", "Polling & Galeri", "Inventaris", "Rapat", "Surat & Aduan")
  val wargaTabs = listOf("Isi Rapat", "Surat Pengantar", "Aduan & Ronda")
  val activeTabIndex = if (isPemuda) selectedSubTab.coerceIn(0, 4) else selectedSubTab.coerceIn(0, 2)

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (isPemuda) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.medium,
          ) {
            Text(
              text = "Ruang Pemuda Karang Taruna RT 10: kelola tugas kepanitiaan, presensi ronda, polling, dokumentasi, inventaris alat, plus rapat & surat umum.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
          }
        }
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            pemudaTabs.forEachIndexed { idx, label ->
              FilterChip(
                selected = activeTabIndex == idx,
                onClick = { onSelectSubTab(idx) },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier.testTag("services_subtab_$idx"),
              )
            }
          }
        }

        when (activeTabIndex) {
          0 -> pemudaTasksAndRondaSection(
            snapshot = snapshot,
            selectedDivision = taskDivisionFilter,
            onSelectDivision = { taskDivisionFilter = it },
            onOpenVerification = onOpenVerification,
            onOpenCreateTask = { showCreateTaskDialog = true },
            onUpdateTaskProgress = onUpdateYouthTaskProgress,
            onDeleteTask = onDeleteYouthTask,
            onOpenCheckinPatrol = { checkinPatrolTarget = it },
          )

          1 -> pemudaPollsAndGallerySection(
            snapshot = snapshot,
            onOpenVerification = onOpenVerification,
            onOpenCreatePoll = { showCreatePollDialog = true },
            onCastPollVote = onCastPollVote,
            onTogglePollActive = onTogglePollActive,
            onOpenAddGallery = { showAddGalleryDialog = true },
            onDeleteGalleryItem = onDeleteYouthGalleryItem,
          )

          2 -> pemudaInventorySection(
            snapshot = snapshot,
            onOpenVerification = onOpenVerification,
            onOpenAddInventory = { showCreateInventoryDialog = true },
            onOpenBorrowInventory = { borrowInventoryTarget = it },
            onReturnInventory = { item -> onToggleBorrowInventory(item, myName, "") },
          )

          3 -> meetingsSection(
            snapshot = snapshot,
            isPemuda = true,
            meetingTypeFilter = meetingTypeFilter,
            onSelectTypeFilter = { meetingTypeFilter = it },
            meetingScopeFilter = meetingScopeFilter,
            onSelectScopeFilter = { meetingScopeFilter = it },
          )

          else -> {
            letterRequestSection(
              snapshot = snapshot,
              onOpenVerification = onOpenVerification,
              onOpenLetterDialog = { showLetterDialog = true },
            )
            item { Spacer(Modifier.height(6.dp)) }
            citizenReportSection(
              snapshot = snapshot,
              isPemuda = true,
              onOpenVerification = onOpenVerification,
              onOpenReportDialog = { showReportDialog = true },
            )
          }
        }
      } else {
        item {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            wargaTabs.forEachIndexed { idx, label ->
              SegmentedButton(
                selected = activeTabIndex == idx,
                onClick = { onSelectSubTab(idx) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = wargaTabs.size),
                modifier = Modifier.testTag("services_subtab_$idx"),
              ) {
                Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
              }
            }
          }
        }

        when (activeTabIndex) {
          0 -> meetingsSection(
            snapshot = snapshot,
            isPemuda = false,
            meetingTypeFilter = meetingTypeFilter,
            onSelectTypeFilter = { meetingTypeFilter = it },
            meetingScopeFilter = meetingScopeFilter,
            onSelectScopeFilter = { meetingScopeFilter = it },
          )

          1 -> letterRequestSection(
            snapshot = snapshot,
            onOpenVerification = onOpenVerification,
            onOpenLetterDialog = { showLetterDialog = true },
          )

          else -> {
            citizenReportSection(
              snapshot = snapshot,
              isPemuda = false,
              onOpenVerification = onOpenVerification,
              onOpenReportDialog = { showReportDialog = true },
            )
            item {
              Spacer(Modifier.height(6.dp))
              SectionHeader(
                title = "Jadwal Ronda Siskamling RT 10",
                subtitle = "Pembagian regu jaga malam & check-in kehadiran di pos ronda",
              )
            }
            if (snapshot.patrols.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Rounded.Security,
                  title = "Jadwal Ronda Belum Diisi",
                  description = "Jadwal regu jaga malam akan muncul setelah diatur oleh pengurus RT 10.",
                )
              }
            } else {
              items(snapshot.patrols, key = { it.id }) { patrol ->
                val checkinCount = snapshot.patrolCheckins.count { it.patrolId == patrol.id }
                PatrolInteractiveCard(
                  patrol = patrol,
                  checkinCount = checkinCount,
                  onCheckIn = { checkinPatrolTarget = patrol },
                )
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }

  if (showLetterDialog && snapshot.myProfile != null) {
    LetterRequestDialog(
      onDismiss = { showLetterDialog = false },
      onSubmit = { type, purpose ->
        onSubmitLetter(snapshot.myProfile, type, purpose)
        showLetterDialog = false
      },
    )
  }

  if (showReportDialog) {
    val block = snapshot.myProfile?.houseBlock?.takeIf { it.isNotBlank() } ?: "RT 10"
    CitizenReportDialog(
      defaultCategory = if (isPemuda) "Usulan Karang Taruna" else "Fasilitas",
      onDismiss = { showReportDialog = false },
      onSubmit = { category, title, description, location ->
        onSubmitReport(myName, block, category, title, description, location)
        showReportDialog = false
      },
    )
  }

  checkinPatrolTarget?.let { patrol ->
    PatrolCheckinDialog(
      patrol = patrol,
      onDismiss = { checkinPatrolTarget = null },
      onSubmit = { note ->
        onCheckInPatrol(patrol, myName, note)
        checkinPatrolTarget = null
      },
    )
  }

  if (showCreateTaskDialog) {
    CreateYouthTaskDialog(
      onDismiss = { showCreateTaskDialog = false },
      onSubmit = { title, eventTitle, division, desc ->
        onCreateYouthTask(title, eventTitle, division, desc)
        showCreateTaskDialog = false
      },
    )
  }

  if (showCreatePollDialog) {
    CreateYouthPollDialog(
      onDismiss = { showCreatePollDialog = false },
      onSubmit = { question, optA, optB, optC ->
        onCreateYouthPoll(question, optA, optB, optC, myName)
        showCreatePollDialog = false
      },
    )
  }

  if (showAddGalleryDialog) {
    AddYouthGalleryDialog(
      onDismiss = { showAddGalleryDialog = false },
      onSubmit = { title, caption, category, dateLabel, photoBase64 ->
        onAddYouthGalleryItem(title, caption, category, dateLabel, photoBase64, myName)
        showAddGalleryDialog = false
      },
    )
  }

  if (showCreateInventoryDialog) {
    CreateYouthInventoryDialog(
      onDismiss = { showCreateInventoryDialog = false },
      onSubmit = { name, qty, cond ->
        onCreateYouthInventoryItem(name, qty, cond)
        showCreateInventoryDialog = false
      },
    )
  }

  borrowInventoryTarget?.let { inv ->
    BorrowInventoryDialog(
      item = inv,
      onDismiss = { borrowInventoryTarget = null },
      onSubmit = { note ->
        onToggleBorrowInventory(inv, myName, note)
        borrowInventoryTarget = null
      },
    )
  }
}

private fun LazyListScope.meetingsSection(
  snapshot: PortalSnapshot,
  isPemuda: Boolean,
  meetingTypeFilter: MeetingType?,
  onSelectTypeFilter: (MeetingType?) -> Unit,
  meetingScopeFilter: MeetingScope?,
  onSelectScopeFilter: (MeetingScope?) -> Unit,
) {
  item {
    SectionHeader(
      title = if (isPemuda) "Notulen Rapat Pemuda & RT 10" else "Notulen Rapat Mingguan & Bulanan",
      subtitle = "Pisahkan catatan internal Karang Taruna dengan rapat umum warga RT 10",
    )
  }
  item {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = meetingScopeFilter == null,
        onClick = { onSelectScopeFilter(null) },
        label = { Text("Semua Lingkup") },
      )
      MeetingScope.entries.forEach { sc ->
        FilterChip(
          selected = meetingScopeFilter == sc,
          onClick = { onSelectScopeFilter(if (meetingScopeFilter == sc) null else sc) },
          label = { Text(sc.label) },
        )
      }
      MeetingType.entries.forEach { type ->
        FilterChip(
          selected = meetingTypeFilter == type,
          onClick = { onSelectTypeFilter(if (meetingTypeFilter == type) null else type) },
          label = { Text(type.label) },
        )
      }
    }
  }
  val filteredMeetings = snapshot.meetings.filter { m ->
    val typeMatch = meetingTypeFilter == null || m.typeEnum == meetingTypeFilter
    val scopeMatch = meetingScopeFilter == null || m.scopeEnum == meetingScopeFilter
    typeMatch && scopeMatch
  }
  if (filteredMeetings.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.Groups,
        title = "Belum Ada Catatan Rapat",
        description = "Notulen rapat mingguan atau bulanan yang diterbitkan pengurus akan tampil lengkap di sini.",
      )
    }
  } else {
    items(filteredMeetings, key = { it.id }) { meeting ->
      MeetingMinuteCard(meeting = meeting)
    }
  }
}

private fun LazyListScope.letterRequestSection(
  snapshot: PortalSnapshot,
  onOpenVerification: () -> Unit,
  onOpenLetterDialog: () -> Unit,
) {
  item {
    val isVerified = snapshot.myProfile?.statusEnum == VerificationStatus.VERIFIED
    SectionHeader(
      title = "Pengajuan Surat Pengantar (Umum)",
      subtitle = "Layanan umum RT 10 — pantau persetujuan dan nomor surat secara real-time",
      actionLabel = if (isVerified) "+ Ajukan" else null,
      onAction = if (isVerified) onOpenLetterDialog else null,
    )
  }
  val profile = snapshot.myProfile
  if (profile == null || profile.statusEnum != VerificationStatus.VERIFIED) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.Description,
        title = "Verifikasi KTP Diperlukan",
        description = "Agar surat pengantar resmi dapat diproses pengurus RT 10, identitas KTP Anda harus berstatus Terverifikasi terlebih dahulu.",
        actionLabel = "Buka Profil & Verifikasi KTP",
        onAction = onOpenVerification,
      )
    }
  } else {
    item {
      Button(
        onClick = onOpenLetterDialog,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_letter_form_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Ajukan Surat Pengantar Baru")
      }
    }
    if (snapshot.myLetters.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Rounded.Description,
          title = "Belum Ada Pengajuan Surat",
          description = "Ajukan surat domisili, pengantar SKCK, keterangan usaha, atau keperluan lainnya di atas.",
        )
      }
    } else {
      items(snapshot.myLetters, key = { it.id }) { letter ->
        ResidentLetterCard(letter = letter)
      }
    }
  }
}

private fun LazyListScope.citizenReportSection(
  snapshot: PortalSnapshot,
  isPemuda: Boolean,
  onOpenVerification: () -> Unit,
  onOpenReportDialog: () -> Unit,
) {
  val requireVerified = snapshot.communitySettings?.requireVerifiedForReport == true
  val isVerified = snapshot.myProfile?.statusEnum == VerificationStatus.VERIFIED
  val blockedByKtpGate = requireVerified && !isVerified

  item {
    SectionHeader(
      title = if (isPemuda) "Usulan Program Pemuda & Aduan Lingkungan" else "Laporan Aduan & Aspirasi Warga",
      subtitle = "Sampaikan usulan kegiatan Karang Taruna atau laporkan kondisi lingkungan",
      actionLabel = if (!blockedByKtpGate) (if (isPemuda) "+ Usul/Lapor" else "+ Lapor") else null,
      onAction = if (!blockedByKtpGate) onOpenReportDialog else null,
    )
  }
  if (blockedByKtpGate) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.ReportProblem,
        title = "Verifikasi KTP Diperlukan",
        description = "Sesuai pengaturan pengurus RT 10, hanya warga dengan status KTP Terverifikasi yang dapat mengirim laporan atau usulan baru.",
        actionLabel = "Buka Profil & Verifikasi KTP",
        onAction = onOpenVerification,
      )
    }
  } else {
    item {
      Button(
        onClick = onOpenReportDialog,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_report_form_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Rounded.ReportProblem, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(if (isPemuda) "Kirim Usulan Pemuda / Laporan Lapangan" else "Buat Laporan / Usulan Lingkungan")
      }
    }
  }
  if (snapshot.reports.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.ReportProblem,
        title = "Belum Ada Usulan atau Laporan",
        description = "Kirim usulan program kepemudaan, kerja bakti, atau kendala fasilitas RT 10.",
      )
    }
  } else {
    items(snapshot.reports, key = { it.id }) { report ->
      CitizenReportCard(report = report)
    }
  }
}

@Composable
private fun MeetingMinuteCard(meeting: MeetingMinute) {
  var expanded by remember { mutableStateOf(true) }
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.clickable { expanded = !expanded },
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          StatusBadge(
            text = meeting.typeEnum.label,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          StatusBadge(
            text = meeting.scopeEnum.label,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = DateFormatters.formatShortDate(meeting.meetingDateMillis),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Tutup detail rapat" else "Buka detail rapat",
          )
        }
      }
      Text(text = meeting.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(
        text = "Lokasi: ${meeting.location} • ${meeting.attendeesCount} peserta • Notulis: ${meeting.notulisName}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      AnimatedVisibility(visible = expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = MaterialTheme.shapes.small,
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Agenda Pembahasan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
              Text(meeting.agendaSummary, style = MaterialTheme.typography.bodySmall)
            }
          }
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = MaterialTheme.shapes.small,
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Hasil Keputusan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
              Text(meeting.decisions, style = MaterialTheme.typography.bodySmall)
            }
          }
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
            shape = MaterialTheme.shapes.small,
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Tindak Lanjut", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
              Text(meeting.actionItems, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ResidentLetterCard(letter: LetterRequest) {
  val (bg, fg) = when (letter.statusEnum) {
    LetterStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    LetterStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    LetterStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
  }
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(letter.letterType, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        StatusBadge(text = letter.statusEnum.label, containerColor = bg, contentColor = fg)
      }
      Text("Keperluan: ${letter.purpose}", style = MaterialTheme.typography.bodySmall)
      if (!letter.letterNumber.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          shape = MaterialTheme.shapes.small,
        ) {
          Text(
            text = "Nomor Surat Resmi: ${letter.letterNumber}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
      if (!letter.adminNote.isNullOrBlank()) {
        Text(
          text = "Catatan Pengurus: ${letter.adminNote}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = "Diajukan ${DateFormatters.formatTimestamp(letter.createdAt)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun CitizenReportCard(report: CitizenReport) {
  val (bg, fg) = when (report.statusEnum) {
    ReportStatus.SELESAI -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    ReportStatus.DIPROSES -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    ReportStatus.BARU -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusBadge(
          text = report.category,
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        StatusBadge(text = report.statusEnum.label, containerColor = bg, contentColor = fg)
      }
      Text(report.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text(report.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        text = "Lokasi: ${report.location} • Pelapor: ${report.authorName} (${report.houseBlock})",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (!report.adminResponse.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
          shape = MaterialTheme.shapes.small,
        ) {
          Text(
            text = "Tanggapan Pengurus: ${report.adminResponse}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LetterRequestDialog(
  onDismiss: () -> Unit,
  onSubmit: (String, String) -> Unit,
) {
  val types = listOf("Domisili", "Pengantar SKCK", "Keterangan Usaha", "Pengantar Nikah", "Keterangan Tidak Mampu", "Lainnya")
  var selectedType by remember { mutableStateOf(types.first()) }
  var purpose by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Ajukan Surat Pengantar RT 10") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pilih Jenis Surat", style = MaterialTheme.typography.labelLarge)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          types.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              pair.forEach { t ->
                FilterChip(
                  selected = selectedType == t,
                  onClick = { selectedType = t },
                  label = { Text(t, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }
          }
        }
        OutlinedTextField(
          value = purpose,
          onValueChange = { purpose = it },
          label = { Text("Keperluan / Keterangan") },
          placeholder = { Text("Contoh: Untuk pengurusan perpanjangan KTP/SKCK") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("letter_purpose_input"),
        )
        if (error != null) {
          Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (purpose.trim().length < 5) {
            error = "Keperluan surat minimal 5 karakter."
          } else {
            onSubmit(selectedType, purpose)
          }
        },
        modifier = Modifier.testTag("submit_letter_button"),
      ) {
        Text("Kirim Pengajuan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@Composable
private fun CitizenReportDialog(
  defaultCategory: String = "Fasilitas",
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, String) -> Unit,
) {
  val categories = listOf("Fasilitas", "Kebersihan", "Keamanan", "Usulan Karang Taruna")
  var selectedCategory by remember(defaultCategory) { mutableStateOf(defaultCategory) }
  var title by remember { mutableStateOf("") }
  var location by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Laporan / Usulan Warga") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          categories.take(2).forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          categories.drop(2).forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Laporan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Lokasi (cth: Gang 2 Blok B)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Detail Kondisi / Usulan") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        if (error != null) {
          Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            title.trim().length < 3 -> error = "Judul laporan minimal 3 karakter."
            location.trim().length < 2 -> error = "Lokasi wajib diisi."
            description.trim().length < 5 -> error = "Detail laporan minimal 5 karakter."
            else -> onSubmit(selectedCategory, title, description, location)
          }
        },
        modifier = Modifier.testTag("submit_report_button"),
      ) {
        Text("Kirim Laporan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}
