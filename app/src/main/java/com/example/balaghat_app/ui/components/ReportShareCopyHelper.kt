package com.example.balaghat_app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.util.ReportTemplateFormatter
import com.example.balaghat_app.ui.theme.BalaghatTheme

fun copyReportTextToClipboard(
    context: Context,
    view: View,
    text: String
) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("report_text", text))
    view.performLightConfirmHaptic()
}

fun buildFormattedShareReportIntent(
    details: ReportWithDetails,
    preferences: AppPreferences,
    imageUris: List<Uri>,
    untitledFallback: String,
    templateIdOverride: String? = null
): Intent {
    val formattedText = ReportTemplateFormatter.formatReport(
        details = details,
        preferences = preferences,
        untitledFallback = untitledFallback,
        templateIdOverride = templateIdOverride
    )
    val subject = details.report.displayTitle(untitledFallback)

    return when {
        imageUris.isEmpty() -> Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, formattedText)
        }

        imageUris.size == 1 -> Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, formattedText)
            putExtra(Intent.EXTRA_STREAM, imageUris.first())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, formattedText)
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(imageUris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}

@Composable
fun ReportTextPreviewDialog(
    details: ReportWithDetails,
    preferences: AppPreferences,
    untitledFallback: String,
    onCopy: (String) -> Unit,
    onShare: (templateId: String) -> Unit,
    onDone: () -> Unit
) {
    val defaultTemplateName = stringResource(R.string.template_preset_default)
    val templates = remember(preferences, defaultTemplateName) {
        ReportTemplateFormatter.allTemplates(preferences, defaultTemplateName)
    }
    var selectedTemplateId by remember(preferences.activeShareTemplateId, templates) {
        mutableStateOf(
            if (templates.any { it.id == preferences.activeShareTemplateId }) {
                preferences.activeShareTemplateId
            } else {
                ReportTemplateFormatter.DEFAULT_TEMPLATE_ID
            }
        )
    }
    val formattedText = remember(details, preferences, untitledFallback, selectedTemplateId) {
        ReportTemplateFormatter.formatReport(
            details = details,
            preferences = preferences,
            untitledFallback = untitledFallback,
            templateIdOverride = selectedTemplateId
        )
    }

    Dialog(
        onDismissRequest = onDone,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val darkBorder = if (BalaghatTheme.colors.isDark) {
            BorderStroke(0.8.dp, BalaghatTheme.colors.divider)
        } else {
            null
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BalaghatTheme.colors.card,
            border = darkBorder,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.post_save_preview_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = BalaghatTheme.colors.tabContainer,
                        border = darkBorder,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDone)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    templates.forEach { tpl ->
                        val isSelected = tpl.id == selectedTemplateId
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                BalaghatTheme.colors.accent
                            } else {
                                BalaghatTheme.colors.tabContainer
                            },
                            border = if (!isSelected) darkBorder else null,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { selectedTemplateId = tpl.id }
                        ) {
                            Text(
                                text = tpl.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) {
                                    BalaghatTheme.colors.onAccent
                                } else {
                                    BalaghatTheme.colors.primaryText
                                },
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BalaghatTheme.colors.tabContainer,
                    border = darkBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 110.dp, max = 360.dp)
                ) {
                    Text(
                        text = formattedText.ifBlank { "—" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onCopy(formattedText) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, BalaghatTheme.colors.divider),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BalaghatTheme.colors.tabContainer,
                            contentColor = BalaghatTheme.colors.primaryText
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Button(
                        onClick = { onShare(selectedTemplateId) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BalaghatTheme.colors.accent,
                            contentColor = BalaghatTheme.colors.onAccent
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.action_share),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
