package com.spgrvl.kissos.legacy.datamodel

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.db.entity.SettingsEntity
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import java.math.BigDecimal
import java.util.UUID

@Deprecated("Legacy data model. Will be deleted")
@Immutable
data class Settings(
    val theme: Theme,
    val baseCurrency: String,
    val bufferAmount: BigDecimal,
    val name: String,

    val id: UUID = UUID.randomUUID()
) {
    fun toEntity(): SettingsEntity = SettingsEntity(
        theme = theme,
        currency = baseCurrency,
        bufferAmount = bufferAmount.toDouble(),
        name = name,
        id = id
    )

    companion object {
        /** What the app starts with, before anything is chosen. */
        fun initial(): Settings = Settings(
            // Follows the phone's dark mode until the user picks a theme
            theme = Theme.AUTO,
            name = "",
            baseCurrency = KissosCurrency.getDefault().code,
            bufferAmount = 1000.0.toBigDecimal()
        )
    }
}
