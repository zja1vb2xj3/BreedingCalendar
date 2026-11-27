package com.example.breedingcalendar.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.breedingcalendar.data.entity.CalendarEvent
import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.math.abs

val CalendarBackground = Color(0xFF121212)
val CalendarSurface = Color(0xFF1E1E1E)
val CalendarSelected = Color(0xFF345B75)
val CalendarAccent = Color(0xFF80CBC4)
val CalendarText = Color(0xFFEAEAEA)
val CalendarSubText = Color(0xFF999999)

val EventRecordColor = Color(0xFF80DEEA)
val EventScheduledColor = Color(0xFFFFB74D)

val EventRecordBorder = Color(0xFF26A69A)
val EventScheduledBorder = Color(0xFFFF9800)

@Composable
fun CalendarSection(
    modifier: Modifier = Modifier,
    currentYear: Int,
    currentMonth: Int,
    selectedDate: Long,
    events: List<CalendarEvent>,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onMoveMonth: (Int) -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val density = LocalDensity.current

    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Text(
                text = "${currentYear}년 ${currentMonth + 1}월",
                color = CalendarText,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Text(
                    text = "‹",
                    modifier = Modifier
                        .clickable { onMoveMonth(-1) }
                        .padding(horizontal = 14.dp),
                    color = CalendarText,
                    fontSize = 32.sp
                )

                androidx.compose.material3.Text(
                    text = "›",
                    modifier = Modifier
                        .clickable { onMoveMonth(1) }
                        .padding(horizontal = 14.dp),
                    color = CalendarText,
                    fontSize = 32.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            val weekdays = listOf("일", "월", "화", "수", "목", "금", "토")

            weekdays.forEachIndexed { index, day ->
                androidx.compose.material3.Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = when (index) {
                        0 -> Color(0xFFE57373)
                        6 -> Color(0xFF64B5F6)
                        else -> CalendarSubText
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val calendarCells = remember(currentYear, currentMonth) {
            val firstDay = CalendarViewModel.dateToEpochDay(currentYear, currentMonth, 1)
            val firstWeekday = CalendarViewModel.epochDayToCalendar(firstDay).get(Calendar.DAY_OF_WEEK) - 1
            val daysInMonth = GregorianCalendar(currentYear, currentMonth, 1).getActualMaximum(Calendar.DAY_OF_MONTH)

            (0 until 42).map { index ->
                val day = index - firstWeekday + 1
                if (day in 1..daysInMonth) {
                    CalendarViewModel.dateToEpochDay(currentYear, currentMonth, day)
                } else {
                    null
                }
            }
        }

        val eventsByDate = remember(events) {
            events.groupBy { it.eventDate }
        }

        val todayEpochDay = remember {
            val today = Calendar.getInstance()
            CalendarViewModel.dateToEpochDay(
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(isExpanded, currentYear, currentMonth) {
                    var dragX = 0f
                    var dragY = 0f
                    val threshold = 60.dp.toPx()

                    detectDragGestures(
                        onDragStart = {
                            dragX = 0f
                            dragY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                            change.consume()
                        },
                        onDragEnd = {
                            if (abs(dragX) > abs(dragY) && abs(dragX) > threshold) {
                                onMoveMonth(if (dragX < 0) 1 else -1)
                            } else if (abs(dragY) > abs(dragX) && abs(dragY) > threshold) {
                                onExpandedChange(dragY > 0)
                            }
                        }
                    )
                }
        ) {
            // ★ 빈 주(공백 줄) 필터링: 5주짜리 달에서 아래 빈 공간 제거
            calendarCells
                .chunked(7)
                .filter { week -> week.any { it != null } }
                .forEach { week ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        week.forEachIndexed { index, date ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter // ★ 상단 정렬로 변경
                            ) {
                                if (date != null) {
                                    val calendar = CalendarViewModel.epochDayToCalendar(date)
                                    val day = calendar.get(Calendar.DAY_OF_MONTH)
                                    val isSelected = date == selectedDate
                                    val isToday = date == todayEpochDay
                                    val dateEvents = eventsByDate[date].orEmpty()

                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(1.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onDateSelected(date) }
                                            .background(
                                                if (isSelected) CalendarSelected else Color.Transparent
                                            )
                                            .padding(horizontal = 2.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(
                                                    color = if (isToday) CalendarAccent else Color.Transparent,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            androidx.compose.material3.Text(
                                                text = day.toString(),
                                                color = if (isToday) Color.Black
                                                else if (index == 0) Color(0xFFE57373)
                                                else if (index == 6) Color(0xFF64B5F6)
                                                else CalendarText,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        if (isExpanded) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                dateEvents.take(2).forEach { event ->
                                                    val eventTextColor = if (event.isScheduled) EventScheduledColor else EventRecordColor
                                                    val eventBorderColor = if (event.isScheduled) EventScheduledBorder else EventRecordBorder

                                                    // ★★★ 일정 블럭의 높이를 20dp로 완벽히 고정 ★★★
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(20.dp) // 고정 높이
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .border(0.7.dp, eventBorderColor, RoundedCornerShape(5.dp))
                                                            .background(eventBorderColor.copy(alpha = 0.10f), RoundedCornerShape(5.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        androidx.compose.material3.Text(
                                                            text = calendarDayEventDisplayText(event),
                                                            color = eventTextColor,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1, // ★ 무조건 1줄 제한
                                                            overflow = TextOverflow.Ellipsis, // 넘치면 ... 처리
                                                            textAlign = TextAlign.Center,
                                                            lineHeight = 10.sp, // 줄 높이 최소화
                                                            modifier = Modifier.padding(horizontal = 2.dp)
                                                        )
                                                    }
                                                }

                                                if (dateEvents.size > 2) {
                                                    androidx.compose.material3.Text(
                                                        text = "...",
                                                        color = CalendarSubText,
                                                        fontSize = 9.sp,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        } else if (dateEvents.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .background(CalendarAccent, CircleShape)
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

private fun calendarDayEventDisplayText(
    event: CalendarEvent
): String {
    val prefix = listOf(
        event.individualGroup,
        event.individualNumber?.toString().orEmpty()
    )
        .filter { it.isNotBlank() }
        .joinToString(" ")

    val suffix = if (event.isScheduled) {
        event.eventName
    } else {
        event.memo
    }

    return listOf(prefix, suffix)
        .filter { it.isNotBlank() }
        .joinToString(" ")
}