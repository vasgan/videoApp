package com.example.myapplication.profile_screen

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.data.network.ANILIBERTY_BASE_URL
import com.example.myapplication.ui.SimpleTopBar

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = { SimpleTopBar(R.string.about_app, onBackButtonClick = onBackClick) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.about_app_apis),
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyLarge
            )
            AboutLink(R.string.about_aniliberty_api, ANILIBERTY_BASE_URL)
            AboutLink(R.string.about_shikimori_api, "https://shikimori.io/api/doc/graphql")
            AboutLink(R.string.about_developer, "https://github.com/vasgan")
        }
    }
}

@Composable
private fun AboutLink(@StringRes label: Int, url: String) {
    val linkStyle = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline
        )
    )
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        supportingContent = {
            Text(
                buildAnnotatedString {
                    withLink(LinkAnnotation.Url(url, linkStyle)) { append(url) }
                }
            )
        }
    )
}
