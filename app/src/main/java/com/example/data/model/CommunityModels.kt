package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val COMMUNITY_RT10_ID = "rt10"
const val BOOTSTRAP_ADMIN_EMAIL = "oktafianjayawinatajesson@gmail.com"

enum class VerificationStatus(val raw: String, val label: String) {
  PENDING("pending", "Menunggu Verifikasi"),
  VERIFIED("verified", "Terverifikasi"),
  REJECTED("rejected", "Perlu Perbaikan");

  companion object {
    fun fromRaw(raw: String): VerificationStatus =
      entries.firstOrNull { it.raw == raw } ?: PENDING
  }
}

enum class OrgRole(val raw: String, val label: String) {
  WARGA("warga", "Warga RT 10"),
  KARANG_TARUNA("karang_taruna", "Karang Taruna"),
  KETUA_PEMUDA("ketua_pemuda", "Ketua Pemuda"),
  KETUA_RT("ketua_rt", "Ketua RT 10"),
  PENGURUS_RT("pengurus_rt", "Pengurus RT 10");

  val isYouthRole: Boolean
    get() = this == KARANG_TARUNA || this == KETUA_PEMUDA

  companion object {
    fun fromRaw(raw: String): OrgRole =
      entries.firstOrNull { it.raw == raw } ?: WARGA
  }
}

enum class AdminViewMode(val label: String, val subtitle: String) {
  ADMIN_UTAMA("Admin Utama", "Kendali penuh pengurus, KTP, struktur jabatan, audit & pengaturan"),
  KETUA_PEMUDA("Sisi Ketua Pemuda", "Pantau tampilan Pemuda Karang Taruna, tugas, polling & inventaris"),
  KETUA_RT("Sisi Ketua RT 10", "Pantau tampilan layanan warga, notulen umum, surat & aduan"),
}

enum class EventCategory(val raw: String, val label: String) {
  KERJA_BAKTI("kerja_bakti", "Kerja Bakti"),
  RAPAT("rapat", "Rapat"),
  KARANG_TARUNA("karang_taruna", "Karang Taruna"),
  RONDA("ronda", "Ronda / Keamanan");

  companion object {
    fun fromRaw(raw: String): EventCategory =
      entries.firstOrNull { it.raw == raw } ?: KERJA_BAKTI
  }
}

enum class MeetingType(val raw: String, val label: String) {
  MINGGUAN("mingguan", "Rapat Mingguan"),
  BULANAN("bulanan", "Rapat Bulanan");

  companion object {
    fun fromRaw(raw: String): MeetingType =
      entries.firstOrNull { it.raw == raw } ?: MINGGUAN
  }
}

enum class MeetingScope(val raw: String, val label: String) {
  PEMUDA("pemuda", "Internal Pemuda"),
  UMUM("umum", "Umum RT 10");

  companion object {
    fun fromRaw(raw: String): MeetingScope =
      entries.firstOrNull { it.raw == raw } ?: UMUM
  }
}

enum class BroadcastPriority(val raw: String, val label: String) {
  INFO("info", "Info"),
  PENTING("penting", "Penting"),
  DARURAT("darurat", "Darurat");

  companion object {
    fun fromRaw(raw: String): BroadcastPriority =
      entries.firstOrNull { it.raw == raw } ?: INFO
  }
}

enum class BroadcastCategory(val raw: String, val label: String) {
  KERJA_BAKTI("kerja_bakti", "Kerja Bakti"),
  RAPAT("rapat", "Rapat"),
  KEAMANAN("keamanan", "Keamanan"),
  KARANG_TARUNA("karang_taruna", "Karang Taruna"),
  UMUM("umum", "Umum");

  companion object {
    fun fromRaw(raw: String): BroadcastCategory =
      entries.firstOrNull { it.raw == raw } ?: UMUM
  }
}

enum class LetterStatus(val raw: String, val label: String) {
  PENDING("pending", "Menunggu Persetujuan"),
  APPROVED("approved", "Disetujui"),
  REJECTED("rejected", "Ditolak");

  companion object {
    fun fromRaw(raw: String): LetterStatus =
      entries.firstOrNull { it.raw == raw } ?: PENDING
  }
}

enum class ReportStatus(val raw: String, val label: String) {
  BARU("baru", "Baru"),
  DIPROSES("diproses", "Ditindaklanjuti"),
  SELESAI("selesai", "Selesai");

  companion object {
    fun fromRaw(raw: String): ReportStatus =
      entries.firstOrNull { it.raw == raw } ?: BARU
  }
}

enum class TaskDivision(val label: String) {
  PERLENGKAPAN("Perlengkapan"),
  DOKUMENTASI("Dokumentasi"),
  LAPANGAN("Lapangan"),
  KONSUMSI("Konsumsi"),
  KEAMANAN("Keamanan");

  companion object {
    fun fromRaw(raw: String): TaskDivision =
      entries.firstOrNull { it.label == raw } ?: LAPANGAN
  }
}

enum class YouthTaskStatus(val raw: String, val label: String) {
  TERBUKA("terbuka", "Terbuka"),
  DIKERJAKAN("dikerjakan", "Dikerjakan"),
  SELESAI("selesai", "Selesai");

  companion object {
    fun fromRaw(raw: String): YouthTaskStatus =
      entries.firstOrNull { it.raw == raw } ?: TERBUKA
  }
}

enum class InventoryStatus(val raw: String, val label: String) {
  TERSEDIA("tersedia", "Tersedia"),
  DIPINJAM("dipinjam", "Sedang Dipinjam");

  companion object {
    fun fromRaw(raw: String): InventoryStatus =
      entries.firstOrNull { it.raw == raw } ?: TERSEDIA
  }
}

@Keep
@IgnoreExtraProperties
data class AdminUser(
  @DocumentId val id: String = "",
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val roleTitle: String = "Pengurus RT 10",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunitySettings(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val ketuaRtTitle: String = "Ketua RT 10",
  val ketuaRtName: String = "Pengurus Inti RT 10",
  val ketuaRtPhone: String = "0812-1010-0010",
  val ketuaRtNote: String = "Koordinasi warga, aduan lingkungan & surat pengantar",
  val karangTarunaTitle: String = "Karang Taruna (Pemuda) RT 10",
  val karangTarunaName: String = "Koordinator Pemuda",
  val karangTarunaPhone: String = "0813-1010-2026",
  val karangTarunaNote: String = "Kerja bakti, ronda malam & kegiatan kepemudaan",
  val rtIdentityTitle: String = "RT 10 • Guyub Rukun",
  val secretariatAddress: String = "Balai Warga RT 10",
  val pinnedAnnouncement: String = "",
  val requireVerifiedForReport: Boolean = false,
  val updatedBy: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Resident(
  @DocumentId val id: String = "",
  val userId: String = "",
  val fullName: String = "",
  val email: String = "",
  val nik: String = "",
  val kkNumber: String = "",
  val houseBlock: String = "",
  val streetAddress: String = "",
  val houseNumber: String = "",
  val occupancyStatus: String = "Milik Sendiri",
  val occupation: String = "",
  val familyCount: Long = 1L,
  val phone: String = "",
  val orgRole: String = OrgRole.WARGA.raw,
  val verificationStatus: String = VerificationStatus.PENDING.raw,
  val ktpPhotoBase64: String? = null,
  val rejectionReason: String? = null,
  val verifiedBy: String? = null,
  val communityId: String = COMMUNITY_RT10_ID,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: VerificationStatus
    get() = VerificationStatus.fromRaw(verificationStatus)

  val roleEnum: OrgRole
    get() = OrgRole.fromRaw(orgRole)

  val fullAddressLabel: String
    get() {
      val parts = buildList {
        if (streetAddress.isNotBlank()) add(streetAddress.trim())
        if (houseBlock.isNotBlank()) add(houseBlock.trim())
        if (houseNumber.isNotBlank()) add("No. ${houseNumber.trim()}")
      }
      return if (parts.isEmpty()) "RT 10" else parts.joinToString(", ")
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityEvent(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val published: Boolean = true,
  val title: String = "",
  val description: String = "",
  val category: String = EventCategory.KERJA_BAKTI.raw,
  val eventDateMillis: Long = 0L,
  val timeLabel: String = "",
  val location: String = "",
  val picName: String = "",
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val categoryEnum: EventCategory
    get() = EventCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class EventRsvp(
  @DocumentId val id: String = "",
  val eventId: String = "",
  val userId: String = "",
  val residentName: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val status: String = "hadir",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MeetingMinute(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val published: Boolean = true,
  val title: String = "",
  val meetingType: String = MeetingType.MINGGUAN.raw,
  val meetingScope: String = MeetingScope.UMUM.raw,
  val meetingDateMillis: Long = 0L,
  val location: String = "",
  val attendeesCount: Long = 0L,
  val agendaSummary: String = "",
  val decisions: String = "",
  val actionItems: String = "",
  val notulisName: String = "",
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val typeEnum: MeetingType
    get() = MeetingType.fromRaw(meetingType)

  val scopeEnum: MeetingScope
    get() = MeetingScope.fromRaw(meetingScope)
}

@Keep
@IgnoreExtraProperties
data class BroadcastMessage(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val published: Boolean = true,
  val title: String = "",
  val message: String = "",
  val priority: String = BroadcastPriority.INFO.raw,
  val category: String = BroadcastCategory.UMUM.raw,
  val authorName: String = "",
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  val priorityEnum: BroadcastPriority
    get() = BroadcastPriority.fromRaw(priority)

  val categoryEnum: BroadcastCategory
    get() = BroadcastCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class LetterRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val residentName: String = "",
  val houseBlock: String = "",
  val letterType: String = "",
  val purpose: String = "",
  val status: String = LetterStatus.PENDING.raw,
  val letterNumber: String? = null,
  val adminNote: String? = null,
  val reviewedBy: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: LetterStatus
    get() = LetterStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class CitizenReport(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val userId: String = "",
  val authorName: String = "",
  val houseBlock: String = "",
  val category: String = "Fasilitas",
  val title: String = "",
  val description: String = "",
  val location: String = "",
  val status: String = ReportStatus.BARU.raw,
  val adminResponse: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: ReportStatus
    get() = ReportStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class PatrolSchedule(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val published: Boolean = true,
  val dayLabel: String = "",
  val shiftTime: String = "",
  val leaderName: String = "",
  val membersSummary: String = "",
  val postLocation: String = "",
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PatrolCheckin(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val patrolId: String = "",
  val dayLabel: String = "",
  val userId: String = "",
  val residentName: String = "",
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class YouthTask(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val title: String = "",
  val eventTitle: String = "",
  val division: String = TaskDivision.LAPANGAN.label,
  val description: String = "",
  val status: String = YouthTaskStatus.TERBUKA.raw,
  val assigneeUid: String = "",
  val assigneeName: String = "",
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: YouthTaskStatus
    get() = YouthTaskStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class YouthGalleryItem(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val title: String = "",
  val caption: String = "",
  val category: String = "Karang Taruna",
  val activityDateLabel: String = "",
  val photoBase64: String = "",
  val uploaderUid: String = "",
  val uploaderName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class YouthInventoryItem(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val name: String = "",
  val quantity: Long = 1L,
  val condition: String = "Baik",
  val status: String = InventoryStatus.TERSEDIA.raw,
  val borrowerUid: String = "",
  val borrowerName: String = "",
  val borrowNote: String = "",
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: InventoryStatus
    get() = InventoryStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class YouthPoll(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val question: String = "",
  val optionA: String = "",
  val optionB: String = "",
  val optionC: String = "",
  val active: Boolean = true,
  val authorName: String = "",
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class YouthPollVote(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val pollId: String = "",
  val userId: String = "",
  val voterName: String = "",
  val selectedOption: String = "A",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
  @DocumentId val id: String = "",
  val communityId: String = COMMUNITY_RT10_ID,
  val actorUid: String = "",
  val actorName: String = "",
  val actorRole: String = "",
  val actionType: String = "",
  val summary: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class EmergencyContact(
  val title: String,
  val personName: String,
  val phone: String,
  val note: String,
)

