package com.example.feature.home.widgets

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.telemetry.CalendarAgendaReader
import com.example.core.telemetry.CalendarEventItem
import com.example.core.weather.WeatherCityResult
import com.example.core.weather.WeatherClient
import com.example.core.weather.WeatherSnapshot
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CalendarAgendaDashboardCard(
    use12HourClock: Boolean,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current

    var hasPermission by remember { mutableStateOf(CalendarAgendaReader.hasCalendarPermission(context)) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var events by remember { mutableStateOf<List<CalendarEventItem>>(emptyList()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) refreshTick++
    }

    LaunchedEffect(hasPermission, refreshTick) {
        if (hasPermission) {
            events = withContext(Dispatchers.IO) {
                CalendarAgendaReader.readUpcomingEvents(context, daysAhead = 7, limit = 3)
            }
        } else {
            events = emptyList()
        }
    }

    DashboardCardShell(
        testTag = "dashboard_calendar_card",
        onClick = { if (hasPermission) refreshTick++ },
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CALENDAR AGENDA",
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 1.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasPermission) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(4.dp))
                                .clickable { refreshTick++ }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("calendar_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Calendar",
                                tint = blackoutStyle.textMutedColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(4.dp))
                                .clickable { CalendarAgendaReader.openCreateEvent(context) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("calendar_add_event_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New Calendar Event",
                                tint = blackoutStyle.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (!hasPermission) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Grant Calendar access to see upcoming events.",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                        Text(
                            text = "Read locally on-device only.",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 9.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.READ_CALENDAR) },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_grant_permission_button")
                    ) {
                        Text("ALLOW", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            } else if (events.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "No events scheduled in the next 7 days.",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 11.sp
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    events.forEach { event ->
                        val stripeColor = event.calendarColor?.let { Color(it) } ?: blackoutStyle.accentColor
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(4.dp))
                                .background(blackoutStyle.bgColor.copy(alpha = 0.65f))
                                .clickable { CalendarAgendaReader.openEvent(context, event) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 3.dp, height = 22.dp)
                                    .background(stripeColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.title,
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = buildString {
                                    append(CalendarAgendaReader.formatEventWhen(event, use12Hour = use12HourClock))
                                    if (!event.location.isNullOrBlank()) {
                                        append(" • ${event.location}")
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    color = blackoutStyle.textMutedColor,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherDashboardCard(
    cityLabel: String?,
    latitude: Double?,
    longitude: Double?,
    useFahrenheit: Boolean,
    onSaveCity: (cityLabel: String, lat: Double, lon: Double) -> Unit,
    onToggleUnit: (Boolean) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val scope = rememberCoroutineScope()

    var snapshot by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showCityPicker by remember { mutableStateOf(false) }

    val hasCity = !cityLabel.isNullOrBlank() && latitude != null && longitude != null

    LaunchedEffect(cityLabel, latitude, longitude, useFahrenheit, refreshTick) {
        if (hasCity) {
            isLoading = true
            errorMsg = null
            val result = WeatherClient.fetchWeather(cityLabel!!, latitude!!, longitude!!, useFahrenheit)
            result.onSuccess { snapshot = it }
                .onFailure { errorMsg = "Unable to refresh weather" }
            isLoading = false
        } else {
            snapshot = null
            errorMsg = null
        }
    }

    DashboardCardShell(
        testTag = "dashboard_weather_card",
        onClick = { if (hasCity) refreshTick++ else showCityPicker = true },
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val iconVec = when {
                        snapshot == null -> Icons.Default.Cloud
                        snapshot!!.weatherCode in listOf(0, 1) -> Icons.Default.WbSunny
                        snapshot!!.weatherCode in 95..99 -> Icons.Default.Thunderstorm
                        snapshot!!.weatherCode in 51..67 || snapshot!!.weatherCode in 80..82 -> Icons.Default.WaterDrop
                        else -> Icons.Default.Cloud
                    }
                    Icon(
                        imageVector = iconVec,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = cityLabel?.uppercase() ?: "LOCAL WEATHER",
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasCity) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(4.dp))
                                .background(blackoutStyle.bgColor)
                                .clickable { onToggleUnit(!useFahrenheit) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("weather_unit_toggle")
                        ) {
                            Text(
                                text = if (useFahrenheit) "°F" else "°C",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(4.dp))
                            .clickable { showCityPicker = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("weather_city_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationCity,
                            contentDescription = "Choose Weather City",
                            tint = blackoutStyle.textMutedColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (!hasCity) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Set a city for live weather (no GPS or key).",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Powered by free Open-Meteo.",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 9.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { showCityPicker = true },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("weather_set_city_button")
                    ) {
                        Text("SET CITY", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            } else if (isLoading && snapshot == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = blackoutStyle.accentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fetching forecast...", color = blackoutStyle.textMutedColor, fontSize = 11.sp)
                }
            } else if (snapshot != null) {
                val s = snapshot!!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${s.temperature}${s.unitSymbol}",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.padding(bottom = 4.dp)) {
                            Text(
                                text = s.conditionLabel.uppercase(),
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Feels ${s.feelsLike}${s.unitSymbol} • H ${s.high}° / L ${s.low}°",
                                color = blackoutStyle.textMutedColor,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "HUM ${s.humidityPercent}%",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "WIND ${s.windSpeed} ${s.windUnitLabel}",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp
                        )
                        if (errorMsg != null) {
                            Text(
                                text = "Cached",
                                color = blackoutStyle.accentColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMsg ?: "Weather unavailable offline.",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = { scope.launch { refreshTick++ } },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.bgColor),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("RETRY", color = blackoutStyle.accentColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        WeatherCityPickerDialog(
            initialQuery = cityLabel?.substringBefore(",").orEmpty(),
            onPickCity = { city ->
                onSaveCity(city.displayName, city.latitude, city.longitude)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun WeatherCityPickerDialog(
    initialQuery: String,
    onPickCity: (WeatherCityResult) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val blackoutStyle = LocalBlackoutStyle.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf(initialQuery) }
    var results by remember { mutableStateOf<List<WeatherCityResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = blackoutStyle.surfaceColor,
                shape = CutCornerShape(16.dp),
                border = BorderStroke(1.dp, blackoutStyle.accentColor),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 520.dp)
                    .clickable(enabled = false) {}
                    .testTag("weather_city_picker_dialog")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SET WEATHER CITY",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = blackoutStyle.titleFontFamily
                            )
                            Text(
                                text = "No GPS needed • Free Open-Meteo lookup",
                                color = blackoutStyle.textMutedColor,
                                fontSize = 10.sp
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = blackoutStyle.textMutedColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("City name (e.g. Denver)...", color = blackoutStyle.textMutedColor, fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = blackoutStyle.textPrimaryColor,
                                unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                focusedBorderColor = blackoutStyle.accentColor,
                                unfocusedBorderColor = blackoutStyle.textMutedColor.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weather_city_search_input")
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    isSearching = true
                                    searchError = null
                                    WeatherClient.searchCity(query)
                                        .onSuccess { list ->
                                            results = list
                                            if (list.isEmpty()) searchError = "No matching cities found."
                                        }
                                        .onFailure {
                                            searchError = "Lookup failed — check network."
                                        }
                                    isSearching = false
                                }
                            },
                            enabled = query.trim().length >= 2 && !isSearching,
                            colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("weather_city_search_button")
                        ) {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    color = blackoutStyle.textPrimaryColor,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search City",
                                    tint = blackoutStyle.textPrimaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (searchError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(searchError!!, color = blackoutStyle.accentColor, fontSize = 11.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(results, key = { "${it.displayName}_${it.latitude}_${it.longitude}" }) { city ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(8.dp))
                                    .background(blackoutStyle.bgColor)
                                    .border(1.dp, blackoutStyle.textMutedColor.copy(alpha = 0.25f), CutCornerShape(8.dp))
                                    .clickable { onPickCity(city) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(blackoutStyle.accentColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = city.displayName,
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
