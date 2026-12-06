package com.example.data.repository

import com.example.data.model.AdminUser
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.BroadcastCategory
import com.example.data.model.BroadcastMessage
import com.example.data.model.BroadcastPriority
import com.example.data.model.COMMUNITY_RT10_ID
import com.example.data.model.CitizenReport
import com.example.data.model.CommunityEvent
import com.example.data.model.CommunitySettings
import com.example.data.model.EventCategory
import com.example.data.model.EventRsvp
import com.example.data.model.InventoryStatus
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
import java.util.Calendar
import java.util.UUID

class CommunityRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")

  fun isBootstrapAdminUser(): Boolean {
    val user = auth.currentUser ?: return false
    return user.isEmailVerified && user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
  }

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

  fun observeMyAdminDoc(uid: String): Flow<AdminUser?> = flow {
    val currentUid = requireUserId()
    check(currentUid == uid) { "Session user mismatch." }
    val path = "admins/$uid"
    emitAll(
      db.collection("admins").document(uid)
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(AdminUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .logAndRethrow(uid, OperationType.GET, path)
    )
  }

  fun observeMyResidentProfile(uid: String): Flow<Resident?> = flow {
    val currentUid = requireUserId()
    check(currentUid == uid) { "Session user mismatch." }
    val path = "residents/$uid"
    emitAll(
      db.collection("residents").document(uid)
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(Resident::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .logAndRethrow(uid, OperationType.GET, path)
    )
  }

  fun observeAllResidents(uid: String): Flow<List<Resident>> = flow {
    requireUserId()
    val path = "residents"
    emitAll(
      db.collection("residents")
        .snapshots()
        .map { snap ->
          snap.toObjects(Resident::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeEvents(uid: String): Flow<List<CommunityEvent>> = flow {
    requireUserId()
    val path = "events"
    emitAll(
      db.collection("events")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(CommunityEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.eventDateMillis }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeEventRsvps(uid: String): Flow<List<EventRsvp>> = flow {
    requireUserId()
    val path = "event_rsvps"
    emitAll(
      db.collection("event_rsvps")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(EventRsvp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeMeetings(uid: String): Flow<List<MeetingMinute>> = flow {
    requireUserId()
    val path = "meetings"
    emitAll(
      db.collection("meetings")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(MeetingMinute::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.meetingDateMillis }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeBroadcasts(uid: String): Flow<List<BroadcastMessage>> = flow {
    requireUserId()
    val path = "broadcasts"
    emitAll(
      db.collection("broadcasts")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(BroadcastMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeMyLetterRequests(uid: String): Flow<List<LetterRequest>> = flow {
    requireUserId()
    val path = "letter_requests"
    emitAll(
      db.collection("letter_requests")
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(LetterRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeAllLetterRequests(uid: String): Flow<List<LetterRequest>> = flow {
    requireUserId()
    val path = "letter_requests"
    emitAll(
      db.collection("letter_requests")
        .snapshots()
        .map { snap ->
          snap.toObjects(LetterRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeReports(uid: String): Flow<List<CitizenReport>> = flow {
    requireUserId()
    val path = "reports"
    emitAll(
      db.collection("reports")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(CitizenReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observePatrols(uid: String): Flow<List<PatrolSchedule>> = flow {
    requireUserId()
    val path = "patrols"
    emitAll(
      db.collection("patrols")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(PatrolSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeCommunitySettings(uid: String): Flow<CommunitySettings?> = flow {
    requireUserId()
    val path = "community_settings/$COMMUNITY_RT10_ID"
    emitAll(
      db.collection("community_settings").document(COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(CommunitySettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .logAndRethrow(uid, OperationType.GET, path)
    )
  }

  fun observePatrolCheckins(uid: String): Flow<List<PatrolCheckin>> = flow {
    requireUserId()
    val path = "patrol_checkins"
    emitAll(
      db.collection("patrol_checkins")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(PatrolCheckin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeYouthTasks(uid: String): Flow<List<YouthTask>> = flow {
    requireUserId()
    val path = "youth_tasks"
    emitAll(
      db.collection("youth_tasks")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(YouthTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeYouthGallery(uid: String): Flow<List<YouthGalleryItem>> = flow {
    requireUserId()
    val path = "youth_galleries"
    emitAll(
      db.collection("youth_galleries")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(YouthGalleryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeYouthInventories(uid: String): Flow<List<YouthInventoryItem>> = flow {
    requireUserId()
    val path = "youth_inventories"
    emitAll(
      db.collection("youth_inventories")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(YouthInventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name.lowercase() }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeYouthPolls(uid: String): Flow<List<YouthPoll>> = flow {
    requireUserId()
    val path = "youth_polls"
    emitAll(
      db.collection("youth_polls")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(YouthPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  fun observeYouthPollVotes(uid: String): Flow<List<YouthPollVote>> = flow {
    requireUserId()
    val path = "youth_poll_votes"
    emitAll(
      db.collection("youth_poll_votes")
        .whereEqualTo("communityId", COMMUNITY_RT10_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(YouthPollVote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  suspend fun ensureBootstrapAdminRecord(): Result<Unit> {
    val user = auth.currentUser ?: return Result.success(Unit)
    if (!isBootstrapAdminUser()) return Result.success(Unit)
    val path = "admins/${user.uid}"
    return try {
      val ref = db.collection("admins").document(user.uid)
      val snap = ref.get().await()
      if (!snap.exists()) {
        val displayName = (user.displayName?.takeIf { it.length >= 2 } ?: "Ketua Karang Taruna RT 10").take(80)
        ref.set(
          mapOf(
            "uid" to user.uid,
            "email" to (user.email ?: BOOTSTRAP_ADMIN_EMAIL),
            "displayName" to displayName,
            "roleTitle" to "Ketua Karang Taruna / Admin",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun submitResidentVerification(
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
  ): Result<Unit> {
    var path = "residents"
    return try {
      val user = auth.currentUser ?: error("Silakan masuk dengan Google terlebih dahulu.")
      val uid = user.uid
      path = "residents/$uid"

      val trimmedName = fullName.trim()
      val trimmedNik = nik.trim()
      val trimmedKk = kkNumber.trim()
      val trimmedBlock = houseBlock.trim()
      val trimmedStreet = streetAddress.trim().take(150)
      val trimmedHouseNo = houseNumber.trim().take(30)
      val trimmedOccupancy = occupancyStatus.trim().ifEmpty { "Milik Sendiri" }.take(40)
      val trimmedOccupation = occupation.trim().take(80)
      val safeFamilyCount = familyCount.coerceIn(1, 25)
      val trimmedPhone = phone.trim()

      require(trimmedName.length in 2..80) { "Nama lengkap harus 2-80 karakter." }
      require(trimmedNik.length in 8..20) { "NIK harus 8-20 digit sesuai KTP." }
      require(trimmedKk.length in 8..20) { "Nomor KK harus 8-20 digit." }
      require(trimmedBlock.length in 1..60) { "Blok / Gang rumah wajib diisi." }
      require(trimmedPhone.length in 6..20) { "Nomor HP/WhatsApp harus 6-20 digit." }
      if (ktpPhotoBase64 != null) {
        require(ktpPhotoBase64.length <= 450_000) { "Ukuran foto KTP melebihi batas aman." }
      }

      val safeRole =
        if (orgRole == OrgRole.KARANG_TARUNA) OrgRole.KARANG_TARUNA.raw else OrgRole.WARGA.raw

      val docRef = db.collection("residents").document(uid)
      if (!isExistingProfile) {
        val payload =
          mapOf(
            "userId" to uid,
            "fullName" to trimmedName,
            "email" to (user.email ?: "warga@rt10.id"),
            "nik" to trimmedNik,
            "kkNumber" to trimmedKk,
            "houseBlock" to trimmedBlock,
            "streetAddress" to trimmedStreet,
            "houseNumber" to trimmedHouseNo,
            "occupancyStatus" to trimmedOccupancy,
            "occupation" to trimmedOccupation,
            "familyCount" to safeFamilyCount,
            "phone" to trimmedPhone,
            "orgRole" to safeRole,
            "verificationStatus" to VerificationStatus.PENDING.raw,
            "ktpPhotoBase64" to ktpPhotoBase64,
            "communityId" to COMMUNITY_RT10_ID,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf(
            "fullName" to trimmedName,
            "nik" to trimmedNik,
            "kkNumber" to trimmedKk,
            "houseBlock" to trimmedBlock,
            "streetAddress" to trimmedStreet,
            "houseNumber" to trimmedHouseNo,
            "occupancyStatus" to trimmedOccupancy,
            "occupation" to trimmedOccupation,
            "familyCount" to safeFamilyCount,
            "phone" to trimmedPhone,
            "ktpPhotoBase64" to ktpPhotoBase64,
            "orgRole" to safeRole,
            "verificationStatus" to VerificationStatus.PENDING.raw,
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateVerifiedProfile(
    houseBlock: String,
    streetAddress: String,
    houseNumber: String,
    occupancyStatus: String,
    occupation: String,
    familyCount: Int,
    phone: String,
  ): Result<Unit> {
    var path = "residents"
    return try {
      val uid = requireUserId()
      path = "residents/$uid"
      val block = houseBlock.trim()
      val phoneTrim = phone.trim()
      require(block.length in 1..60) { "Blok / Gang rumah wajib diisi." }
      require(phoneTrim.length in 6..20) { "Nomor HP/WhatsApp tidak valid." }
      db.collection("residents").document(uid).update(
        mapOf(
          "houseBlock" to block,
          "streetAddress" to streetAddress.trim().take(150),
          "houseNumber" to houseNumber.trim().take(30),
          "occupancyStatus" to occupancyStatus.trim().ifEmpty { "Milik Sendiri" }.take(40),
          "occupation" to occupation.trim().take(80),
          "familyCount" to familyCount.coerceIn(1, 25),
          "phone" to phoneTrim,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun reviewResidentVerification(
    residentUid: String,
    approve: Boolean,
    rejectionReason: String?,
    reviewerName: String,
    assignedRole: OrgRole? = null,
  ): Result<Unit> {
    val path = "residents/$residentUid"
    return try {
      requireUserId()
      require(residentUid.isNotBlank()) { "ID warga tidak valid." }
      val updates = mutableMapOf<String, Any>(
        "verificationStatus" to if (approve) VerificationStatus.VERIFIED.raw else VerificationStatus.REJECTED.raw,
        "verifiedBy" to reviewerName.trim().take(80).ifEmpty { "Pengurus RT 10" },
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!approve) {
        val reason = rejectionReason?.trim().orEmpty().ifEmpty { "Foto KTP kurang jelas, mohon unggah ulang." }
        updates["rejectionReason"] = reason.take(250)
      } else {
        updates["rejectionReason"] = ""
      }
      if (assignedRole != null) {
        updates["orgRole"] = assignedRole.raw
      }
      db.collection("residents").document(residentUid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateResidentRoleAndAdminAccess(
    resident: Resident,
    newRole: OrgRole,
    grantAdmin: Boolean,
  ): Result<Unit> {
    val residentPath = "residents/${resident.userId}"
    return try {
      requireUserId()
      db.collection("residents").document(resident.userId).update(
        mapOf(
          "orgRole" to newRole.raw,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      if (grantAdmin) {
        db.collection("admins").document(resident.userId).set(
          mapOf(
            "uid" to resident.userId,
            "email" to resident.email,
            "displayName" to resident.fullName.take(80),
            "roleTitle" to newRole.label.take(50),
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, residentPath)
      Result.failure(e)
    }
  }

  suspend fun toggleEventRsvp(
    event: CommunityEvent,
    residentName: String,
    status: String,
    alreadyExists: Boolean,
    removeRsvp: Boolean,
  ): Result<Unit> {
    var path = "event_rsvps"
    return try {
      val uid = requireUserId()
      val rsvpId = "${event.id}_$uid"
      path = "event_rsvps/$rsvpId"
      val ref = db.collection("event_rsvps").document(rsvpId)
      if (removeRsvp) {
        ref.delete().await()
      } else if (alreadyExists) {
        ref.update(
          mapOf(
            "status" to status,
            "residentName" to residentName.trim().take(80).ifEmpty { "Warga RT 10" },
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        ref.set(
          mapOf(
            "eventId" to event.id,
            "userId" to uid,
            "residentName" to residentName.trim().take(80).ifEmpty { "Warga RT 10" },
            "communityId" to COMMUNITY_RT10_ID,
            "status" to status,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun createEvent(
    title: String,
    description: String,
    category: EventCategory,
    eventDateMillis: Long,
    timeLabel: String,
    location: String,
    picName: String,
  ): Result<Unit> {
    val id = "ev_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "events/$id"
    return try {
      val uid = requireUserId()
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

      db.collection("events").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "title" to t,
          "description" to d,
          "category" to category.raw,
          "eventDateMillis" to eventDateMillis,
          "timeLabel" to time,
          "location" to loc,
          "picName" to pic,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteEvent(eventId: String): Result<Unit> {
    val path = "events/$eventId"
    return try {
      requireUserId()
      db.collection("events").document(eventId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun createMeetingMinute(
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
  ): Result<Unit> {
    val id = "mtg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "meetings/$id"
    return try {
      val uid = requireUserId()
      require(title.trim().length in 3..120) { "Judul rapat harus 3-120 karakter." }
      require(location.trim().length in 2..100) { "Lokasi rapat wajib diisi." }
      require(attendeesCount in 0..1000) { "Jumlah peserta tidak valid." }
      require(agendaSummary.trim().length in 3..1000) { "Agenda rapat minimal 3 karakter." }
      require(decisions.trim().length in 3..1500) { "Hasil keputusan rapat minimal 3 karakter." }
      require(actionItems.trim().length in 1..1000) { "Tindak lanjut wajib diisi." }
      require(notulisName.trim().length in 2..80) { "Nama notulis wajib diisi." }

      db.collection("meetings").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "title" to title.trim(),
          "meetingType" to meetingType.raw,
          "meetingScope" to meetingScope.raw,
          "meetingDateMillis" to meetingDateMillis,
          "location" to location.trim(),
          "attendeesCount" to attendeesCount,
          "agendaSummary" to agendaSummary.trim(),
          "decisions" to decisions.trim(),
          "actionItems" to actionItems.trim(),
          "notulisName" to notulisName.trim(),
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun createBroadcast(
    title: String,
    message: String,
    priority: BroadcastPriority,
    category: BroadcastCategory,
    authorName: String,
  ): Result<Unit> {
    val id = "bc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "broadcasts/$id"
    return try {
      val uid = requireUserId()
      require(title.trim().length in 3..120) { "Judul pengumuman harus 3-120 karakter." }
      require(message.trim().length in 3..1000) { "Isi pengumuman minimal 3 karakter." }
      db.collection("broadcasts").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "title" to title.trim(),
          "message" to message.trim(),
          "priority" to priority.raw,
          "category" to category.raw,
          "authorName" to authorName.trim().take(80).ifEmpty { "Pengurus RT 10" },
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitLetterRequest(
    resident: Resident,
    letterType: String,
    purpose: String,
  ): Result<Unit> {
    val id = "ltr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "letter_requests/$id"
    return try {
      val uid = requireUserId()
      require(resident.statusEnum == VerificationStatus.VERIFIED) {
        "Akun Anda harus terverifikasi KTP oleh pengurus sebelum mengajukan surat pengantar."
      }
      require(letterType.trim().length in 2..60) { "Pilih jenis surat pengantar." }
      require(purpose.trim().length in 5..400) { "Keperluan surat minimal 5 karakter." }
      db.collection("letter_requests").document(id).set(
        mapOf(
          "userId" to uid,
          "residentName" to resident.fullName.take(80),
          "houseBlock" to resident.houseBlock.take(60),
          "letterType" to letterType.trim(),
          "purpose" to purpose.trim(),
          "status" to LetterStatus.PENDING.raw,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun reviewLetterRequest(
    requestId: String,
    approve: Boolean,
    letterNumber: String,
    adminNote: String,
    reviewerName: String,
  ): Result<Unit> {
    val path = "letter_requests/$requestId"
    return try {
      requireUserId()
      val updates = mutableMapOf<String, Any>(
        "status" to if (approve) LetterStatus.APPROVED.raw else LetterStatus.REJECTED.raw,
        "reviewedBy" to reviewerName.trim().take(80).ifEmpty { "Pengurus RT 10" },
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (approve) {
        val number = letterNumber.trim().ifEmpty { "RT10/${System.currentTimeMillis() % 1000}/2026" }
        updates["letterNumber"] = number.take(60)
      }
      val note = adminNote.trim()
      if (note.isNotEmpty()) {
        updates["adminNote"] = note.take(300)
      }
      db.collection("letter_requests").document(requestId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitCitizenReport(
    authorName: String,
    houseBlock: String,
    category: String,
    title: String,
    description: String,
    location: String,
  ): Result<Unit> {
    val id = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "reports/$id"
    return try {
      val uid = requireUserId()
      require(title.trim().length in 3..100) { "Judul laporan harus 3-100 karakter." }
      require(description.trim().length in 5..600) { "Deskripsi laporan minimal 5 karakter." }
      require(location.trim().length in 2..120) { "Lokasi laporan wajib diisi." }
      db.collection("reports").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "userId" to uid,
          "authorName" to authorName.trim().take(80).ifEmpty { "Warga RT 10" },
          "houseBlock" to houseBlock.trim().take(60).ifEmpty { "RT 10" },
          "category" to category,
          "title" to title.trim(),
          "description" to description.trim(),
          "location" to location.trim(),
          "status" to ReportStatus.BARU.raw,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateReportStatus(
    reportId: String,
    status: ReportStatus,
    adminResponse: String,
  ): Result<Unit> {
    val path = "reports/$reportId"
    return try {
      requireUserId()
      val updates = mutableMapOf<String, Any>(
        "status" to status.raw,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (adminResponse.trim().isNotEmpty()) {
        updates["adminResponse"] = adminResponse.trim().take(400)
      }
      db.collection("reports").document(reportId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun createPatrolSchedule(
    dayLabel: String,
    shiftTime: String,
    leaderName: String,
    membersSummary: String,
    postLocation: String,
  ): Result<Unit> {
    val id = "pat_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "patrols/$id"
    return try {
      val uid = requireUserId()
      require(dayLabel.trim().length in 2..40) { "Hari ronda wajib diisi." }
      require(shiftTime.trim().length in 2..40) { "Jam shift ronda wajib diisi." }
      require(leaderName.trim().length in 2..80) { "Koordinator regu wajib diisi." }
      require(membersSummary.trim().length in 2..300) { "Daftar anggota ronda wajib diisi." }
      require(postLocation.trim().length in 2..100) { "Lokasi pos ronda wajib diisi." }
      db.collection("patrols").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "dayLabel" to dayLabel.trim(),
          "shiftTime" to shiftTime.trim(),
          "leaderName" to leaderName.trim(),
          "membersSummary" to membersSummary.trim(),
          "postLocation" to postLocation.trim(),
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun seedInitialRt10Templates(adminName: String): Result<Unit> {
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      val now = Calendar.getInstance()
      val sunday = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 2)
        set(Calendar.HOUR_OF_DAY, 7)
        set(Calendar.MINUTE, 0)
      }
      val nextFriday = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 5)
        set(Calendar.HOUR_OF_DAY, 19)
        set(Calendar.MINUTE, 30)
      }

      val ev1 = db.collection("events").document("seed_kerja_bakti_1")
      batch.set(
        ev1,
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "title" to "Kerja Bakti Pembersihan Saluran & Taman RT 10",
          "description" to "Gotong royong pembersihan selokan Blok A-C serta penataan taman balai warga bersama Karang Taruna.",
          "category" to EventCategory.KERJA_BAKTI.raw,
          "eventDateMillis" to sunday.timeInMillis,
          "timeLabel" to "07:00 - 10:00 WIB",
          "location" to "Balai Warga & Gang Utama RT 10",
          "picName" to "Karang Taruna RT 10",
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val ev2 = db.collection("events").document("seed_rapat_mingguan_1")
      batch.set(
        ev2,
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "title" to "Rapat Koordinasi Mingguan Karang Taruna & RT 10",
          "description" to "Pembahasan jadwal ronda malam, persiapan acara warga, serta evaluasi laporan lingkungan.",
          "category" to EventCategory.RAPAT.raw,
          "eventDateMillis" to nextFriday.timeInMillis,
          "timeLabel" to "19:30 - 21:00 WIB",
          "location" to "Pendopo Balai Warga RT 10",
          "picName" to adminName.ifEmpty { "Pengurus RT 10" },
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val mtg1 = db.collection("meetings").document("seed_notulen_bulanan_1")
      batch.set(
        mtg1,
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "title" to "Notulen Rapat Pemuda & Pengurus RT 10",
          "meetingType" to MeetingType.MINGGUAN.raw,
          "meetingScope" to MeetingScope.PEMUDA.raw,
          "meetingDateMillis" to now.timeInMillis,
          "location" to "Balai Warga RT 10",
          "attendeesCount" to 24,
          "agendaSummary" to "1. Pembagian tugas kerja bakti rutin.\n2. Jadwal ronda malam pemuda.\n3. Inventaris alat Karang Taruna.",
          "decisions" to "Disepakati pemuda mengelola tim perlengkapan, dokumentasi, dan jadwal ronda malam akhir pekan.",
          "actionItems" to "Anggota Karang Taruna mengambil tugas pada menu Pemuda & mengecek inventaris.",
          "notulisName" to adminName.ifEmpty { "Sekretaris Karang Taruna" },
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val bc1 = db.collection("broadcasts").document("seed_broadcast_selamat_datang")
      batch.set(
        bc1,
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "title" to "Portal Pemuda & Warga RT 10 Resmi Aktif",
          "message" to "Seluruh warga dan Pemuda Karang Taruna RT 10 silakan melengkapi profil & foto KTP untuk mengakses jadwal, tugas pemuda, polling, dan surat pengantar.",
          "priority" to BroadcastPriority.PENTING.raw,
          "category" to BroadcastCategory.KARANG_TARUNA.raw,
          "authorName" to adminName.ifEmpty { "Pengurus RT 10" },
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )

      val pat1 = db.collection("patrols").document("seed_ronda_sabtu")
      batch.set(
        pat1,
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "published" to true,
          "dayLabel" to "Sabtu Malam",
          "shiftTime" to "22:00 - 04:00 WIB",
          "leaderName" to "Regu Pemuda & Warga Blok A",
          "membersSummary" to "Anggota Karang Taruna dan perwakilan Blok A1 - A10",
          "postLocation" to "Poskamling Gerbang RT 10",
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val task1 = db.collection("youth_tasks").document("seed_task_kerjabakti")
      batch.set(
        task1,
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "title" to "Siapkan Sapu, Gerobak & Karung Sampah",
          "eventTitle" to "Kerja Bakti Pembersihan Saluran & Taman RT 10",
          "division" to TaskDivision.PERLENGKAPAN.label,
          "description" to "Koordinasi peralatan kebersihan di gudang Balai Warga pukul 06:45 WIB.",
          "status" to YouthTaskStatus.TERBUKA.raw,
          "assigneeUid" to "",
          "assigneeName" to "",
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val inv1 = db.collection("youth_inventories").document("seed_inv_tenda")
      batch.set(
        inv1,
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "name" to "Tenda Lipat Karang Taruna",
          "quantity" to 2,
          "condition" to "Baik",
          "status" to InventoryStatus.TERSEDIA.raw,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val poll1 = db.collection("youth_polls").document("seed_poll_kegiatan")
      batch.set(
        poll1,
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "question" to "Fokus program Pemuda Karang Taruna bulan ini?",
          "optionA" to "Pembersihan Taman & Saluran Air",
          "optionB" to "Turnamen Olahraga Antar Blok",
          "optionC" to "Pengecatan Poskamling & Gang",
          "active" to true,
          "authorName" to adminName.ifEmpty { "Ketua Karang Taruna" },
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "seed_batch")
      Result.failure(e)
    }
  }

  suspend fun saveCommunityContacts(
    ketuaRtName: String,
    ketuaRtPhone: String,
    ketuaRtNote: String,
    karangTarunaName: String,
    karangTarunaPhone: String,
    karangTarunaNote: String,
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
      val baseData = mapOf(
        "ketuaRtTitle" to "Ketua RT 10",
        "ketuaRtName" to kName,
        "ketuaRtPhone" to kPhone,
        "ketuaRtNote" to kNote.ifEmpty { "Koordinasi warga & surat pengantar" }.take(120),
        "karangTarunaTitle" to "Karang Taruna (Pemuda) RT 10",
        "karangTarunaName" to pName,
        "karangTarunaPhone" to pPhone,
        "karangTarunaNote" to pNote.ifEmpty { "Kerja bakti, ronda & kegiatan pemuda" }.take(120),
        "updatedBy" to updatedBy.trim().take(80).ifEmpty { "Pengurus RT 10" },
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!exists) {
        ref.set(baseData + ("communityId" to COMMUNITY_RT10_ID)).await()
      } else {
        ref.update(baseData).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun checkInPatrol(
    patrol: PatrolSchedule,
    residentName: String,
    note: String,
  ): Result<Unit> {
    val id = "chk_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "patrol_checkins/$id"
    return try {
      val uid = requireUserId()
      val cleanNote = note.trim().ifEmpty { "Hadir bertugas di ${patrol.postLocation}" }.take(200)
      db.collection("patrol_checkins").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "patrolId" to patrol.id,
          "dayLabel" to patrol.dayLabel.take(40).ifEmpty { "Ronda Malam" },
          "userId" to uid,
          "residentName" to residentName.trim().take(80).ifEmpty { "Pemuda RT 10" },
          "note" to cleanNote,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun createYouthTask(
    title: String,
    eventTitle: String,
    division: TaskDivision,
    description: String,
  ): Result<Unit> {
    val id = "tsk_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "youth_tasks/$id"
    return try {
      val uid = requireUserId()
      require(title.trim().length in 3..100) { "Judul tugas minimal 3 karakter." }
      require(eventTitle.trim().length in 2..100) { "Nama kegiatan terkait wajib diisi." }
      require(description.trim().length in 2..300) { "Detail tugas wajib diisi." }
      db.collection("youth_tasks").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "title" to title.trim(),
          "eventTitle" to eventTitle.trim(),
          "division" to division.label,
          "description" to description.trim(),
          "status" to YouthTaskStatus.TERBUKA.raw,
          "assigneeUid" to "",
          "assigneeName" to "",
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateYouthTaskProgress(
    taskId: String,
    newStatus: YouthTaskStatus,
    assigneeName: String,
  ): Result<Unit> {
    val path = "youth_tasks/$taskId"
    return try {
      val uid = requireUserId()
      val isResetOpen = newStatus == YouthTaskStatus.TERBUKA
      db.collection("youth_tasks").document(taskId).update(
        mapOf(
          "status" to newStatus.raw,
          "assigneeUid" to if (isResetOpen) "" else uid,
          "assigneeName" to if (isResetOpen) "" else assigneeName.trim().take(80).ifEmpty { "Pemuda RT 10" },
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteYouthTask(taskId: String): Result<Unit> {
    val path = "youth_tasks/$taskId"
    return try {
      requireUserId()
      db.collection("youth_tasks").document(taskId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun addYouthGalleryItem(
    title: String,
    caption: String,
    category: String,
    activityDateLabel: String,
    photoBase64: String,
    uploaderName: String,
  ): Result<Unit> {
    val id = "gal_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "youth_galleries/$id"
    return try {
      val uid = requireUserId()
      require(title.trim().length in 3..100) { "Judul dokumentasi minimal 3 karakter." }
      require(caption.trim().length in 2..300) { "Keterangan foto wajib diisi." }
      require(photoBase64.length in 10..450_000) { "Foto belum dipilih atau terlalu besar." }
      db.collection("youth_galleries").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "title" to title.trim(),
          "caption" to caption.trim(),
          "category" to category,
          "activityDateLabel" to activityDateLabel.trim().take(40).ifEmpty { "Hari Ini" },
          "photoBase64" to photoBase64,
          "uploaderUid" to uid,
          "uploaderName" to uploaderName.trim().take(80).ifEmpty { "Pemuda RT 10" },
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteYouthGalleryItem(itemId: String): Result<Unit> {
    val path = "youth_galleries/$itemId"
    return try {
      requireUserId()
      db.collection("youth_galleries").document(itemId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun createYouthInventoryItem(
    name: String,
    quantity: Int,
    condition: String,
  ): Result<Unit> {
    val id = "inv_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "youth_inventories/$id"
    return try {
      val uid = requireUserId()
      require(name.trim().length in 2..80) { "Nama peralatan wajib diisi." }
      require(quantity in 1..500) { "Jumlah peralatan harus 1 - 500." }
      db.collection("youth_inventories").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "name" to name.trim(),
          "quantity" to quantity,
          "condition" to condition,
          "status" to InventoryStatus.TERSEDIA.raw,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleBorrowInventory(
    item: YouthInventoryItem,
    borrowerName: String,
    borrowNote: String,
  ): Result<Unit> {
    val path = "youth_inventories/${item.id}"
    return try {
      val uid = requireUserId()
      val isBorrowing = item.statusEnum == InventoryStatus.TERSEDIA
      db.collection("youth_inventories").document(item.id).update(
        if (isBorrowing) {
          mapOf(
            "status" to InventoryStatus.DIPINJAM.raw,
            "borrowerUid" to uid,
            "borrowerName" to borrowerName.trim().take(80).ifEmpty { "Pemuda RT 10" },
            "borrowNote" to borrowNote.trim().ifEmpty { "Dipakai kegiatan RT 10" }.take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        } else {
          mapOf(
            "status" to InventoryStatus.TERSEDIA.raw,
            "borrowerUid" to "",
            "borrowerName" to "",
            "borrowNote" to "",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        }
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun createYouthPoll(
    question: String,
    optionA: String,
    optionB: String,
    optionC: String,
    authorName: String,
  ): Result<Unit> {
    val id = "pol_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val path = "youth_polls/$id"
    return try {
      val uid = requireUserId()
      require(question.trim().length in 5..180) { "Pertanyaan polling minimal 5 karakter." }
      require(optionA.trim().length in 1..80 && optionB.trim().length in 1..80) { "Minimal 2 opsi jawaban wajib diisi." }
      db.collection("youth_polls").document(id).set(
        mapOf(
          "communityId" to COMMUNITY_RT10_ID,
          "question" to question.trim(),
          "optionA" to optionA.trim(),
          "optionB" to optionB.trim(),
          "optionC" to optionC.trim().take(80),
          "active" to true,
          "authorName" to authorName.trim().take(80).ifEmpty { "Pemuda RT 10" },
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun castPollVote(
    pollId: String,
    selectedOption: String,
    voterName: String,
  ): Result<Unit> {
    var path = "youth_poll_votes"
    return try {
      val uid = requireUserId()
      val voteId = "${pollId}_$uid"
      path = "youth_poll_votes/$voteId"
      val ref = db.collection("youth_poll_votes").document(voteId)
      val exists = ref.get().await().exists()
      if (exists) {
        ref.update(
          mapOf(
            "selectedOption" to selectedOption,
            "voterName" to voterName.trim().take(80).ifEmpty { "Pemuda RT 10" },
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        ref.set(
          mapOf(
            "communityId" to COMMUNITY_RT10_ID,
            "pollId" to pollId,
            "userId" to uid,
            "voterName" to voterName.trim().take(80).ifEmpty { "Pemuda RT 10" },
            "selectedOption" to selectedOption,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun togglePollActive(pollId: String, active: Boolean): Result<Unit> {
    val path = "youth_polls/$pollId"
    return try {
      requireUserId()
      db.collection("youth_polls").document(pollId).update(
        mapOf("active" to active)
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }
}
