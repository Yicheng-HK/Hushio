package org.hushio.app.i18n

import org.hushio.app.audio.SoundCatalog
import org.hushio.app.weather.WeatherCatalog

internal data class LocalizedNames(
    val en: String,
    val fr: String,
    val es: String,
    val ru: String,
    val ar: String,
) {
    fun pick(lang: HushioLanguage): String = when (lang) {
        HushioLanguage.ZH -> en // Never called for ZH; callers return native Chinese fallback.
        HushioLanguage.EN -> en
        HushioLanguage.FR -> fr
        HushioLanguage.ES -> es
        HushioLanguage.RU -> ru
        HushioLanguage.AR -> ar
    }
}

object SoundTranslations {

    private val categoryMap: Map<String, LocalizedNames> = mapOf(
        "favorites" to LocalizedNames("Favorites", "Favoris", "Favoritos", "Избранное", "المفضلة"),
        "local_imported" to LocalizedNames("Local", "Locaux", "Locales", "Локальные", "محلية"),
        "nature" to LocalizedNames("Nature", "Nature", "Naturaleza", "Природа", "الطبيعة"),
        "rain" to LocalizedNames("Rain", "Pluie", "Lluvia", "Дождь", "المطر"),
        "animals" to LocalizedNames("Animals", "Animaux", "Animales", "Животные", "الحيوانات"),
        "places" to LocalizedNames("Places", "Lieux", "Lugares", "Места", "الأماكن"),
        "things" to LocalizedNames("Objects", "Objets", "Objetos", "Предметы", "الأشياء"),
        "urban" to LocalizedNames("Urban", "Ville", "Ciudad", "Город", "المدينة"),
        "transport" to LocalizedNames("Transport", "Transport", "Transporte", "Транспорт", "النقل"),
        "noise" to LocalizedNames("Noise", "Bruits", "Ruido", "Шум", "الضوضاء"),
    )

    private val builtInMap: Map<String, LocalizedNames> = mapOf(
        "umbrella_rain" to LocalizedNames("Umbrella Rain", "Pluie sur parapluie", "Lluvia en paraguas", "Дождь по зонту", "مطر على المظلة"),
        "heavy_rain" to LocalizedNames("Heavy Rain", "Forte pluie", "Lluvia intensa", "Сильный дождь", "مطر غزير"),
        "thunder" to LocalizedNames("Distant Thunder", "Tonnerre lointain", "Trueno lejano", "Далёкий гром", "رعد بعيد"),
        "campfire" to LocalizedNames("Forest Campfire", "Feu de camp", "Fogata en el bosque", "Костёр в лесу", "نار المخيم"),
        "forest_birds" to LocalizedNames("Forest Birds", "Oiseaux en forêt", "Aves del bosque", "Лесные птицы", "طيور الغابة"),
        "wind" to LocalizedNames("Gentle Breeze", "Brise douce", "Brisa suave", "Лёгкий бриз", "نسيم لطيف"),
        "windmill" to LocalizedNames("Windmill", "Moulin à vent", "Molino de viento", "Ветряная мельница", "طاحونة هواء"),
        "snow_walking" to LocalizedNames("Snow Walk", "Marche sur neige", "Caminar en nieve", "Шаги по снегу", "مشي على الثلج"),
        "rowing" to LocalizedNames("Lake Rowing", "Barque sur lac", "Remo en el lago", "Гребля на озере", "تجديف في البحيرة"),
        "drifting" to LocalizedNames("Still Waters", "Eaux calmes", "Aguas tranquilas", "Тихая вода", "مياه هادئة"),
        "library" to LocalizedNames("Quiet Study", "Étude calme", "Estudio tranquilo", "Тихий кабинет", "غرفة دراسة هادئة"),
        "morning_coffee" to LocalizedNames("Morning Café", "Café du matin", "Café matinal", "Утреннее кафе", "مقهى الصباح"),
        "office" to LocalizedNames("Quiet Office", "Bureau calme", "Oficina tranquila", "Тихий офис", "مكتب هادئ"),
        "keyboard" to LocalizedNames("Keyboard", "Clavier", "Teclado", "Клавиатура", "لوحة مفاتيح"),
        "typewriter" to LocalizedNames("Typewriter", "Machine à écrire", "Máquina de escribir", "Печатная машинка", "آلة كاتبة"),
        "clock" to LocalizedNames("Clock Ticking", "Tic-tac d'horloge", "Reloj", "Тиканье часов", "دقات الساعة"),
    )

    private val weatherConditionMap: Map<Int, Pair<LocalizedNames, LocalizedNames>> = mapOf(
        // Pair(day, night) only differs for code 0 / 1; others reuse first.
        0 to (
            LocalizedNames("Clear", "Clair", "Despejado", "Ясно", "صافٍ") to
                LocalizedNames("Clear Night", "Nuit claire", "Noche despejada", "Ясная ночь", "ليلة صافية")
            ),
        1 to (
            LocalizedNames("Mostly Clear", "Peu nuageux", "Mayormente despejado", "Малооблачно", "صافٍ غالباً") to
                LocalizedNames("Partly Cloudy", "Peu nuageux", "Parcialmente nublado", "Переменная облачность", "غائم جزئياً")
            ),
        2 to (LocalizedNames("Cloudy", "Nuageux", "Nublado", "Облачно", "غائم") to LocalizedNames("Cloudy", "Nuageux", "Nublado", "Облачно", "غائم")),
        3 to (LocalizedNames("Overcast", "Couvert", "Cubierto", "Пасмурно", "ملبد بالغيوم") to LocalizedNames("Overcast", "Couvert", "Cubierto", "Пасмурно", "ملبد بالغيوم")),
        45 to (LocalizedNames("Fog", "Brouillard", "Niebla", "Туман", "ضباب") to LocalizedNames("Fog", "Brouillard", "Niebla", "Туман", "ضباب")),
        48 to (LocalizedNames("Fog", "Brouillard", "Niebla", "Туман", "ضباب") to LocalizedNames("Fog", "Brouillard", "Niebla", "Туман", "ضباب")),
        51 to (LocalizedNames("Drizzle", "Bruine", "Llovizna", "Морось", "رذاذ") to LocalizedNames("Drizzle", "Bruine", "Llovizna", "Морось", "رذاذ")),
        53 to (LocalizedNames("Drizzle", "Bruine", "Llovizna", "Морось", "رذاذ") to LocalizedNames("Drizzle", "Bruine", "Llovizna", "Морось", "رذاذ")),
        55 to (LocalizedNames("Drizzle", "Bruine", "Llovizna", "Морось", "رذاذ") to LocalizedNames("Drizzle", "Bruine", "Llovizna", "Морось", "رذاذ")),
        56 to (LocalizedNames("Freezing Drizzle", "Bruine verglaçante", "Llovizna helada", "Ледяная морось", "رذاذ متجمد") to LocalizedNames("Freezing Drizzle", "Bruine verglaçante", "Llovizna helada", "Ледяная морось", "رذاذ متجمد")),
        57 to (LocalizedNames("Freezing Drizzle", "Bruine verglaçante", "Llovizna helada", "Ледяная морось", "رذاذ متجمد") to LocalizedNames("Freezing Drizzle", "Bruine verglaçante", "Llovizna helada", "Ледяная морось", "رذاذ متجمد")),
        61 to (LocalizedNames("Light Rain", "Pluie légère", "Lluvia ligera", "Лёгкий дождь", "مطر خفيف") to LocalizedNames("Light Rain", "Pluie légère", "Lluvia ligera", "Лёгкий дождь", "مطر خفيف")),
        63 to (LocalizedNames("Rain", "Pluie", "Lluvia", "Дождь", "مطر") to LocalizedNames("Rain", "Pluie", "Lluvia", "Дождь", "مطر")),
        65 to (LocalizedNames("Heavy Rain", "Forte pluie", "Lluvia intensa", "Сильный дождь", "مطر غزير") to LocalizedNames("Heavy Rain", "Forte pluie", "Lluvia intensa", "Сильный дождь", "مطر غزير")),
        66 to (LocalizedNames("Freezing Rain", "Pluie verglaçante", "Lluvia helada", "Ледяной дождь", "مطر متجمد") to LocalizedNames("Freezing Rain", "Pluie verglaçante", "Lluvia helada", "Ледяной дождь", "مطر متجمد")),
        67 to (LocalizedNames("Freezing Rain", "Pluie verglaçante", "Lluvia helada", "Ледяной дождь", "مطر متجمد") to LocalizedNames("Freezing Rain", "Pluie verglaçante", "Lluvia helada", "Ледяной дождь", "مطر متجمد")),
        71 to (LocalizedNames("Light Snow", "Neige légère", "Nieve ligera", "Небольшой снег", "ثلج خفيف") to LocalizedNames("Light Snow", "Neige légère", "Nieve ligera", "Небольшой снег", "ثلج خفيف")),
        73 to (LocalizedNames("Snow", "Neige", "Nieve", "Снег", "ثلج") to LocalizedNames("Snow", "Neige", "Nieve", "Снег", "ثلج")),
        75 to (LocalizedNames("Heavy Snow", "Forte neige", "Nieve intensa", "Сильный снег", "ثلج كثيف") to LocalizedNames("Heavy Snow", "Forte neige", "Nieve intensa", "Сильный снег", "ثلج كثيف")),
        77 to (LocalizedNames("Snow Grains", "Grains de neige", "Granos de nieve", "Снежная крупа", "حبيبات ثلج") to LocalizedNames("Snow Grains", "Grains de neige", "Granos de nieve", "Снежная крупа", "حبيبات ثلج")),
        80 to (LocalizedNames("Showers", "Averses", "Chubascos", "Ливень", "زخات مطر") to LocalizedNames("Showers", "Averses", "Chubascos", "Ливень", "زخات مطر")),
        81 to (LocalizedNames("Showers", "Averses", "Chubascos", "Ливень", "زخات مطر") to LocalizedNames("Showers", "Averses", "Chubascos", "Ливень", "زخات مطر")),
        82 to (LocalizedNames("Showers", "Averses", "Chubascos", "Ливень", "زخات مطر") to LocalizedNames("Showers", "Averses", "Chubascos", "Ливень", "زخات مطر")),
        85 to (LocalizedNames("Snow Showers", "Averses de neige", "Chubascos de nieve", "Снежные заряды", "زخات ثلج") to LocalizedNames("Snow Showers", "Averses de neige", "Chubascos de nieve", "Снежные заряды", "زخات ثلج")),
        86 to (LocalizedNames("Snow Showers", "Averses de neige", "Chubascos de nieve", "Снежные заряды", "زخات ثلج") to LocalizedNames("Snow Showers", "Averses de neige", "Chubascos de nieve", "Снежные заряды", "زخات ثلج")),
        95 to (LocalizedNames("Thunderstorm", "Orage", "Tormenta", "Гроза", "عاصفة رعدية") to LocalizedNames("Thunderstorm", "Orage", "Tormenta", "Гроза", "عاصفة رعدية")),
        96 to (LocalizedNames("Thunderstorm", "Orage", "Tormenta", "Гроза", "عاصفة رعدية") to LocalizedNames("Thunderstorm", "Orage", "Tormenta", "Гроза", "عاصفة رعدية")),
        99 to (LocalizedNames("Thunderstorm", "Orage", "Tormenta", "Гроза", "عاصفة رعدية") to LocalizedNames("Thunderstorm", "Orage", "Tormenta", "Гроза", "عاصفة رعدية")),
    )

    fun categoryName(id: String, fallbackZh: String, lang: HushioLanguage): String {
        if (lang == HushioLanguage.ZH) return fallbackZh
        return categoryMap[id]?.pick(lang) ?: fallbackZh
    }

    fun soundName(idOrTrackId: String, fallbackZh: String, lang: HushioLanguage): String {
        if (lang == HushioLanguage.ZH) return fallbackZh
        if (idOrTrackId.startsWith("remote_")) {
            val bareId = idOrTrackId.removePrefix("remote_")
            return RemoteSoundTranslations.map[bareId]?.pick(lang)
                ?: builtInMap[bareId]?.pick(lang)
                ?: fallbackZh
        }
        return builtInMap[idOrTrackId]?.pick(lang)
            ?: RemoteSoundTranslations.map[idOrTrackId]?.pick(lang)
            ?: fallbackZh
    }

    fun builtInName(id: String, lang: HushioLanguage): String {
        val fallback = SoundCatalog.find(id)?.title ?: id
        return soundName(id, fallback, lang)
    }

    fun weatherCondition(code: Int, isDay: Boolean, lang: HushioLanguage): String {
        if (lang == HushioLanguage.ZH) return WeatherCatalog.conditionLabel(code, isDay)
        val pair = weatherConditionMap[code] ?: return WeatherCatalog.conditionLabel(code, isDay)
        return (if (isDay) pair.first else pair.second).pick(lang)
    }
}
