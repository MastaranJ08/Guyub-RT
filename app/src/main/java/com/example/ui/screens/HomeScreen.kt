package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BroadcastCategory
import com.example.data.model.BroadcastMessage
import com.example.data.model.BroadcastPriority
import com.example.data.model.CommunityEvent
import com.example.data.model.EmergencyContact
import com.example.data.model.EventCategory
import com.example.data.model.EventRsvp
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerificationStatusBanner
import com.example.ui.viewmodel.PortalSnapshot
import com.example.util.BroadcastNotificationHelper
import com.example.util.CalendarIntentHelper
import com.example.util.DateFormatters

@Composable
fun HomeScreen(
  snapshot: PortalSnapshot,
  isDarkTheme: Boolean = false,
  onToggleTheme: () -> Unit = {},
  onOpenProfile: () -> Unit,
  onNavigateToCalendar: () -> Unit,
  onNavigateToServices: (Int) -> Unit,
  onToggleRsvp: (CommunityEvent, String, String, EventRsvp?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val displayName = snapshot.myProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Warga RT 10"
  val isPemuda = snapshot.isPemudaMode
  var showAllBroadcasts by remember { mutableStateOf(false) }

  var notificationGranted by remember {
    mutableStateOf(BroadcastNotificationHelper.isPermissionGranted(context))
  }
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    notificationGranted = granted || BroadcastNotificationHelper.isPermissionGranted(context)
  }

  val prioritizedBroadcasts = remember(snapshot.broadcasts, isPemuda) {
    if (!isPemuda) {
      snapshot.broadcasts
    } else {
      snapshot.broadcasts.sortedBy { bc ->
        when (bc.categoryEnum) {
          BroadcastCategory.KARANG_TARUNA -> 0
          BroadcastCategory.KERJA_BAKTI -> 1
          BroadcastCategory.KEAMANAN -> 2
          BroadcastCategory.RAPAT -> 3
          BroadcastCategory.UMUM -> 4
        }
      }
    }
  }

  val upcomingEvents = remember(snapshot.events, isPemuda) {
    val startOfToday = System.currentTimeMillis() - 12 * 60 * 60 * 1000L
    val future = snapshot.events.filter { it.eventDateMillis >= startOfToday }
    if (!isPemuda) {
      future.take(4)
    } else {
      future.sortedWith(
        compareBy<CommunityEvent> { ev ->
          when (ev.categoryEnum) {
            EventCategory.KARANG_TARUNA -> 0
            EventCategory.KERJA_BAKTI -> 1
            EventCategory.RONDA -> 2
            EventCategory.RAPAT -> 3
          }
        }.thenBy { it.eventDateMillis }
      ).take(4)
    }
  }

  val youthEventCount = remember(snapshot.events) {
    val startOfToday = System.currentTimeMillis() - 12 * 60 * 60 * 1000L
    snapshot.events.count {
      it.eventDateMillis >= startOfToday && (
        it.categoryEnum == EventCategory.KARANG_TARUNA ||
          it.categoryEnum == EventCategory.KERJA_BAKTI ||
          it.categoryEnum == EventCategory.RONDA
        )
    }
  }
  val myHadirCount = remember(snapshot.rsvps, snapshot.currentUserId) {
    snapshot.rsvps.count { it.userId == snapshot.currentUserId && it.status == "hadir" }
  }
  val myPatrolCount = remember(snapshot.patrolCheckins, snapshot.currentUserId) {
    snapshot.patrolCheckins.count { it.userId == snapshot.currentUserId }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Card(
          shape = MaterialTheme.shapes.extraLarge,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            AsyncDrawableImage(
              resId = R.drawable.img_community_banner,
              contentDescription = stringResource(R.string.cd_community_banner),
              modifier = Modifier.matchParentSize(),
              contentScale = ContentScale.Crop,
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(
                      Color.Black.copy(alpha = 0.50f),
                      Color.Black.copy(alpha = 0.72f),
                    )
                  )
                )
            )
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = Color.Black.copy(alpha = 0.35f),
                  shape = RoundedCornerShape(50),
                ) {
                  val rtLabel = snapshot.communitySettings?.rtIdentityTitle?.takeIf { it.isNotBlank() } ?: "Guyub RT 10"
                  Text(
                    text = when {
                      isPemuda -> "$rtLabel • Pemuda Karang Taruna"
                      snapshot.isAdmin -> "$rtLabel • Pengurus"
                      else -> "$rtLabel • Warga RT 10"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    onClick = onToggleTheme,
                    color = Color.Black.copy(alpha = 0.45f),
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("home_theme_toggle_button"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Ubah ke mode terang" else "Ubah ke mode gelap",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                  Surface(
                    onClick = onOpenProfile,
                    color = Color.Black.copy(alpha = 0.45f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("home_profile_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = "Buka profil dan verifikasi KTP",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text(
                        text = "Profil",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                      )
                    }
                  }
                }
              }
              Text(
                text = "Halo, $displayName",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (isPemuda) {
                  val addr = snapshot.myProfile?.fullAddressLabel ?: "RT 10"
                  "$addr • Fokus tugas pemuda, polling, galeri, inventaris & tetap terhubung ke layanan umum RT 10."
                } else {
                  snapshot.myProfile?.let {
                    "${it.fullAddressLabel} • Mari jaga guyub rukun & informasi warga RT 10."
                  } ?: "Mari jaga guyub rukun, kebersihan, dan informasi RT 10 bersama."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f),
              )
            }
          }
        }
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationGranted) {
        item {
          NotificationOptInCard(
            onRequestPermission = {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
          )
        }
      }

      item {
        VerificationStatusBanner(
          profile = snapshot.myProfile,
          onOpenVerification = onOpenProfile,
        )
      }

      val pinnedText = snapshot.communitySettings?.pinnedAnnouncement?.trim().orEmpty()
      if (pinnedText.isNotEmpty()) {
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(22.dp),
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "Info Penting Tersemat RT 10",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                  text = pinnedText,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }
            }
          }
        }
      }

      if (isPemuda) {
        item {
          PemudaFocusCard(
            youthEventCount = youthEventCount,
            openTaskCount = snapshot.stats.youthTasksOpen,
            myPatrolCount = myPatrolCount,
            myHadirCount = myHadirCount,
            onOpenYouthWorkspace = { onNavigateToServices(0) },
          )
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (isPemuda) {
            QuickActionChip(
              icon = Icons.Rounded.CleaningServices,
              label = "Agenda",
              modifier = Modifier.weight(1f).testTag("quick_agenda_pemuda_button"),
              onClick = onNavigateToCalendar,
            )
            QuickActionChip(
              icon = Icons.Rounded.TaskAlt,
              label = "Tugas & Ronda",
              modifier = Modifier.weight(1f).testTag("quick_tugas_ronda_button"),
              onClick = { onNavigateToServices(0) },
            )
            QuickActionChip(
              icon = Icons.Rounded.HowToVote,
              label = "Polling & Foto",
              modifier = Modifier.weight(1f).testTag("quick_polling_galeri_button"),
              onClick = { onNavigateToServices(1) },
            )
            QuickActionChip(
              icon = Icons.Rounded.Inventory2,
              label = "Inventaris",
              modifier = Modifier.weight(1f).testTag("quick_inventaris_button"),
              onClick = { onNavigateToServices(2) },
            )
          } else {
            QuickActionChip(
              icon = Icons.Rounded.Description,
              label = "Ajukan Surat",
              modifier = Modifier.weight(1f).testTag("quick_surat_button"),
              onClick = { onNavigateToServices(1) },
            )
            QuickActionChip(
              icon = Icons.Rounded.Groups,
              label = "Isi Rapat",
              modifier = Modifier.weight(1f).testTag("quick_rapat_button"),
              onClick = { onNavigateToServices(0) },
            )
            QuickActionChip(
              icon = Icons.Rounded.ReportProblem,
              label = "Lapor Aduan",
              modifier = Modifier.weight(1f).testTag("quick_aduan_button"),
              onClick = { onNavigateToServices(2) },
            )
            QuickActionChip(
              icon = Icons.Rounded.Security,
              label = "Jadwal Ronda",
              modifier = Modifier.weight(1f).testTag("quick_ronda_button"),
              onClick = { onNavigateToServices(2) },
            )
          }
        }
      }

      if (isPemuda) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { onNavigateToServices(3) },
              modifier = Modifier.weight(1f).height(48.dp).testTag("quick_rapat_umum_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Notulen Rapat", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
              onClick = { onNavigateToServices(4) },
              modifier = Modifier.weight(1f).height(48.dp).testTag("quick_surat_umum_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Surat & Aduan", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
          }
        }
      }

      item {
        SectionHeader(
          title = if (isPemuda) "Broadcast Pemuda & Umum RT 10" else "Pengumuman Broadcast RT 10",
          subtitle = if (isPemuda) {
            "Diprioritaskan info Karang Taruna, kerja bakti, keamanan & pengumuman umum"
          } else {
            "Informasi resmi terbaru dari Pengurus RT & Karang Taruna"
          },
          actionLabel = if (prioritizedBroadcasts.size > 2) {
            if (showAllBroadcasts) "Ringkas" else "Semua (${prioritizedBroadcasts.size})"
          } else null,
          onAction = { showAllBroadcasts = !showAllBroadcasts },
        )
      }

      if (prioritizedBroadcasts.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Campaign,
            title = "Belum Ada Broadcast Terbaru",
            description = "Pengumuman kerja bakti, rapat, atau info keamanan RT 10 akan muncul otomatis di sini.",
          )
        }
      } else {
        val visibleBroadcasts = if (showAllBroadcasts) prioritizedBroadcasts else prioritizedBroadcasts.take(2)
        items(visibleBroadcasts, key = { it.id }) { broadcast ->
          BroadcastCard(broadcast = broadcast)
        }
      }

      item {
        SectionHeader(
          title = if (isPemuda) "Agenda Pemuda, Kerja Bakti & Umum" else "Agenda Kerja Bakti & Terdekat",
          subtitle = if (isPemuda) {
            "Ketuk jumlah hadir untuk lihat daftar warga yang ikut"
          } else {
            "Konfirmasi kehadiran, lihat peserta hadir, atau simpan ke kalender HP"
          },
          actionLabel = "Kalender Penuh",
          onAction = onNavigateToCalendar,
        )
      }

      if (upcomingEvents.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.CleaningServices,
            title = "Belum Ada Agenda Mendatang",
            description = "Jadwal kerja bakti, rapat, dan kegiatan Karang Taruna akan tampil setelah dijadwalkan pengurus.",
          )
        }
      } else {
        items(upcomingEvents, key = { it.id }) { event ->
          val eventRsvps = snapshot.rsvps.filter { it.eventId == event.id }
          val myRsvp = eventRsvps.firstOrNull { it.userId == snapshot.currentUserId }
          val hadirCount = eventRsvps.count { it.status == "hadir" }
          EventAgendaCard(
            event = event,
            hadirCount = hadirCount,
            eventRsvps = eventRsvps,
            myRsvp = myRsvp,
            onToggleHadir = { onToggleRsvp(event, displayName, "hadir", myRsvp) },
            onToggleIzin = { onToggleRsvp(event, displayName, "izin", myRsvp) },
            onAddToDeviceCalendar = {
              CalendarIntentHelper.addEventToDeviceCalendar(context, event)
            },
          )
        }
      }

      item {
        val secretariat = snapshot.communitySettings?.secretariatAddress?.takeIf { it.isNotBlank() }
        SectionHeader(
          title = "Kontak Ketua RT 10 & Karang Taruna",
          subtitle = if (secretariat != null) "Sekretariat: $secretariat" else "Hubungi langsung pengurus RT 10 atau koordinator pemuda",
        )
      }

      items(snapshot.emergencyContacts) { contact ->
        EmergencyContactCard(
          contact = contact,
          onDial = { CalendarIntentHelper.dialPhone(context, contact.phone) },
        )
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun NotificationOptInCard(onRequestPermission: () -> Unit) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          Icons.Rounded.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
          Text(
            text = "Aktifkan Notifikasi Broadcast",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Text(
            text = "Terima pemberitahuan langsung saat ada pengumuman RT 10 atau Karang Taruna baru.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
      Spacer(Modifier.width(8.dp))
      Button(
        onClick = onRequestPermission,
        modifier = Modifier.height(48.dp).testTag("enable_notifications_button"),
      ) {
        Text("Aktifkan")
      }
    }
  }
}

@Composable
private fun QuickActionChip(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 12.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun BroadcastCard(broadcast: BroadcastMessage) {
  val (badgeBg, badgeFg) = when (broadcast.priorityEnum) {
    BroadcastPriority.DARURAT -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    BroadcastPriority.PENTING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    BroadcastPriority.INFO -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
  }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = badgeFg,
            modifier = Modifier.size(18.dp),
          )
          StatusBadge(
            text = broadcast.priorityEnum.label,
            containerColor = badgeBg,
            contentColor = badgeFg,
          )
          StatusBadge(
            text = broadcast.categoryEnum.label,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = DateFormatters.formatTimestamp(broadcast.createdAt),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = broadcast.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = broadcast.message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Diterbitkan oleh ${broadcast.authorName}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventAgendaCard(
  event: CommunityEvent,
  hadirCount: Int,
  eventRsvps: List<EventRsvp> = emptyList(),
  myRsvp: EventRsvp?,
  onToggleHadir: () -> Unit,
  onToggleIzin: () -> Unit,
  onAddToDeviceCalendar: () -> Unit,
) {
  var showAttendees by remember { mutableStateOf(false) }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusBadge(
          text = event.categoryEnum.label,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { showAttendees = !showAttendees }
            .testTag("toggle_rsvp_list_${event.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "$hadirCount hadir • Lihat",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(2.dp))
            Icon(
              imageVector = if (showAttendees) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
              contentDescription = if (showAttendees) "Tutup daftar peserta" else "Lihat daftar peserta",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
      Text(
        text = event.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = event.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "${DateFormatters.formatFullDate(event.eventDateMillis)} • ${event.timeLabel}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Lokasi: ${event.location} • PIC: ${event.picName}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      AnimatedVisibility(visible = showAttendees) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Daftar Konfirmasi Warga (${eventRsvps.size})",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (eventRsvps.isEmpty()) {
              Text(
                text = "Belum ada warga yang konfirmasi hadir atau izin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                eventRsvps.forEach { rsvp ->
                  val isHadirStatus = rsvp.status == "hadir"
                  StatusBadge(
                    text = if (isHadirStatus) "${rsvp.residentName} (Hadir)" else "${rsvp.residentName} (Izin)",
                    containerColor = if (isHadirStatus) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = if (isHadirStatus) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val isHadir = myRsvp?.status == "hadir"
        val isIzin = myRsvp?.status == "izin"
        Button(
          onClick = onToggleHadir,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isHadir) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (isHadir) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
          ),
          modifier = Modifier.weight(1f).height(48.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(if (isHadir) "Hadir ✓" else "Ikut Hadir", style = MaterialTheme.typography.labelMedium)
        }
        FilledTonalButton(
          onClick = onToggleIzin,
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (isIzin) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (isIzin) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
          ),
          modifier = Modifier.weight(0.8f).height(48.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(if (isIzin) "Izin ✓" else "Izin", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
          onClick = onAddToDeviceCalendar,
          modifier = Modifier.height(48.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            Icons.Rounded.EventAvailable,
            contentDescription = "Tambah ke Kalender Perangkat",
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun EmergencyContactCard(
  contact: EmergencyContact,
  onDial: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(text = contact.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(text = "${contact.personName} • ${contact.phone}", style = MaterialTheme.typography.bodySmall)
        Text(
          text = contact.note,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(Modifier.width(10.dp))
      FilledTonalButton(
        onClick = onDial,
        modifier = Modifier.height(48.dp),
      ) {
        Icon(Icons.Rounded.Call, contentDescription = "Hubungi ${contact.title}", modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Hubungi")
      }
    }
  }
}

@Composable
private fun PemudaFocusCard(
  youthEventCount: Int,
  openTaskCount: Int,
  myPatrolCount: Int,
  myHadirCount: Int,
  onOpenYouthWorkspace: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Ruang Pemuda Karang Taruna",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "Ringkasan aksi pemuda, kepanitiaan & presensi ronda RT 10",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
          )
        }
        StatusBadge(
          text = "Fokus Pemuda",
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PemudaStatPill(
          value = youthEventCount.toString(),
          label = "Agenda",
          modifier = Modifier.weight(1f),
        )
        PemudaStatPill(
          value = openTaskCount.toString(),
          label = "Tugas Aktif",
          modifier = Modifier.weight(1f),
        )
        PemudaStatPill(
          value = myPatrolCount.toString(),
          label = "Ronda Anda",
          modifier = Modifier.weight(1f),
        )
        PemudaStatPill(
          value = myHadirCount.toString(),
          label = "Hadir",
          modifier = Modifier.weight(1f),
        )
      }
      Button(
        onClick = onOpenYouthWorkspace,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_youth_workspace_button"),
      ) {
        Text("Buka Papan Tugas & Ronda Pemuda", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun PemudaStatPill(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
