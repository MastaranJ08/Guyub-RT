package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BroadcastCategory
import com.example.data.model.BroadcastMessage
import com.example.data.model.BroadcastPriority
import com.example.data.model.CitizenReport
import com.example.data.model.CommunityEvent
import com.example.data.model.EventCategory
import com.example.data.model.LetterRequest
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingScope
import com.example.data.model.MeetingType
import com.example.data.model.OrgRole
import com.example.data.model.PatrolSchedule
import com.example.data.model.ReportStatus
import com.example.data.model.Resident
import com.example.ui.components.KtpImagePreview
import com.example.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventEditorDialog(
  defaultPic: String,
  existing: CommunityEvent? = null,
  onDismiss: () -> Unit,
  onSubmit: (String, String, EventCategory, Long, String, String, String) -> Unit,
) {
  var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
  var category by remember(existing?.id) { mutableStateOf(existing?.categoryEnum ?: EventCategory.KERJA_BAKTI) }
  var dateMillis by remember(existing?.id) {
    mutableLongStateOf(existing?.eventDateMillis?.takeIf { it > 0L } ?: (System.currentTimeMillis() + 86_400_000L))
  }
  var showDatePicker by remember { mutableStateOf(false) }
  var timeLabel by remember(existing?.id) { mutableStateOf(existing?.timeLabel ?: "07:00 - 10:00 WIB") }
  var location by remember(existing?.id) { mutableStateOf(existing?.location ?: "Balai Warga RT 10") }
  var picName by remember(existing?.id) { mutableStateOf(existing?.picName ?: defaultPic.ifBlank { "Karang Taruna RT 10" }) }
  var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Tambah Jadwal Kalender RT 10" else "Edit Jadwal Agenda") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("Kategori Kegiatan", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          EventCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Kegiatan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
          Text("Tanggal: ${DateFormatters.formatFullDate(dateMillis)}")
        }
        OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Waktu (cth: 07:00 - 10:00 WIB)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Lokasi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = picName, onValueChange = { picName = it }, label = { Text("Penanggung Jawab / PIC") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Keterangan / Perlengkapan") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        if (error != null) {
          Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            title.trim().length < 3 -> error = "Judul minimal 3 karakter."
            timeLabel.trim().isEmpty() -> error = "Waktu wajib diisi."
            location.trim().length < 2 -> error = "Lokasi wajib diisi."
            description.trim().isEmpty() -> error = "Keterangan wajib diisi."
            else -> onSubmit(title, description, category, dateMillis, timeLabel, location, picName)
          }
        },
      ) {
        Text(if (existing == null) "Terbitkan" else "Simpan Perubahan")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { dateMillis = it }
            showDatePicker = false
          },
        ) { Text("Pilih") }
      },
      dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } },
    ) { DatePicker(state = pickerState) }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeetingEditorDialog(
  defaultNotulis: String,
  existing: MeetingMinute? = null,
  onDismiss: () -> Unit,
  onSubmit: (String, MeetingType, MeetingScope, Long, String, Int, String, String, String, String) -> Unit,
) {
  var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
  var type by remember(existing?.id) { mutableStateOf(existing?.typeEnum ?: MeetingType.MINGGUAN) }
  var scope by remember(existing?.id) { mutableStateOf(existing?.scopeEnum ?: MeetingScope.PEMUDA) }
  var location by remember(existing?.id) { mutableStateOf(existing?.location ?: "Balai Warga RT 10") }
  var attendeesStr by remember(existing?.id) { mutableStateOf((existing?.attendeesCount ?: 15L).toString()) }
  var agenda by remember(existing?.id) { mutableStateOf(existing?.agendaSummary.orEmpty()) }
  var decisions by remember(existing?.id) { mutableStateOf(existing?.decisions.orEmpty()) }
  var actionItems by remember(existing?.id) { mutableStateOf(existing?.actionItems.orEmpty()) }
  var notulis by remember(existing?.id) { mutableStateOf(existing?.notulisName ?: defaultNotulis.ifBlank { "Sekretaris Karang Taruna" }) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Catat Notulen Rapat" else "Edit Notulen Rapat") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("Periode Rapat", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          MeetingType.entries.forEach { t ->
            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
          }
        }
        Text("Lingkup Rapat", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          MeetingScope.entries.forEach { sc ->
            FilterChip(selected = scope == sc, onClick = { scope = sc }, label = { Text(sc.label) })
          }
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Rapat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Lokasi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = attendeesStr,
          onValueChange = { attendeesStr = it.filter(Char::isDigit).take(4) },
          label = { Text("Jumlah Peserta Hadir") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(value = agenda, onValueChange = { agenda = it }, label = { Text("Pokok Pembahasan / Agenda") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = decisions, onValueChange = { decisions = it }, label = { Text("Hasil Keputusan Rapat") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = actionItems, onValueChange = { actionItems = it }, label = { Text("Tindak Lanjut & PIC") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notulis, onValueChange = { notulis = it }, label = { Text("Nama Notulis") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (error != null) {
          Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val count = attendeesStr.toIntOrNull() ?: -1
          when {
            title.trim().length < 3 -> error = "Judul rapat minimal 3 karakter."
            count !in 0..1000 -> error = "Jumlah peserta harus antara 0 - 1000."
            agenda.trim().length < 3 -> error = "Agenda rapat minimal 3 karakter."
            decisions.trim().length < 3 -> error = "Keputusan rapat minimal 3 karakter."
            actionItems.trim().isEmpty() -> error = "Tindak lanjut wajib diisi."
            else -> onSubmit(
              title,
              type,
              scope,
              existing?.meetingDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis(),
              location,
              count,
              agenda,
              decisions,
              actionItems,
              notulis,
            )
          }
        },
      ) { Text(if (existing == null) "Simpan Notulen" else "Simpan Perubahan") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BroadcastEditorDialog(
  existing: BroadcastMessage? = null,
  onDismiss: () -> Unit,
  onSubmit: (String, String, BroadcastPriority, BroadcastCategory) -> Unit,
) {
  var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
  var message by remember(existing?.id) { mutableStateOf(existing?.message.orEmpty()) }
  var priority by remember(existing?.id) { mutableStateOf(existing?.priorityEnum ?: BroadcastPriority.PENTING) }
  var category by remember(existing?.id) { mutableStateOf(existing?.categoryEnum ?: BroadcastCategory.UMUM) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Kirim Notifikasi Broadcast" else "Edit Siaran Broadcast") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("Prioritas", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          BroadcastPriority.entries.forEach { p ->
            FilterChip(
              selected = priority == p,
              onClick = { priority = p },
              label = { Text(p.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Text("Kategori", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          BroadcastCategory.entries.forEach { c ->
            FilterChip(
              selected = category == c,
              onClick = { category = c },
              label = { Text(c.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Pengumuman") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Isi Pesan Broadcast untuk Warga RT 10") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        if (error != null) {
          Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            title.trim().length < 3 -> error = "Judul pengumuman minimal 3 karakter."
            message.trim().length < 3 -> error = "Isi pesan minimal 3 karakter."
            else -> onSubmit(title, message, priority, category)
          }
        },
      ) { Text(if (existing == null) "Kirim Broadcast" else "Simpan Perubahan") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@Composable
fun PatrolEditorDialog(
  existing: PatrolSchedule? = null,
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, String, String) -> Unit,
) {
  var dayLabel by remember(existing?.id) { mutableStateOf(existing?.dayLabel ?: "Sabtu Malam") }
  var shiftTime by remember(existing?.id) { mutableStateOf(existing?.shiftTime ?: "22:00 - 04:00 WIB") }
  var leaderName by remember(existing?.id) { mutableStateOf(existing?.leaderName.orEmpty()) }
  var membersSummary by remember(existing?.id) { mutableStateOf(existing?.membersSummary.orEmpty()) }
  var postLocation by remember(existing?.id) { mutableStateOf(existing?.postLocation ?: "Poskamling Utama RT 10") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Tambah Jadwal Ronda" else "Edit Jadwal Ronda") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = dayLabel, onValueChange = { dayLabel = it }, label = { Text("Hari / Malam") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = shiftTime, onValueChange = { shiftTime = it }, label = { Text("Jam Shift") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = leaderName, onValueChange = { leaderName = it }, label = { Text("Koordinator Regu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = membersSummary, onValueChange = { membersSummary = it }, label = { Text("Anggota Regu") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = postLocation, onValueChange = { postLocation = it }, label = { Text("Lokasi Pos") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (error != null) {
          Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            dayLabel.trim().length < 2 || shiftTime.trim().length < 2 -> error = "Hari & jam wajib diisi."
            leaderName.trim().length < 2 || membersSummary.trim().length < 2 -> error = "Koordinator & anggota wajib diisi."
            else -> onSubmit(dayLabel, shiftTime, leaderName, membersSummary, postLocation)
          }
        },
      ) { Text(if (existing == null) "Simpan Jadwal" else "Simpan Perubahan") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignLeadershipDialog(
  resident: Resident,
  alreadyAdmin: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (OrgRole, Boolean) -> Unit,
) {
  var selectedRole by remember(resident.userId) { mutableStateOf(resident.roleEnum) }
  var grantAdmin by remember(resident.userId, alreadyAdmin) {
    mutableStateOf(
      alreadyAdmin ||
        resident.roleEnum == OrgRole.KETUA_PEMUDA ||
        resident.roleEnum == OrgRole.KETUA_RT ||
        resident.roleEnum == OrgRole.PENGURUS_RT
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Atur Jabatan: ${resident.fullName}") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Tetapkan peran atau jabatan resmi di lingkungan RT 10:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          OrgRole.entries.forEach { role ->
            FilterChip(
              selected = selectedRole == role,
              onClick = {
                selectedRole = role
                if (role == OrgRole.KETUA_PEMUDA || role == OrgRole.KETUA_RT || role == OrgRole.PENGURUS_RT) {
                  grantAdmin = true
                }
              },
              label = { Text(role.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Beri Akses Panel Pengurus / Admin", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(
              text = "Disarankan aktif untuk Ketua RT, Ketua Pemuda, dan Pengurus RT.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = grantAdmin, onCheckedChange = { grantAdmin = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(selectedRole, grantAdmin) },
        modifier = Modifier.testTag("confirm_assign_role_button"),
      ) {
        Text("Simpan Jabatan")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewResidentDialog(
  resident: Resident,
  onDismiss: () -> Unit,
  onConfirm: (approve: Boolean, rejectionReason: String?, assignedRole: OrgRole) -> Unit,
) {
  var rejectionReason by remember { mutableStateOf("") }
  var selectedRole by remember { mutableStateOf(resident.roleEnum) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Verifikasi Identitas: ${resident.fullName}") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        KtpImagePreview(
          base64 = resident.ktpPhotoBase64,
          contentDescription = "Foto KTP milik ${resident.fullName}",
        )
        Text("Email: ${resident.email}", style = MaterialTheme.typography.bodySmall)
        Text("NIK: ${resident.nik} • No. KK: ${resident.kkNumber}", style = MaterialTheme.typography.bodySmall)
        Text("Alamat: ${resident.fullAddressLabel}", style = MaterialTheme.typography.bodySmall)
        Text("HP: ${resident.phone} • Status Hunian: ${resident.occupancyStatus} (${resident.familyCount} jiwa)", style = MaterialTheme.typography.bodySmall)
        if (resident.occupation.isNotBlank()) {
          Text("Pekerjaan: ${resident.occupation}", style = MaterialTheme.typography.bodySmall)
        }

        Text("Tetapkan Peran Warga", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          OrgRole.entries.forEach { role ->
            FilterChip(
              selected = selectedRole == role,
              onClick = { selectedRole = role },
              label = { Text(role.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        OutlinedTextField(
          value = rejectionReason,
          onValueChange = { rejectionReason = it },
          label = { Text("Alasan jika ditolak (opsional saat setuju)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onConfirm(false, rejectionReason, selectedRole) },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) { Text("Tolak") }
        Button(onClick = { onConfirm(true, null, selectedRole) }) { Text("Setujui KTP") }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
  )
}

@Composable
fun ReviewLetterDialog(
  letter: LetterRequest,
  onDismiss: () -> Unit,
  onConfirm: (approve: Boolean, letterNumber: String, adminNote: String) -> Unit,
) {
  var letterNumber by remember { mutableStateOf(letter.letterNumber ?: "010/RT10/XII/2026") }
  var adminNote by remember { mutableStateOf(letter.adminNote.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Proses Surat: ${letter.letterType}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Pemohon: ${letter.residentName} (${letter.houseBlock})", style = MaterialTheme.typography.bodyMedium)
        Text("Keperluan: ${letter.purpose}", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = letterNumber, onValueChange = { letterNumber = it }, label = { Text("Nomor Surat Resmi (jika disetujui)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = adminNote, onValueChange = { adminNote = it }, label = { Text("Catatan Pengurus RT 10") }, minLines = 2, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onConfirm(false, "", adminNote.ifBlank { "Data belum lengkap, hubungi pengurus RT." }) },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) { Text("Tolak") }
        Button(onClick = { onConfirm(true, letterNumber, adminNote.ifBlank { "Surat disetujui Pengurus RT 10." }) }) { Text("Setujui") }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewReportDialog(
  report: CitizenReport,
  onDismiss: () -> Unit,
  onConfirm: (status: ReportStatus, response: String) -> Unit,
) {
  var selectedStatus by remember { mutableStateOf(report.statusEnum) }
  var response by remember { mutableStateOf(report.adminResponse.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Tindak Lanjut Aduan Warga") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(report.title, style = MaterialTheme.typography.titleSmall)
        Text(report.description, style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ReportStatus.entries.forEach { st ->
            FilterChip(
              selected = selectedStatus == st,
              onClick = { selectedStatus = st },
              label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(
          value = response,
          onValueChange = { response = it },
          label = { Text("Tanggapan Pengurus / Karang Taruna") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(selectedStatus, response) }) { Text("Simpan Tindak Lanjut") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}
