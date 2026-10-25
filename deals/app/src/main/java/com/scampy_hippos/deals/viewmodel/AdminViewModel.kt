package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.repository.AccountLookup
import com.scampy_hippos.deals.data.repository.AdminRepository
import com.scampy_hippos.deals.data.repository.AuditLogEntry
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.repository.StaffMember
import com.scampy_hippos.deals.data.repository.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AdminUiState(
    val isCheckingRole: Boolean = true,
    val isAdmin: Boolean = false,
    val myUid: String = "",

    val staff: List<StaffMember> = emptyList(),
    val isLoadingStaff: Boolean = false,

    val lookupResult: AccountLookup? = null,
    val isLookingUp: Boolean = false,
    val lookupError: String? = null,

    val auditLog: List<AuditLogEntry> = emptyList(),
    val isLoadingAuditLog: Boolean = false,

    val isWorking: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
) {
    // Queue health comes from the staff pool only - admins can't read support conversations themselves
    val availableStaffCount: Int get() = staff.count { it.available }
    val openConversationCount: Long get() = staff.sumOf { it.openConversationCount }
}

class AdminViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val adminRepository: AdminRepository = AdminRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    /** Call when the dashboard opens. Confirms the role before loading anything. */
    fun start() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            _uiState.update { it.copy(isCheckingRole = false, isAdmin = false) }
            return
        }

        authRepository.getUserRole(uid) { role, _ ->
            val isAdmin = role == UserRole.ADMIN
            _uiState.update { it.copy(isCheckingRole = false, isAdmin = isAdmin, myUid = uid) }
            if (isAdmin) refresh()
        }
    }

    fun refresh() {
        loadStaff()
        loadAuditLog()
    }

    private fun loadStaff() {
        _uiState.update { it.copy(isLoadingStaff = true) }
        adminRepository.loadStaff { staff, error ->
            _uiState.update {
                it.copy(
                    isLoadingStaff = false,
                    staff = staff ?: it.staff,
                    errorMessage = error?.let { e -> "Couldn't load staff: $e" } ?: it.errorMessage
                )
            }
        }
    }

    private fun loadAuditLog() {
        _uiState.update { it.copy(isLoadingAuditLog = true) }
        adminRepository.loadAuditLog { entries, error ->
            _uiState.update {
                it.copy(
                    isLoadingAuditLog = false,
                    auditLog = entries ?: it.auditLog,
                    errorMessage = error?.let { e -> "Couldn't load the audit log: $e" } ?: it.errorMessage
                )
            }
        }
    }

    fun lookUpAccount(username: String) {
        _uiState.update { it.copy(isLookingUp = true, lookupResult = null, lookupError = null) }
        adminRepository.findAccountByUsername(username) { account, error ->
            _uiState.update { it.copy(isLookingUp = false, lookupResult = account, lookupError = error) }
        }
    }

    fun clearLookup() {
        _uiState.update { it.copy(lookupResult = null, lookupError = null) }
    }

    fun promote(account: AccountLookup) {
        when {
            account.uid == _uiState.value.myUid -> return showError("You can't change your own role.")
            account.role == UserRole.ADMIN -> return showError("Admin accounts can only be changed in the Firebase console.")
            account.role == UserRole.SUPPORT -> return showError("${account.username} is already support staff.")
        }
        runAction("${account.username} is now support staff.") { done ->
            adminRepository.promoteToSupport(_uiState.value.myUid, account, done)
        }
        _uiState.update { it.copy(lookupResult = null) }
    }

    fun demote(member: StaffMember) {
        runAction("${member.username} is no longer support staff.") { done ->
            adminRepository.demoteFromSupport(_uiState.value.myUid, member, done)
        }
    }

    fun setUnavailable(member: StaffMember) {
        runAction("${member.username} won't receive new conversations.") { done ->
            adminRepository.setStaffUnavailable(_uiState.value.myUid, member, done)
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(message = null, errorMessage = null) }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message, message = null) }
    }

    private fun runAction(successMessage: String, action: ((Boolean, String?) -> Unit) -> Unit) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true, message = null, errorMessage = null) }
        action { success, error ->
            _uiState.update {
                it.copy(
                    isWorking = false,
                    message = if (success) successMessage else null,
                    errorMessage = if (success) null else (error ?: "That didn't work. Please try again.")
                )
            }
            if (success) refresh()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { AdminViewModel() }
        }
    }
}
