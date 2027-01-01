package com.spgrvl.kissos.widget.balance

import android.content.Context
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.data.model.toCloseTimeRange
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.pure.data.ClosedTimeRange
import java.time.Month
import java.time.format.TextStyle
import javax.inject.Inject

private const val HiddenAmount = "••••"

/** What every widget with money needs to know. */
internal class WidgetSettings @Inject constructor(
    private val settingsDao: SettingsDao,
    private val sharedPrefs: SharedPrefs,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) {
    /** Null before the app is set up. */
    suspend fun currency(): String? = settingsDao.findFirstOrNull()?.currency

    /** With the app lock on, amounts are hidden unless the user chose otherwise. */
    fun amountsHidden(): Boolean = sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false) &&
        !sharedPrefs.getBoolean(SharedPrefs.WIDGET_AMOUNTS_WHEN_LOCKED, false)

    /** The month we're in, whichever Home shows. */
    fun month(): WidgetMonth {
        val startDay = sharedPrefs.getInt(SharedPrefs.START_DATE_OF_MONTH, 1)
        val period = TimePeriod.currentMonth(startDay)
        return WidgetMonth(
            month = period.month?.takeIf { startDay == 1 }?.let { Month.of(it.monthValue) },
            range = period.toRange(startDay, timeConverter, timeProvider).toCloseTimeRange(),
        )
    }
}

/** @property month null when the user's month starts on another day, so it's no month with a name. */
internal class WidgetMonth(private val month: Month?, val range: ClosedTimeRange) {
    /** "December" */
    fun name(texts: Context): String = month?.name(texts) ?: texts.getString(R.string.widget_this_month)

    /** "In December". "Δεκέμβριος" is "τον Δεκέμβριο" in a sentence, like every month. */
    fun inSentence(texts: Context): String {
        val name = month?.name(texts) ?: return texts.getString(R.string.widget_in_this_month)
        return texts.getString(R.string.in_month, if (texts.isGreek) name.removeSuffix("ς") else name)
    }

    private fun Month.name(texts: Context): String =
        getDisplayName(TextStyle.FULL_STANDALONE, texts.resources.configuration.locales[0])

    private val Context.isGreek: Boolean
        get() = resources.configuration.locales[0].language == "el"
}

/** An amount as the widgets write it. */
internal class Money(private val amount: Double, private val currency: String, private val hidden: Boolean) {
    fun text(texts: Context): String =
        if (hidden) HiddenAmount else CurrencyDisplay.money(texts, amount, currency)

    /** With a "+" when it's money that came in. */
    fun signed(texts: Context): String = if (amount > 0 && !hidden) "+${text(texts)}" else text(texts)
}
