package com.nsp.linguaroots.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.config.ArticleLink
import com.nsp.linguaroots.config.pick
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.content.Language
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.Dropdown
import com.nsp.linguaroots.ui.EmptyState
import com.nsp.linguaroots.ui.SampleBanner
import com.nsp.linguaroots.ui.UnitCard
import com.nsp.linguaroots.ui.languageLabel
import com.nsp.linguaroots.ui.regionIndex
import com.nsp.linguaroots.ui.uiLang
import kotlinx.coroutines.launch

/** Two swipeable tabs: languages (one dropdown per African region) and articles & media links. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    config: AppConfig,
    pack: ContentPack,
    user: UserState,
    onOpenLesson: (String) -> Unit,
    onSetActive: (String) -> Unit,
    onLanguageShown: (String) -> Unit = {},
) {
    val showArticles = config.features.articles
    val pageCount = if (showArticles) 2 else 1
    val pager = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        if (showArticles) {
            PrimaryTabRow(selectedTabIndex = pager.currentPage.coerceIn(0, pageCount - 1)) {
                listOf(R.string.explore_languages, R.string.explore_articles).forEachIndexed { i, label ->
                    Tab(
                        selected = pager.currentPage == i,
                        onClick = { scope.launch { pager.animateScrollToPage(i) } },
                        text = { Text(stringResource(label)) },
                    )
                }
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            if (page == 0) LanguagesPage(config, pack, user, onOpenLesson, onSetActive, onLanguageShown)
            else ArticlesPage(config, pack)
        }
    }
}

@Composable
private fun LanguagesPage(
    config: AppConfig,
    pack: ContentPack,
    user: UserState,
    onOpenLesson: (String) -> Unit,
    onSetActive: (String) -> Unit,
    onLanguageShown: (String) -> Unit,
) {
    val languages = pack.enabledLanguages()
    if (languages.isEmpty()) {
        EmptyState(stringResource(R.string.no_languages_title), stringResource(R.string.no_languages_yet))
        return
    }
    val regions = config.regions
    val ui = uiLang()
    var chosen by rememberSaveable { mutableStateOf(user.languageCode ?: languages.first().code) }
    val language: Language? = languages.firstOrNull { it.code == chosen }
    var openUnit by rememberSaveable(chosen) { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(chosen) { onLanguageShown(chosen) }
    val loadingUnits = chosen !in pack.loadedCodes()
    val units = language?.let { l -> pack.coursesFor(l.code).flatMap { it.units } } ?: emptyList()

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (pack.isSample) item { SampleBanner() }
        item {
            Text(stringResource(R.string.choose_by_region), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // One dropdown per region, in the configured order (East, West, Central, South, North).
        itemsIndexed(regions, key = { i, r -> "region-$i-" + r.id }) { i, r ->
            val inRegion = languages.filter { regionIndex(it, regions) == i }.sortedBy { languageLabel(it).lowercase() }
            Dropdown(
                label = r.label.pick(ui),
                options = inRegion,
                selected = language?.takeIf { it in inRegion },
                optionLabel = { languageLabel(it) },
                onSelect = { chosen = it.code },
            )
        }
        val others = languages.filter { regionIndex(it, regions) >= regions.size }
        if (others.isNotEmpty()) {
            item {
                Dropdown(
                    label = stringResource(R.string.region_other),
                    options = others,
                    selected = language?.takeIf { it in others },
                    optionLabel = { languageLabel(it) },
                    onSelect = { chosen = it.code },
                )
            }
        }
        if (language != null) {
            item {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(languageLabel(language), style = MaterialTheme.typography.titleLarge)
                    if (language.varieties.isNotEmpty()) {
                        Text(
                            stringResource(R.string.varieties_list, language.varieties.joinToString(", ") { it.name }),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (language.code == user.languageCode) {
                        Text(stringResource(R.string.active_language), style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary)
                    } else {
                        TextButton(onClick = { onSetActive(language.code) }, contentPadding = PaddingValues(0.dp)) {
                            Text(stringResource(R.string.set_active))
                        }
                    }
                }
            }
            if (loadingUnits) {
                item { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth()) }
            } else if (units.isEmpty()) {
                item { Text(stringResource(R.string.no_lessons_yet), style = MaterialTheme.typography.bodyMedium) }
            }
            itemsIndexed(units, key = { i, u -> "unit-$i-" + u.id }) { _, u ->
                UnitCard(
                    unit = u,
                    user = user,
                    expanded = openUnit == u.id,
                    onToggle = { openUnit = if (openUnit == u.id) null else u.id },
                    onOpenLesson = onOpenLesson,
                )
            }
        }
    }
}

@Composable
private fun ArticlesPage(config: AppConfig, pack: ContentPack) {
    val context = LocalContext.current
    val all = config.articles
    if (all.isEmpty()) {
        EmptyState(stringResource(R.string.articles_empty_title), stringResource(R.string.articles_empty_body))
        return
    }
    val allLabel = stringResource(R.string.articles_all)
    // Filter: everything, or the items about one language.
    val codes: List<String> = listOf("") + all.map { it.languageCode }.filter { it.isNotBlank() }.distinct()
    var filter by rememberSaveable { mutableStateOf("") }
    val shown = if (filter.isBlank()) all else all.filter { it.languageCode == filter }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (codes.size > 1) {
            item {
                Dropdown(
                    label = stringResource(R.string.articles_about),
                    options = codes,
                    selected = filter,
                    optionLabel = { c -> if (c.isBlank()) allLabel else pack.languages.firstOrNull { it.code == c }?.let { languageLabel(it) } ?: c },
                    onSelect = { filter = it },
                )
            }
        }
        items(shown, key = { "article-" + it.id }) { a -> ArticleCard(a) { openLink(context, a.url) } }
    }
}

@Composable
private fun ArticleCard(a: ArticleLink, onOpen: () -> Unit) {
    val kind = when (a.kind) {
        "video" -> stringResource(R.string.kind_video)
        "audio" -> stringResource(R.string.kind_audio)
        "website" -> stringResource(R.string.kind_website)
        else -> stringResource(R.string.kind_article)
    }
    val host = try { Uri.parse(a.url).host?.removePrefix("www.") } catch (e: Exception) { null } ?: ""
    OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                listOf(kind, a.source.ifBlank { host }).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(a.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (a.summary.isNotBlank()) {
                Text(a.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Opens a link in the phone's browser or video app; never crashes if nothing can open it. */
fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, context.getString(R.string.no_browser), Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.no_browser), Toast.LENGTH_LONG).show()
    }
}
