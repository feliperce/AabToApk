package ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ui.theme.AabToApkTheme
import ui.theme.Blue200
import ui.theme.Blue800
import ui.theme.Green200
import ui.theme.Green800
import ui.theme.LocalSemanticColors
import ui.theme.Red200
import ui.theme.Red800
import ui.theme.Yellow200
import ui.theme.Yellow800

@Composable
fun MessageCard(
    modifier: Modifier = Modifier,
    msg: String,
    title: String = "",
    cardType: CardType,
    action: (@Composable () -> Unit)? = null
) {
    val semantic = LocalSemanticColors.current
    val containerColor = when (cardType) {
        CardType.INFO -> semantic.infoContainer
        CardType.WARNING -> semantic.warningContainer
        CardType.ERROR -> semantic.errorContainer
        CardType.SUCCESS -> semantic.successContainer
    }
    val contentColor = when (cardType) {
        CardType.INFO -> semantic.onInfoContainer
        CardType.WARNING -> semantic.onWarningContainer
        CardType.ERROR -> semantic.onErrorContainer
        CardType.SUCCESS -> semantic.onSuccessContainer
    }
    val accentColor = when (cardType) {
        CardType.INFO -> semantic.infoAccent
        CardType.WARNING -> semantic.warningAccent
        CardType.ERROR -> semantic.errorAccent
        CardType.SUCCESS -> semantic.successAccent
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = cardType.icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                if (title.isNotEmpty()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            action?.invoke()
        }
    }
}

enum class CardType(val bgColor: Color, val borderColor: Color, val icon: ImageVector) {
    INFO(Blue200, Blue800, Icons.Rounded.Info),
    WARNING(Yellow200, Yellow800, Icons.Rounded.WarningAmber),
    ERROR(Red200, Red800, Icons.Rounded.ErrorOutline),
    SUCCESS(Green200, Green800, Icons.Rounded.CheckCircle)
}

@Composable
@Preview
private fun WarningCardPreview() {
    AabToApkTheme {
        MessageCard(
            msg = "WARNING MSG!!!",
            title = "WARNING",
            cardType = CardType.WARNING
        )
    }
}

@Composable
@Preview
private fun InfoCardPreview() {
    AabToApkTheme {
        MessageCard(
            msg = "INFO MSG!!!",
            title = "INFO",
            cardType = CardType.INFO
        )
    }
}

@Composable
@Preview
private fun ErrorCardPreview() {
    AabToApkTheme {
        MessageCard(
            msg = "ERROR MSG!!!",
            title = "ERROR",
            cardType = CardType.ERROR
        )
    }
}

@Composable
@Preview
private fun SuccessCardPreview() {
    AabToApkTheme {
        MessageCard(
            msg = "SUCCESS MSG!!!",
            title = "SUCCESS",
            cardType = CardType.SUCCESS
        )
    }
}
