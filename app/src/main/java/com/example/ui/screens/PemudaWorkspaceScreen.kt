package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TaskAlt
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.InventoryStatus
import com.example.data.model.PatrolCheckin
import com.example.data.model.PatrolSchedule
import com.example.data.model.TaskDivision
import com.example.data.model.VerificationStatus
import com.example.data.model.YouthGalleryItem
import com.example.data.model.YouthInventoryItem
import com.example.data.model.YouthPoll
import com.example.data.model.YouthPollVote
import com.example.data.model.YouthTask
import com.example.data.model.YouthTaskStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KtpImagePreview
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBarRow
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.PortalSnapshot
import com.example.util.DateFormatters
import com.example.util.KtpImageProcessor
import kotlinx.coroutines.launch

fun LazyListScope.pemudaTasksAndRondaSection(
  snapshot: PortalSnapshot,
  selectedDivision: TaskDivision?,
  onSelectDivision: (TaskDivision?) -> Unit,
  onOpenVerification: () -> Unit,
  onOpenCreateTask: () -> Unit,
  onUpdateTaskProgress: (String, YouthTaskStatus, String) -> Unit,
  onDeleteTask: (String) -> Unit,
  onOpenCheckinPatrol: (PatrolSchedule) -> Unit,
) {
  val isVerifiedOrAdmin = snapshot.isAdmin || snapshot.myProfile?.statusEnum == VerificationStatus.VERIFIED
  val myName = snapshot.myProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Pemuda RT 10"
  val myHadirCount = snapshot.rsvps.count { it.userId == snapshot.currentUserId && it.status == "hadir" }
  val myPatrolCount = snapshot.patrolCheckins.count { it.userId == snapshot.currentUserId }
  val myDoneTasks = snapshot.youthTasks.count {
    it.assigneeUid == snapshot.currentUserId && it.statusEnum == YouthTaskStatus.SELESAI
  }

  item {
    YouthActivityRecapCard(
      hadirCount = myHadirCount,
      patrolCount = myPatrolCount,
      completedTaskCount = myDoneTasks,
      openTasksCount = snapshot.youthTasks.count { it.statusEnum != YouthTaskStatus.SELESAI },
    )
  }

  item {
    SectionHeader(
      title = "Pembagian Tugas & Kepanitiaan",
      subtitle = "Ambil tugas divisi kerja bakti atau acara Karang Taruna RT 10",
      actionLabel = if (isVerifiedOrAdmin) "+ Tugas" else null,
      onAction = if (isVerifiedOrAdmin) onOpenCreateTask else null,
    )
  }

  if (!isVerifiedOrAdmin) {
    item {
      VerifiedGatePromptCard(
        message = "Untuk membuat atau mengambil tugas kepanitiaan pemuda, verifikasi KTP Anda harus disetujui Pengurus RT terlebih dahulu.",
        onOpenVerification = onOpenVerification,
      )
    }
  } else {
    item {
      Button(
        onClick = onOpenCreateTask,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_create_task_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Buat Tugas / Kepanitiaan Baru")
      }
    }
  }

  item {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = selectedDivision == null,
        onClick = { onSelectDivision(null) },
        label = { Text("Semua (${snapshot.youthTasks.size})") },
      )
      TaskDivision.entries.forEach { div ->
        FilterChip(
          selected = selectedDivision == div,
          onClick = { onSelectDivision(if (selectedDivision == div) null else div) },
          label = { Text(div.label) },
        )
      }
    }
  }

  val filteredTasks = snapshot.youthTasks.filter {
    selectedDivision == null || it.division == selectedDivision.label
  }
  if (filteredTasks.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.TaskAlt,
        title = "Belum Ada Tugas di Divisi Ini",
        description = "Tambahkan daftar tugas perlengkapan, dokumentasi, atau lapangan agar koordinasi pemuda makin rapi.",
      )
    }
  } else {
    items(filteredTasks, key = { it.id }) { task ->
      YouthTaskCard(
        task = task,
        currentUserId = snapshot.currentUserId,
        isAdmin = snapshot.isAdmin,
        isVerifiedOrAdmin = isVerifiedOrAdmin,
        onClaim = { onUpdateTaskProgress(task.id, YouthTaskStatus.DIKERJAKAN, myName) },
        onMarkDone = { onUpdateTaskProgress(task.id, YouthTaskStatus.SELESAI, myName) },
        onReopen = { onUpdateTaskProgress(task.id, YouthTaskStatus.TERBUKA, myName) },
        onDelete = { onDeleteTask(task.id) },
        onRequireVerify = onOpenVerification,
      )
    }
  }

  item {
    Spacer(Modifier.height(6.dp))
    SectionHeader(
      title = "Jadwal & Check-in Ronda Pemuda",
      subtitle = "Catat kehadiran piket jaga malam langsung di pos ronda RT 10",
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
      val checkinsForPatrol = snapshot.patrolCheckins.filter { it.patrolId == patrol.id }
      PatrolInteractiveCard(
        patrol = patrol,
        checkinCount = checkinsForPatrol.size,
        onCheckIn = { onOpenCheckinPatrol(patrol) },
      )
    }
  }

  if (snapshot.patrolCheckins.isNotEmpty()) {
    item {
      SectionHeader(
        title = "Presensi Ronda Terbaru",
        subtitle = "Log kehadiran piket malam warga & Karang Taruna",
      )
    }
    items(snapshot.patrolCheckins.take(8), key = { it.id }) { checkin ->
      PatrolCheckinRowCard(checkin = checkin)
    }
  }
}

fun LazyListScope.pemudaPollsAndGallerySection(
  snapshot: PortalSnapshot,
  onOpenVerification: () -> Unit,
  onOpenCreatePoll: () -> Unit,
  onCastPollVote: (String, String, String) -> Unit,
  onTogglePollActive: (String, Boolean) -> Unit,
  onOpenAddGallery: () -> Unit,
  onDeleteGalleryItem: (String) -> Unit,
) {
  val isVerifiedOrAdmin = snapshot.isAdmin || snapshot.myProfile?.statusEnum == VerificationStatus.VERIFIED
  val myName = snapshot.myProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Pemuda RT 10"

  item {
    SectionHeader(
      title = "Polling / Voting Kegiatan Pemuda",
      subtitle = "Tentukan rencana acara, tanggal kerja bakti, atau prioritas program pemuda",
      actionLabel = if (isVerifiedOrAdmin) "+ Polling" else null,
      onAction = if (isVerifiedOrAdmin) onOpenCreatePoll else null,
    )
  }

  if (isVerifiedOrAdmin) {
    item {
      Button(
        onClick = onOpenCreatePoll,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_create_poll_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Rounded.HowToVote, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Buat Polling Keputusan Baru")
      }
    }
  }

  if (snapshot.youthPolls.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.HowToVote,
        title = "Belum Ada Polling Aktif",
        description = "Buat polling agar seluruh anggota Karang Taruna dapat voting keputusan bersama.",
      )
    }
  } else {
    items(snapshot.youthPolls, key = { it.id }) { poll ->
      val votesForPoll = snapshot.youthPollVotes.filter { it.pollId == poll.id }
      val myVote = votesForPoll.firstOrNull { it.userId == snapshot.currentUserId }
      YouthPollCard(
        poll = poll,
        votes = votesForPoll,
        myVote = myVote,
        canManage = snapshot.isAdmin || poll.createdByUid == snapshot.currentUserId,
        onVote = { opt -> onCastPollVote(poll.id, opt, myName) },
        onToggleActive = { onTogglePollActive(poll.id, !poll.active) },
      )
    }
  }

  item {
    Spacer(Modifier.height(6.dp))
    SectionHeader(
      title = "Galeri Dokumentasi Kegiatan",
      subtitle = "Arsip foto kerja bakti, rapat pemuda, olahraga & ronda RT 10",
      actionLabel = if (isVerifiedOrAdmin) "+ Foto" else null,
      onAction = if (isVerifiedOrAdmin) onOpenAddGallery else null,
    )
  }

  if (!isVerifiedOrAdmin) {
    item {
      VerifiedGatePromptCard(
        message = "Unggah foto dokumentasi dan buat polling terbuka setelah KTP Anda terverifikasi Pengurus RT 10.",
        onOpenVerification = onOpenVerification,
      )
    }
  } else {
    item {
      FilledTonalButton(
        onClick = onOpenAddGallery,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_add_gallery_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Unggah Foto Dokumentasi Kegiatan")
      }
    }
  }

  if (snapshot.youthGalleries.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.PhotoLibrary,
        title = "Galeri Dokumentasi Masih Kosong",
        description = "Abadikan momen kerja bakti atau kegiatan Karang Taruna RT 10 langsung dari galeri HP Anda.",
      )
    }
  } else {
    items(snapshot.youthGalleries, key = { it.id }) { galleryItem ->
      YouthGalleryCard(
        item = galleryItem,
        canDelete = snapshot.isAdmin || galleryItem.uploaderUid == snapshot.currentUserId,
        onDelete = { onDeleteGalleryItem(galleryItem.id) },
      )
    }
  }
}

fun LazyListScope.pemudaInventorySection(
  snapshot: PortalSnapshot,
  onOpenVerification: () -> Unit,
  onOpenAddInventory: () -> Unit,
  onOpenBorrowInventory: (YouthInventoryItem) -> Unit,
  onReturnInventory: (YouthInventoryItem) -> Unit,
) {
  val isVerifiedOrAdmin = snapshot.isAdmin || snapshot.myProfile?.statusEnum == VerificationStatus.VERIFIED

  item {
    SectionHeader(
      title = "Inventaris Peralatan Pemuda RT 10",
      subtitle = "Catatan ketersediaan tenda, sound system, & alat kerja bakti (tanpa biaya sewa)",
      actionLabel = if (isVerifiedOrAdmin) "+ Alat" else null,
      onAction = if (isVerifiedOrAdmin) onOpenAddInventory else null,
    )
  }

  if (!isVerifiedOrAdmin) {
    item {
      VerifiedGatePromptCard(
        message = "Untuk meminjam atau menambah data inventaris peralatan Karang Taruna, selesaikan verifikasi KTP di Profil.",
        onOpenVerification = onOpenVerification,
      )
    }
  } else {
    item {
      Button(
        onClick = onOpenAddInventory,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_add_inventory_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Rounded.Inventory2, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Tambah Data Peralatan Karang Taruna")
      }
    }
  }

  if (snapshot.youthInventories.isEmpty()) {
    item {
      EmptyStateCard(
        icon = Icons.Rounded.Inventory2,
        title = "Belum Ada Daftar Peralatan",
        description = "Catat tenda, speaker, gerobak, atau alat olahraga milik Karang Taruna RT 10 di sini.",
      )
    }
  } else {
    items(snapshot.youthInventories, key = { it.id }) { item ->
      YouthInventoryCard(
        item = item,
        currentUserId = snapshot.currentUserId,
        isAdmin = snapshot.isAdmin,
        isVerifiedOrAdmin = isVerifiedOrAdmin,
        onBorrow = { onOpenBorrowInventory(item) },
        onReturn = { onReturnInventory(item) },
        onRequireVerify = onOpenVerification,
      )
    }
  }
}

@Composable
private fun YouthActivityRecapCard(
  hadirCount: Int,
  patrolCount: Int,
  completedTaskCount: Int,
  openTasksCount: Int,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = "Rekap Keaktifan Pemuda Anda",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RecapChip(value = hadirCount.toString(), label = "Hadir Agenda", modifier = Modifier.weight(1f))
        RecapChip(value = patrolCount.toString(), label = "Presensi Ronda", modifier = Modifier.weight(1f))
        RecapChip(value = completedTaskCount.toString(), label = "Tugas Selesai", modifier = Modifier.weight(1f))
        RecapChip(value = openTasksCount.toString(), label = "Tugas Aktif", modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun RecapChip(value: String, label: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
  }
}

@Composable
private fun VerifiedGatePromptCard(
  message: String,
  onOpenVerification: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
      OutlinedButton(
        onClick = onOpenVerification,
        modifier = Modifier.height(48.dp),
      ) {
        Text("Buka Profil & Verifikasi KTP")
      }
    }
  }
}

@Composable
private fun YouthTaskCard(
  task: YouthTask,
  currentUserId: String,
  isAdmin: Boolean,
  isVerifiedOrAdmin: Boolean,
  onClaim: () -> Unit,
  onMarkDone: () -> Unit,
  onReopen: () -> Unit,
  onDelete: () -> Unit,
  onRequireVerify: () -> Unit,
) {
  val (statusBg, statusFg) = when (task.statusEnum) {
    YouthTaskStatus.SELESAI -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    YouthTaskStatus.DIKERJAKAN -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    YouthTaskStatus.TERBUKA -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }
  val canManageThisTask = isAdmin || task.assigneeUid == currentUserId
  val canDelete = isAdmin || task.createdByUid == currentUserId

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          StatusBadge(
            text = "Divisi ${task.division}",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          StatusBadge(text = task.statusEnum.label, containerColor = statusBg, contentColor = statusFg)
        }
        if (canDelete) {
          IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus tugas", tint = MaterialTheme.colorScheme.error)
          }
        }
      }
      Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text("Kegiatan: ${task.eventTitle}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
      Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (task.assigneeName.isNotBlank()) {
        Text(
          text = "Penanggung jawab: ${task.assigneeName}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        when (task.statusEnum) {
          YouthTaskStatus.TERBUKA -> {
            Button(
              onClick = if (isVerifiedOrAdmin) onClaim else onRequireVerify,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("claim_task_${task.id}"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text(if (isVerifiedOrAdmin) "Ambil Tugas Ini" else "Verifikasi KTP untuk Ambil")
            }
          }
          YouthTaskStatus.DIKERJAKAN -> {
            if (canManageThisTask) {
              Button(
                onClick = onMarkDone,
                modifier = Modifier.weight(1f).height(48.dp).testTag("done_task_${task.id}"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Text("Tandai Selesai")
              }
              OutlinedButton(
                onClick = onReopen,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp),
              ) {
                Text("Lepas")
              }
            }
          }
          YouthTaskStatus.SELESAI -> {
            if (canManageThisTask) {
              OutlinedButton(
                onClick = onReopen,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
              ) {
                Text("Buka Kembali Tugas")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun PatrolInteractiveCard(
  patrol: PatrolSchedule,
  checkinCount: Int,
  onCheckIn: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(patrol.dayLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        StatusBadge(
          text = patrol.shiftTime,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      Text("Koordinator: ${patrol.leaderName} • ${patrol.postLocation}", style = MaterialTheme.typography.bodySmall)
      Text("Petugas: ${patrol.membersSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "$checkinCount presensi tercatat",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        FilledTonalButton(
          onClick = onCheckIn,
          modifier = Modifier.height(48.dp).testTag("checkin_patrol_${patrol.id}"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Check-in Piket Ronda")
        }
      }
    }
  }
}

@Composable
private fun PatrolCheckinRowCard(checkin: PatrolCheckin) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("${checkin.residentName} • ${checkin.dayLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Text(checkin.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Text(
        text = DateFormatters.formatTimestamp(checkin.createdAt),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun YouthPollCard(
  poll: YouthPoll,
  votes: List<YouthPollVote>,
  myVote: YouthPollVote?,
  canManage: Boolean,
  onVote: (String) -> Unit,
  onToggleActive: () -> Unit,
) {
  val options = buildList {
    add("A" to poll.optionA)
    add("B" to poll.optionB)
    if (poll.optionC.isNotBlank()) add("C" to poll.optionC)
  }
  val totalVotes = votes.size

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusBadge(
          text = if (poll.active) "Polling Aktif" else "Ditutup",
          containerColor = if (poll.active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
          contentColor = if (poll.active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (canManage) {
          TextButton(onClick = onToggleActive) {
            Icon(
              imageVector = if (poll.active) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(if (poll.active) "Tutup" else "Buka Lagi")
          }
        }
      }
      Text(poll.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(
        text = "Oleh ${poll.authorName} • $totalVotes suara masuk",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      options.forEach { (key, label) ->
        val count = votes.count { it.selectedOption == key }
        val isMine = myVote?.selectedOption == key
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = if (isMine) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(
            width = if (isMine) 1.5.dp else 1.dp,
            color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = poll.active) { onVote(key) }
            .testTag("poll_${poll.id}_opt_$key"),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatBarRow(
              label = if (isMine) "$key. $label ✓" else "$key. $label",
              value = count,
              total = maxOf(totalVotes, 1),
              barColor = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun YouthGalleryCard(
  item: YouthGalleryItem,
  canDelete: Boolean,
  onDelete: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      KtpImagePreview(
        base64 = item.photoBase64,
        contentDescription = "Foto dokumentasi: ${item.title}",
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          StatusBadge(
            text = item.category,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(item.activityDateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (canDelete) {
          IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus dokumentasi", tint = MaterialTheme.colorScheme.error)
          }
        }
      }
      Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text(item.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("Diunggah oleh ${item.uploaderName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
    }
  }
}

@Composable
private fun YouthInventoryCard(
  item: YouthInventoryItem,
  currentUserId: String,
  isAdmin: Boolean,
  isVerifiedOrAdmin: Boolean,
  onBorrow: () -> Unit,
  onReturn: () -> Unit,
  onRequireVerify: () -> Unit,
) {
  val isBorrowed = item.statusEnum == InventoryStatus.DIPINJAM
  val canReturn = isBorrowed && (isAdmin || item.borrowerUid == currentUserId)

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text("Jumlah: ${item.quantity} unit • Kondisi: ${item.condition}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StatusBadge(
          text = item.statusEnum.label,
          containerColor = if (isBorrowed) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
          contentColor = if (isBorrowed) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      if (isBorrowed) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          shape = MaterialTheme.shapes.small,
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            Text("Dipinjam oleh: ${item.borrowerName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            if (item.borrowNote.isNotBlank()) {
              Text("Keperluan: ${item.borrowNote}", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
      if (!isBorrowed) {
        Button(
          onClick = if (isVerifiedOrAdmin) onBorrow else onRequireVerify,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("borrow_inv_${item.id}"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(if (isVerifiedOrAdmin) "Pinjam Peralatan Ini" else "Verifikasi KTP untuk Meminjam")
        }
      } else if (canReturn) {
        FilledTonalButton(
          onClick = onReturn,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("return_inv_${item.id}"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Kembalikan Peralatan ke Inventaris")
        }
      }
    }
  }
}

@Composable
fun PatrolCheckinDialog(
  patrol: PatrolSchedule,
  onDismiss: () -> Unit,
  onSubmit: (String) -> Unit,
) {
  var note by remember { mutableStateOf("Hadir jaga aman di ${patrol.postLocation}") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Check-in Piket Ronda") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${patrol.dayLabel} • ${patrol.shiftTime}", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Catatan Kondisi / Kehadiran") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSubmit(note) }, modifier = Modifier.testTag("confirm_patrol_checkin")) {
        Text("Catat Kehadiran")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@Composable
fun CreateYouthTaskDialog(
  onDismiss: () -> Unit,
  onSubmit: (String, String, TaskDivision, String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var eventTitle by remember { mutableStateOf("Kerja Bakti / Program Karang Taruna RT 10") }
  var division by remember { mutableStateOf(TaskDivision.PERLENGKAPAN) }
  var description by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Buat Tugas Kepanitiaan Pemuda") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Divisi", style = MaterialTheme.typography.labelLarge)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          TaskDivision.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              row.forEach { d ->
                FilterChip(
                  selected = division == d,
                  onClick = { division = d },
                  label = { Text(d.label, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }
          }
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Tugas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = eventTitle, onValueChange = { eventTitle = it }, label = { Text("Kegiatan Terkait") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Rincian Pekerjaan") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        if (error != null) Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            title.trim().length < 3 -> error = "Nama tugas minimal 3 karakter."
            eventTitle.trim().length < 2 -> error = "Kegiatan terkait wajib diisi."
            description.trim().length < 2 -> error = "Rincian tugas wajib diisi."
            else -> onSubmit(title, eventTitle, division, description)
          }
        },
        modifier = Modifier.testTag("submit_create_task"),
      ) { Text("Simpan Tugas") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@Composable
fun CreateYouthPollDialog(
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, String) -> Unit,
) {
  var question by remember { mutableStateOf("") }
  var optionA by remember { mutableStateOf("") }
  var optionB by remember { mutableStateOf("") }
  var optionC by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Buat Polling Pemuda RT 10") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Pertanyaan Polling") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = optionA, onValueChange = { optionA = it }, label = { Text("Pilihan A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = optionB, onValueChange = { optionB = it }, label = { Text("Pilihan B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = optionC, onValueChange = { optionC = it }, label = { Text("Pilihan C (Opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (error != null) Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            question.trim().length < 5 -> error = "Pertanyaan minimal 5 karakter."
            optionA.trim().isEmpty() || optionB.trim().isEmpty() -> error = "Pilihan A dan B wajib diisi."
            else -> onSubmit(question, optionA, optionB, optionC)
          }
        },
        modifier = Modifier.testTag("submit_create_poll"),
      ) { Text("Terbitkan Polling") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@Composable
fun AddYouthGalleryDialog(
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, String, String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val categories = listOf("Karang Taruna", "Kerja Bakti", "Ronda", "Olahraga")
  var category by remember { mutableStateOf(categories.first()) }
  var title by remember { mutableStateOf("") }
  var dateLabel by remember { mutableStateOf("Minggu Ini") }
  var caption by remember { mutableStateOf("") }
  var photoBase64 by remember { mutableStateOf<String?>(null) }
  var error by remember { mutableStateOf<String?>(null) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        KtpImageProcessor.compressUriToBase64(context, uri)
          .onSuccess { encoded ->
            photoBase64 = encoded
            error = null
          }
          .onFailure { err ->
            error = err.localizedMessage ?: "Gagal memproses foto. Pilih gambar lain."
          }
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Unggah Dokumentasi Kegiatan") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          categories.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              pair.forEach { c ->
                FilterChip(
                  selected = category == c,
                  onClick = { category = c },
                  label = { Text(c, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }
          }
        }
        OutlinedButton(
          onClick = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_gallery_photo_button"),
        ) {
          Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(if (photoBase64 == null) "Pilih Foto dari Galeri" else "Ganti Foto Terpilih")
        }
        if (photoBase64 != null) {
          KtpImagePreview(base64 = photoBase64, contentDescription = "Pratinjau foto dokumentasi")
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Foto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("Waktu Kegiatan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Cerita Singkat / Keterangan") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        if (error != null) Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val img = photoBase64
          when {
            img.isNullOrBlank() -> error = "Pilih foto kegiatan terlebih dahulu."
            title.trim().length < 3 -> error = "Judul foto minimal 3 karakter."
            caption.trim().length < 2 -> error = "Keterangan foto wajib diisi."
            else -> onSubmit(title, caption, category, dateLabel, img)
          }
        },
        modifier = Modifier.testTag("submit_gallery_photo"),
      ) { Text("Unggah Foto") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@Composable
fun CreateYouthInventoryDialog(
  onDismiss: () -> Unit,
  onSubmit: (String, Int, String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var quantityStr by remember { mutableStateOf("1") }
  var condition by remember { mutableStateOf("Baik") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Tambah Inventaris Pemuda") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Peralatan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = quantityStr,
          onValueChange = { quantityStr = it.filter(Char::isDigit).take(3) },
          label = { Text("Jumlah Unit") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("Baik", "Perlu Perbaikan").forEach { cond ->
            FilterChip(
              selected = condition == cond,
              onClick = { condition = cond },
              label = { Text(cond) },
            )
          }
        }
        if (error != null) Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val qty = quantityStr.toIntOrNull() ?: 0
          when {
            name.trim().length < 2 -> error = "Nama peralatan wajib diisi."
            qty !in 1..500 -> error = "Jumlah unit minimal 1."
            else -> onSubmit(name, qty, condition)
          }
        },
        modifier = Modifier.testTag("submit_create_inventory"),
      ) { Text("Simpan") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@Composable
fun BorrowInventoryDialog(
  item: YouthInventoryItem,
  onDismiss: () -> Unit,
  onSubmit: (String) -> Unit,
) {
  var borrowNote by remember { mutableStateOf("Untuk kegiatan kerja bakti / acara RT 10") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Pinjam: ${item.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Peminjaman peralatan Karang Taruna bersifat non-komersial dan dicatat demi ketertiban bersama.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
          value = borrowNote,
          onValueChange = { borrowNote = it },
          label = { Text("Keperluan Peminjaman") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSubmit(borrowNote) }, modifier = Modifier.testTag("confirm_borrow_inventory")) {
        Text("Catat Peminjaman")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}
