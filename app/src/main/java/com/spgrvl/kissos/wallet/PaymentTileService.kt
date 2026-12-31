package com.spgrvl.kissos.wallet

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.TileService
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.domain.AppStarter
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** The quick settings button for a new expense. */
@AndroidEntryPoint
class PaymentTileService : TileService() {
    @Inject
    lateinit var appStarter: AppStarter

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = appStarter.addTransactionStartIntent(TransactionType.EXPENSE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(intent)
        }
    }
}
