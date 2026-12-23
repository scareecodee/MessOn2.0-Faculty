package com.messon.faculty.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.messon.faculty.app.core.auth.AuthSecureStorage
import com.messon.faculty.app.core.auth.GoogleAuth
import com.messon.faculty.app.domain.dataModel.LoginRequest
import com.messon.faculty.app.domain.dataModel.User
import com.messon.faculty.app.domain.repository.AuthRepository
import com.messon.faculty.app.domain.repository.CollegeRepository
import com.messon.faculty.app.presentation.ui.uiState.AuthState
import com.messon.faculty.app.utils.UserRole
import com.messon.faculty.app.utils.onError
import com.messon.faculty.app.utils.onSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch



class AuthViewModel(
    private val secureStorage: AuthSecureStorage,
    private val authRepository: AuthRepository,
    private val dispatcher: CoroutineDispatcher,
    private val collegeRepository: CollegeRepository
) : ViewModel() {
    val Log = Logger.withTag("CMP_LOG")

    private val _uiState = MutableStateFlow<AuthState>(AuthState.Idle)
    val uiState: StateFlow<AuthState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value =
                if (secureStorage.isSessionValid()) {
                    AuthState.Success(
                        user = User(
                            name = secureStorage.getName(),
                            mailId = secureStorage.getEmail() ?: "",
                            profileImg = secureStorage.getPicture() ?: "",
                            id = secureStorage.getId() ?: ""
                        )
                    )
                } else {
                    AuthState.Unauthenticated
                }
        }
    }

    fun onGoogleClick(googleAuth: GoogleAuth) {
        Log.d(tag = "Notification kumar", message={"onGoogleClick start"})

        _uiState.value = AuthState.Loading

        // Keep this on Main — Credential Manager requires Main thread.
        viewModelScope.launch {
            try {
                Log.d(tag ="Notification kumar", message = {"calling getGoogleToken()"})
                val tokenResult = googleAuth.getGoogleToken()
                Log.d(tag ="Notification kumar", message = { "getGoogleToken returned: $tokenResult"})

                tokenResult
                    .onSuccess { token ->
                        Log.d(tag = "Notification kumar", message = {"Got idToken, calling backend login"})
                        authRepository.login(
                            loginRequest = LoginRequest(
                                idToken = token,
                                role = UserRole.COLLEGE_ADMIN.value,
                                collegeId = collegeRepository.selectedCollege.value?.collegeId ?: ""
                            )
                        )
                            .onSuccess { loginResponse ->
                                Log.d(tag ="Notification kumar", message={"backend login success"})
                                secureStorage.saveLogin(response = loginResponse)
                                _uiState.value = AuthState.Success(loginResponse.user)
                                Log.d(tag ="Notification kumar", message = {"emitting AuthState.Success"} )
                            }
                            .onError { error ->
                                Log.d(tag ="Notification kumar", message = {"backend login error: $error"})
                                _uiState.value = AuthState.Error(error.toString())
                            }
                    }
                    .onError { error ->
                        Log.d(tag ="Notification kumar", message = {"getGoogleToken error: $error"})
                        _uiState.value = AuthState.Error(error.toString())
                    }

            } catch (e: CancellationException) {
                Log.d(tag ="Notification kumar", message = { "onGoogleClick cancelled: ${e.message}"})
                throw e
            } catch (e: Exception) {
                Log.e(tag ="Notification kumar", message = {"onGoogleClick failed $e"})
                _uiState.value = AuthState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            secureStorage.clear()
            _uiState.value = AuthState.Unauthenticated
            onDone()
        }
    }

    fun clear() {
        viewModelScope.cancel()
    }
}