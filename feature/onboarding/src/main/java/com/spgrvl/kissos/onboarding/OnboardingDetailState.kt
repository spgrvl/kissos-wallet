package com.spgrvl.kissos.onboarding

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class OnboardingDetailState(
    val currency: KissosCurrency,
    val language: AppLanguage?,
    val accounts: ImmutableList<AccountChoice>,
)
