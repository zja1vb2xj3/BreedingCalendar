
package com.example.breedingcalendar.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.breedingcalendar.data.database.AppDatabase
import com.example.breedingcalendar.data.entity.CalendarEvent
import com.example.breedingcalendar.data.entity.CustomEventType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

data class CalendarUiState(
    val currentYear: Int,
    val currentMonth: Int,
    val selectedDate: Long,
    val events: List<CalendarEvent> = emptyList(),
    val customEventTypes: List<CustomEventType> = emptyList()
)

class CalendarViewModel(application: Application) :
    AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val dao = database.calendarDao()
    private val today = Calendar.getInstance()

    private val _uiState = MutableStateFlow(
        CalendarUiState(
            currentYear = today.get(Calendar.YEAR),
            currentMonth = today.get(Calendar.MONTH),
            selectedDate = dateToEpochDay(
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH)
            )
        )
    )

    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        observeEvents()
        observeCustomEventTypes()
    }

    private fun observeEvents() {
        viewModelScope.launch {
            dao.getAllEvents().collect { events ->
                _uiState.value = _uiState.value.copy(
                    events = events
                )
            }
        }
    }

    private fun observeCustomEventTypes() {
        viewModelScope.launch {
            dao.getActiveCustomEventTypes().collect { types ->
                _uiState.value = _uiState.value.copy(
                    customEventTypes = types
                )
            }
        }
    }

    // 개별 일정 삭제
    fun deleteEvent(event: CalendarEvent) {
        viewModelScope.launch {
            database.withTransaction {
                if (event.isScheduled) {
                    dao.deleteEventById(event.id)
                } else {
                    dao.deleteScheduledEventBySourceId(event.id)
                    dao.deleteEventById(event.id)
                }
            }
        }
    }

    // 일정 수정
    // 실제 기록 수정 시 연결된 자동 생성 일정도 함께 갱신
    fun updateEvent(
        event: CalendarEvent,
        eventDate: Long,
        individualGroup: String,
        individualNumber: Int?,
        memo: String,
        eventName: String = event.eventName
    ) {
        val safeGroup = individualGroup.trim()
        val safeMemo = memo.trim()
        val safeName = eventName.trim()

        if (event.isScheduled && safeName.isBlank()) return

        // 실제 기록이라도 개체 정보가 없으면 메모 전용 일정이므로 메모만 있으면 허용
        if (!event.isScheduled && safeGroup.isBlank() && safeMemo.isBlank()) return

        viewModelScope.launch {
            database.withTransaction {

                val updatedAt = System.currentTimeMillis()

                val updatedEvent = event.copy(
                    eventName = safeName.ifBlank { event.eventName },
                    eventDate = eventDate,
                    individualGroup = safeGroup,
                    individualNumber = individualNumber,
                    memo = safeMemo,
                    updatedAt = updatedAt
                )

                dao.updateEvent(updatedEvent)

                // 예정 일정은 해당 일정만 수정
                if (event.isScheduled) {
                    return@withTransaction
                }

                // 실제 기록에 연결된 자동 생성 일정 조회
                val scheduledEvents =
                    dao.getScheduledEventsBySourceId(event.id)

                scheduledEvents.forEach { scheduledEvent ->

                    val typeId = scheduledEvent.customEventTypeId
                        ?: return@forEach

                    val customType =
                        dao.getCustomEventTypeById(typeId)
                            ?: return@forEach

                    // 간격이 0이면 자동 생성 일정 제거
                    if (customType.repeatIntervalDays <= 0) {
                        dao.deleteEventById(scheduledEvent.id)
                        return@forEach
                    }

                    val scheduledNumber =
                        (individualNumber ?: 0) +
                                if (customType.incrementNumber) 1 else 0

                    dao.updateEvent(
                        scheduledEvent.copy(
                            eventName = customType.name,
                            eventDate = eventDate +
                                    customType.repeatIntervalDays,
                            individualGroup = safeGroup,
                            individualNumber = scheduledNumber,
                            memo = safeMemo,
                            updatedAt = updatedAt
                        )
                    )
                }
            }
        }
    }

    // 커스텀 일정 종류 삭제
// 커스텀 일정 종류 삭제
    // 커스텀 일정 종류 삭제 — 타입과 그 타입의 스케줄만 제거, 부모(실제 기록)와 다른 타입 스케줄은 보존
    fun deleteCustomEventTypes(typeIds: List<Long>) {
        if (typeIds.isEmpty()) return

        viewModelScope.launch {
            database.withTransaction {
                typeIds.distinct().forEach { typeId ->
                    // 1) 이 타입이 만든 예정 일정만 삭제
                    dao.deleteScheduledEventsByCustomEventTypeId(typeId)

                    // 2) 타입 정의 삭제
                    dao.deleteCustomEventTypeById(typeId)
                }

            }
        }
    }

    fun moveMonth(amount: Int) {
        val state = _uiState.value

        val calendar = GregorianCalendar(
            state.currentYear,
            state.currentMonth,
            1
        )

        calendar.add(Calendar.MONTH, amount)

        _uiState.value = state.copy(
            currentYear = calendar.get(Calendar.YEAR),
            currentMonth = calendar.get(Calendar.MONTH)
        )
    }

    fun goToToday() {
        val calendar = Calendar.getInstance()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        _uiState.value = _uiState.value.copy(
            currentYear = year,
            currentMonth = month,
            selectedDate = dateToEpochDay(year, month, day)
        )
    }

    fun selectDate(date: Long) {
        _uiState.value = _uiState.value.copy(
            selectedDate = date
        )
    }

    fun addCustomEventType(
        name: String,
        intervalDays: Int,
        incrementNumber: Boolean
    ) {
        val safeName = name.trim()

        if (safeName.isBlank() || intervalDays < 0) return

        viewModelScope.launch {
            dao.insertCustomEventType(
                CustomEventType(
                    name = safeName,
                    repeatIntervalDays = intervalDays,
                    memoFormat = "%s %d",
                    incrementNumber = incrementNumber
                )
            )
        }
    }

    // 커스텀 일정 설정 수정
    fun updateCustomEventType(type: CustomEventType) {
        val safeName = type.name.trim()

        if (safeName.isBlank() || type.repeatIntervalDays < 0) return

        viewModelScope.launch {
            dao.updateCustomEventType(
                type.copy(
                    name = safeName
                )
            )
        }
    }

    // 실제 기록 및 자동 생성 일정 등록
    fun addEvent(
        types: List<CustomEventType>,
        individualGroup: String,
        individualNumber: Int,
        memo: String
    ) {
        val selectedDate = _uiState.value.selectedDate
        val safeGroup = individualGroup.trim()
        val safeMemo = memo.trim()

        if (safeGroup.isBlank()) return

        viewModelScope.launch {
            database.withTransaction {

                // 실제 기록은 한 번만 생성
                val eventId = dao.insertEvent(
                    CalendarEvent(
                        eventName = "메모",
                        customEventTypeId = null,
                        eventDate = selectedDate,
                        isScheduled = false,
                        individualGroup = safeGroup,
                        individualNumber = individualNumber,
                        memo = safeMemo
                    )
                )

                // 선택한 모든 커스텀 일정의 자동 생성
                val scheduledEvents = types
                    .filter { it.repeatIntervalDays > 0 }
                    .map { type ->

                        val scheduledNumber =
                            individualNumber +
                                    if (type.incrementNumber) 1 else 0

                        CalendarEvent(
                            eventName = type.name,
                            customEventTypeId = type.id,
                            eventDate = selectedDate +
                                    type.repeatIntervalDays,
                            isScheduled = true,
                            sourceEventId = eventId,
                            individualGroup = safeGroup,
                            individualNumber = scheduledNumber,
                            memo = safeMemo
                        )
                    }

                if (scheduledEvents.isNotEmpty()) {
                    dao.insertEvents(scheduledEvents)
                }
            }
        }
    }

    // 메모만 등록
    fun addMemoEvent(memo: String) {
        val safeMemo = memo.trim()

        if (safeMemo.isBlank()) return

        val selectedDate = _uiState.value.selectedDate

        viewModelScope.launch {
            dao.insertEvent(
                CalendarEvent(
                    eventName = "메모",
                    customEventTypeId = null,
                    eventDate = selectedDate,
                    isScheduled = false,
                    memo = safeMemo
                )
            )
        }
    }

    companion object {

        fun dateToEpochDay(
            year: Int,
            month: Int,
            day: Int
        ): Long {
            val calendar = GregorianCalendar(
                TimeZone.getTimeZone("UTC")
            )

            calendar.clear()
            calendar.set(year, month, day)

            return calendar.timeInMillis / 86_400_000L
        }

        fun epochDayToCalendar(epochDay: Long): Calendar {
            val calendar = GregorianCalendar(
                TimeZone.getTimeZone("UTC")
            )

            calendar.timeInMillis = epochDay * 86_400_000L

            return calendar
        }
    }
}
