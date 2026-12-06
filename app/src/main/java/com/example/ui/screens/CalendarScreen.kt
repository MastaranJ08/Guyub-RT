package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CommunityEvent
import com.example.data.model.EventCategory
import com.example.data.model.EventRsvp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.PortalSnapshot
import com.example.util.CalendarIntentHelper
import com.example.util.DateFormatters
import java.util.Calendar

@Composable
fun CalendarScreen(
  snapshot: PortalSnapshot,
  onToggleRsvp: (CommunityEvent, String, String, EventRsvp?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val displayName = snapshot.myProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Warga RT 10"
  val isPemuda = snapshot.isPemudaMode

  val initialCal = remember { Calendar.getInstance() }
  var selectedYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
  var selectedMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
  var selectedDayKey by remember { mutableStateOf<String?>(null) }
  var selectedCategory by remember { mutableStateOf<EventCategory?>(null) }
  var youthOnlyFilter by remember(isPemuda) { mutableStateOf(false) }

  val filteredPool = remember(snapshot.events, selectedCategory, youthOnlyFilter, isPemuda) {
    val base = snapshot.events.filter { event ->
      val catMatch = selectedCategory == null || event.categoryEnum == selectedCategory
      val youthMatch = !youthOnlyFilter || (
        event.categoryEnum == EventCategory.KARANG_TARUNA ||
          event.categoryEnum == EventCategory.KERJA_BAKTI ||
          event.categoryEnum == EventCategory.RONDA
        )
      catMatch && youthMatch
    }
    if (!isPemuda) {
      base
    } else {
      base.sortedWith(
        compareBy<CommunityEvent> { ev ->
          when (ev.categoryEnum) {
            EventCategory.KARANG_TARUNA -> 0
            EventCategory.KERJA_BAKTI -> 1
            EventCategory.RONDA -> 2
            EventCategory.RAPAT -> 3
          }
        }.thenBy { it.eventDateMillis }
      )
    }
  }

  val eventsByDay = remember(filteredPool) {
    filteredPool.groupBy { DateFormatters.dayKey(it.eventDateMillis) }
  }

  val visibleEvents = remember(filteredPool, selectedYear, selectedMonth, selectedDayKey) {
    filteredPool.filter { event ->
      val key = DateFormatters.dayKey(event.eventDateMillis)
      if (selectedDayKey != null) {
        key == selectedDayKey
      } else {
        val cal = Calendar.getInstance().apply { timeInMillis = event.eventDateMillis }
        cal.get(Calendar.YEAR) == selectedYear && cal.get(Calendar.MONTH) == selectedMonth
      }
    }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        SectionHeader(
          title = if (isPemuda) "Kalender Pemuda & Umum RT 10" else "Kalender Terpadu RT 10",
          subtitle = if (isPemuda) {
            "Agenda Karang Taruna, kerja bakti & ronda diutamakan bersama jadwal umum RT 10"
          } else {
            "Terintegrasi untuk seluruh warga: kerja bakti, rapat, Karang Taruna & ronda"
          },
        )
      }

      item {
        val orderedCategories = if (isPemuda) {
          listOf(
            EventCategory.KARANG_TARUNA,
            EventCategory.KERJA_BAKTI,
            EventCategory.RONDA,
            EventCategory.RAPAT,
          )
        } else {
          EventCategory.entries
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedCategory == null && !youthOnlyFilter,
            onClick = {
              selectedCategory = null
              youthOnlyFilter = false
            },
            label = { Text(if (isPemuda) "Pemuda & Umum" else "Semua") },
          )
          if (isPemuda) {
            FilterChip(
              selected = youthOnlyFilter && selectedCategory == null,
              onClick = {
                selectedCategory = null
                youthOnlyFilter = !youthOnlyFilter
              },
              label = { Text("Khusus Pemuda") },
            )
          }
          orderedCategories.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = {
                youthOnlyFilter = false
                selectedCategory = if (selectedCategory == cat) null else cat
              },
              label = { Text(cat.label) },
            )
          }
        }
      }

      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  selectedDayKey = null
                  if (selectedMonth == 0) {
                    selectedMonth = 11
                    selectedYear -= 1
                  } else {
                    selectedMonth -= 1
                  }
                },
                modifier = Modifier.size(48.dp).testTag("calendar_prev_month"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = DateFormatters.formatMonthYear(selectedYear, selectedMonth),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                if (selectedDayKey != null) {
                  Text(
                    text = "Ketuk ulang tanggal untuk tampilkan sebulan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              IconButton(
                onClick = {
                  selectedDayKey = null
                  if (selectedMonth == 11) {
                    selectedMonth = 0
                    selectedYear += 1
                  } else {
                    selectedMonth += 1
                  }
                },
                modifier = Modifier.size(48.dp).testTag("calendar_next_month"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
              }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
              listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab").forEach { dayName ->
                Text(
                  text = dayName,
                  modifier = Modifier.weight(1f),
                  textAlign = TextAlign.Center,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            val monthCells = remember(selectedYear, selectedMonth) {
              buildMonthGrid(selectedYear, selectedMonth)
            }
            val todayKey = remember { DateFormatters.dayKey(System.currentTimeMillis()) }

            monthCells.chunked(7).forEach { week ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                week.forEach { dayNumber ->
                  if (dayNumber == null) {
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                  } else {
                    val cellKey = DateFormatters.dayKey(selectedYear, selectedMonth, dayNumber)
                    val dayEvents = eventsByDay[cellKey].orEmpty()
                    val isSelected = selectedDayKey == cellKey
                    val isToday = todayKey == cellKey

                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                          when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                          }
                        )
                        .then(
                          if (isToday && !isSelected) {
                            Modifier.border(
                              1.dp,
                              MaterialTheme.colorScheme.primary,
                              RoundedCornerShape(10.dp),
                            )
                          } else Modifier
                        )
                        .clickable {
                          selectedDayKey = if (isSelected) null else cellKey
                        },
                      contentAlignment = Alignment.Center,
                    ) {
                      Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                      ) {
                        Text(
                          text = dayNumber.toString(),
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = if (dayEvents.isNotEmpty() || isToday) FontWeight.Bold else FontWeight.Normal,
                          color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                          },
                        )
                        if (dayEvents.isNotEmpty()) {
                          Spacer(Modifier.height(2.dp))
                          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            dayEvents.take(3).forEach { ev ->
                              val dotColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                              } else {
                                when (ev.categoryEnum) {
                                  EventCategory.KERJA_BAKTI -> MaterialTheme.colorScheme.primary
                                  EventCategory.RAPAT -> MaterialTheme.colorScheme.tertiary
                                  EventCategory.KARANG_TARUNA -> MaterialTheme.colorScheme.secondary
                                  EventCategory.RONDA -> MaterialTheme.colorScheme.error
                                }
                              }
                              Box(
                                modifier = Modifier
                                  .size(5.dp)
                                  .clip(CircleShape)
                                  .background(dotColor),
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      item {
        val headerTitle = if (selectedDayKey != null) {
          "Agenda Tanggal $selectedDayKey"
        } else {
          "Agenda Bulan ${DateFormatters.formatMonthYear(selectedYear, selectedMonth)}"
        }
        SectionHeader(
          title = headerTitle,
          subtitle = "${visibleEvents.size} kegiatan terjadwal",
          actionLabel = if (selectedDayKey != null) "Lihat Sebulan" else null,
          onAction = { selectedDayKey = null },
        )
      }

      if (visibleEvents.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.CalendarMonth,
            title = "Tidak Ada Agenda di Periode Ini",
            description = "Pilih tanggal bertitik warna di kalender atau ganti kategori untuk melihat agenda RT 10 lainnya.",
          )
        }
      } else {
        items(visibleEvents, key = { it.id }) { event ->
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
            onAddToDeviceCalendar = { CalendarIntentHelper.addEventToDeviceCalendar(context, event) },
          )
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}

private fun buildMonthGrid(year: Int, monthZeroBased: Int): List<Int?> {
  val cal = Calendar.getInstance().apply {
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, monthZeroBased)
    set(Calendar.DAY_OF_MONTH, 1)
  }
  val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sunday=1..Saturday=7
  val leadingBlanks = firstDayOfWeek - 1
  val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  val cells = mutableListOf<Int?>()
  repeat(leadingBlanks) { cells.add(null) }
  for (d in 1..daysInMonth) cells.add(d)
  while (cells.size % 7 != 0) cells.add(null)
  return cells
}
