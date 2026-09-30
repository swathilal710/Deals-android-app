package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.scampy_hippos.deals.data.repository.AuthRepository


//Serves as a link between the UI and the repository
class RegisterViewModel : ViewModel() {
    private val repository = AuthRepository()

    // UI elements will observe these states to know what to display
    private val _registrationResult = MutableLiveData<Pair<Boolean, String?>>()
    val registrationResult: LiveData<Pair<Boolean, String?>> = _registrationResult

    fun register(email: String, password: String) {
        repository.registerUser(email, password) { success, errorMessage ->
            _registrationResult.value = Pair(success, errorMessage)
        }
    }
}