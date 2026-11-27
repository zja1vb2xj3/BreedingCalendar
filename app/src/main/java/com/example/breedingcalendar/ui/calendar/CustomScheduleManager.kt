package com.example.breedingcalendar.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.breedingcalendar.data.entity.CustomEventType

@Composable
fun SelectCustomEventTypeDialog(
    customEventTypes: List<CustomEventType>,
    onDismiss: () -> Unit,
    onSelect: (CustomEventType) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalendarSurface,
        title = {
            Text(
                text = "수정할 커스텀 일정 선택",
                color = CalendarText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (customEventTypes.isEmpty()) {
                Text(
                    text = "등록된 커스텀 일정이 없습니다.",
                    color = CalendarSubText
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    items(customEventTypes) { type ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(type)
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = type.name,
                                    color = CalendarText,
                                    fontWeight = FontWeight.Medium
                                )

                                Text(
                                    text = "${type.repeatIntervalDays}일 간격",
                                    color = CalendarSubText,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "닫기",
                    color = CalendarSubText
                )
            }
        }
    )
}

@Composable
fun EditCustomEventTypeDialog(
    customEventType: CustomEventType,
    onDismiss: () -> Unit,
    onSave: (String, Int, Boolean) -> Unit
) {
    var name by remember(customEventType.id) {
        mutableStateOf(customEventType.name)
    }

    var intervalText by remember(customEventType.id) {
        mutableStateOf(customEventType.repeatIntervalDays.toString())
    }

    var incrementNumber by remember(customEventType.id) {
        mutableStateOf(customEventType.incrementNumber)
    }

    val interval = intervalText.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalendarSurface,
        title = {
            Text(
                text = "커스텀 일정 수정",
                color = CalendarText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("일정 이름") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = intervalText,
                    onValueChange = { value ->
                        if (
                            value.isEmpty() ||
                            value.all { it.isDigit() }
                        ) {
                            intervalText = value
                        }
                    },
                    label = { Text("일정 생성 간격 (Day)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = incrementNumber,
                        onCheckedChange = {
                            incrementNumber = it
                        }
                    )

                    Text(
                        text = "자동 생성 시 번호 +1",
                        color = CalendarText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        interval!!,
                        incrementNumber
                    )
                },
                enabled = name.isNotBlank() &&
                        interval != null &&
                        interval >= 0
            ) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

@Composable
fun DeleteCustomEventTypeDialog(
    customEventTypes: List<CustomEventType>,
    selectedTypeIds: SnapshotStateList<Long>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalendarSurface,
        title = {
            Text(
                text = "커스텀 일정 제거",
                color = CalendarText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (customEventTypes.isEmpty()) {
                Text(
                    text = "등록된 커스텀 일정이 없습니다.",
                    color = CalendarSubText
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    items(customEventTypes) { type ->
                        val isSelected = type.id in selectedTypeIds

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isSelected) {
                                        selectedTypeIds.remove(type.id)
                                    } else {
                                        selectedTypeIds.add(type.id)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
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

                            Text(
                                text = type.name,
                                color = CalendarText
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = selectedTypeIds.isNotEmpty()
            ) {
                Text(
                    "확인",
                    color = CalendarAccent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "취소",
                    color = CalendarSubText
                )
            }
        }
    )
}

@Composable
fun AddCustomEventTypeDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var intervalText by remember { mutableStateOf("") }
    var incrementNumber by remember { mutableStateOf(false) }

    val interval = intervalText.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalendarSurface,
        title = {
            Text(
                text = "커스텀 일정 추가",
                color = CalendarText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("일정 이름") },
                    placeholder = { Text("예: 산란") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = intervalText,
                    onValueChange = { value ->
                        if (
                            value.isEmpty() ||
                            value.all { it.isDigit() }
                        ) {
                            intervalText = value
                        }
                    },
                    label = { Text("일정 생성 간격 (Day)") },
                    placeholder = { Text("예: 30") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = incrementNumber,
                        onCheckedChange = {
                            incrementNumber = it
                        }
                    )

                    Text(
                        text = "자동 생성 시 번호 +1",
                        color = CalendarText
                    )
                }

                Text(
                    text = if (incrementNumber) {
                        "예: 아잔틱1 1 → 아잔틱1 2"
                    } else {
                        "기존 번호를 그대로 사용합니다."
                    },
                    color = CalendarSubText,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        interval!!,
                        incrementNumber
                    )
                },
                enabled = name.isNotBlank() &&
                        interval != null &&
                        interval >= 0
            ) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}