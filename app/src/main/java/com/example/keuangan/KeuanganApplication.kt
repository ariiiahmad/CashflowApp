package com.example.keuangan

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.keuangan.data.db.AppDatabase
import com.example.keuangan.data.repo.CategoryRepository
import com.example.keuangan.data.repo.TransactionRepository

class AppContainer(context: Context) {
    private val db = AppDatabase.build(context)
    val transactionRepository = TransactionRepository(db.transactionDao())
    val categoryRepository = CategoryRepository(db, db.categoryDao(), db.transactionDao())
}

class KeuanganApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

@Composable
fun appContainer(): AppContainer =
    (LocalContext.current.applicationContext as KeuanganApplication).container
