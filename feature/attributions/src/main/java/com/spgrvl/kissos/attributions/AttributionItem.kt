package com.spgrvl.kissos.attributions

import androidx.annotation.StringRes

sealed interface AttributionItem {
    data class Attribution(val name: String, val link: String) : AttributionItem
    data class Divider(@param:StringRes val sectionName: Int) : AttributionItem
}
