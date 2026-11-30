package com.ownly.app

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize
import com.ownly.app.data.ai.CaseSummaryGenerator
import com.ownly.app.data.ai.InvoiceParser
import com.ownly.app.data.ai.SellerMessageParser
import com.ownly.app.data.ocr.InvoiceTextReader
import com.ownly.app.data.repo.AttachmentStore
import com.ownly.app.data.repo.AuthRepository
import com.ownly.app.data.repo.CaseRepository
import com.ownly.app.data.repo.ProductRepository
import com.ownly.app.reminders.ReminderScheduler

/** Holds the app-wide singletons (manual, dependency-light DI). */
class OwnlyApplication : Application() {

    val authRepository: AuthRepository by lazy { AuthRepository() }
    val attachmentStore: AttachmentStore by lazy { AttachmentStore(this) }
    val productRepository: ProductRepository by lazy { ProductRepository(attachmentStore) }
    val caseRepository: CaseRepository by lazy { CaseRepository() }
    val invoiceTextReader: InvoiceTextReader by lazy { InvoiceTextReader() }
    val invoiceParser: InvoiceParser by lazy { InvoiceParser() }
    val sellerMessageParser: SellerMessageParser by lazy { SellerMessageParser() }
    val caseSummaryGenerator: CaseSummaryGenerator by lazy { CaseSummaryGenerator() }

    /**
     * False when the APK was built without app/google-services.json. The UI
     * shows setup instructions instead of letting Firebase crash at launch.
     */
    val firebaseConfigured: Boolean by lazy { FirebaseApp.getApps(this).isNotEmpty() }

    override fun onCreate() {
        super.onCreate()

        // Firebase AI Logic enforces App Check. Debug builds use the debug
        // provider, with the token pinned by src/debug/res/values/strings.xml
        // (R.string.firebase_app_check_debug_token) so every install shares the
        // one token registered in the console. Demo-only; see that file.
        if (BuildConfig.DEBUG) {
            runCatching {
                Firebase.initialize(this)
                Firebase.appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
            }
        }

        ReminderScheduler.schedule(this)
    }
}
