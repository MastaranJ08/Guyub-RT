package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivityLog
import com.example.data.model.AdminUser
import com.example.data.model.AdminViewMode
import com.example.data.model.BroadcastCategory
import com.example.data.model.BroadcastMessage
import com.example.data.model.BroadcastPriority
import com.example.data.model.CitizenReport
import com.example.data.model.CommunityEvent
import com.example.data.model.CommunitySettings
import com.example.data.model.EmergencyContact
import com.example.data.model.EventCategory
import com.example.data.model.EventRsvp
import com.example.data.model.LetterRequest
import com.example.data.model.LetterStatus
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingScope
import com.example.data.model.MeetingType
import com.example.data.model.OrgRole
import com.example.data.model.PatrolCheckin
import com.example.data.model.PatrolSchedule
import com.example.data.model.ReportStatus
import com.example.data.model.Resident
import com.example.data.model.TaskDivision
import com.example.data.model.VerificationStatus
import com.example.data.model.YouthGalleryItem
import com.example.data.model.YouthInventoryItem
import com.example.data.model.YouthPoll
import com.example.data.model.YouthPollVote
import com.example.data.model.YouthTask
import com.example.data.model.YouthTaskStatus
import com.example.data.repository.AdminOperationsRepository
import com.example.data.repository.CommunityRepository
import com.example.data.repository.unwrapFirestoreError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class RealtimeActivityStats(
  val totalResidents: Int = 0,
  val verifiedResidents: Int = 0,
  val pendingVerifications: Int = 0,
  val rejectedVerifications: Int = 0,
  val karangTarunaCount: Int = 0,
  val totalEvents: Int = 0,
  val kerjaBaktiCount: Int = 0,
  val totalRsvpHadir: Int = 0,
  val totalMeetings: Int = 0,
  val pendingLetters: Int = 0,
  val approvedLetters: Int = 0,
  val rejectedLetters: Int = 0,
  val activeReports: Int = 0,
  val resolvedReports: Int = 0,
  val broadcastCount: Int = 0,
  val youthTasksOpen: Int = 0,
  val youthTasksDone: Int = 0,
  val patrolCheckinsCount: Int = 0,
  val galleryCount: Int = 0,
  val inventoryCount: Int = 0,
  val activePollCount: Int = 0,
)

data class ResidentDemographics(
  val totalFamilyMembers: Int = 0,
  val blockBreakdown: List<Pair<String, Int>> = emptyList(),
  val occupancyBreakdown: List<Pair<String, Int>> = emptyList(),
  val roleBreakdown: List<Pair<OrgRole, Int>> = emptyList(),
)

data class PortalSnapshot(
  val currentUserId: String,
  val isAdmin: Boolean,
  val adminViewMode: AdminViewMode,
  val myProfile: Resident?,
  val allResidents: List<Resident>,
  val admins: List<AdminUser>,
  val activityLogs: List<ActivityLog>,
  val demographics: ResidentDemographics,
  val events: List<CommunityEvent>,
  val rsvps: List<EventRsvp>,
  val meetings: List<MeetingMinute>,
  val broadcasts: List<BroadcastMessage>,
  val myLetters: List<LetterRequest>,
  val allLetters: List<LetterRequest>,
  val reports: List<CitizenReport>,
  val patrols: List<PatrolSchedule>,
  val patrolCheckins: List<PatrolCheckin>,
  val youthTasks: List<YouthTask>,
  val youthGalleries: List<YouthGalleryItem>,
  val youthInventories: List<YouthInventoryItem>,
  val youthPolls: List<YouthPoll>,
  val youthPollVotes: List<YouthPollVote>,
  val communitySettings: CommunitySettings?,
  val emergencyContacts: List<EmergencyContact>,
  val stats: RealtimeActivityStats,
) {
  val isPemudaMode: Boolean
    get() = if (isAdmin) {
      when (adminViewMode) {
        AdminViewMode.KETUA_PEMUDA -> true
        AdminViewMode.KETUA_RT -> false
        AdminViewMode.ADMIN_UTAMA -> myProfile?.roleEnum?.isYouthRole == true
      }
    } else {
      myProfile?.roleEnum?.isYouthRole == true
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainPortalViewModel(
  private val repository: CommunityRepository,
  private val adminRepository: AdminOperationsRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  private val _adminViewMode = MutableStateFlow(AdminViewMode.ADMIN_UTAMA)

  private val defaultEmergencyContacts = listOf(
    EmergencyContact(
      title = "Ketua RT 10",
      personName = "Pengurus Inti RT 10",
      phone = "0812-1010-0010",
      note = "Koordinasi warga, aduan lingkungan & surat pengantar",
    ),
    EmergencyContact(
      title = "Karang Taruna (Pemuda) RT 10",
      personName = "Koordinator Pemuda",
      phone = "0813-1010-2026",
      note = "Kerja bakti, ronda malam & kegiatan kepemudaan",
    ),
  )

  init {
    if (repository.isBootstrapAdminUser()) {
      viewModelScope.launch {
        repository.ensureBootstrapAdminRecord()
      }
    }
  }

  private val isAdminFlow: Flow<Boolean> =
    repository.observeMyAdminDoc(currentUserId)
      .map { adminDoc -> adminDoc != null || repository.isBootstrapAdminUser() }

  private val baseCommunityFlow = combine(
    isAdminFlow,
    repository.observeMyResidentProfile(currentUserId),
    repository.observeEvents(currentUserId),
    repository.observeEventRsvps(currentUserId),
    repository.observeMeetings(currentUserId),
  ) { isAdmin, profile, events, rsvps, meetings ->
    BaseCommunityBundle(isAdmin, profile, events, rsvps, meetings)
  }

  private val communicationsFlow = combine(
    repository.observeBroadcasts(currentUserId),
    repository.observeMyLetterRequests(currentUserId),
    repository.observeReports(currentUserId),
    repository.observePatrols(currentUserId),
    repository.observeCommunitySettings(currentUserId),
  ) { broadcasts, myLetters, reports, patrols, settings ->
    CommBundle(broadcasts, myLetters, reports, patrols, settings)
  }

  private val pemudaOpsFlow = combine(
    repository.observePatrolCheckins(currentUserId),
    repository.observeYouthTasks(currentUserId),
    repository.observeYouthGallery(currentUserId),
    repository.observeYouthInventories(currentUserId),
  ) { checkins, tasks, galleries, inventories ->
    PemudaOpsBundle(checkins, tasks, galleries, inventories)
  }

  private val youthEngagementFlow = combine(
    repository.observeYouthPolls(currentUserId),
    repository.observeYouthPollVotes(currentUserId),
    _adminViewMode,
  ) { polls, votes, viewMode ->
    YouthAndModeBundle(polls, votes, viewMode)
  }

  private val adminCollectionsFlow = isAdminFlow.flatMapLatest { isAdmin ->
    if (isAdmin) {
      combine(
        repository.observeAllResidents(currentUserId),
        repository.observeAllLetterRequests(currentUserId),
        adminRepository.observeAllAdmins(currentUserId),
        adminRepository.observeActivityLogs(currentUserId),
      ) { residents, letters, admins, logs ->
        AdminCollectionsBundle(residents, letters, admins, logs)
      }
    } else {
      flowOf(AdminCollectionsBundle())
    }
  }

  val portalState: StateFlow<UiState<PortalSnapshot>> =
    combine(
      baseCommunityFlow,
      communicationsFlow,
      pemudaOpsFlow,
      youthEngagementFlow,
      adminCollectionsFlow,
    ) { base, comm, pemudaOps, youthAndMode, adminData ->
      val allResidents = adminData.residents
      val allLetters = adminData.letters
      val lettersForStats = if (base.isAdmin) allLetters else comm.myLetters
      val settings = comm.settings

      val emergencyContacts = listOf(
        EmergencyContact(
          title = settings?.ketuaRtTitle?.takeIf { it.isNotBlank() } ?: defaultEmergencyContacts[0].title,
          personName = settings?.ketuaRtName?.takeIf { it.isNotBlank() } ?: defaultEmergencyContacts[0].personName,
          phone = settings?.ketuaRtPhone?.takeIf { it.isNotBlank() } ?: defaultEmergencyContacts[0].phone,
          note = settings?.ketuaRtNote?.takeIf { it.isNotBlank() } ?: defaultEmergencyContacts[0].note,
        ),
        EmergencyContact(
          title = settings?.karangTarunaTitle?.takeIf { it.isNotBlank() } ?: defaultEmergencyContacts[1].title,
          personName = settings?.karangTarunaName?.takeIf { it.isNotBlank() } ?: defaultEmergencyContacts[1].personName,
          phone = settings?.karangTarunaPhone?.takeIf { it.isNotBlank() } ?: defaultEmergencyContacts[1].phone,
          note = settings?.karangTarunaNote?.takeIf { it.isNotBlank() } ?: defaultEmergencyContacts[1].note,
        ),
      )

      val demographics = ResidentDemographics(
        totalFamilyMembers = allResidents.sumOf { it.familyCount.toInt().coerceAtLeast(1) },
        blockBreakdown = allResidents
          .groupBy { it.houseBlock.trim().ifEmpty { "Belum Diisi" } }
          .mapValues { it.value.size }
          .toList()
          .sortedByDescending { it.second },
        occupancyBreakdown = allResidents
          .groupBy { it.occupancyStatus.trim().ifEmpty { "Milik Sendiri" } }
          .mapValues { it.value.size }
          .toList()
          .sortedByDescending { it.second },
        roleBreakdown = OrgRole.entries.map { role ->
          role to allResidents.count { it.roleEnum == role }
        },
      )

      val stats = RealtimeActivityStats(
        totalResidents = allResidents.size,
        verifiedResidents = allResidents.count { it.statusEnum == VerificationStatus.VERIFIED },
        pendingVerifications = allResidents.count { it.statusEnum == VerificationStatus.PENDING },
        rejectedVerifications = allResidents.count { it.statusEnum == VerificationStatus.REJECTED },
        karangTarunaCount = allResidents.count { it.roleEnum.isYouthRole },
        totalEvents = base.events.size,
        kerjaBaktiCount = base.events.count { it.categoryEnum == EventCategory.KERJA_BAKTI },
        totalRsvpHadir = base.rsvps.count { it.status == "hadir" },
        totalMeetings = base.meetings.size,
        pendingLetters = lettersForStats.count { it.statusEnum == LetterStatus.PENDING },
        approvedLetters = lettersForStats.count { it.statusEnum == LetterStatus.APPROVED },
        rejectedLetters = lettersForStats.count { it.statusEnum == LetterStatus.REJECTED },
        activeReports = comm.reports.count { it.statusEnum != ReportStatus.SELESAI },
        resolvedReports = comm.reports.count { it.statusEnum == ReportStatus.SELESAI },
        broadcastCount = comm.broadcasts.size,
        youthTasksOpen = pemudaOps.tasks.count { it.statusEnum != YouthTaskStatus.SELESAI },
        youthTasksDone = pemudaOps.tasks.count { it.statusEnum == YouthTaskStatus.SELESAI },
        patrolCheckinsCount = pemudaOps.checkins.size,
        galleryCount = pemudaOps.galleries.size,
        inventoryCount = pemudaOps.inventories.size,
        activePollCount = youthAndMode.polls.count { it.active },
      )
      PortalSnapshot(
        currentUserId = currentUserId,
        isAdmin = base.isAdmin,
        adminViewMode = if (base.isAdmin) youthAndMode.viewMode else AdminViewMode.ADMIN_UTAMA,
        myProfile = base.profile,
        allResidents = allResidents,
        admins = adminData.admins,
        activityLogs = adminData.logs,
        demographics = demographics,
        events = base.events,
        rsvps = base.rsvps,
        meetings = base.meetings,
        broadcasts = comm.broadcasts,
        myLetters = comm.myLetters,
        allLetters = allLetters,
        reports = comm.reports,
        patrols = comm.patrols,
        patrolCheckins = pemudaOps.checkins,
        youthTasks = pemudaOps.tasks,
        youthGalleries = pemudaOps.galleries,
        youthInventories = pemudaOps.inventories,
        youthPolls = youthAndMode.polls,
        youthPollVotes = youthAndMode.votes,
        communitySettings = settings,
        emergencyContacts = emergencyContacts,
        stats = stats,
      )
    }
      .map<PortalSnapshot, UiState<PortalSnapshot>> { UiState.Success(it) }
      .flowOn(Dispatchers.Default)
      .distinctUntilChanged()
      .catch { error ->
        val rootError = unwrapFirestoreError(error)
        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat data komunitas RT 10."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  fun setAdminViewMode(mode: AdminViewMode) {
    _adminViewMode.value = mode
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun postFeedback(message: String) {
    _feedbackMessage.value = message
  }

  private fun launchAction(successMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = block()
      _isSubmitting.value = false
      _feedbackMessage.value =
        result.fold(
          onSuccess = { successMessage },
          onFailure = { it.localizedMessage ?: "Terjadi kesalahan saat menyimpan data." },
        )
    }
  }

  private fun currentActorName(): String =
    (portalState.value as? UiState.Success)?.data?.myProfile?.fullName?.takeIf { it.isNotBlank() }
      ?: "Pengurus RT 10"

  fun submitVerification(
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
  ) {
    launchAction("Profil dan data KTP berhasil dikirim untuk verifikasi pengurus RT 10.") {
      repository.submitResidentVerification(
        fullName = fullName,
        nik = nik,
        kkNumber = kkNumber,
        houseBlock = houseBlock,
        streetAddress = streetAddress,
        houseNumber = houseNumber,
        occupancyStatus = occupancyStatus,
        occupation = occupation,
        familyCount = familyCount,
        phone = phone,
        orgRole = orgRole,
        ktpPhotoBase64 = ktpPhotoBase64,
        isExistingProfile = isExistingProfile,
      )
    }
  }

  fun updateVerifiedProfile(
    houseBlock: String,
    streetAddress: String,
    houseNumber: String,
    occupancyStatus: String,
    occupation: String,
    familyCount: Int,
    phone: String,
  ) {
    launchAction("Profil warga, alamat, dan kontak berhasil diperbarui.") {
      repository.updateVerifiedProfile(
        houseBlock = houseBlock,
        streetAddress = streetAddress,
        houseNumber = houseNumber,
        occupancyStatus = occupancyStatus,
        occupation = occupation,
        familyCount = familyCount,
        phone = phone,
      )
    }
  }

  fun reviewVerification(
    residentUid: String,
    approve: Boolean,
    rejectionReason: String?,
    reviewerName: String,
    assignedRole: OrgRole? = null,
  ) {
    val msg = if (approve) "Identitas warga disetujui." else "Pengajuan dikembalikan untuk perbaikan."
    launchAction(msg) {
      repository.reviewResidentVerification(residentUid, approve, rejectionReason, reviewerName, assignedRole)
        .onSuccess {
          val roleText = assignedRole?.label ?: "Warga"
          val statusLabel = if (approve) "Menyetujui KTP ($roleText)" else "Menolak KTP"
          adminRepository.recordActivityLog(
            actorName = reviewerName,
            actorRole = "Admin Utama",
            actionType = "Verifikasi KTP",
            summary = "$statusLabel untuk UID $residentUid",
          )
        }
    }
  }

  fun assignLeadershipOrAdminRole(resident: Resident, newRole: OrgRole, grantAdmin: Boolean) {
    val actorName = currentActorName()
    launchAction("Jabatan ${resident.fullName} berhasil ditetapkan sebagai ${newRole.label}.") {
      adminRepository.assignLeadershipOrAdminRole(resident, newRole, grantAdmin, actorName)
    }
  }

  fun revokeAdminAccess(
    targetUid: String,
    targetEmail: String,
    targetName: String,
    resetRole: OrgRole,
  ) {
    val actorName = currentActorName()
    launchAction("Akses admin $targetName telah dicabut.") {
      adminRepository.revokeAdminAccess(targetUid, targetEmail, targetName, resetRole, actorName)
    }
  }

  fun toggleRsvp(
    event: CommunityEvent,
    residentName: String,
    status: String,
    existingRsvp: EventRsvp?,
  ) {
    val remove = existingRsvp != null && existingRsvp.status == status
    val msg =
      when {
        remove -> "Konfirmasi kehadiran dibatalkan."
        status == "hadir" -> "Kehadiran Anda tercatat untuk ${event.title}."
        else -> "Status izin tercatat untuk ${event.title}."
      }
    launchAction(msg) {
      repository.toggleEventRsvp(
        event = event,
        residentName = residentName,
        status = status,
        alreadyExists = existingRsvp != null,
        removeRsvp = remove,
      )
    }
  }

  fun createEvent(
    title: String,
    description: String,
    category: EventCategory,
    eventDateMillis: Long,
    timeLabel: String,
    location: String,
    picName: String,
  ) {
    val actorName = currentActorName()
    launchAction("Agenda berhasil ditambahkan ke kalender seluruh warga.") {
      repository.createEvent(title, description, category, eventDateMillis, timeLabel, location, picName)
        .onSuccess {
          adminRepository.recordActivityLog(actorName, "Admin Utama", "Tambah Agenda", "Menambahkan agenda: ${title.trim()}")
        }
    }
  }

  fun updateEvent(
    eventId: String,
    title: String,
    description: String,
    category: EventCategory,
    eventDateMillis: Long,
    timeLabel: String,
    location: String,
    picName: String,
  ) {
    val actorName = currentActorName()
    launchAction("Agenda berhasil diperbarui.") {
      adminRepository.updateEvent(eventId, title, description, category, eventDateMillis, timeLabel, location, picName, actorName)
    }
  }

  fun deleteEvent(eventId: String) {
    val actorName = currentActorName()
    launchAction("Agenda dihapus dari kalender.") {
      repository.deleteEvent(eventId).onSuccess {
        adminRepository.recordActivityLog(actorName, "Admin Utama", "Hapus Agenda", "Menghapus agenda ID $eventId")
      }
    }
  }

  fun createMeetingMinute(
    title: String,
    meetingType: MeetingType,
    meetingScope: MeetingScope,
    meetingDateMillis: Long,
    location: String,
    attendeesCount: Int,
    agendaSummary: String,
    decisions: String,
    actionItems: String,
    notulisName: String,
  ) {
    val actorName = currentActorName()
    launchAction("Notulen rapat berhasil diterbitkan untuk warga RT 10.") {
      repository.createMeetingMinute(
        title,
        meetingType,
        meetingScope,
        meetingDateMillis,
        location,
        attendeesCount,
        agendaSummary,
        decisions,
        actionItems,
        notulisName,
      ).onSuccess {
        adminRepository.recordActivityLog(actorName, "Admin Utama", "Tambah Notulen", "Menerbitkan notulen: ${title.trim()}")
      }
    }
  }

  fun updateMeetingMinute(
    meetingId: String,
    title: String,
    meetingType: MeetingType,
    meetingScope: MeetingScope,
    meetingDateMillis: Long,
    location: String,
    attendeesCount: Int,
    agendaSummary: String,
    decisions: String,
    actionItems: String,
    notulisName: String,
  ) {
    val actorName = currentActorName()
    launchAction("Notulen rapat berhasil diperbarui.") {
      adminRepository.updateMeetingMinute(
        meetingId,
        title,
        meetingType,
        meetingScope,
        meetingDateMillis,
        location,
        attendeesCount,
        agendaSummary,
        decisions,
        actionItems,
        notulisName,
        actorName,
      )
    }
  }

  fun deleteMeetingMinute(meetingId: String, title: String) {
    val actorName = currentActorName()
    launchAction("Notulen rapat dihapus.") {
      adminRepository.deleteMeetingMinute(meetingId, title, actorName)
    }
  }

  fun sendBroadcast(
    title: String,
    message: String,
    priority: BroadcastPriority,
    category: BroadcastCategory,
    authorName: String,
  ) {
    launchAction("Broadcast pengumuman berhasil dikirim ke seluruh warga.") {
      repository.createBroadcast(title, message, priority, category, authorName)
        .onSuccess {
          adminRepository.recordActivityLog(authorName, "Admin Utama", "Kirim Broadcast", "Menyiarkan: ${title.trim()}")
        }
    }
  }

  fun updateBroadcast(
    broadcastId: String,
    title: String,
    message: String,
    priority: BroadcastPriority,
    category: BroadcastCategory,
  ) {
    val actorName = currentActorName()
    launchAction("Broadcast berhasil diperbarui.") {
      adminRepository.updateBroadcast(broadcastId, title, message, priority, category, actorName)
    }
  }

  fun deleteBroadcast(broadcastId: String, title: String) {
    val actorName = currentActorName()
    launchAction("Broadcast dihapus.") {
      adminRepository.deleteBroadcast(broadcastId, title, actorName)
    }
  }

  fun submitLetterRequest(resident: Resident, letterType: String, purpose: String) {
    launchAction("Permohonan surat pengantar berhasil diajukan.") {
      repository.submitLetterRequest(resident, letterType, purpose)
    }
  }

  fun reviewLetterRequest(
    requestId: String,
    approve: Boolean,
    letterNumber: String,
    adminNote: String,
    reviewerName: String,
  ) {
    val msg = if (approve) "Surat pengantar disetujui." else "Surat pengantar ditolak."
    launchAction(msg) {
      repository.reviewLetterRequest(requestId, approve, letterNumber, adminNote, reviewerName)
        .onSuccess {
          val label = if (approve) "Menyetujui surat ($letterNumber)" else "Menolak permohonan surat"
          adminRepository.recordActivityLog(reviewerName, "Admin Utama", "Surat Pengantar", label)
        }
    }
  }

  fun submitCitizenReport(
    authorName: String,
    houseBlock: String,
    category: String,
    title: String,
    description: String,
    location: String,
  ) {
    launchAction("Laporan warga berhasil dikirim ke pengurus.") {
      repository.submitCitizenReport(authorName, houseBlock, category, title, description, location)
    }
  }

  fun updateReportStatus(reportId: String, status: ReportStatus, adminResponse: String) {
    val actorName = currentActorName()
    launchAction("Status laporan warga diperbarui.") {
      repository.updateReportStatus(reportId, status, adminResponse).onSuccess {
        adminRepository.recordActivityLog(actorName, "Admin Utama", "Tindak Lanjut Aduan", "Mengubah status aduan ke ${status.label}")
      }
    }
  }

  fun createPatrolSchedule(
    dayLabel: String,
    shiftTime: String,
    leaderName: String,
    membersSummary: String,
    postLocation: String,
  ) {
    val actorName = currentActorName()
    launchAction("Jadwal ronda berhasil ditambahkan.") {
      repository.createPatrolSchedule(dayLabel, shiftTime, leaderName, membersSummary, postLocation)
        .onSuccess {
          adminRepository.recordActivityLog(actorName, "Admin Utama", "Tambah Ronda", "Menambah jadwal ronda ${dayLabel.trim()}")
        }
    }
  }

  fun updatePatrolSchedule(
    patrolId: String,
    dayLabel: String,
    shiftTime: String,
    leaderName: String,
    membersSummary: String,
    postLocation: String,
  ) {
    val actorName = currentActorName()
    launchAction("Jadwal ronda berhasil diperbarui.") {
      adminRepository.updatePatrolSchedule(patrolId, dayLabel, shiftTime, leaderName, membersSummary, postLocation, actorName)
    }
  }

  fun deletePatrolSchedule(patrolId: String, dayLabel: String) {
    val actorName = currentActorName()
    launchAction("Jadwal ronda dihapus.") {
      adminRepository.deletePatrolSchedule(patrolId, dayLabel, actorName)
    }
  }

  fun saveCommunityGlobalSettings(
    ketuaRtName: String,
    ketuaRtPhone: String,
    ketuaRtNote: String,
    karangTarunaName: String,
    karangTarunaPhone: String,
    karangTarunaNote: String,
    rtIdentityTitle: String,
    secretariatAddress: String,
    pinnedAnnouncement: String,
    requireVerifiedForReport: Boolean,
    updatedBy: String,
  ) {
    launchAction("Pengaturan RT 10 & kontak darurat berhasil disimpan.") {
      adminRepository.saveCommunityGlobalSettings(
        ketuaRtName = ketuaRtName,
        ketuaRtPhone = ketuaRtPhone,
        ketuaRtNote = ketuaRtNote,
        karangTarunaName = karangTarunaName,
        karangTarunaPhone = karangTarunaPhone,
        karangTarunaNote = karangTarunaNote,
        rtIdentityTitle = rtIdentityTitle,
        secretariatAddress = secretariatAddress,
        pinnedAnnouncement = pinnedAnnouncement,
        requireVerifiedForReport = requireVerifiedForReport,
        updatedBy = updatedBy,
      )
    }
  }

  fun checkInPatrol(patrol: PatrolSchedule, residentName: String, note: String) {
    launchAction("Presensi ronda tercatat untuk ${patrol.dayLabel}.") {
      repository.checkInPatrol(patrol, residentName, note)
    }
  }

  fun createYouthTask(
    title: String,
    eventTitle: String,
    division: TaskDivision,
    description: String,
  ) {
    launchAction("Tugas pemuda berhasil ditambahkan ke papan kegiatan.") {
      repository.createYouthTask(title, eventTitle, division, description)
    }
  }

  fun updateYouthTaskProgress(
    taskId: String,
    newStatus: YouthTaskStatus,
    assigneeName: String,
  ) {
    val msg = when (newStatus) {
      YouthTaskStatus.DIKERJAKAN -> "Anda mengambil tugas kegiatan ini."
      YouthTaskStatus.SELESAI -> "Tugas ditandai selesai. Terima kasih kontribusinya!"
      YouthTaskStatus.TERBUKA -> "Tugas dibuka kembali agar dapat diambil anggota lain."
    }
    launchAction(msg) {
      repository.updateYouthTaskProgress(taskId, newStatus, assigneeName)
    }
  }

  fun deleteYouthTask(taskId: String) {
    launchAction("Tugas kegiatan dihapus.") {
      repository.deleteYouthTask(taskId)
    }
  }

  fun addYouthGalleryItem(
    title: String,
    caption: String,
    category: String,
    activityDateLabel: String,
    photoBase64: String,
    uploaderName: String,
  ) {
    launchAction("Foto dokumentasi kegiatan berhasil diunggah.") {
      repository.addYouthGalleryItem(title, caption, category, activityDateLabel, photoBase64, uploaderName)
    }
  }

  fun deleteYouthGalleryItem(itemId: String) {
    launchAction("Foto dokumentasi dihapus.") {
      repository.deleteYouthGalleryItem(itemId)
    }
  }

  fun createYouthInventoryItem(
    name: String,
    quantity: Int,
    condition: String,
  ) {
    launchAction("Peralatan baru berhasil ditambahkan ke inventaris Karang Taruna.") {
      repository.createYouthInventoryItem(name, quantity, condition)
    }
  }

  fun toggleBorrowInventory(
    item: YouthInventoryItem,
    borrowerName: String,
    borrowNote: String,
  ) {
    val msg = if (item.statusEnum.raw == "tersedia") {
      "Peminjaman ${item.name} tercatat."
    } else {
      "${item.name} telah dikembalikan ke inventaris."
    }
    launchAction(msg) {
      repository.toggleBorrowInventory(item, borrowerName, borrowNote)
    }
  }

  fun deleteYouthInventoryItem(itemId: String, name: String) {
    val actorName = currentActorName()
    launchAction("Peralatan inventaris dihapus.") {
      adminRepository.deleteYouthInventoryItem(itemId, name, actorName)
    }
  }

  fun createYouthPoll(
    question: String,
    optionA: String,
    optionB: String,
    optionC: String,
    authorName: String,
  ) {
    launchAction("Polling kegiatan pemuda berhasil diterbitkan.") {
      repository.createYouthPoll(question, optionA, optionB, optionC, authorName)
    }
  }

  fun castPollVote(
    pollId: String,
    selectedOption: String,
    voterName: String,
  ) {
    launchAction("Suara Anda berhasil disimpan.") {
      repository.castPollVote(pollId, selectedOption, voterName)
    }
  }

  fun togglePollActive(pollId: String, active: Boolean) {
    val msg = if (active) "Polling dibuka kembali." else "Polling telah ditutup."
    launchAction(msg) {
      repository.togglePollActive(pollId, active)
    }
  }

  fun deleteYouthPoll(pollId: String, question: String) {
    val actorName = currentActorName()
    launchAction("Polling dihapus.") {
      adminRepository.deleteYouthPoll(pollId, question, actorName)
    }
  }

  fun seedStarterData(adminName: String) {
    launchAction("Contoh jadwal kerja bakti, rapat, tugas pemuda, polling & inventaris berhasil dimuat.") {
      repository.seedInitialRt10Templates(adminName).onSuccess {
        adminRepository.recordActivityLog(adminName, "Admin Utama", "Muat Data Awal", "Memuat templat agenda, rapat, ronda, tugas & polling RT 10")
      }
    }
  }

  private data class BaseCommunityBundle(
    val isAdmin: Boolean,
    val profile: Resident?,
    val events: List<CommunityEvent>,
    val rsvps: List<EventRsvp>,
    val meetings: List<MeetingMinute>,
  )

  private data class CommBundle(
    val broadcasts: List<BroadcastMessage>,
    val myLetters: List<LetterRequest>,
    val reports: List<CitizenReport>,
    val patrols: List<PatrolSchedule>,
    val settings: CommunitySettings?,
  )

  private data class PemudaOpsBundle(
    val checkins: List<PatrolCheckin>,
    val tasks: List<YouthTask>,
    val galleries: List<YouthGalleryItem>,
    val inventories: List<YouthInventoryItem>,
  )

  private data class YouthAndModeBundle(
    val polls: List<YouthPoll>,
    val votes: List<YouthPollVote>,
    val viewMode: AdminViewMode,
  )

  private data class AdminCollectionsBundle(
    val residents: List<Resident> = emptyList(),
    val letters: List<LetterRequest> = emptyList(),
    val admins: List<AdminUser> = emptyList(),
    val logs: List<ActivityLog> = emptyList(),
  )
}
