package com.example.adiektivdeklation

import android.app.Application
import com.example.adiektivdeklation.di.AppContainer
import com.example.adiektivdeklation.ui.HasContainer

class AdjectiveTrainerApp : Application(), HasContainer {
    override var container: AppContainer? = null
}
