package com.cortinazone.app.ui.vod

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cortinazone.app.domain.model.Category
import com.cortinazone.app.domain.model.Episode
import com.cortinazone.app.domain.model.SeriesItem
import com.cortinazone.app.domain.model.VodItem
import com.cortinazone.app.ui.catalog.CatalogUiState
import com.cortinazone.app.ui.catalog.EpisodesState
import com.cortinazone.app.ui.components.TileCard
import com.cortinazone.app.ui.components.tvFocusBorder
import com.cortinazone.app.ui.i18n.t
import com.cortinazone.app.ui.i18n.tf
import com.cortinazone.app.ui.theme.AccentOrange
import com.cortinazone.app.ui.theme.NightBlue
import com.cortinazone.app.ui.theme.Surface1
import com.cortinazone.app.ui.theme.TextSoft

/**
 * « A la carte » : catalogue VOD chargé **par catégorie** (et non en totalité)
 * pour éviter les OutOfMemoryError sur les gros serveurs.
 */
@Composable
fun VodScreen(
    state: CatalogUiState,
    episodes: EpisodesState?,
    onPlayMovie: (VodItem) -> Unit,
    onPlayEpisode: (SeriesItem, Episode) -> Unit,
    onOpenSeries: (SeriesItem) -> Unit,
    onCloseSeries: () -> Unit,
    onEnsureVod: () -> Unit,
    onSelectVodCategory: (String) -> Unit,
    onEnsureSeries: () -> Unit,
    onSelectSeriesCategory: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(tab, state.vodCategories.isEmpty(), state.seriesCategories.isEmpty(), state.demo) {
        if (tab == 0) onEnsureVod() else onEnsureSeries()
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 8.dp)) {
            Text(t("A la carte"), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(t("Films et séries du catalogue (chargés par catégorie)"), color = TextSoft, fontSize = 12.sp)
        }

        TabRow(
            selectedTabIndex = tab,
            containerColor = NightBlue,
            contentColor = AccentOrange,
        ) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                modifier = Modifier.tvFocusBorder(),
                text = { Text(t("Películas")) },
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                modifier = Modifier.tvFocusBorder(),
                text = { Text(t("Series")) },
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                if (tab == 0) {
                    CategoryStrip(state.vodCategories, state.vodCategoryId, onSelectVodCategory)
                    VodContent(
                        loading = state.vodLoading,
                        error = state.vodError,
                        count = state.movies.size,
                        emptyText = t("Aucun film dans cette catégorie."),
                    ) {
                        items(state.movies, key = { "m-" + it.id }) { movie ->
                            TileCard(
                                title = movie.title,
                                subtitle = listOfNotNull(
                                    movie.year,
                                    movie.rating?.let { r -> "★ %.1f".format(r) },
                                ).joinToString(" · ").ifBlank { null },
                                imageUrl = movie.posterUrl,
                                aspectRatio = 2f / 3f,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onPlayMovie(movie) },
                            )
                        }
                    }
                } else {
                    CategoryStrip(state.seriesCategories, state.seriesCategoryId, onSelectSeriesCategory)
                    VodContent(
                        loading = state.seriesLoading,
                        error = state.seriesError,
                        count = state.series.size,
                        emptyText = t("Aucune série dans cette catégorie."),
                    ) {
                        items(state.series, key = { "s-" + it.id }) { serie ->
                            TileCard(
                                title = serie.title,
                                subtitle = serie.year,
                                imageUrl = serie.posterUrl,
                                aspectRatio = 2f / 3f,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onOpenSeries(serie) },
                            )
                        }
                    }
                }
            }
        }
    }

    val openSeries = episodes?.let { es -> state.series.firstOrNull { it.id == es.seriesId } }
    if (episodes != null && openSeries != null) {
        AlertDialog(
            onDismissRequest = onCloseSeries,
            confirmButton = { TextButton(onClick = onCloseSeries) { Text(t("Fermer")) } },
            title = { Text(openSeries.title, color = Color.White) },
            text = { EpisodesList(episodes, onPlayEpisode = { onPlayEpisode(openSeries, it); onCloseSeries() }) },
            containerColor = Surface1,
        )
    }
}

@Composable
private fun CategoryStrip(
    categories: List<Category>,
    selectedId: String?,
    onSelect: (String) -> Unit,
) {
    if (categories.isEmpty()) return
    LazyRow(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(categories, key = { "cat-" + it.id }) { cat ->
            val selected = cat.id == selectedId
            Text(
                cat.name,
                color = if (selected) Color.Black else Color.White,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) AccentOrange else Surface1)
                    .tvFocusBorder(shape = RoundedCornerShape(18.dp))
                    .clickable { onSelect(cat.id) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun VodContent(
    loading: Boolean,
    error: String?,
    count: Int,
    emptyText: String,
    content: LazyGridScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        when {
            loading -> CircularProgressIndicator(
                color = AccentOrange,
                modifier = Modifier.align(Alignment.Center),
            )

            error != null && count == 0 -> Text(
                tf("Impossible de charger cette catégorie :\n%s", error),
                color = TextSoft,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )

            count == 0 -> Text(
                emptyText,
                color = TextSoft,
                modifier = Modifier.align(Alignment.Center),
            )

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun EpisodesList(episodes: EpisodesState, onPlayEpisode: (Episode) -> Unit) {
    when {
        episodes.loading -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
            CircularProgressIndicator(color = AccentOrange)
        }

        episodes.error != null -> Text(tf("Erreur : %s", episodes.error), color = TextSoft)

        episodes.items.isEmpty() -> Text(t("Aucun épisode disponible."), color = TextSoft)

        else -> LazyColumn(Modifier.heightIn(max = 380.dp)) {
            items(episodes.items, key = { "ep-" + it.id }) { ep ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .tvFocusBorder()
                        .clickable { onPlayEpisode(ep) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "S%02d E%02d".format(ep.season, ep.number),
                        color = AccentOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(72.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(ep.title, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("▶", color = TextSoft, fontSize = 14.sp)
                }
            }
        }
    }
}
