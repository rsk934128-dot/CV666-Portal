package com.example.ui.developer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.ThemeMode
import com.example.ui.PortalUiState
import com.example.ui.SupportTopic
import com.example.ui.components.IdentityInfoRow
import com.example.ui.components.VerifiedStatusPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperInfoScreen(
    uiState: PortalUiState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onCopyDomain: () -> Unit,
    onCopyEmail: () -> Unit,
    onCopyUrl: () -> Unit,
    onOpenUrl: () -> Unit,
    onTopicSelected: (SupportTopic) -> Unit,
    onSubjectChanged: (String) -> Unit,
    onMessageChanged: (String) -> Unit,
    onComposeEmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("developer_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DeveloperHeaderCard()
        }

        item {
            AppearanceSelectorCard(
                selectedMode = uiState.themeMode,
                onThemeModeSelected = onThemeModeSelected
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IdentityInfoRow(
                    icon = Icons.Rounded.Public,
                    label = stringResource(R.string.label_app_domain),
                    value = PortalUiState.APP_DOMAIN,
                    copyContentDescription = stringResource(R.string.action_copy_url),
                    testTagPrefix = "dev_domain",
                    onCopy = onCopyDomain
                )
                IdentityInfoRow(
                    icon = Icons.Rounded.AlternateEmail,
                    label = stringResource(R.string.label_support_email),
                    value = PortalUiState.SUPPORT_EMAIL,
                    copyContentDescription = stringResource(R.string.action_copy_email),
                    testTagPrefix = "dev_email",
                    onCopy = onCopyEmail
                )
                IdentityInfoRow(
                    icon = Icons.Rounded.Language,
                    label = stringResource(R.string.label_login_endpoint),
                    value = uiState.portalUrl,
                    copyContentDescription = stringResource(R.string.action_copy_url),
                    testTagPrefix = "dev_url",
                    onCopy = onCopyUrl,
                    onRowClick = onOpenUrl
                )
            }
        }

        item {
            AdminAccessCard(onOpenAdminPanel = onOpenAdminPanel)
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dev_card_details),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MetadataKeyValueRow(
                        label = stringResource(R.string.label_version),
                        value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MetadataKeyValueRow(
                        label = stringResource(R.string.label_package_id),
                        value = BuildConfig.APPLICATION_ID
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MetadataKeyValueRow(
                        label = stringResource(R.string.label_platform),
                        value = stringResource(R.string.value_platform)
                    )
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dev_support_composer_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.dev_support_composer_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = stringResource(R.string.field_topic),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SupportTopic.entries.forEach { topic ->
                            val labelRes = when (topic) {
                                SupportTopic.LOGIN -> R.string.topic_login
                                SupportTopic.TECHNICAL -> R.string.topic_technical
                                SupportTopic.GENERAL -> R.string.topic_general
                            }
                            FilterChip(
                                selected = uiState.selectedTopic == topic,
                                onClick = { onTopicSelected(topic) },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier.testTag("support_topic_${topic.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.supportSubject,
                        onValueChange = onSubjectChanged,
                        label = { Text(stringResource(R.string.field_subject)) },
                        placeholder = { Text(stringResource(R.string.field_subject_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_subject_input")
                    )

                    OutlinedTextField(
                        value = uiState.supportMessage,
                        onValueChange = onMessageChanged,
                        label = { Text(stringResource(R.string.field_message)) },
                        placeholder = { Text(stringResource(R.string.field_message_hint)) },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_message_input")
                    )

                    Button(
                        onClick = onComposeEmail,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("compose_email_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_send_email))
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSelectorCard(
    selectedMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.appearance_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.appearance_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val labelRes = when (mode) {
                        ThemeMode.SYSTEM -> R.string.theme_system
                        ThemeMode.DARK -> R.string.theme_dark
                        ThemeMode.LIGHT -> R.string.theme_light
                    }
                    val icon = when (mode) {
                        ThemeMode.SYSTEM -> Icons.Rounded.Palette
                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    }
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { onThemeModeSelected(mode) },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAccessCard(onOpenAdminPanel: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(9.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dev_admin_access_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dev_admin_access_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onOpenAdminPanel,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("developer_admin_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.action_open_admin))
            }
        }
    }
}

@Composable
private fun DeveloperHeaderCard() {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                VerifiedStatusPill(label = stringResource(R.string.overview_badge))
                Text(
                    text = stringResource(R.string.dev_header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dev_header_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MetadataKeyValueRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
