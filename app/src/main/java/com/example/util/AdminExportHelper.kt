package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.model.OrgRole
import com.example.data.model.VerificationStatus
import com.example.ui.viewmodel.PortalSnapshot

object AdminExportHelper {
  fun shareResidentsRecap(context: Context, snapshot: PortalSnapshot) {
    val demo = snapshot.demographics
    val sb = StringBuilder()
    sb.appendLine("=== REKAP DATA WARGA & PEMUDA RT 10 ===")
    sb.appendLine("Identitas: ${snapshot.communitySettings?.rtIdentityTitle ?: "RT 10 • Guyub Rukun"}")
    sb.appendLine("Total Akun Terdaftar: ${snapshot.allResidents.size}")
    sb.appendLine("Terverifikasi KTP: ${snapshot.stats.verifiedResidents}")
    sb.appendLine("Total Jiwa Tercatat (KK): ${demo.totalFamilyMembers} jiwa")
    sb.appendLine()
    sb.appendLine("--- Rincian Peran ---")
    demo.roleBreakdown.forEach { (role, count) ->
      if (count > 0 || role == OrgRole.WARGA || role == OrgRole.KARANG_TARUNA) {
        sb.appendLine("• ${role.label}: $count")
      }
    }
    sb.appendLine()
    sb.appendLine("--- Rincian Blok / Gang ---")
    demo.blockBreakdown.forEach { (block, count) ->
      sb.appendLine("• $block: $count KK")
    }
    sb.appendLine()
    sb.appendLine("--- Daftar Warga Terverifikasi ---")
    val verified = snapshot.allResidents.filter { it.statusEnum == VerificationStatus.VERIFIED }
    if (verified.isEmpty()) {
      sb.appendLine("(Belum ada warga terverifikasi)")
    } else {
      verified.forEachIndexed { idx, r ->
        sb.appendLine("${idx + 1}. ${r.fullName} | ${r.fullAddressLabel} | ${r.roleEnum.label} | ${r.phone} | ${r.familyCount} jiwa")
      }
    }
    launchShareSheet(context, "Rekap Data Warga RT 10", sb.toString())
  }

  fun shareActivityRecap(context: Context, snapshot: PortalSnapshot) {
    val st = snapshot.stats
    val sb = StringBuilder()
    sb.appendLine("=== REKAP KEGIATAN & LAYANAN RT 10 ===")
    sb.appendLine("Agenda Kalender: ${st.totalEvents} (${st.kerjaBaktiCount} kerja bakti, ${st.totalRsvpHadir} konfirmasi hadir)")
    sb.appendLine("Notulen Rapat: ${st.totalMeetings} dokumen")
    sb.appendLine("Tugas Pemuda: ${st.youthTasksOpen} aktif, ${st.youthTasksDone} selesai")
    sb.appendLine("Presensi Ronda: ${st.patrolCheckinsCount} catatan hadir")
    sb.appendLine("Surat Pengantar: ${st.approvedLetters} disetujui, ${st.pendingLetters} menunggu, ${st.rejectedLetters} ditolak")
    sb.appendLine("Aduan/Usulan: ${st.activeReports} aktif, ${st.resolvedReports} selesai")
    sb.appendLine("Polling Aktif: ${st.activePollCount} • Dokumentasi Foto: ${st.galleryCount} • Inventaris Alat: ${st.inventoryCount}")
    sb.appendLine()
    if (snapshot.events.isNotEmpty()) {
      sb.appendLine("--- Jadwal Terdaftar ---")
      snapshot.events.take(10).forEach { ev ->
        sb.appendLine("• ${ev.title} (${DateFormatters.formatShortDate(ev.eventDateMillis)} • ${ev.timeLabel}) @ ${ev.location}")
      }
    }
    launchShareSheet(context, "Rekap Kegiatan RT 10", sb.toString())
  }

  private fun launchShareSheet(context: Context, subject: String, body: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(Intent.EXTRA_TEXT, body)
    }
    val shareIntent = Intent.createChooser(sendIntent, "Bagikan $subject")
    shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(shareIntent)
  }
}
