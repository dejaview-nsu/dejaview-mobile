package ru.dejaview.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppResult

internal class ProfileViewModel(
    private val data: ProfileData,
    private val scope: String,
) : ViewModel() {
    private val mutable = MutableStateFlow<AppResult<ProfileDetails>?>(null)
    val details = mutable.asStateFlow()
    private var request: Job? = null

    fun load() {
        if (request?.isActive == true) return
        request =
            viewModelScope.launch {
                if (mutable.value is AppResult.Failure) mutable.value = null
                mutable.value = data.details(scope)
            }
    }
}
