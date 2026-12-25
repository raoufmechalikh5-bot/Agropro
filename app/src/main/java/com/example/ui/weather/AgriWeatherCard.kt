package com.example.ui.weather

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AgriTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class AgriLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

enum class SpraySuitability {
    OPTIMAL,
    CAUTION,
    UNSUITABLE
}

data class AgriWeatherData(
    val locationName: String,
    val temperatureC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val precipitationMm: Double,
    val weatherCode: Int,
    val conditionText: String,
    val sprayStatus: SpraySuitability,
    val sprayAdvice: String,
    val diseaseRiskAlert: String?,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun estimateDailyEt0Mm(): Double {
        val baseEt0 = (0.18 * temperatureC).coerceAtLeast(1.0)
        val drynessFactor = (1.0 + (60 - humidityPercent) * 0.008).coerceIn(0.65, 1.45)
        val windFactor = (1.0 + (windSpeedKmh - 8.0) * 0.015).coerceIn(0.85, 1.35)
        return (baseEt0 * drynessFactor * windFactor).coerceIn(1.0, 11.0)
    }

    fun toFieldNoteSummary(): String {
        return "الطقس (${locationName}): ${temperatureC.toInt()}°م | رطوبة ${humidityPercent}% | رياح ${windSpeedKmh.toInt()} كم/س ($conditionText)"
    }
}

object WeatherRepository {

    private const val PREFS_NAME = "agropro_weather_prefs"
    private const val KEY_NAME = "loc_name"
    private const val KEY_LAT = "loc_lat"
    private const val KEY_LON = "loc_lon"
    private const val KEY_LAT_STR = "loc_lat_double"
    private const val KEY_LON_STR = "loc_lon_double"
    private const val KEY_CACHED_JSON = "cached_weather_json"

    val presetLocations = listOf(
        AgriLocation("عين الدفلى", 36.2641, 1.9679),
        AgriLocation("البليدة (متيجة)", 36.4700, 2.8277),
        AgriLocation("الشلف", 36.1652, 1.3345),
        AgriLocation("بسكرة", 34.8504, 5.7280),
        AgriLocation("الوادي", 33.3561, 6.8632),
        AgriLocation("سطيف", 36.1911, 5.4137),
        AgriLocation("مستغانم", 35.9311, 0.0892),
        AgriLocation("معسكر", 35.3966, 0.1403),
        AgriLocation("تيارت", 35.3710, 1.3170),
        AgriLocation("الجزائر العاصمة", 36.7538, 3.0588),
        AgriLocation("قسنطينة", 36.3650, 6.6147),
        AgriLocation("تلمسان", 34.8783, -1.3150)
    )

    fun getSavedLocation(context: Context): AgriLocation {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_NAME, null)
        val latDouble = prefs.getString(KEY_LAT_STR, null)?.toDoubleOrNull()
        val lonDouble = prefs.getString(KEY_LON_STR, null)?.toDoubleOrNull()
        if (name != null && latDouble != null && lonDouble != null) {
            return AgriLocation(name, latDouble, lonDouble)
        }
        val lat = prefs.getFloat(KEY_LAT, Float.NaN)
        val lon = prefs.getFloat(KEY_LON, Float.NaN)
        return if (name != null && !lat.isNaN() && !lon.isNaN()) {
            AgriLocation(name, lat.toDouble(), lon.toDouble())
        } else {
            presetLocations.first()
        }
    }

    fun saveLocation(context: Context, location: AgriLocation) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NAME, location.name)
            .putString(KEY_LAT_STR, location.latitude.toString())
            .putString(KEY_LON_STR, location.longitude.toString())
            .putFloat(KEY_LAT, location.latitude.toFloat())
            .putFloat(KEY_LON, location.longitude.toFloat())
            .apply()
    }

    fun saveCachedWeather(context: Context, data: AgriWeatherData) {
        val obj = JSONObject()
            .put("locationName", data.locationName)
            .put("temperatureC", data.temperatureC)
            .put("humidityPercent", data.humidityPercent)
            .put("windSpeedKmh", data.windSpeedKmh)
            .put("precipitationMm", data.precipitationMm)
            .put("weatherCode", data.weatherCode)
            .put("conditionText", data.conditionText)
            .put("sprayStatus", data.sprayStatus.name)
            .put("sprayAdvice", data.sprayAdvice)
            .put("diseaseRiskAlert", data.diseaseRiskAlert ?: "")
            .put("updatedAtMillis", data.updatedAtMillis)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHED_JSON, obj.toString())
            .apply()
    }

    fun getCachedWeather(context: Context): AgriWeatherData? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CACHED_JSON, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val alert = obj.optString("diseaseRiskAlert", "")
            AgriWeatherData(
                locationName = obj.getString("locationName"),
                temperatureC = obj.getDouble("temperatureC"),
                humidityPercent = obj.getInt("humidityPercent"),
                windSpeedKmh = obj.getDouble("windSpeedKmh"),
                precipitationMm = obj.getDouble("precipitationMm"),
                weatherCode = obj.getInt("weatherCode"),
                conditionText = obj.getString("conditionText"),
                sprayStatus = SpraySuitability.valueOf(obj.getString("sprayStatus")),
                sprayAdvice = obj.getString("sprayAdvice"),
                diseaseRiskAlert = alert.ifBlank { null },
                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchCity(query: String): List<AgriLocation> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=ar&format=json")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
            }
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val results = json.optJSONArray("results") ?: return@withContext emptyList()
            List(results.length()) { i ->
                val item = results.getJSONObject(i)
                val cityName = item.optString("name", clean)
                val admin1 = item.optString("admin1", "")
                val country = item.optString("country", "")
                val displayName = listOf(cityName, admin1, country)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString("، ")
                AgriLocation(
                    name = displayName,
                    latitude = item.getDouble("latitude"),
                    longitude = item.getDouble("longitude")
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun fetchAgriWeather(location: AgriLocation): Result<AgriWeatherData> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val apiUrl = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${location.latitude}" +
                "&longitude=${location.longitude}" +
                "&current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m" +
                "&timezone=auto"
            conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 10000
            }
            val status = conn.responseCode
            if (status !in 200..299) {
                return@withContext Result.failure(Exception("HTTP $status"))
            }
            val responseText = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(responseText)
            val current = root.getJSONObject("current")

            val temp = current.getDouble("temperature_2m")
            val humidity = current.getInt("relative_humidity_2m")
            val wind = current.getDouble("wind_speed_10m")
            val precip = current.getDouble("precipitation")
            val code = current.getInt("weather_code")

            val (sprayStatus, sprayAdvice) = evaluateSprayConditions(temp, humidity, wind, precip, code)
            val diseaseAlert = evaluateDiseaseRisk(temp, humidity, precip)

            Result.success(
                AgriWeatherData(
                    locationName = location.name,
                    temperatureC = temp,
                    humidityPercent = humidity,
                    windSpeedKmh = wind,
                    precipitationMm = precip,
                    weatherCode = code,
                    conditionText = mapWeatherCodeToArabic(code),
                    sprayStatus = sprayStatus,
                    sprayAdvice = sprayAdvice,
                    diseaseRiskAlert = diseaseAlert
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun evaluateSprayConditions(
        temp: Double,
        humidity: Int,
        wind: Double,
        precip: Double,
        code: Int
    ): Pair<SpraySuitability, String> {
        val isRaining = precip > 0.1 || code in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)
        return when {
            isRaining -> SpraySuitability.UNSUITABLE to "غير مناسب للرش: تساقط أمطار قد يغسل المبيد."
            wind > 18.0 -> SpraySuitability.UNSUITABLE to "غير مناسب للرش: رياح قوية (${wind.toInt()} كم/س) تسبب انجراف الرذاذ."
            temp > 33.0 -> SpraySuitability.UNSUITABLE to "غير مناسب للرش: حرارة مرتفعة تسبب تبخر المحلول واحتراق الأوراق."
            wind in 12.0..18.0 -> SpraySuitability.CAUTION to "رش بحذر: رياح متوسطة (${wind.toInt()} كم/س)، استخدم فوهات خشنة."
            humidity < 40 -> SpraySuitability.CAUTION to "رش بحذر: جفاف الجو يسرّع تبخر الرذاذ، يُفضل الرش صباحاً."
            else -> SpraySuitability.OPTIMAL to "مناسب للرش والتسميد الورقي الآن."
        }
    }

    private fun evaluateDiseaseRisk(temp: Double, humidity: Int, precip: Double): String? {
        return when {
            humidity >= 80 && temp in 14.0..26.0 ->
                "تنبيه وقائي: رطوبة عالية (${humidity}%) وحرارة معتدلة ترفع خطر الفطريات (البياض الزغبي وعين الطاووس)."
            temp <= 3.0 ->
                "تنبيه صقيع: انخفاض حاد في الحرارة قد يضر بالبراعم والشتلات."
            temp >= 37.0 ->
                "إجهاد حراري: يُنصح بتقريب فترات الري في الصباح الباكر."
            precip > 2.0 ->
                "رطوبة أرضية مرتفعة: راقب تصريف المياه لتجنب أعفان الجذور."
            else -> null
        }
    }

    private fun mapWeatherCodeToArabic(code: Int): String = when (code) {
        0 -> "سماء صافية"
        1, 2 -> "غائم جزئياً"
        3 -> "غائم كلياً"
        45, 48 -> "ضباب"
        51, 53, 55 -> "رذاذ خفيف"
        61, 63, 65 -> "أمطار"
        71, 73, 75 -> "ثلوج"
        80, 81, 82 -> "زخات مطرية"
        95, 96, 99 -> "عواصف رعدية"
        else -> "معتدل"
    }
}

@Composable
fun AgriWeatherCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = AgriTheme.semantic

    var selectedLocation by remember {
        mutableStateOf(WeatherRepository.getSavedLocation(context))
    }
    var weatherData by remember { mutableStateOf(WeatherRepository.getCachedWeather(context)) }
    var isLoading by remember { mutableStateOf(weatherData == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(selectedLocation, refreshTrigger) {
        isLoading = true
        errorMessage = null
        val result = WeatherRepository.fetchAgriWeather(selectedLocation)
        result.onSuccess { data ->
            weatherData = data
            WeatherRepository.saveCachedWeather(context, data)
            isLoading = false
        }.onFailure {
            errorMessage = "تعذر تحديث الطقس"
            isLoading = false
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { if (weatherData != null) isExpanded = !isExpanded },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = { showLocationDialog = true },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "تغيير المنطقة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedLocation.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isLoading && weatherData == null) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else if (weatherData != null) {
                    val data = weatherData!!
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactMetric(Icons.Default.WbSunny, "${data.temperatureC.toInt()}°")
                        CompactMetric(Icons.Default.WaterDrop, "${data.humidityPercent}%")
                        CompactMetric(Icons.Default.Air, "${data.windSpeedKmh.toInt()}")

                        IconButton(
                            onClick = { refreshTrigger++ },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تحديث الطقس",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (errorMessage != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        IconButton(
                            onClick = { refreshTrigger++ },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "إعادة المحاولة",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (weatherData != null) {
                val data = weatherData!!
                val (badgeBg, badgeText, badgeIcon) = when (data.sprayStatus) {
                    SpraySuitability.OPTIMAL -> Triple(
                        semantic.safeContainer,
                        semantic.safe,
                        Icons.Default.CheckCircle
                    )
                    SpraySuitability.CAUTION -> Triple(
                        semantic.warningContainer,
                        semantic.warning,
                        Icons.Default.Warning
                    )
                    SpraySuitability.UNSUITABLE -> Triple(
                        semantic.dangerContainer,
                        semantic.danger,
                        Icons.Default.Warning
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = data.sprayAdvice,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeText,
                            maxLines = if (isExpanded) 3 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${data.conditionText} • الرياح ${data.windSpeedKmh.toInt()} كم/س • التبخر ET₀ ≈ ${String.format(Locale.US, "%.1f", data.estimateDailyEt0Mm())} ملم/يوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (data.diseaseRiskAlert != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = semantic.warningContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = data.diseaseRiskAlert,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.onWarningContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLocationDialog) {
        LocationPickerDialog(
            currentLocation = selectedLocation,
            onSelectLocation = { newLoc ->
                selectedLocation = newLoc
                WeatherRepository.saveLocation(context, newLoc)
                showLocationDialog = false
            },
            onDismiss = { showLocationDialog = false }
        )
    }
}

@Composable
private fun CompactMetric(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LocationPickerDialog(
    currentLocation: AgriLocation,
    onSelectLocation: (AgriLocation) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<AgriLocation>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        val clean = searchQuery.trim()
        if (clean.length < 2) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(350)
        searchResults = WeatherRepository.searchCity(clean)
        isSearching = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تحديد موقع المزرعة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("ابحث عن بلدية أو مدينة") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isSearching) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else if (searchResults.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        searchResults.forEach { loc ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectLocation(loc) }
                            ) {
                                Text(
                                    text = loc.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Text(
                    text = "مناطق فلاحية سريعة",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeatherRepository.presetLocations.forEach { preset ->
                        FilterChip(
                            selected = preset.name == currentLocation.name,
                            onClick = { onSelectLocation(preset) },
                            label = { Text(preset.name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

enum class WeatherContextMode {
    IRRIGATION,
    FERTILIZER,
    NOTEBOOK
}

@Composable
fun WeatherContextBanner(
    mode: WeatherContextMode,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = AgriTheme.semantic
    val weather = remember(mode) { WeatherRepository.getCachedWeather(context) } ?: return
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    val (compactTitle, fullAdvice, accentColor, containerColor) = when (mode) {
        WeatherContextMode.IRRIGATION -> {
            val et0 = String.format(Locale.US, "%.1f", weather.estimateDailyEt0Mm())
            val rainNote = if (weather.precipitationMm > 0.5) {
                " • أمطار ${weather.precipitationMm} ملم"
            } else {
                " • ET₀ ≈ $et0 ملم/يوم"
            }
            Quadruple(
                "${weather.locationName}: ${weather.temperatureC.toInt()}°م$rainNote",
                "الرطوبة ${weather.humidityPercent}% والرياح ${weather.windSpeedKmh.toInt()} كم/س. يُنصح بضبط التبخر اليومي على $et0 ملم/يوم.",
                semantic.water,
                semantic.waterContainer
            )
        }
        WeatherContextMode.FERTILIZER -> {
            val isUnsuitable = weather.sprayStatus == SpraySuitability.UNSUITABLE
            val shortStatus = when {
                weather.precipitationMm > 2.0 -> "أمطار: قسّم دفعات N"
                isUnsuitable -> "غير مناسب للرش الورقي الآن"
                else -> "مناسب للتسميد (${weather.temperatureC.toInt()}°م)"
            }
            val detail = when {
                weather.precipitationMm > 2.0 -> "الأمطار المسجلة (${weather.precipitationMm} ملم) قد تغسل النيتروجين؛ قسّم السماد على دفعات."
                isUnsuitable -> weather.sprayAdvice
                else -> "درجة الحرارة (${weather.temperatureC.toInt()}°م) والرطوبة (${weather.humidityPercent}%) مناسبتان للتسميد الأرضي والورقي."
            }
            Quadruple(
                "${weather.locationName} • $shortStatus",
                detail,
                if (isUnsuitable) semantic.danger else semantic.safe,
                if (isUnsuitable) semantic.dangerContainer else semantic.safeContainer
            )
        }
        WeatherContextMode.NOTEBOOK -> {
            Quadruple(
                weather.toFieldNoteSummary(),
                "اضغط «نسخ» لإرفاق هذه الظروف الجوية في ملاحظات التجربة أو المعاملة الحقلية.",
                MaterialTheme.colorScheme.secondary,
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            )
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = MaterialTheme.shapes.small,
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WbSunny,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = compactTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (mode == WeatherContextMode.NOTEBOOK) {
                    Text(
                        text = if (copied) "تم ✓" else "نسخ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier
                            .clickable {
                                clipboard.setText(AnnotatedString(weather.toFieldNoteSummary()))
                                copied = true
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Text(
                    text = fullAdvice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
