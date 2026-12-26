package com.akira.island.core

import android.content.Context
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.platform.LocalConfiguration
import com.akira.island.data.AppLanguage
import com.akira.island.data.SettingsRepo
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.Locale

/** App and island language selection. English is the fallback for every missing translation. */
object Lang {
    /** Available app languages and their translation tables. */
    val codes = listOf("en", "id", "pt", "kk", "fr", "es", "tr", "uk")

    private var assets: android.content.res.AssetManager? = null
    private var resources: Resources? = null
    private val tables = HashMap<String, Map<String, String>>()

    /** Таблицы переводов читаются из assets — зовёт приложение при запуске. */
    fun init(context: Context) {
        assets = context.applicationContext.assets
        resources = context.resources
    }

    /** Код текущего языка из [codes]. */
    val code: String
        get() = when (val l = SettingsRepo.current.language) {
            AppLanguage.SYSTEM -> systemCode()
            AppLanguage.RU -> "en"
            else -> l.code
        }

    /** Для дат: «пятница, 24 октября», «Friday, October 24», «Jumat, 24 Oktober» */
    val locale: Locale
        get() = when (code) {
            "id" -> Locale.forLanguageTag("id")
            "pt" -> Locale.forLanguageTag("pt-BR")
            "kk" -> Locale.forLanguageTag("kk")
            "fr" -> Locale.FRENCH
            "es" -> Locale.forLanguageTag("es")
            "tr" -> Locale.forLanguageTag("tr")
            "uk" -> Locale.forLanguageTag("uk-UA")
            else -> Locale.ENGLISH
        }

    private fun systemCode(): String {
        val lang = runCatching { (resources ?: Resources.getSystem()).configuration.locales[0].language }.getOrNull() ?: Locale.getDefault().language
        // Индонезийский у старых Android — «in»
        val c = if (lang == "in") "id" else lang
        return if (c in codes) c else "en"
    }

    /** Таблица перевода языка [c]: английская строка → перевод. Пустая, если файла нет. */
    fun table(c: String): Map<String, String> = synchronized(tables) {
        tables.getOrPut(c) {
            runCatching {
                val raw = assets?.open("i18n/$c.json")?.bufferedReader()?.use { it.readText() } ?: return@runCatching emptyMap()
                Json.decodeFromString(MapSerializer(String.serializer(), String.serializer()), raw)
            }.getOrDefault(emptyMap())
        }
    }

    /** Select a localized string, falling back to English. */
    fun pick(legacy: String, english: String): String = when (val c = code) {
        "en" -> english
        else -> table(c)[english] ?: english
    }
}

/** Строка на текущем языке. */
fun tr(legacy: String, english: String): String = Lang.pick(legacy, english)

/**
 * Строка с подстановками на текущем языке: tr("Через {0} минут", "In {0} minutes", n). В переводах
 * {0}, {1}… можно переставлять — значения встанут куда нужно.
 */
fun trf(ru: String, en: String, vararg args: Any?): String {
    var s = Lang.pick(ru, en)
    args.forEachIndexed { i, a -> s = s.replace("{$i}", a.toString()) }
    return s
}

/**
 * Сменили язык (в настройках или в системе) — всё внутри рисуется заново уже на новом языке.
 * Состояние снаружи (открытая вкладка и экран) остаётся.
 */
@Composable
fun LangScope(content: @Composable () -> Unit) {
    val language by remember { SettingsRepo.state.map { it.language }.distinctUntilChanged() }.collectAsState(initial = SettingsRepo.current.language)
    // Язык системы меняется вместе с конфигурацией — чтение подписывает на неё
    LocalConfiguration.current
    key(language, Lang.code) { content() }
}
