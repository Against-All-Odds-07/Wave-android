package io.ymusic.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One Settings group: an accent header over a rounded card holding its rows. */
@Composable
internal fun SettingsSection(title: StringResource, content: @Composable ColumnScope.() -> Unit) {
    val c = DesignColors
    Text(
        stringResource(title),
        style = DesignType.CardTitle.copy(fontSize = 13.5.sp, color = c.Accent),
        modifier = Modifier.semantics { heading() }.padding(
            start = DesignSpacing.SettingsCardInset + DesignSpacing.Space8,
            end = DesignSpacing.SettingsCardInset + DesignSpacing.Space8,
            top = DesignSpacing.SettingsSectionGap,
            bottom = DesignSpacing.Space8,
        ),
    )
    val shape = DesignShapes.Lg
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignSpacing.SettingsCardInset)
            .clip(shape)
            .background(c.SettingsCard, shape)
            .border(BorderStroke(0.5.dp, c.OutlineSoft.copy(alpha = if (c.isDark) 0.48f else 0.55f)), shape),
        content = content,
    )
}
