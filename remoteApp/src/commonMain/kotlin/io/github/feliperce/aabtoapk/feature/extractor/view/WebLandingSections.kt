package io.github.feliperce.aabtoapk.feature.extractor.view

import aabtoapk.remoteapp.generated.resources.Res
import aabtoapk.remoteapp.generated.resources.desktop_promo_badge
import aabtoapk.remoteapp.generated.resources.desktop_promo_desc
import aabtoapk.remoteapp.generated.resources.desktop_promo_title
import aabtoapk.remoteapp.generated.resources.download_desktop_app
import aabtoapk.remoteapp.generated.resources.how_it_works_subtitle
import aabtoapk.remoteapp.generated.resources.how_it_works_title
import aabtoapk.remoteapp.generated.resources.step_1_desc
import aabtoapk.remoteapp.generated.resources.step_1_title
import aabtoapk.remoteapp.generated.resources.step_2_desc
import aabtoapk.remoteapp.generated.resources.step_2_title
import aabtoapk.remoteapp.generated.resources.step_3_desc
import aabtoapk.remoteapp.generated.resources.step_3_title
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.feliperce.aabtoapk.data.remote.ServerConstants
import org.jetbrains.compose.resources.stringResource
import ui.theme.AabToApkTheme

private data class HowItWorksStep(
    val number: String,
    val icon: ImageVector,
    val title: String,
    val description: String
)

@Composable
fun WebHowItWorksSection(
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        HowItWorksStep(
            number = "01",
            icon = Icons.Rounded.UploadFile,
            title = stringResource(Res.string.step_1_title),
            description = stringResource(Res.string.step_1_desc, ServerConstants.MAX_AAB_UPLOAD_MB)
        ),
        HowItWorksStep(
            number = "02",
            icon = Icons.Rounded.Tune,
            title = stringResource(Res.string.step_2_title),
            description = stringResource(Res.string.step_2_desc)
        ),
        HowItWorksStep(
            number = "03",
            icon = Icons.Rounded.QrCode2,
            title = stringResource(Res.string.step_3_title),
            description = stringResource(Res.string.step_3_desc)
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(Res.string.how_it_works_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(Res.string.how_it_works_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 720.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    steps.forEach { step ->
                        HowItWorksStepCard(
                            step = step,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    steps.forEach { step ->
                        HowItWorksStepCard(
                            step = step,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HowItWorksStepCard(
    step: HowItWorksStep,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = step.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }

                Text(
                    text = step.number,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = step.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WebDesktopPromoCard(
    onDownloadDesktopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            val isWide = maxWidth >= 660.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DesktopPromoContent(modifier = Modifier.weight(1f))
                    DesktopPromoButton(onClick = onDownloadDesktopClick)
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DesktopPromoContent(modifier = Modifier.fillMaxWidth())
                    DesktopPromoButton(onClick = onDownloadDesktopClick)
                }
            }
        }
    }
}

@Composable
private fun DesktopPromoContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                text = stringResource(Res.string.desktop_promo_badge),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = stringResource(Res.string.desktop_promo_title, ServerConstants.MAX_AAB_UPLOAD_MB),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(Res.string.desktop_promo_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DesktopPromoButton(onClick: () -> Unit) {
    Button(
        modifier = Modifier.height(44.dp),
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.DesktopWindows,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.download_desktop_app),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Preview
@Composable
private fun WebHowItWorksSectionPreview() {
    AabToApkTheme {
        WebHowItWorksSection(modifier = Modifier.padding(16.dp))
    }
}

@Preview
@Composable
private fun WebDesktopPromoCardPreview() {
    AabToApkTheme {
        WebDesktopPromoCard(
            onDownloadDesktopClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
