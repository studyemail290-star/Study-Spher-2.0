package com.example.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.StudentEntity
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val existingStudents: StateFlow<List<StudentEntity>> = authRepository.observeAllStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun register(
        name: String,
        email: String,
        password: String,
        confirmPassword: String,
        learningGoals: String,
        avatarUri: String?,
        onSuccess: () -> Unit
    ) {
        if (name.trim().length < 2) {
            _uiState.value = AuthUiState(errorMessage = "Student name must be at least 2 characters.")
            return
        }
        if (password.length < 6) {
            _uiState.value = AuthUiState(errorMessage = "Password must be at least 6 characters.")
            return
        }
        if (password != confirmPassword) {
            _uiState.value = AuthUiState(errorMessage = "Passwords do not match.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.register(name, email, password, learningGoals, avatarUri)
            result.onSuccess {
                _uiState.value = AuthUiState(isLoading = false)
                onSuccess()
            }.onFailure { err ->
                _uiState.value = AuthUiState(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Registration failed."
                )
            }
        }
    }

    fun login(
        identifier: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.login(identifier, password)
            result.onSuccess {
                _uiState.value = AuthUiState(isLoading = false)
                onSuccess()
            }.onFailure { err ->
                _uiState.value = AuthUiState(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Login failed."
                )
            }
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
