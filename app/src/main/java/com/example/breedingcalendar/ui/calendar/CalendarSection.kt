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

        // ★ 1. 이번 달 1일부터 시작하는 42칸(6주)의 실제 날짜(EpochDay) 배열 생성
        val calendarCells = remember(currentYear, currentMonth) {
            val firstDay = CalendarViewModel.dateToEpochDay(currentYear, currentMonth, 1)
            val firstWeekday = CalendarViewModel.epochDayToCalendar(firstDay).get(Calendar.DAY_OF_WEEK) - 1

            // 이번 달 1일이 포함된 주의 '일요일' 날짜 구하기
            val startDateEpochDay = firstDay - firstWeekday

            // 42일치 날짜 생성 (이전달, 이번달, 다음달 모두 포함됨)
            (0 until 42).map { index -> startDateEpochDay + index }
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
            // ★ 2. 이번 달 날짜가 하나라도 포함된 주만 렌더링 (5주짜리 달 고려)
            calendarCells
                .chunked(7)
                .filter { week ->
                    week.any { date ->
                        CalendarViewModel.epochDayToCalendar(date).get(Calendar.MONTH) == currentMonth
                    }
                }
                .forEach { week ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        week.forEach { date ->
                            val calendar = CalendarViewModel.epochDayToCalendar(date)
                            val day = calendar.get(Calendar.DAY_OF_MONTH)
                            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1 // 0:일 ~ 6:토

                            // ★ 3. 이번 달 여부 판단
                            val isCurrentMonth = calendar.get(Calendar.MONTH) == currentMonth
                            val isSelected = date == selectedDate
                            val isToday = date == todayEpochDay
                            val dateEvents = eventsByDate[date].orEmpty()

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter
                            ) {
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
                                        // ★ 4. 이전/다음 달이면 날짜 색상을 어둡게(투명도) 처리
                                        val dayTextColor = when {
                                            !isCurrentMonth -> CalendarSubText.copy(alpha = 0.3f)
                                            isToday -> Color.Black
                                            dayOfWeek == 0 -> Color(0xFFE57373)
                                            dayOfWeek == 6 -> Color(0xFF64B5F6)
                                            else -> CalendarText
                                        }

                                        androidx.compose.material3.Text(
                                            text = day.toString(),
                                            color = dayTextColor,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // 일정 표시 (이전/다음 달 일정도 보여주고 싶다면 그대로 두고, 숨기려면 isCurrentMonth 조건 추가)
                                    if (isExpanded) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            dateEvents.take(2).forEach { event ->
                                                val eventTextColor = if (event.isScheduled) EventScheduledColor else EventRecordColor
                                                val eventBorderColor = if (event.isScheduled) EventScheduledBorder else EventRecordBorder

                                                // 이전/다음 달 일정은 흐리게 처리 (원치 않으시면 alpha 제거)
                                                val alpha = if (isCurrentMonth) 1f else 0.3f

                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(20.dp)
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .border(0.7.dp, eventBorderColor.copy(alpha = alpha), RoundedCornerShape(5.dp))
                                                        .background(eventBorderColor.copy(alpha = 0.10f * alpha), RoundedCornerShape(5.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    androidx.compose.material3.Text(
                                                        text = calendarDayEventDisplayText(event),
                                                        color = eventTextColor.copy(alpha = alpha),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                        lineHeight = 10.sp,
                                                        modifier = Modifier.padding(horizontal = 2.dp)
                                                    )
                                                }
                                            }

                                            if (dateEvents.size > 2) {
                                                androidx.compose.material3.Text(
                                                    text = "...",
                                                    color = CalendarSubText.copy(alpha = if (isCurrentMonth) 1f else 0.3f),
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
                                                .background(
                                                    CalendarAccent.copy(alpha = if (isCurrentMonth) 1f else 0.3f),
                                                    CircleShape
                                                )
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