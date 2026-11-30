package com.pumpkincoding.starshipdispatch.feature.onboarding.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pumpkincoding.starshipdispatch.core.designsystem.StarshipTheme
import org.jetbrains.compose.resources.stringResource
import starshipdispatch.feature.onboarding.presentation.generated.resources.Res
import starshipdispatch.feature.onboarding.presentation.generated.resources.onboarding_page_of

/** Page dots; read out as "Page 2 of 5". */
@Composable
internal fun PageDots(
    page: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.onboarding_page_of, page + 1, pageCount)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(pageCount) { index ->
            Surface(
                modifier = Modifier.size(8.dp),
                shape = CircleShape,
                color = if (index == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ) {}
        }
    }
}

@Preview(name = "First page")
@Composable
private fun PageDotsFirstPreview() {
    StarshipTheme { PageDots(page = 0, pageCount = 5) }
}

@Preview(name = "Last page")
@Composable
private fun PageDotsLastPreview() {
    StarshipTheme { PageDots(page = 4, pageCount = 5) }
}

@Preview(name = "Light")
@Composable
private fun PageDotsLightPreview() {
    StarshipTheme(darkTheme = false) { PageDots(page = 2, pageCount = 5) }
}
