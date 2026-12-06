package com.resepharian.app.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.resepharian.app.BuildConfig
import com.resepharian.app.R
import com.resepharian.app.ui.theme.ResepHarianTheme
import kotlinx.coroutines.launch

/**
 * Layar Tentang Aplikasi (S14) yang menampilkan versi dari [BuildConfig],
 * kredit TheMealDB, dan tautan kebijakan privasi.
 */
@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val privacyPolicyUrl = stringResource(id = R.string.settings_privacy_policy_url)
    val openFailedMessage = stringResource(id = R.string.settings_privacy_policy_open_failed)

    AboutContent(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        privacyPolicyUrl = privacyPolicyUrl,
        snackbarHostState = snackbarHostState,
        onPrivacyPolicyClick = {
            if (!openExternalUrl(context, privacyPolicyUrl)) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(openFailedMessage)
                }
            }
        },
        modifier = modifier,
        onNavigateBack = onNavigateBack
    )
}

/**
 * Tampilan stateless untuk layar Tentang Aplikasi (S14).
 */
@Composable
internal fun AboutContent(
    versionName: String,
    versionCode: Int,
    privacyPolicyUrl: String,
    snackbarHostState: SnackbarHostState,
    onPrivacyPolicyClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(id = R.string.settings_about_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_nav_home),
                            contentDescription = stringResource(
                                id = R.string.settings_about_icon_description
                            ),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.settings_about_version,
                                    versionName,
                                    versionCode
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = stringResource(id = R.string.settings_about_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_about_credit_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider()
                    Text(
                        text = stringResource(id = R.string.settings_about_credit_themealdb),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            PrivacyPolicySection(
                privacyPolicyUrl = privacyPolicyUrl,
                enabled = true,
                onClick = onPrivacyPolicyClick
            )

            if (onNavigateBack != null) {
                OutlinedButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_about_back_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Tombol Kebijakan Privasi bersama yang otomatis nonaktif jika URL kosong atau tidak valid.
 */
@Composable
internal fun PrivacyPolicySection(
    privacyPolicyUrl: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasValidUrl = normalizePrivacyPolicyUrl(privacyPolicyUrl) != null
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled && hasValidUrl,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Text(
                text = stringResource(id = R.string.settings_privacy_policy_button),
                style = MaterialTheme.typography.labelLarge
            )
        }
        if (!hasValidUrl) {
            Text(
                text = stringResource(id = R.string.settings_privacy_policy_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Memvalidasi dan menormalkan URL eksternal HTTP/HTTPS; mengembalikan null jika kosong atau tidak valid.
 */
internal fun normalizePrivacyPolicyUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()
    return if (lower.startsWith("https://") || lower.startsWith("http://")) {
        trimmed
    } else {
        null
    }
}

/**
 * Membuka URL kebijakan privasi pada browser eksternal dengan penanganan error aman.
 */
internal fun openExternalUrl(context: Context, rawUrl: String): Boolean {
    val normalized = normalizePrivacyPolicyUrl(rawUrl) ?: return false
    val intent = Intent(Intent.ACTION_VIEW, normalized.toUri()).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutContentPreview() {
    ResepHarianTheme {
        AboutContent(
            versionName = "1.0",
            versionCode = 1,
            privacyPolicyUrl = "",
            snackbarHostState = SnackbarHostState(),
            onPrivacyPolicyClick = {}
        )
    }
}
