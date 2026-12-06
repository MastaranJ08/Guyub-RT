package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminUser
import com.example.data.model.AdminViewMode
import com.example.data.model.BroadcastCategory
import com.example.data.model.BroadcastMessage
import com.example.data.model.BroadcastPriority
import com.example.data.model.CitizenReport
import com.example.data.model.CommunityEvent
import com.example.data.model.EventCategory
import com.example.data.model.LetterRequest
import com.example.data.model.LetterStatus
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingScope
import com.example.data.model.MeetingType
import com.example.data.model.OrgRole
import com.example.data.model.PatrolSchedule
import com.example.data.model.ReportStatus
import com.example.data.model.Resident
import com.example.data.model.VerificationStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.PortalSnapshot
import com.example.util.DateFormatters

@Composable
fun AdminDashboardScreen(
  snapshot: PortalSnapshot,
  onSelectViewMode: (AdminViewMode) -> Unit,
  onPreviewHome: () -> Unit,
  onReviewResident: (String, Boolean, String?, String, OrgRole?) -> Unit,
  onAssignLeadershipRole: (Resident, OrgRole, Boolean) -> Unit,
  onRevokeAdminAccess: (String, String, String, OrgRole) -> Unit,
  onReviewLetter: (String, Boolean, String, String, String) -> Unit,
  onCreateEvent: (String, String, EventCategory, Long, String, String, String) -> Unit,
  onUpdateEvent: (String, String, String, EventCategory, Long, String, String, String) -> Unit,
  onDeleteEvent: (String) -> Unit,
  onCreateMeeting: (String, MeetingType, MeetingScope, Long, String, Int, String, String, String, String) -> Unit,
  onUpdateMeeting: (String, String, MeetingType, MeetingScope, Long, String, Int, String, String, String, String) -> Unit,
  onDeleteMeeting: (String, String) -> Unit,
  onSendBroadcast: (String, String, BroadcastPriority, BroadcastCategory, String) -> Unit,
  onUpdateBroadcast: (String, String, String, BroadcastPriority, BroadcastCategory) -> Unit,
  onDeleteBroadcast: (String, String) -> Unit,
  onUpdateReport: (String, ReportStatus, String) -> Unit,
  onCreatePatrol: (String, String, String, String, String) -> Unit,
  onUpdatePatrol: (String, String, String, String, String, String) -> Unit,
  onDeletePatrol: (String, String) -> Unit,
  onDeleteYouthTask: (String) -> Unit,
  onDeleteYouthGalleryItem: (String) -> Unit,
  onDeleteYouthInventoryItem: (String, String) -> Unit,
  onTogglePollActive: (String, Boolean) -> Unit,
  onDeleteYouthPoll: (String, String) -> Unit,
  onSaveGlobalSettings: (String, String, String, String, String, String, String, String, String, Boolean, String) -> Unit,
  onSeedStarterData: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var adminTab by remember { mutableIntStateOf(0) }
  var residentSearch by remember { mutableStateOf("") }
  var residentStatusFilter by remember { mutableStateOf<VerificationStatus?>(null) }
  var residentRoleFilter by remember { mutableStateOf<OrgRole?>(null) }

  var reviewingResident by remember { mutableStateOf<Resident?>(null) }
  var assigningResident by remember { mutableStateOf<Resident?>(null) }
  var revokingAdmin by remember { mutableStateOf<AdminUser?>(null) }
  var reviewingLetter by remember { mutableStateOf<LetterRequest?>(null) }
  var reviewingReport by remember { mutableStateOf<CitizenReport?>(null) }

  var showEventEditor by remember { mutableStateOf(false) }
  var editingEvent by remember { mutableStateOf<CommunityEvent?>(null) }
  var showMeetingEditor by remember { mutableStateOf(false) }
  var editingMeeting by remember { mutableStateOf<MeetingMinute?>(null) }
  var showBroadcastEditor by remember { mutableStateOf(false) }
  var editingBroadcast by remember { mutableStateOf<BroadcastMessage?>(null) }
  var showPatrolEditor by remember { mutableStateOf(false) }
  var editingPatrol by remember { mutableStateOf<PatrolSchedule?>(null) }

  val adminName = snapshot.myProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Admin Utama RT 10"
  val tabTitles = listOf("Ringkasan & Ekspor", "Pengurus & Warga", "Surat & Aduan", "Moderasi Konten", "Pengaturan & Log")

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        SectionHeader(
          title = "Panel Admin Utama RT 10",
          subtitle = "Kendali penuh pengurus, sudut pandang Ketua Pemuda / Ketua RT, moderasi & audit log",
        )
      }

      item {
        AdminViewpointSwitcherCard(
          currentMode = snapshot.adminViewMode,
          onSelectMode = onSelectViewMode,
          onPreviewHome = onPreviewHome,
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          tabTitles.forEachIndexed { idx, label ->
            FilterChip(
              selected = adminTab == idx,
              onClick = { adminTab = idx },
              label = { Text(label) },
              modifier = Modifier.testTag("admin_subtab_$idx"),
            )
          }
        }
      }

      when (adminTab) {
        0 -> adminOverviewSection(
          snapshot = snapshot,
          adminName = adminName,
          onSeedStarterData = onSeedStarterData,
        )

        1 -> adminLeadershipAndResidentsSection(
          snapshot = snapshot,
          searchQuery = residentSearch,
          onSearchChange = { residentSearch = it },
          statusFilter = residentStatusFilter,
          onStatusFilterChange = { residentStatusFilter = it },
          roleFilter = residentRoleFilter,
          onRoleFilterChange = { residentRoleFilter = it },
          onReviewResident = { reviewingResident = it },
          onAssignRoleClick = { assigningResident = it },
          onRevokeAdminClick = { revokingAdmin = it },
        )

        2 -> adminLettersAndReportsSection(
          snapshot = snapshot,
          onReviewLetter = { reviewingLetter = it },
          onReviewReport = { reviewingReport = it },
        )

        3 -> adminContentModerationSection(
          snapshot = snapshot,
          onAddEvent = { editingEvent = null; showEventEditor = true },
          onEditEvent = { editingEvent = it; showEventEditor = true },
          onDeleteEvent = onDeleteEvent,
          onAddMeeting = { editingMeeting = null; showMeetingEditor = true },
          onEditMeeting = { editingMeeting = it; showMeetingEditor = true },
          onDeleteMeeting = onDeleteMeeting,
          onAddPatrol = { editingPatrol = null; showPatrolEditor = true },
          onEditPatrol = { editingPatrol = it; showPatrolEditor = true },
          onDeletePatrol = onDeletePatrol,
          onAddBroadcast = { editingBroadcast = null; showBroadcastEditor = true },
          onEditBroadcast = { editingBroadcast = it; showBroadcastEditor = true },
          onDeleteBroadcast = onDeleteBroadcast,
          onDeleteYouthTask = onDeleteYouthTask,
          onDeleteYouthGalleryItem = onDeleteYouthGalleryItem,
          onDeleteYouthInventoryItem = onDeleteYouthInventoryItem,
          onTogglePollActive = onTogglePollActive,
          onDeleteYouthPoll = onDeleteYouthPoll,
        )

        else -> adminSettingsAndLogsSection(
          snapshot = snapshot,
          adminName = adminName,
          onSaveGlobalSettings = onSaveGlobalSettings,
        )
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }

  reviewingResident?.let { res ->
    ReviewResidentDialog(
      resident = res,
      onDismiss = { reviewingResident = null },
      onConfirm = { approve, reason, role ->
        onReviewResident(res.userId, approve, reason, adminName, role)
        reviewingResident = null
      },
    )
  }

  assigningResident?.let { res ->
    val isAlreadyAdmin = snapshot.admins.any { it.uid == res.userId }
    AssignLeadershipDialog(
      resident = res,
      alreadyAdmin = isAlreadyAdmin,
      onDismiss = { assigningResident = null },
      onConfirm = { role, grantAdmin ->
        onAssignLeadershipRole(res, role, grantAdmin)
        assigningResident = null
      },
    )
  }

  revokingAdmin?.let { target ->
    AlertDialog(
      onDismissRequest = { revokingAdmin = null },
      title = { Text("Cabut Akses Admin") },
      text = {
        Text("Cabut akses pengurus/admin untuk ${target.displayName} (${target.roleTitle}) dan kembalikan peran warga biasa?")
      },
      confirmButton = {
        Button(
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          onClick = {
            onRevokeAdminAccess(target.uid, target.email, target.displayName, OrgRole.WARGA)
            revokingAdmin = null
          },
        ) { Text("Cabut Akses") }
      },
      dismissButton = { TextButton(onClick = { revokingAdmin = null }) { Text("Batal") } },
    )
  }

  reviewingLetter?.let { ltr ->
    ReviewLetterDialog(
      letter = ltr,
      onDismiss = { reviewingLetter = null },
      onConfirm = { approve, number, note ->
        onReviewLetter(ltr.id, approve, number, note, adminName)
        reviewingLetter = null
      },
    )
  }

  reviewingReport?.let { rep ->
    ReviewReportDialog(
      report = rep,
      onDismiss = { reviewingReport = null },
      onConfirm = { status, response ->
        onUpdateReport(rep.id, status, response)
        reviewingReport = null
      },
    )
  }

  if (showEventEditor) {
    val cur = editingEvent
    EventEditorDialog(
      defaultPic = adminName,
      existing = cur,
      onDismiss = { showEventEditor = false; editingEvent = null },
      onSubmit = { title, desc, cat, dateMs, time, loc, pic ->
        if (cur == null) {
          onCreateEvent(title, desc, cat, dateMs, time, loc, pic)
        } else {
          onUpdateEvent(cur.id, title, desc, cat, dateMs, time, loc, pic)
        }
        showEventEditor = false
        editingEvent = null
      },
    )
  }

  if (showMeetingEditor) {
    val cur = editingMeeting
    MeetingEditorDialog(
      defaultNotulis = adminName,
      existing = cur,
      onDismiss = { showMeetingEditor = false; editingMeeting = null },
      onSubmit = { title, type, scope, dateMs, loc, count, agenda, decisions, actions, notulis ->
        if (cur == null) {
          onCreateMeeting(title, type, scope, dateMs, loc, count, agenda, decisions, actions, notulis)
        } else {
          onUpdateMeeting(cur.id, title, type, scope, dateMs, loc, count, agenda, decisions, actions, notulis)
        }
        showMeetingEditor = false
        editingMeeting = null
      },
    )
  }

  if (showBroadcastEditor) {
    val cur = editingBroadcast
    BroadcastEditorDialog(
      existing = cur,
      onDismiss = { showBroadcastEditor = false; editingBroadcast = null },
      onSubmit = { title, msg, prio, cat ->
        if (cur == null) {
          onSendBroadcast(title, msg, prio, cat, adminName)
        } else {
          onUpdateBroadcast(cur.id, title, msg, prio, cat)
        }
        showBroadcastEditor = false
        editingBroadcast = null
      },
    )
  }

  if (showPatrolEditor) {
    val cur = editingPatrol
    PatrolEditorDialog(
      existing = cur,
      onDismiss = { showPatrolEditor = false; editingPatrol = null },
      onSubmit = { day, shift, leader, members, post ->
        if (cur == null) {
          onCreatePatrol(day, shift, leader, members, post)
        } else {
          onUpdatePatrol(cur.id, day, shift, leader, members, post)
        }
        showPatrolEditor = false
        editingPatrol = null
      },
    )
  }
}

private fun LazyListScope.adminLettersAndReportsSection(
  snapshot: PortalSnapshot,
  onReviewLetter: (LetterRequest) -> Unit,
  onReviewReport: (CitizenReport) -> Unit,
) {
  item {
    SectionHeader(
      title = "Persetujuan Surat Pengantar (${snapshot.allLetters.size})",
      subtitle = "${snapshot.allLetters.count { it.statusEnum == LetterStatus.PENDING }} pengajuan menunggu persetujuan",
    )
  }
  if (snapshot.allLetters.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.Description,
        title = "Belum Ada Permohonan Surat",
        description = "Pengajuan surat pengantar dari warga terverifikasi akan tampil di sini.",
      )
    }
  } else {
    items(snapshot.allLetters, key = { it.id }) { letter ->
      val (bg, fg) = when (letter.statusEnum) {
        LetterStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        LetterStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        LetterStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
      }
      Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
              Text(letter.letterType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text("${letter.residentName} • ${letter.houseBlock}", style = MaterialTheme.typography.bodySmall)
            }
            StatusBadge(text = letter.statusEnum.label, containerColor = bg, contentColor = fg)
          }
          Text("Keperluan: ${letter.purpose}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          if (!letter.letterNumber.isNullOrBlank()) {
            Text("No. Surat: ${letter.letterNumber}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          }
          Button(onClick = { onReviewLetter(letter) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(if (letter.statusEnum == LetterStatus.PENDING) "Proses Persetujuan" else "Perbarui Keputusan")
          }
        }
      }
    }
  }

  item {
    SectionHeader(
      title = "Tindak Lanjut Aduan & Usulan (${snapshot.reports.size})",
      subtitle = "${snapshot.stats.activeReports} aktif • ${snapshot.stats.resolvedReports} selesai",
    )
  }
  if (snapshot.reports.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.ReportProblem,
        title = "Belum Ada Aduan atau Usulan",
        description = "Laporan lingkungan dan usulan program Karang Taruna akan masuk di sini.",
      )
    }
  } else {
    items(snapshot.reports, key = { it.id }) { report ->
      Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(report.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("${report.category} • ${report.authorName} • ${report.statusEnum.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          FilledTonalButton(onClick = { onReviewReport(report) }, modifier = Modifier.height(48.dp)) {
            Text("Tanggapi")
          }
        }
      }
    }
  }
}

private fun LazyListScope.adminContentModerationSection(
  snapshot: PortalSnapshot,
  onAddEvent: () -> Unit,
  onEditEvent: (CommunityEvent) -> Unit,
  onDeleteEvent: (String) -> Unit,
  onAddMeeting: () -> Unit,
  onEditMeeting: (MeetingMinute) -> Unit,
  onDeleteMeeting: (String, String) -> Unit,
  onAddPatrol: () -> Unit,
  onEditPatrol: (PatrolSchedule) -> Unit,
  onDeletePatrol: (String, String) -> Unit,
  onAddBroadcast: () -> Unit,
  onEditBroadcast: (BroadcastMessage) -> Unit,
  onDeleteBroadcast: (String, String) -> Unit,
  onDeleteYouthTask: (String) -> Unit,
  onDeleteYouthGalleryItem: (String) -> Unit,
  onDeleteYouthInventoryItem: (String, String) -> Unit,
  onTogglePollActive: (String, Boolean) -> Unit,
  onDeleteYouthPoll: (String, String) -> Unit,
) {
  item {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onAddEvent, modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_event_button")) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Agenda", style = MaterialTheme.typography.labelMedium)
        }
        FilledTonalButton(onClick = onAddMeeting, modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_meeting_button")) {
          Icon(Icons.Rounded.Groups, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Notulen", style = MaterialTheme.typography.labelMedium)
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onAddPatrol, modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_patrol_button")) {
          Icon(Icons.Rounded.Security, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Jadwal Ronda", style = MaterialTheme.typography.labelMedium)
        }
        Button(onClick = onAddBroadcast, modifier = Modifier.weight(1f).height(48.dp).testTag("admin_send_broadcast_button")) {
          Icon(Icons.Rounded.Campaign, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Broadcast", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }

  item { SectionHeader(title = "Agenda Kalender (${snapshot.events.size})") }
  items(snapshot.events, key = { "ev_${it.id}" }) { event ->
    ModerationRowCard(
      title = event.title,
      subtitle = "${event.categoryEnum.label} • ${DateFormatters.formatShortDate(event.eventDateMillis)} • ${event.timeLabel}",
      onEdit = { onEditEvent(event) },
      onDelete = { onDeleteEvent(event.id) },
    )
  }

  item { SectionHeader(title = "Broadcast Pengumuman (${snapshot.broadcasts.size})") }
  items(snapshot.broadcasts, key = { "bc_${it.id}" }) { bc ->
    ModerationRowCard(
      title = bc.title,
      subtitle = "${bc.priorityEnum.label} • ${bc.categoryEnum.label} • ${bc.message.take(60)}",
      onEdit = { onEditBroadcast(bc) },
      onDelete = { onDeleteBroadcast(bc.id, bc.title) },
    )
  }

  item { SectionHeader(title = "Notulen Rapat (${snapshot.meetings.size})") }
  items(snapshot.meetings, key = { "mtg_${it.id}" }) { mtg ->
    ModerationRowCard(
      title = mtg.title,
      subtitle = "${mtg.scopeEnum.label} • ${mtg.typeEnum.label} • ${DateFormatters.formatShortDate(mtg.meetingDateMillis)}",
      onEdit = { onEditMeeting(mtg) },
      onDelete = { onDeleteMeeting(mtg.id, mtg.title) },
    )
  }

  item { SectionHeader(title = "Jadwal Ronda (${snapshot.patrols.size})") }
  items(snapshot.patrols, key = { "pat_${it.id}" }) { pat ->
    ModerationRowCard(
      title = "${pat.dayLabel} (${pat.shiftTime})",
      subtitle = "Koord: ${pat.leaderName} • ${pat.postLocation}",
      onEdit = { onEditPatrol(pat) },
      onDelete = { onDeletePatrol(pat.id, pat.dayLabel) },
    )
  }

  item {
    SectionHeader(
      title = "Moderasi Ruang Pemuda",
      subtitle = "${snapshot.youthTasks.size} tugas • ${snapshot.youthPolls.size} polling • ${snapshot.youthInventories.size} inventaris • ${snapshot.youthGalleries.size} foto",
    )
  }
  items(snapshot.youthTasks, key = { "tsk_${it.id}" }) { task ->
    ModerationRowCard(
      title = "[Tugas] ${task.title}",
      subtitle = "${task.division} • ${task.statusEnum.label}",
      onEdit = null,
      onDelete = { onDeleteYouthTask(task.id) },
    )
  }
  items(snapshot.youthPolls, key = { "pol_${it.id}" }) { poll ->
    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("[Polling] ${poll.question}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(if (poll.active) "Status: Terbuka" else "Status: Ditutup", style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = { onTogglePollActive(poll.id, !poll.active) }) {
          Text(if (poll.active) "Tutup" else "Buka")
        }
        IconButton(onClick = { onDeleteYouthPoll(poll.id, poll.question) }) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus polling", tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
  items(snapshot.youthInventories, key = { "inv_${it.id}" }) { inv ->
    ModerationRowCard(
      title = "[Inventaris] ${inv.name} (${inv.quantity} unit)",
      subtitle = "${inv.condition} • ${inv.statusEnum.label}",
      onEdit = null,
      onDelete = { onDeleteYouthInventoryItem(inv.id, inv.name) },
    )
  }
  items(snapshot.youthGalleries, key = { "gal_${it.id}" }) { gal ->
    ModerationRowCard(
      title = "[Galeri] ${gal.title}",
      subtitle = "${gal.category} • oleh ${gal.uploaderName}",
      onEdit = null,
      onDelete = { onDeleteYouthGalleryItem(gal.id) },
    )
  }
}

@Composable
private fun ModerationRowCard(
  title: String,
  subtitle: String,
  onEdit: (() -> Unit)?,
  onDelete: () -> Unit,
) {
  Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (onEdit != null) {
        IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Rounded.Edit, contentDescription = "Edit $title", tint = MaterialTheme.colorScheme.primary)
        }
      }
      IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus $title", tint = MaterialTheme.colorScheme.error)
      }
    }
  }
}
