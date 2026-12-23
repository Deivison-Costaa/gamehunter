package com.dealhunter.app.feature.events.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.SaleEvent
import com.dealhunter.app.core.domain.model.SaleEventStatus
import com.dealhunter.app.core.domain.repository.EventCalendarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

private val RECENT_WINDOW: Duration = Duration.ofDays(30)

@HiltViewModel
class EventsViewModel
    @Inject
    constructor(
        private val repository: EventCalendarRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(EventsUiState())
        val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

        init {
            load()
        }

        private fun load() {
            viewModelScope.launch {
                try {
                    val events = repository.loadEvents()
                    val now = Instant.now()
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            ongoing = events.filterStatus(now, SaleEventStatus.ONGOING),
                            upcoming = events.filterStatus(now, SaleEventStatus.UPCOMING),
                            recent = events.filterRecent(now),
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e(e, "EventsViewModel: falha ao carregar eventos")
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }

        private fun List<SaleEvent>.filterStatus(
            now: Instant,
            status: SaleEventStatus,
        ): List<SaleEvent> = filter { it.status(now) == status }.sortedBy { it.startDate }

        private fun List<SaleEvent>.filterRecent(now: Instant): List<SaleEvent> {
            val threshold = now.minus(RECENT_WINDOW)
            return filter { it.endDate.isBefore(now) && it.endDate.isAfter(threshold) }
                .sortedByDescending { it.endDate }
        }
    }
