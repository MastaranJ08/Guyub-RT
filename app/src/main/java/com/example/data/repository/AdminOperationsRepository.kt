package com.example.data.repository

import com.example.data.model.ActivityLog
import com.example.data.model.AdminUser
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.BroadcastCategory
import com.example.data.model.BroadcastPriority
import com.example.data.model.COMMUNITY_RT10_ID
import com.example.data.model.EventCategory
import com.example.data.model.MeetingScope
import com.example.data.model.MeetingType
import com.example.data.model.OrgRole
import com.example.data.model.Resident
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminOperationsRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")

  private fun <T> Flow<T>.logAndRethrow(uid: String, operation: OperationType, path: String): Flow<T> =
    flowOn(Dispatchers.Default)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
          handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
      }

  fun observeAllAdmins(uid: String): Flow<List<AdminUser>> = flow {
    requireUserId()
    val path = "admins"
    emitAll(
      db.collection("admins")
        .snapshots()
        .map { snap ->
          snap.toObjects(AdminUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.displayName.lowercase() }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeActivityLogs(uid: String): Flow<List<ActivityLog>> = flow {
    requireUserId()
    val path = "activity_logs"
    emitAll(
      db.collection("activity_logs")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  suspend fun recordActivityLog(
    actorName: String,
    actorRole: String,
    actionType: String,
    summary: String,
  ) {
    val uid = auth.currentUser?.uid ?: return
    val id = "log_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    try {
      db.collection("activity_logs").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "actorUid" to uid,
          "actorName" to actorName.trim().take(80).ifEmpty { "Pengurus RT 10" },
          "actorRole" to actorRole.trim().take(60).ifEmpty { "Admin Utama" },
          "actionType" to actionType.trim().take(50).ifEmpty { "Aksi Pengurus" },
          "summary" to summary.trim().take(300).ifEmpty { "Pembaruan data RT 10" },
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "activity_logs/$id")
    }
  }

  suspend fun assignLeadershipOrAdminRole(
    resident: Resident,
    newRole: OrgRole,
    grantAdmin: Boolean,
    actorName: String,
  ): Result<Unit> {
    val path = "residents/${resident.userId}"
    return try {
      requireUserId()
      db.collection("residents").document(resident.userId).update(
        mapOf(
          "orgRole" to newRole.raw,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      if (grantAdmin) {
        val existingAdmin = db.collection("admins").document(resident.userId).get().await()
        if (existingAdmin.exists()) {
          db.collection("admins").document(resident.userId).update(
            mapOf(
              "email" to resident.email.take(120),
              "displayName" to resident.fullName.take(80),
              "roleTitle" to newRole.label.take(50),
            )
          ).await()
        } else {
          db.collection("admins").document(resident.userId).set(
            mapOf(
              "uid" to resident.userId,
              "email" to resident.email.take(120),
              "displayName" to resident.fullName.take(80),
              "roleTitle" to newRole.label.take(50),
              "createdAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }
      val aksesLabel = if (grantAdmin) " + akses Admin" else ""
      recordActivityLog(
        actorName = actorName,
        actorRole = "Admin Utama",
        actionType = "Jabatan Pengurus",
        summary = "Menetapkan ${resident.fullName} sebagai ${newRole.label}$aksesLabel",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun revokeAdminAccess(
    targetUid: String,
    targetEmail: String,
    targetName: String,
    resetRole: OrgRole,
    actorName: String,
  ): Result<Unit> {
    val path = "admins/$targetUid"
    return try {
      val currentUid = requireUserId()
      require(targetUid != currentUid) { "Anda tidak dapat mencabut akses akun Anda sendiri." }
      require(!targetEmail.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
        "Admin Utama pendiri tidak dapat dicabut aksesnya."
      }
      val residentRef = db.collection("residents").document(targetUid)
      if (residentRef.get().await().exists()) {
        residentRef.update(
          mapOf(
            "orgRole" to resetRole.raw,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      db.collection("admins").document(targetUid).delete().await()
      recordActivityLog(
        actorName = actorName,
        actorRole = "Admin Utama",
        actionType = "Cabut Jabatan",
        summary = "Mencabut akses admin $targetName (${resetRole.label})",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun saveCommunityGlobalSettings(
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
  ): Result<Unit> {
    val path = "community_settings/$COMMUNITY_RT10_ID"
    return try {
      requireUserId()
      val kName = ketuaRtName.trim()
      val kPhone = ketuaRtPhone.trim()
      val kNote = ketuaRtNote.trim()
      val pName = karangTarunaName.trim()
      val pPhone = karangTarunaPhone.trim()
      val pNote = karangTarunaNote.trim()
      require(kName.length in 2..80 && kPhone.length in 4..25) { "Nama & nomor Ketua RT 10 wajib valid." }
      require(pName.length in 2..80 && pPhone.length in 4..25) { "Nama & nomor Karang Taruna wajib valid." }

      val ref = db.collection("community_settings").document(COMMUNITY_RT10_ID)
      val exists = ref.get().await().exists()
      val data = mapOf(
        "ketuaRtTitle" to "Ketua RT 10",
        "ketuaRtName" to kName,
        "ketuaRtPhone" to kPhone,
        "ketuaRtNote" to kNote.ifEmpty { "Koordinasi warga & surat pengantar" }.take(120),
        "karangTarunaTitle" to "Karang Taruna (Pemuda) RT 10",
        "karangTarunaName" to pName,
        "karangTarunaPhone" to pPhone,
        "karangTarunaNote" to pNote.ifEmpty { "Kerja bakti, ronda & kegiatan pemuda" }.take(120),
        "rtIdentityTitle" to rtIdentityTitle.trim().ifEmpty { "RT 10 • Guyub Rukun" }.take(100),
        "secretariatAddress" to secretariatAddress.trim().ifEmpty { "Balai Warga RT 10" }.take(160),
        "pinnedAnnouncement" to pinnedAnnouncement.trim().take(400),
        "requireVerifiedForReport" to requireVerifiedForReport,
        "updatedBy" to updatedBy.trim().take(80).ifEmpty { "Pengurus RT 10" },
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!exists) {
        ref.set(data + ("communityId" to COMMUNITY_RT10_ID)).await()
      } else {
        ref.update(data).await()
      }
      recordActivityLog(
        actorName = updatedBy,
        actorRole = "Admin Utama",
        actionType = "Pengaturan RT",
        summary = "Memperbarui identitas RT, kontak darurat, pengumuman tersemat & kebijakan aduan",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateEvent(
    eventId: String,
    title: String,
    description: String,
    category: EventCategory,
    eventDateMillis: Long,
    timeLabel: String,
    location: String,
    picName: String,
    actorName: String,
  ): Result<Unit> {
    val path = "events/$eventId"
    return try {
      requireUserId()
      val t = title.trim()
      val d = description.trim()
      val time = timeLabel.trim()
      val loc = location.trim()
      val pic = picName.trim()
      require(t.length in 3..100) { "Judul agenda harus 3-100 karakter." }
      require(d.length in 1..600) { "Deskripsi agenda wajib diisi." }
      require(eventDateMillis > 0L) { "Tanggal kegiatan tidak valid." }
      require(time.length in 1..40) { "Waktu kegiatan wajib diisi." }
      require(loc.length in 2..120) { "Lokasi kegiatan wajib diisi." }
      require(pic.length in 2..80) { "Penanggung jawab wajib diisi." }
      db.collection("events").document(eventId).update(
        mapOf(
          "published" to true,
          "title" to t,
          "description" to d,
          "category" to category.raw,
          "eventDateMillis" to eventDateMillis,
          "timeLabel" to time,
          "location" to loc,
          "picName" to pic,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      recordActivityLog(actorName, "Admin Utama", "Edit Agenda", "Memperbarui agenda: $t")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateMeetingMinute(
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
    actorName: String,
  ): Result<Unit> {
    val path = "meetings/$meetingId"
    return try {
      requireUserId()
      val t = title.trim()
      require(t.length in 3..120) { "Judul rapat harus 3-120 karakter." }
      require(location.trim().length in 2..100) { "Lokasi rapat wajib diisi." }
      require(attendeesCount in 0..1000) { "Jumlah peserta tidak valid." }
      require(agendaSummary.trim().length in 3..1000) { "Agenda rapat minimal 3 karakter." }
      require(decisions.trim().length in 3..1500) { "Hasil keputusan rapat minimal 3 karakter." }
      require(actionItems.trim().length in 1..1000) { "Tindak lanjut wajib diisi." }
      require(notulisName.trim().length in 2..80) { "Nama notulis wajib diisi." }
      db.collection("meetings").document(meetingId).update(
        mapOf(
          "published" to true,
          "title" to t,
          "meetingType" to meetingType.raw,
          "meetingScope" to meetingScope.raw,
          "meetingDateMillis" to meetingDateMillis,
          "location" to location.trim(),
          "attendeesCount" to attendeesCount,
          "agendaSummary" to agendaSummary.trim(),
          "decisions" to decisions.trim(),
          "actionItems" to actionItems.trim(),
          "notulisName" to notulisName.trim(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      recordActivityLog(actorName, "Admin Utama", "Edit Notulen", "Memperbarui notulen rapat: $t")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteMeetingMinute(meetingId: String, title: String, actorName: String): Result<Unit> {
    val path = "meetings/$meetingId"
    return try {
      requireUserId()
      db.collection("meetings").document(meetingId).delete().await()
      recordActivityLog(actorName, "Admin Utama", "Hapus Notulen", "Menghapus notulen: $title")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateBroadcast(
    broadcastId: String,
    title: String,
    message: String,
    priority: BroadcastPriority,
    category: BroadcastCategory,
    actorName: String,
  ): Result<Unit> {
    val path = "broadcasts/$broadcastId"
    return try {
      requireUserId()
      val t = title.trim()
      val m = message.trim()
      require(t.length in 3..120) { "Judul pengumuman harus 3-120 karakter." }
      require(m.length in 3..1000) { "Isi pengumuman minimal 3 karakter." }
      db.collection("broadcasts").document(broadcastId).update(
        mapOf(
          "published" to true,
          "title" to t,
          "message" to m,
          "priority" to priority.raw,
          "category" to category.raw,
        )
      ).await()
      recordActivityLog(actorName, "Admin Utama", "Edit Broadcast", "Memperbarui siaran: $t")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteBroadcast(broadcastId: String, title: String, actorName: String): Result<Unit> {
    val path = "broadcasts/$broadcastId"
    return try {
      requireUserId()
      db.collection("broadcasts").document(broadcastId).delete().await()
      recordActivityLog(actorName, "Admin Utama", "Hapus Broadcast", "Menghapus broadcast: $title")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePatrolSchedule(
    patrolId: String,
    dayLabel: String,
    shiftTime: String,
    leaderName: String,
    membersSummary: String,
    postLocation: String,
    actorName: String,
  ): Result<Unit> {
    val path = "patrols/$patrolId"
    return try {
      requireUserId()
      val day = dayLabel.trim()
      require(day.length in 2..40) { "Hari ronda wajib diisi." }
      require(shiftTime.trim().length in 2..40) { "Jam shift ronda wajib diisi." }
      require(leaderName.trim().length in 2..80) { "Koordinator regu wajib diisi." }
      require(membersSummary.trim().length in 2..300) { "Daftar anggota ronda wajib diisi." }
      require(postLocation.trim().length in 2..100) { "Lokasi pos ronda wajib diisi." }
      db.collection("patrols").document(patrolId).update(
        mapOf(
          "published" to true,
          "dayLabel" to day,
          "shiftTime" to shiftTime.trim(),
          "leaderName" to leaderName.trim(),
          "membersSummary" to membersSummary.trim(),
          "postLocation" to postLocation.trim(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      recordActivityLog(actorName, "Admin Utama", "Edit Ronda", "Memperbarui jadwal ronda: $day")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePatrolSchedule(patrolId: String, dayLabel: String, actorName: String): Result<Unit> {
    val path = "patrols/$patrolId"
    return try {
      requireUserId()
      db.collection("patrols").document(patrolId).delete().await()
      recordActivityLog(actorName, "Admin Utama", "Hapus Ronda", "Menghapus jadwal ronda: $dayLabel")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteYouthInventoryItem(itemId: String, name: String, actorName: String): Result<Unit> {
    val path = "youth_inventories/$itemId"
    return try {
      requireUserId()
      db.collection("youth_inventories").document(itemId).delete().await()
      recordActivityLog(actorName, "Admin Utama", "Moderasi Inventaris", "Menghapus inventaris: $name")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteYouthPoll(pollId: String, question: String, actorName: String): Result<Unit> {
    val path = "youth_polls/$pollId"
    return try {
      requireUserId()
      db.collection("youth_polls").document(pollId).delete().await()
      recordActivityLog(actorName, "Admin Utama", "Moderasi Polling", "Menghapus polling: $question")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
