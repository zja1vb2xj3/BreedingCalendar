package com.example.breedingcalendar.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.breedingcalendar.data.entity.CalendarEvent
import com.example.breedingcalendar.data.entity.CustomEventType
import java.util.Calendar
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun ColumnScope.ScheduleDetailSection(
    selectedDate: Long,
    selectedEvents: List<CalendarEvent>,
    onAddClick: () -> Unit,
    onEventLongClick: (CalendarEvent) -> Unit
) {
    Spacer(modifier = Modifier.height(18.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatDate(selectedDate),
            color = CalendarText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "+ 일정 추가",
            modifier = Modifier
                .clickable(onClick = onAddClick)
                .padding(8.dp),
            color = CalendarAccent,
            fontSize = 14.sp
        )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
    ) {
        if (selectedEvents.isEmpty()) {
            Text(
                text = "등록된 일정이 없습니다.",
                color = CalendarSubText,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(selectedEvents) { event ->
                    EventItem(
                        event = event,
                        onLongClick = { onEventLongClick(event) }
                    )
                }
            }
        }
    }
}

private fun formatDate(epochDay: Long): String {
    val calendar = CalendarViewModel.epochDayToCalendar(epochDay)

    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH) + 1
    val day = calendar.get(Calendar.DAY_OF_MONTH)

    return "${year}년 ${month}월 ${day}일"
}

fun customDayDisplayText(event: CalendarEvent): String {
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


@Composable
fun EventItem(
    event: CalendarEvent,
    onLongClick: () -> Unit
) {
    // ★ 5자 자르기 로직 제거 -> 원본 텍스트 그대로 사용
    val displayName = customDayDisplayText(event)

    val textColor = if (event.isScheduled) EventScheduledColor else EventRecordColor
    val borderColor = if (event.isScheduled) EventScheduledBorder else EventRecordBorder

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            // ★ height -> heightIn(min) 으로 변경 (최소 높이만 보장, 길면 늘어남)
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CalendarSurface)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(10.dp)
            )
            .combinedClickable(
                onClick = {},
                onLongClick = onLongClick
            )
            // 상하 패딩을 약간 주어 텍스트가 여러 줄일 때 답답하지 않게 함
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(
                    if (event.isScheduled) EventScheduledColor else CalendarAccent,
                    CircleShape
                )
        )

        Text(
            text = displayName,
            modifier = Modifier
                .padding(start = 12.dp)
                .weight(1f),
            color = textColor,
            fontWeight = FontWeight.Bold
            // ★ maxLines = 1 / overflow = Ellipsis 제거 -> 줄바꿈 허용 (전체 표시)
        )
    }
}

@Composable
fun AddEventDialog(
    customEventTypes: List<CustomEventType>,
    onDismiss: () -> Unit,
    onSaveCustom: (List<CustomEventType>, String, Int, String) -> Unit,
    onSaveMemo: (String) -> Unit
) {
    val selectedTypeIds = remember {
        mutableStateListOf<Long>()
    }

    var individualGroup by remember { mutableStateOf("") }
    var individualNumberText by remember { mutableStateOf("") }
    var memo by remember { mutableStateOf("") }

    val individualNumber = individualNumberText.toIntOrNull()

    val selectedTypes = customEventTypes.filter {
        it.id in selectedTypeIds
    }

    val hasAnyRecordInput =
        individualGroup.isNotBlank() || individualNumberText.isNotBlank()

    val hasActualRecord =
        individualGroup.isNotBlank() && individualNumber != null

    val canSave = hasActualRecord ||
            (!hasAnyRecordInput && memo.isNotBlank())

    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(
                    top = 80.dp,
                    bottom = 16.dp
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .heightIn(max = maxHeight - 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = CalendarSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "일정 추가",
                        color = CalendarText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scrollState)
                    ) {
                        Text(
                            text = "실제 기록",
                            color = CalendarAccent,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = individualGroup,
                            onValueChange = { individualGroup = it },
                            label = { Text("개체 구분") },
                            placeholder = { Text("예: 아잔틱1") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = individualNumberText,
                            onValueChange = { value ->
                                if (
                                    value.isEmpty() ||
                                    value.all { it.isDigit() }
                                ) {
                                    individualNumberText = value
                                }
                            },
                            label = { Text("번호") },
                            placeholder = { Text("예: 1") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "자동 생성할 커스텀 일정",
                            color = CalendarAccent,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        if (customEventTypes.isEmpty()) {
                            Text(
                                text = "등록된 커스텀 일정이 없습니다.",
                                color = CalendarSubText,
                                fontSize = 12.sp
                            )
                        } else {
                            customEventTypes.forEach { type ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (type.id in selectedTypeIds) {
                                                selectedTypeIds.remove(type.id)
                                            } else {
                                                selectedTypeIds.add(type.id)
                                            }
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = type.id in selectedTypeIds,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                if (type.id !in selectedTypeIds) {
                                                    selectedTypeIds.add(type.id)
                                                }
                                            } else {
                                                selectedTypeIds.remove(type.id)
                                            }
                                        }
                                    )

                                    Column {
                                        Text(
                                            text = type.name,
                                            color = CalendarText
                                        )

                                        Text(
                                            text = if (type.repeatIntervalDays > 0) {
                                                "${type.repeatIntervalDays}일 후 일정 생성"
                                            } else {
                                                "자동 일정 생성 안 함"
                                            },
                                            color = CalendarSubText,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = memo,
                            onValueChange = { memo = it },
                            label = { Text("메모") },
                            placeholder = { Text("예: 산란") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "선택한 커스텀 일정은 각각 설정된 주기로 생성됩니다.",
                            color = CalendarSubText,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(
                                "취소",
                                color = CalendarSubText
                            )
                        }

                        Button(
                            onClick = {
                                if (hasActualRecord) {
                                    onSaveCustom(
                                        selectedTypes,
                                        individualGroup,
                                        individualNumber!!,
                                        memo
                                    )
                                } else if (
                                    !hasAnyRecordInput &&
                                    memo.isNotBlank()
                                ) {
                                    onSaveMemo(memo)
                                }
                            },
                            enabled = canSave
                        ) {
                            Text("저장")
                        }
                    }
                }
            }
        }
    }
}