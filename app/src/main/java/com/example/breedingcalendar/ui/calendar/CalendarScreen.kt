package com.example.breedingcalendar.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.breedingcalendar.data.entity.CalendarEvent
import com.example.breedingcalendar.data.entity.CustomEventType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel
) {
    val state by viewModel.uiState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var showCustomTypeDialog by remember { mutableStateOf(false) }
    var showDeleteCustomTypeDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteCustomTypesDialog by remember { mutableStateOf(false) }
    var showEditCustomTypeListDialog by remember { mutableStateOf(false) }

    var customEventTypeToEdit by remember {
        mutableStateOf<CustomEventType?>(null)
    }

    val selectedCustomTypeIds = remember {
        mutableStateListOf<Long>()
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var isCalendarExpanded by remember { mutableStateOf(true) }

    // 일정 관련 다이얼로그 상태
    var eventActionTarget by remember { mutableStateOf<CalendarEvent?>(null) }
    var eventToEdit by remember { mutableStateOf<CalendarEvent?>(null) }
    var eventToDelete by remember { mutableStateOf<CalendarEvent?>(null) }

    // 일정 보기 바텀시트
    var showDetailSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    val selectedEvents = state.events.filter {
        it.eventDate == state.selectedDate
    }

    MaterialTheme(
        colorScheme = androidx.compose.material3.darkColorScheme(
            primary = CalendarAccent,
            secondary = CalendarAccent,
            background = CalendarBackground,
            surface = CalendarSurface,
            onPrimary = Color.Black,
            onBackground = CalendarText,
            onSurface = CalendarText
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = CalendarBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        TextButton(
                            onClick = { menuExpanded = true }
                        ) {
                            Text(
                                text = "⋮",
                                color = CalendarText,
                                fontSize = 28.sp
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("커스텀 일정 추가") },
                                onClick = {
                                    menuExpanded = false
                                    showCustomTypeDialog = true
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("커스텀 일정 수정") },
                                onClick = {
                                    menuExpanded = false
                                    showEditCustomTypeListDialog = true
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("커스텀 일정 제거") },
                                onClick = {
                                    menuExpanded = false
                                    selectedCustomTypeIds.clear()
                                    showDeleteCustomTypeDialog = true
                                }
                            )
                        }
                    }

                    TextButton(
                        onClick = { viewModel.goToToday() }
                    ) {
                        Text(
                            text = "오늘",
                            color = CalendarAccent
                        )
                    }
                }

                // 캘린더 영역
                CalendarSection(
                    modifier = Modifier.weight(1f),
                    currentYear = state.currentYear,
                    currentMonth = state.currentMonth,
                    selectedDate = state.selectedDate,
                    events = state.events,
                    isExpanded = isCalendarExpanded,
                    onExpandedChange = { isCalendarExpanded = it },
                    onMoveMonth = { amount ->
                        viewModel.moveMonth(amount)
                    },
                    onDateSelected = { date ->
                        viewModel.selectDate(date)
                        showDetailSheet = true
                    }
                )

                // 버튼 영역
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .fillMaxWidth(0.66f)
                            .height(52.dp)
                    ) {
                        Text("일정 추가")
                    }
                }
            }
        }
    }

    // 일정 보기 바텀시트
    if (showDetailSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDetailSheet = false },
            sheetState = sheetState,
            containerColor = CalendarSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
            ) {
                ScheduleDetailSection(
                    selectedDate = state.selectedDate,
                    selectedEvents = selectedEvents,
                    onAddClick = {
                        showDetailSheet = false
                        showAddDialog = true
                    },
                    onEventLongClick = { event ->
                        // ★ 롱클릭 시 액션 선택 다이얼로그 띄우기
                        eventActionTarget = event
                    }
                )
            }
        }
    }

    // ★ 액션 선택 다이얼로그 (수정 / 삭제)
    eventActionTarget?.let { event ->
        EventActionDialog(
            event = event,
            onDismiss = { eventActionTarget = null },
            onEdit = {
                eventToEdit = event
                eventActionTarget = null
            },
            onDelete = {
                eventToDelete = event
                eventActionTarget = null
            }
        )
    }

    // ★ 일정 수정 다이얼로그
    eventToEdit?.let { event ->
        EditEventDialog(
            event = event,
            onDismiss = { eventToEdit = null },
            onSave = { group, number, memo, name ->
                viewModel.updateEvent(
                    event = event,
                    eventDate = event.eventDate,
                    individualGroup = group,
                    individualNumber = number,
                    memo = memo,
                    eventName = if (event.isScheduled) name else event.eventName
                )
                eventToEdit = null
            }
        )
    }

    // 일정 삭제 확인 다이얼로그
    eventToDelete?.let { event ->
        AlertDialog(
            onDismissRequest = {
                eventToDelete = null
            },
            containerColor = CalendarSurface,
            title = {
                Text(
                    text = "일정 삭제",
                    color = CalendarText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "삭제하시겠습니까?",
                    color = CalendarText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteEvent(event)
                        eventToDelete = null
                    }
                ) {
                    Text("확인", color = CalendarAccent)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        eventToDelete = null
                    }
                ) {
                    Text("취소", color = CalendarSubText)
                }
            }
        )
    }

    // 커스텀 일정 관련 다이얼로그들...
    if (showAddDialog) {
        AddEventDialog(
            customEventTypes = state.customEventTypes,
            onDismiss = {
                showAddDialog = false
            },
            onSaveCustom = { types, group, number, memo ->
                viewModel.addEvent(
                    types = types,
                    individualGroup = group,
                    individualNumber = number,
                    memo = memo
                )
                showAddDialog = false
            },
            onSaveMemo = { memo ->
                viewModel.addMemoEvent(memo)
                showAddDialog = false
            }
        )
    }

    if (showCustomTypeDialog) {
        AddCustomEventTypeDialog(
            onDismiss = {
                showCustomTypeDialog = false
            },
            onSave = { name, intervalDays, incrementNumber ->
                viewModel.addCustomEventType(
                    name,
                    intervalDays,
                    incrementNumber
                )
                showCustomTypeDialog = false
            }
        )
    }

    if (showEditCustomTypeListDialog) {
        SelectCustomEventTypeDialog(
            customEventTypes = state.customEventTypes,
            onDismiss = {
                showEditCustomTypeListDialog = false
            },
            onSelect = { type ->
                customEventTypeToEdit = type
                showEditCustomTypeListDialog = false
            }
        )
    }

    customEventTypeToEdit?.let { type ->
        EditCustomEventTypeDialog(
            customEventType = type,
            onDismiss = {
                customEventTypeToEdit = null
            },
            onSave = { name, intervalDays, incrementNumber ->
                viewModel.updateCustomEventType(
                    type.copy(
                        name = name,
                        repeatIntervalDays = intervalDays,
                        incrementNumber = incrementNumber
                    )
                )
                customEventTypeToEdit = null
            }
        )
    }

    if (showDeleteCustomTypeDialog) {
        DeleteCustomEventTypeDialog(
            customEventTypes = state.customEventTypes,
            selectedTypeIds = selectedCustomTypeIds,
            onDismiss = {
                showDeleteCustomTypeDialog = false
                selectedCustomTypeIds.clear()
            },
            onConfirm = {
                showDeleteCustomTypeDialog = false
                showConfirmDeleteCustomTypesDialog = true
            }
        )
    }

    if (showConfirmDeleteCustomTypesDialog) {
        AlertDialog(
            onDismissRequest = {
                showConfirmDeleteCustomTypesDialog = false
                selectedCustomTypeIds.clear()
            },
            containerColor = CalendarSurface,
            title = {
                Text(
                    text = "커스텀 일정 삭제",
                    color = CalendarText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "해당 커스텀 일정을 제거하면 등록되어 있는 모든 일정이 캘린더에서 제거됩니다. 정말 삭제하시겠습니까?",
                    color = CalendarText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCustomEventTypes(
                            selectedCustomTypeIds.toList()
                        )
                        selectedCustomTypeIds.clear()
                        showConfirmDeleteCustomTypesDialog = false
                    }
                ) {
                    Text("확인", color = CalendarAccent)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirmDeleteCustomTypesDialog = false
                        selectedCustomTypeIds.clear()
                    }
                ) {
                    Text("취소", color = CalendarSubText)
                }
            }
        )
    }
}