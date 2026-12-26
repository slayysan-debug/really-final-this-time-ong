package com.akira.island.island

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.IslandBus
import com.akira.island.core.Lang
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.data.ExpandStyle
import com.akira.island.data.ExtraSettings
import com.akira.island.data.IslandSettings
import com.akira.island.service.WeatherInfo
import com.akira.island.service.WeatherRepo
import java.util.Date
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun PanelWeather(s: IslandSettings, extras: ExtraSettings, now: Long) {
    val weather by WeatherRepo.state.collectAsState()
    val loading by WeatherRepo.loading.collectAsState()
    val error by WeatherRepo.error.collectAsState()
    val locked by IslandBus.locked.collectAsState()
    val scope = rememberCoroutineScope()
    val details = briefDetails(extras, locked, null, weather, now, loading, error)
    val city = details.weatherCity ?: return
    val current = details.weather
    val status = when {
        details.weatherLoading -> tr("Загрузка погоды…", "Loading weather…")
        details.weatherError != null -> details.weatherError
        current != null -> current.summary()
        else -> tr("Погода пока недоступна", "Weather is not available yet")
    }
    val preview = LocalIslandPreview.current
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(15.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(enabled = !preview && !loading, role = Role.Button,
                onClickLabel = tr("Обновить погоду", "Refresh weather")) { scope.launch { WeatherRepo.refresh() } }
            .heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 7.dp).testTag("panel-weather"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (current != null) PanelWeatherIcon(current, s)
            else Icon(Icons.Rounded.Cloud, null, tint = Color.LightGray, modifier = Modifier.size(30.dp))
            Column(Modifier.weight(1f)) {
                Text(city, color = Color.White, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold.island,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(status, color = Color.LightGray, fontSize = 12.sp, lineHeight = 15.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (current != null) {
                Text(String.format(Lang.locale, "%.0f°", current.temperature), color = Color.White, fontSize = 23.sp,
                    style = Digits, maxLines = 1, softWrap = false)
            }
        }
        if (current != null) {
            val time = DateFormat.getTimeFormat(LocalContext.current).format(Date(current.updatedAt))
            Text("Open-Meteo · CC BY 4.0 · $time", color = Color.LightGray, fontSize = 10.sp, lineHeight = 12.sp)
        }
    }
}

@Composable
private fun PanelWeatherIcon(weather: WeatherInfo, s: IslandSettings) {
    val sunny = weather.code == 0 && weather.isDay != false
    if (!sunny) {
        WeatherGlyph(weather, Modifier.size(30.dp), announce = false)
        return
    }
    val screenOn by IslandBus.screenOn.collectAsState()
    val glow = remember { Animatable(0f) }
    LaunchedEffect(screenOn, s.reduceEffects, s.expandStyle) {
        if (screenOn && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT) {
            glow.snapTo(0f)
            glow.animateTo(1f, tween(1_100))
        } else glow.snapTo(1f)
    }
    Box(Modifier.size(34.dp).drawWithCache {
        val sun = Brush.radialGradient(listOf(Tints.Yellow.copy(alpha = 0.58f), Color.Transparent), radius = size.minDimension / 2)
        onDrawBehind { drawCircle(sun, alpha = 0.46f + 0.42f * sin(PI * glow.value).toFloat()) }
    }, contentAlignment = Alignment.Center) {
        WeatherGlyph(weather, Modifier.size(22.dp), announce = false)
    }
}
