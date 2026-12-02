package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalStonicColors
import com.example.ui.theme.fontFamilyForText

@Composable
fun FirebaseSampleNoticeBanner(
    compact: Boolean = true,
    modifier: Modifier = Modifier
) {
    val stonicColors = LocalStonicColors.current
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(stonicColors.noticeBackground)
            .border(1.dp, stonicColors.subtleBorder, shape)
            .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp)
            .testTag("firebase_sample_notice"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = stonicColors.noticeContent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (compact) {
                stringResource(R.string.stonic_notice_compact)
            } else {
                stringResource(R.string.stonic_notice_body)
            },
            style = MaterialTheme.typography.labelMedium.copy(
                color = stonicColors.noticeContent,
                fontWeight = FontWeight.Medium
            ),
            maxLines = if (compact) 2 else 4,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BilingualText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = style.copy(fontFamily = fontFamilyForText(text)),
        modifier = modifier
    )
}
