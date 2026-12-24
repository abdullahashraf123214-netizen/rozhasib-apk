package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.PolicyType
import com.example.core.localization.RozStrings
import com.example.core.localization.getPolicyDocument
import com.example.ui.components.ActionListRow
import com.example.ui.components.BilingualToggleChip
import com.example.ui.components.CalmTopBar
import com.example.ui.components.PrimaryBrandButton
import com.example.ui.components.RupeeBrandBadge
import com.example.ui.components.SecondaryBrandButton
import com.example.ui.components.SectionCard
import com.example.ui.theme.RozHisabThemeTokens

@Composable
fun TermsGateScreen(
    strings: RozStrings,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenPolicy: (PolicyType) -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    // Strictly unticked by default per requirements
    var isChecked by rememberSaveable { mutableStateOf(false) }
    val colors = RozHisabThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RupeeBrandBadge(size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                BilingualToggleChip(currentLanguage = language, onToggle = onToggleLanguage)
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = strings.termsTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.termsSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(18.dp))
            SectionCard {
                Text(
                    text = strings.termsSummaryTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(12.dp))
                listOf(
                    strings.termsBullet1,
                    strings.termsBullet2,
                    strings.termsBullet3,
                    strings.termsBullet4
                ).forEach { bullet ->
                    Row(
                        modifier = Modifier.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.mint,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionCard {
                ActionListRow(
                    icon = Icons.Rounded.Shield,
                    title = strings.privacyPolicy,
                    iconTint = colors.mint,
                    iconBackground = colors.mintContainer,
                    onClick = { onOpenPolicy(PolicyType.PRIVACY) },
                    testTag = "terms_open_privacy"
                )
                ActionListRow(
                    icon = Icons.Rounded.Description,
                    title = strings.termsOfService,
                    onClick = { onOpenPolicy(PolicyType.TERMS) },
                    testTag = "terms_open_service"
                )
                ActionListRow(
                    icon = Icons.Rounded.ReceiptLong,
                    title = strings.refundPolicy,
                    iconTint = colors.onGoldContainer,
                    iconBackground = colors.goldContainer,
                    onClick = { onOpenPolicy(PolicyType.REFUND) },
                    testTag = "terms_open_refund"
                )
                ActionListRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = strings.accountDeletion,
                    iconTint = MaterialTheme.colorScheme.error,
                    iconBackground = MaterialTheme.colorScheme.errorContainer,
                    onClick = { onOpenPolicy(PolicyType.ACCOUNT_DELETION) },
                    testTag = "terms_open_deletion"
                )
            }
            Spacer(Modifier.height(18.dp))
        }

        // Fixed consent bar at bottom
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.softCard,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isChecked = !isChecked }
                        .padding(vertical = 4.dp)
                        .testTag("terms_checkbox_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { isChecked = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("terms_accept_checkbox")
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.termsCheckboxLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryBrandButton(
                        text = strings.decline,
                        onClick = onDecline,
                        modifier = Modifier
                            .weight(0.42f)
                            .testTag("terms_decline_button")
                    )
                    PrimaryBrandButton(
                        text = strings.acceptContinue,
                        enabled = isChecked,
                        onClick = onAccept,
                        modifier = Modifier
                            .weight(0.58f)
                            .testTag("terms_accept_button")
                    )
                }
            }
        }
    }
}

@Composable
fun TermsDeclinedScreen(
    strings: RozStrings,
    onReviewAgain: () -> Unit,
    onExitApp: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        SectionCard(modifier = Modifier.widthIn(max = 460.dp)) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Policy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = strings.declinedTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.declinedBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(22.dp))
            PrimaryBrandButton(
                text = strings.reviewAgain,
                onClick = onReviewAgain,
                modifier = Modifier.testTag("terms_review_again_button")
            )
            Spacer(Modifier.height(10.dp))
            SecondaryBrandButton(
                text = strings.exitApp,
                onClick = onExitApp,
                modifier = Modifier.testTag("terms_exit_app_button")
            )
        }
    }
}

@Composable
fun PolicyDetailScreen(
    type: PolicyType,
    strings: RozStrings,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val doc = getPolicyDocument(type, language)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        CalmTopBar(
            title = doc.title,
            backContentDescription = strings.back,
            onBack = onBack,
            language = language,
            onToggleLanguage = onToggleLanguage
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = doc.updatedLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            doc.sections.forEach { section ->
                SectionCard {
                    Text(
                        text = section.heading,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = section.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
