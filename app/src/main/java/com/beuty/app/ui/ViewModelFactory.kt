package com.beuty.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.beuty.app.AppContainer
import com.beuty.app.BeutyApp
import com.beuty.app.ui.compare.CompareViewModel
import com.beuty.app.ui.library.LibraryViewModel
import com.beuty.app.ui.profile.ProfileViewModel

private fun CreationExtras.container(): AppContainer = (this[APPLICATION_KEY] as BeutyApp).container

object AppViewModelFactory {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { CompareViewModel(container()) }
        initializer { LibraryViewModel(container().imageRepository) }
        initializer { ProfileViewModel(container()) }
    }
}
