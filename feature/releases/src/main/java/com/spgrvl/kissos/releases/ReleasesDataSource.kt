package com.spgrvl.kissos.releases

import androidx.annotation.Keep
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject

class ReleasesDataSource @Inject constructor(
    private val httpClient: HttpClient
) {

    @Keep
    @Serializable
    @Suppress("DataClassDefaultValues")
    data class ReleaseDto(
        @SerialName("tag_name")
        val releaseName: String,
        @SerialName("html_url")
        val releaseUrl: String,
        @SerialName("published_at")
        val releaseDate: String,
        @SerialName("body")
        val commits: String?,
        /** E.g. "2026.12.04.1 (226)": the version name and code */
        @SerialName("name")
        val title: String? = null,
    )

    suspend fun fetchReleaseInfo(): List<ReleaseDto>? {
        return try {
            withContext(Dispatchers.IO) {
                httpClient.get("https://api.github.com/repos/spgrvl/kissos-wallet/releases")
                    .body<List<ReleaseDto>?>()
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * A released version's notes as published in the repo for the Play Store, e.g. for a version newer than
     * this app, whose notes aren't bundled. Null if they can't be fetched.
     *
     * @param locale the fastlane locale folder, "el-GR" or "en-US"
     */
    suspend fun fetchNotes(locale: String, versionCode: String): String? {
        return try {
            withContext(Dispatchers.IO) {
                val response = httpClient.get(
                    "https://raw.githubusercontent.com/spgrvl/kissos-wallet/main/" +
                        "fastlane/metadata/android/$locale/changelogs/$versionCode.txt"
                )
                if (response.status.isSuccess()) response.bodyAsText() else null
            }
        } catch (e: Exception) {
            null
        }
    }
}
