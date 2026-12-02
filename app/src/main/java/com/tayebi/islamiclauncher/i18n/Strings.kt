package com.tayebi.islamiclauncher.i18n

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun L(ar: String, fr: String, en: String) = arrayOf(ar, fr, en)

private val S: Map<String, Array<String>> = mapOf(
    "adhkar" to L("الأذكار", "Adhkar", "Adhkar"),
    "adhkar_sub" to L("حصن المسلم", "Hisn al-Muslim", "Hisn al-Muslim"),
    "names" to L("أسماء الله الحسنى", "Les 99 Noms d'Allah", "Names of Allah"),
    "names_sub" to L("٩٩ اسماً ومعانيها", "99 noms et sens", "99 names & meanings"),
    "reciters" to L("القرّاء", "Récitateurs", "Reciters"),
    "search_reciter" to L("ابحث عن القارئ", "Chercher un récitateur", "Search reciter"),
    "current_reciter" to L("القارئ الحالي", "Récitateur actuel", "Current reciter"),
    "reciter_selected" to L("تم اختيار القارئ", "Récitateur choisi", "Reciter selected"),
    "surah_unavailable" to L("هذه السورة غير متوفرة لهذا القارئ", "Sourate indisponible pour ce récitateur", "Surah not available for this reciter"),
    "scores" to L("النتائج", "Scores", "Scores"),
    "live" to L("مباشر", "En direct", "Live"),
    "upcoming" to L("القادمة", "À venir", "Upcoming"),
    "finished" to L("المنتهية", "Terminés", "Finished"),
    "leagues" to L("البطولات", "Compétitions", "Leagues"),
    "fav_teams" to L("الفرق المفضلة", "Équipes favorites", "Favorite teams"),
    "goal_alerts" to L("تنبيهات الأهداف", "Alertes buts", "Goal alerts"),
    "sound" to L("الصوت", "Son", "Sound"),
    "no_matches" to L("لا توجد مباريات حالياً", "Aucun match", "No matches"),
    "alert_goal" to L("⚽ هدف!", "⚽ BUT !", "⚽ GOAL!"),
    "alert_own" to L("⚽ هدف عكسي", "⚽ Contre son camp", "⚽ Own goal"),
    "alert_pen_goal" to L("⚽ هدف من ركلة جزاء", "⚽ But sur penalty", "⚽ Penalty scored"),
    "alert_pen" to L("❌ ركلة جزاء ضائعة", "❌ Penalty manqué", "❌ Penalty missed"),
    "alert_red" to L("🟥 بطاقة حمراء", "🟥 Carton rouge", "🟥 Red card"),
    "news" to L("الأخبار", "Actualités", "News"),
    "open_article" to L("فتح المقال", "Ouvrir l'article", "Open article"),
    "no_browser" to L("لا يوجد متصفح لفتح الرابط", "Aucun navigateur disponible", "No browser available"),
    "news_general" to L("آخر الأخبار", "À la une", "Latest"),
    "news_middleeast" to L("الشرق الأوسط", "Moyen-Orient", "Middle East"),
    "news_world" to L("العالم", "Monde", "World"),
    "news_business" to L("اقتصاد", "Économie", "Business"),
    "news_sport" to L("رياضة", "Sport", "Sport"),
    "news_tech" to L("علوم وتقنية", "Sciences & tech", "Science & tech"),
    "news_fr" to L("فرنسية", "Français", "French"),
    "news_en" to L("إنجليزية", "Anglais", "English"),
    "currency" to L("العملات", "Devises", "Currencies"),
    "currency_sub" to L("سعر الصرف مقابل الدينار الجزائري", "Taux de change face au dinar algérien", "Exchange rates vs Algerian dinar"),
    "currency_note" to L("أسعار مرجعية عالمية وليست سعر بنك الجزائر الرسمي؛ لا يتوفر مصدر موثوق لسعر السوق الموازية.", "Taux de référence internationaux, pas le taux officiel de la Banque d'Algérie ; aucune source fiable pour le marché parallèle.", "International reference rates, not the official Bank of Algeria rate; no reliable source exists for the parallel market."),
    "cur_USD" to L("دولار أمريكي", "Dollar US", "US Dollar"),
    "cur_EUR" to L("يورو", "Euro", "Euro"),
    "cur_GBP" to L("جنيه إسترليني", "Livre sterling", "Pound sterling"),
    "cur_SAR" to L("ريال سعودي", "Riyal saoudien", "Saudi riyal"),
    "cur_AED" to L("درهم إماراتي", "Dirham des EAU", "UAE dirham"),
    "cur_CAD" to L("دولار كندي", "Dollar canadien", "Canadian dollar"),
    "cur_CHF" to L("فرنك سويسري", "Franc suisse", "Swiss franc"),
    "cur_TRY" to L("ليرة تركية", "Livre turque", "Turkish lira"),
    "cur_MAD" to L("درهم مغربي", "Dirham marocain", "Moroccan dirham"),
    "cur_TND" to L("دينار تونسي", "Dinar tunisien", "Tunisian dinar"),
    "cur_EGP" to L("جنيه مصري", "Livre égyptienne", "Egyptian pound"),
    "cur_QAR" to L("ريال قطري", "Riyal qatari", "Qatari riyal"),
    "cur_KWD" to L("دينار كويتي", "Dinar koweïtien", "Kuwaiti dinar"),
    "cur_JPY" to L("ين ياباني", "Yen japonais", "Japanese yen"),
    "cur_CNY" to L("يوان صيني", "Yuan chinois", "Chinese yuan"),
    "radio_arabic" to L("عربية", "Arabes", "Arabic"),
    "radio_foreign" to L("أجنبية", "Étrangères", "International"),
    "radio_dz" to L("الجزائر", "Algérie", "Algeria"),
    "radio_arab" to L("دول عربية", "Pays arabes", "Arab countries"),
    "radio_newsculture" to L("أخبار وثقافة", "Infos & culture", "News & culture"),
    "radio_french" to L("فرنسية", "Françaises", "French"),
    "radio_english" to L("إنجليزية", "Anglaises", "English"),
    "radio_intl" to L("دولية", "Internationales", "World"),
    "radio_error" to L("تعذّر تشغيل هذه المحطة", "Impossible de lire cette station", "Could not play this station"),
    "no_radio_favs" to L("لا محطات مفضلة (اضغط مطولاً على محطة)", "Aucune station favorite (appui long)", "No favorite stations (long-press a station)"),
    "font_0" to L("نسخ (Noto Naskh)", "Naskh", "Naskh"),
    "font_1" to L("أميري (Amiri)", "Amiri", "Amiri"),
    "font_2" to L("ثلث (Layla Thuluth)", "Thuluth", "Thuluth"),
    "font_3" to L("مغربي (Bouazzi Maghribi)", "Maghribi", "Maghribi"),
    "add_alarm" to L("إضافة منبه", "Ajouter une alarme", "Add alarm"),
    "add_camera" to L("إضافة كاميرا", "Ajouter une caméra", "Add camera"),
    "add_rss" to L("إضافة رابط RSS", "Ajouter un flux RSS", "Add RSS link"),
    "again" to L("إعادة", "Recommencer", "Again"),
    "alarm" to L("المنبه", "Alarme", "Alarm"),
    "alarm_label" to L("اسم المنبه", "Nom de l'alarme", "Alarm name"),
    "alarm_ring" to L("حان وقت المنبه", "C'est l'heure de l'alarme", "Alarm time"),
    "ayah" to L("آية", "Verset", "Verse"),
    "back_hint" to L("اضغط رجوع للخروج", "Appuyez sur Retour pour quitter", "Press Back to exit"),
    "cam_4" to L("4 كاميرات", "4 caméras", "4 cameras"),
    "cam_8" to L("8 كاميرات", "8 caméras", "8 cameras"),
    "cam_clear" to L("حذف الكاميرا", "Supprimer la caméra", "Remove camera"),
    "cam_edit" to L("تعديل الكاميرا", "Modifier la caméra", "Edit camera"),
    "cam_error" to L("تعذّر عرض البث", "Impossible d'afficher le flux", "Cannot show the stream"),
    "cam_help" to L("أدخل رابط RTSP أو HTTP (بث أو صورة JPEG)", "Entrez un lien RTSP ou HTTP (flux ou image JPEG)", "Enter an RTSP or HTTP link (stream or JPEG snapshot)"),
    "cam_hint" to L("rtsp://user:pass@192.168.1.10:554/stream", "rtsp://user:pass@192.168.1.10:554/stream", "rtsp://user:pass@192.168.1.10:554/stream"),
    "cam_name" to L("اسم الكاميرا", "Nom de la caméra", "Camera name"),
    "cam_snap" to L("صورة حية في الرئيسية", "Aperçu en direct sur l'accueil", "Live snapshot on Home"),
    "cam_url" to L("رابط الكاميرا", "Lien de la caméra", "Camera link"),
    "cam_zoom" to L("تكبير", "Agrandir", "Zoom"),
    "cameras" to L("كاميرا المنزل", "Caméras maison", "Home cameras"),
    "ch_arabic" to L("عربية", "Arabes", "Arabic"),
    "ch_dz" to L("جزائرية", "Algériennes", "Algerian"),
    "ch_religious" to L("دينية", "Religieuses", "Religious"),
    "ch_sports" to L("رياضية", "Sport", "Sports"),
    "channel_unavailable" to L("القناة غير متاحة حالياً", "Chaîne indisponible", "Channel unavailable"),
    "dz1" to L("القناة الجزائرية الأولى", "Algérie 1ère chaîne", "Algerian 1st Channel"),
    "channels" to L("القنوات", "Chaînes", "Channels"),
    "custom_days" to L("أيام محددة", "Jours précis", "Specific days"),
    "daily" to L("يومي", "Tous les jours", "Daily"),
    "dhikr_every" to L("ذكر منبثق كل (دقائق)", "Rappel toutes les (min)", "Popup dhikr every (min)"),
    "dhikr_popup" to L("أذكار وسط الشاشة", "Adhkar au centre", "Adhkar popup"),
    "hour" to L("ساعة", "heure", "hour"),
    "humidity" to L("الرطوبة", "Humidité", "Humidity"),
    "languages" to L("تعلم اللغات", "Apprendre les langues", "Learn languages"),
    "languages_short" to L("إنجليزية، فرنسية، ألمانية، إسبانية", "Anglais, français, allemand, espagnol", "English, French, German, Spanish"),
    "languages_sub" to L("عبارات ونطق واختبارات", "Phrases, prononciation, quiz", "Phrases, pronunciation, quizzes"),
    "library_shamela" to L("المكتبة الشاملة", "Bibliothèque Shamela", "Al-Maktaba Al-Shamela"),
    "library" to L("المكتبة الإسلامية", "Bibliothèque islamique", "Islamic Library"),
    "lib_sacred" to L("القرآن والتفسير والأذكار", "Coran, tafsir et adhkar", "Quran, tafsir & adhkar"),
    "lib_hadith_books" to L("كتب الحديث", "Livres de hadith", "Hadith books"),
    "lib_saved" to L("الأحاديث المحفوظة", "Hadiths enregistrés", "Saved hadiths"),
    "open_youtube" to L("فتح في تطبيق يوتيوب", "Ouvrir dans YouTube", "Open in YouTube app"),
    "iptv" to L("IPTV PLAYER", "IPTV PLAYER", "IPTV PLAYER"),
    "magazine" to L("مجلتي", "Mon magazine", "My Magazine"),
    "women" to L("مجلتي", "Mon magazine", "My Magazine"),
    "women_mirror" to L("المرآة", "Miroir", "Mirror"),
    "women_cooking" to L("الطبخ", "Cuisine", "Cooking"),
    "women_health" to L("الصحة", "Santé", "Health"),
    "women_health_note" to L("معلومات عامة وليست بديلاً عن استشارة الطبيب", "Informations générales, pas un avis médical", "General information, not medical advice"),
    "no_camera" to L("لا توجد كاميرا في هذا الجهاز", "Aucune caméra sur cet appareil", "No camera on this device"),
    "camera_permission" to L("يلزم السماح باستخدام الكاميرا لعرض المرآة", "Autorisez la caméra pour afficher le miroir", "Allow camera access to show the mirror"),
    "kids" to L("عالم الطفل", "Monde des enfants", "Kids World"),
    "kids_sub" to L("حروف · طبخ · قرآن", "Lettres · cuisine · Coran", "Letters · cooking · Quran"),
    "kids_letters" to L("الحروف الهجائية — اضغط لسماع الحرف", "Alphabet — appuyez pour écouter", "Alphabet — press to hear"),
    "kids_cooking" to L("الطبخ مع الأطفال", "Cuisiner avec les enfants", "Cooking with kids"),
    "dz_channels" to L("القنوات الجزائرية", "Chaînes algériennes", "Algerian channels"),
    "no_matches_now" to L("لا مباريات حالياً", "Pas de match pour le moment", "No matches right now"),
    "kb_enable" to L("تفعيل لوحة المفاتيح العربية", "Activer le clavier arabe", "Enable Arabic keyboard"),
    "kb_enable_sub" to L("اختر «لوحة مفاتيح الإسلامي» وفعّلها", "Activez « Clavier Islamic »", "Turn on the Islamic keyboard"),
    "kb_choose" to L("اختيار لوحة المفاتيح الحالية", "Choisir le clavier actuel", "Choose current keyboard"),
    "kb_choose_sub" to L("لاستخدامها داخل كل التطبيقات", "Pour toutes les applications", "For use in all apps"),
    "open_browser" to L("فتح في المتصفح", "Ouvrir dans le navigateur", "Open in browser"),
    "hub_pick" to L("اختر مصدراً من القائمة", "Choisissez une source", "Pick a source"),
    "hub_error" to L("تعذّر تحميل المحتوى — تحقق من الإنترنت", "Impossible de charger — vérifiez Internet", "Could not load — check internet"),
    "hub_all" to L("الكل", "Tout", "All"),
    "hub_ov_note" to L("صور Openverse بتراخيص حرة للاستخدام (المؤلف والرخصة تظهر عند الفتح)", "Images Openverse sous licences libres", "Openverse openly licensed images"),
    "game_memory" to L("بطاقات الذاكرة", "Mémoire", "Memory cards"),
    "game_count" to L("كم العدد؟", "Combien ?", "How many?"),
    "open_internal_browser" to L("فتح في المتصفح الداخلي", "Ouvrir dans le navigateur intégré", "Open in built-in browser"),
    "up_err_net" to L("تعذّر الاتصال بالبث — تحقق من الإنترنت", "Connexion impossible — vérifiez Internet", "Could not connect — check internet"),
    "up_err_format" to L("صيغة الفيديو غير مدعومة على هذا الجهاز", "Format non pris en charge", "Unsupported format on this device"),
    "up_err_play" to L("تعذّر التشغيل — قد يكون المصدر متوقفاً", "Lecture impossible — source indisponible ?", "Playback failed — source may be offline"),
    "up_err_hint" to L("OK لإعادة المحاولة · رجوع للخروج", "OK pour réessayer · Retour", "OK to retry · Back to exit"),
    "hub_empty_list" to L("القائمة فارغة — اضغط زر القائمة (Menu) على عنصر لإضافته إلى المفضلة", "Liste vide — touche Menu pour ajouter aux favoris", "Empty — press Menu on an item to favorite it"),
    "hub_longpress_fav" to L("زر القائمة Menu = إضافة/إزالة من المفضلة", "Touche Menu = favori", "Menu key = favorite"),
    "hub_fav" to L("المفضلة", "Favoris", "Favorites"),
    "hub_recent" to L("آخر ما شُغّل", "Récents", "Recently played"),
    "browser" to L("المتصفح", "Navigateur", "Browser"),
    "browser_hint" to L("اكتب عنواناً أو كلمة بحث", "Adresse ou recherche", "Address or search"),
    "browser_go" to L("اذهب", "Aller", "Go"),
    "relax" to L("RELAX TV", "RELAX TV", "RELAX TV"),
    "music" to L("MUSIC WORLD", "MUSIC WORLD", "MUSIC WORLD"),
    "parallel_title" to L("السوق الموازية (غير رسمية)", "Marché parallèle (non officiel)", "Parallel market (unofficial)"),
    "parallel_note" to L("أحدث ما نشرته أوراس نقلاً عن تطبيق «دينار بلس» — أسعار تقريبية وتتغير يومياً، اضغط لفتح المقال", "Derniers articles d'Awras d'après l'appli « Dinar Plus » — taux indicatifs, appuyez pour ouvrir", "Latest Awras articles quoting the “Dinar Plus” app — indicative rates, press to open"),
    "library_sub" to L("القرآن والتفسير والحديث والأذكار", "Coran, tafsir, hadith, adhkar", "Quran, tafsir, hadith, adhkar"),
    "minute" to L("دقيقة", "minute", "minute"),
    "minutes" to L("دقائق", "minutes", "minutes"),
    "next" to L("التالي", "Suivant", "Next"),
    "no_alarms" to L("لا توجد منبهات", "Aucune alarme", "No alarms"),
    "no_channels" to L("لا توجد قنوات", "Aucune chaîne", "No channels"),
    "once" to L("مرة واحدة", "Une fois", "Once"),
    "phrases" to L("عبارات", "Phrases", "Phrases"),
    "podcast" to L("بودكاست", "Podcast", "Podcast"),
    "podcast_empty" to L("ابحث عن بودكاست أو أضف رابط RSS", "Cherchez un podcast ou ajoutez un flux RSS", "Search a podcast or add an RSS link"),
    "quiz" to L("اختبار", "Quiz", "Quiz"),
    "rss_hint" to L("https://example.com/feed.xml", "https://example.com/feed.xml", "https://example.com/feed.xml"),
    "rss_invalid" to L("رابط RSS غير صالح", "Flux RSS invalide", "Invalid RSS link"),
    "score" to L("النتيجة", "Score", "Score"),
    "scores365" to L("SPORTS HUB", "SPORTS HUB", "SPORTS HUB"),
    "scores365_missing" to L("تطبيق 365Scores غير مثبت، سيُفتح الموقع", "365Scores n'est pas installé, ouverture du site", "365Scores is not installed, opening the website"),
    "search" to L("بحث", "Rechercher", "Search"),
    "search_podcast" to L("ابحث عن بودكاست", "Chercher un podcast", "Search podcasts"),
    "smarttube_missing" to L("يرجى تثبيت SmartTube", "Veuillez installer SmartTube", "Please install SmartTube"),
    "snooze" to L("غفوة", "Rappel", "Snooze"),
    "subscribe" to L("اشتراك", "S'abonner", "Subscribe"),
    "subscribed" to L("مشترك", "Abonné", "Subscribed"),
    "subscriptions" to L("اشتراكاتي", "Mes abonnements", "My subscriptions"),
    "tap_to_hear" to L("اضغط للاستماع", "Appuyez pour écouter", "Tap to listen"),
    "tts_missing" to L("محرك النطق غير متوفر على الجهاز", "Synthèse vocale indisponible", "Text-to-speech not available on this device"),
    "weather" to L("الطقس", "Météo", "Weather"),
    "about" to L("عن البرنامج", "À propos", "About"),
    "ch_sp_dz" to L("رياضية جزائرية", "Sport algérien", "Algerian sports"),
    "ch_sp_ar" to L("رياضية عربية", "Sport arabe", "Arab sports"),
    "ch_sp_world" to L("رياضية عالمية", "Sport international", "World sports"),
    "check_links" to L("فحص الروابط", "Vérifier les liens", "Check links"),
    "my_list" to L("قائمتي", "ma liste", "my list"),
    "checking" to L("جارٍ الفحص", "vérification", "checking"),
    "home" to L("الرئيسية", "Accueil", "Home"),
    "apps" to L("التطبيقات", "Applications", "Apps"),
    "favorites" to L("المفضلة", "Favoris", "Favorites"),
    "prayer" to L("مواقيت الصلاة", "Heures de prière", "Prayer times"),
    "quran" to L("القرآن الكريم", "Le Saint Coran", "Holy Quran"),
    "radio" to L("الراديو", "Radio", "Radio"),
    "radio_quran" to L("إذاعات القرآن", "Radios coraniques", "Quran radio"),
    "radio_islamic" to L("إذاعات إسلامية", "Radios islamiques", "Islamic radio"),
    "radio_algeria" to L("إذاعات الجزائر", "Radios d'Algérie", "Algeria radio"),
    "now_playing" to L("يُبث الآن", "En cours", "Now playing"),
    "hadith" to L("الأحاديث النبوية", "Hadiths", "Hadith"),
    "settings" to L("الإعدادات", "Paramètres", "Settings"),
    "fajr" to L("الفجر", "Fajr", "Fajr"),
    "sunrise" to L("الشروق", "Lever du soleil", "Sunrise"),
    "dhuhr" to L("الظهر", "Dhuhr", "Dhuhr"),
    "asr" to L("العصر", "Asr", "Asr"),
    "maghrib" to L("المغرب", "Maghrib", "Maghrib"),
    "isha" to L("العشاء", "Isha", "Isha"),
    "remaining_to" to L("المتبقي على %s", "Temps restant avant %s", "Time until %s"),
    "version" to L("الإصدار", "Version", "Version"),
    "about_desc" to L("لانشر إسلامي وترفيهي لأجهزة Android TV: مواقيت الصلاة، القرآن، الأحاديث، الأذكار، الراديو، النتائج والأخبار.", "Lanceur islamique pour Android TV : prières, Coran, hadiths, adhkar, radio, scores et actualités.", "Islamic launcher for Android TV: prayer times, Quran, hadith, adhkar, radio, scores and news."),
    "whatsapp" to L("اتصل بالمطور عبر WhatsApp", "Contacter le développeur via WhatsApp", "Contact the developer on WhatsApp"),
    "whatsapp_missing" to L("واتساب غير مثبت — تم نسخ الرقم", "WhatsApp non installé — numéro copié", "WhatsApp not installed — number copied"),
    "all_apps" to L("كل التطبيقات", "Toutes les apps", "All apps"),
    "more_apps" to L("المزيد من التطبيقات", "Plus d'applications", "More apps"),
    "read_listen" to L("قراءة واستماع", "Lire et écouter", "Read & listen"),
    "read_search" to L("قراءة وبحث", "Lire et chercher", "Read & search"),
    "dev_title" to L("صانع التطبيق", "Créateur de l'application", "App developer"),
    "contact" to L("مراسلة المطوّر", "Contacter le développeur", "Contact developer"),
    "close" to L("إغلاق", "Fermer", "Close"),
    "no_data" to L("لا توجد بيانات — تحقق من الاتصال", "Aucune donnée — vérifiez la connexion", "No data — check connection"),
    "stale" to L("غير متصل — آخر تحديث %s", "Hors ligne — dernière mise à jour %s", "Offline — last updated %s"),
    "never" to L("لم يتم التحديث بعد", "jamais", "never"),
    "retry" to L("إعادة المحاولة", "Réessayer", "Retry"),
    "loading" to L("جارٍ التحميل…", "Chargement…", "Loading…"),
    "wind" to L("كم/س", "km/h", "km/h"),
    "weather_none" to L("الطقس غير متاح", "Météo indisponible", "Weather unavailable"),
    "prayer_city" to L("مدينة الصلاة", "Ville de prière", "Prayer city"),
    "weather_city" to L("مدينة الطقس", "Ville météo", "Weather city"),
    "same_as_prayer" to L("نفس مدينة الصلاة", "Identique à la prière", "Same as prayer city"),
    "calc_method" to L("طريقة حساب المواقيت", "Méthode de calcul", "Calculation method"),
    "school" to L("المذهب الفقهي (العصر)", "École juridique (Asr)", "Juristic school (Asr)"),
    "school_0" to L("الجمهور (مالكي/شافعي/حنبلي)", "Majorité (Malikite/Chafiite/Hanbalite)", "Standard (Maliki/Shafi'i/Hanbali)"),
    "school_1" to L("حنفي", "Hanafite", "Hanafi"),
    "tune" to L("ضبط فروق الدقائق", "Ajustement des minutes", "Minute adjustments"),
    "adhan" to L("الأذان والتنبيه الصوتي", "Adhan et alerte sonore", "Adhan & sound alert"),
    "on" to L("مُفعّل", "Activé", "On"),
    "off" to L("متوقف", "Désactivé", "Off"),
    "adhan_url" to L("رابط صوت الأذان", "Lien audio de l'adhan", "Adhan audio URL"),
    "test_adhan" to L("تجربة الأذان", "Tester l'adhan", "Test adhan"),
    "hijri_adj" to L("تعديل التاريخ الهجري", "Ajuster la date hégirienne", "Hijri date adjustment"),
    "day_unit" to L("يوم", "jour", "day"),
    "volume" to L("مستوى صوت التطبيق", "Volume de l'application", "App volume"),
    "manage_fav" to L("إدارة التطبيقات المفضلة", "Gérer les favoris", "Manage favorite apps"),
    "background" to L("الخلفية", "Arrière-plan", "Background"),
    "bg_11" to L("المسجد الذهبي ليلاً (صورتك)", "Mosquée dorée de nuit", "Golden night mosque"),
    "change_bg" to L("تغيير خلفية الشاشة", "Changer le fond d'écran", "Change screen background"),
    "preview" to L("معاينة", "Aperçu", "Preview"),
    "bg_mode" to L("طريقة العرض", "Affichage", "Display"),
    "bg_mode_0" to L("اقتصاص (ملء دون تشويه)", "Recadrer", "Crop to fill"),
    "bg_mode_1" to L("احتواء الصورة", "Ajuster", "Fit"),
    "bg_mode_2" to L("ملء الشاشة (تمديد)", "Étirer", "Stretch"),
    "bg_dim" to L("تعتيم الخلفية", "Assombrir", "Dim"),
    "bg_dim_0" to L("بدون", "Aucun", "None"),
    "bg_dim_1" to L("خفيف", "Léger", "Light"),
    "bg_dim_2" to L("متوسط", "Moyen", "Medium"),
    "bg_dim_3" to L("قوي", "Fort", "Strong"),
    "bg_apply" to L("اعتماد كخلفية", "Appliquer", "Apply"),
    "bg_restore" to L("استعادة الخلفية الافتراضية", "Fond par défaut", "Restore default"),
    "pick_device" to L("اختيار صورة من الجهاز / USB", "Choisir une image (appareil / USB)", "Pick image from device / USB"),
    "bg_defaults" to L("الخلفيات الافتراضية", "Fonds par défaut", "Default backgrounds"),
    "bg_gallery" to L("معرض صور المساجد", "Galerie de mosquées", "Mosque gallery"),
    "gallery_empty" to L("لا توجد صور في المعرض", "Galerie vide", "Gallery is empty"),
    "bg_saved" to L("تم حفظ الخلفية", "Fond enregistré", "Background saved"),
    "bg_unsupported" to L("الملف غير مدعوم (PNG/JPG/WEBP فقط)", "Fichier non pris en charge", "Unsupported file (PNG/JPG/WEBP only)"),
    "no_file_browser" to L("لا يوجد متصفح ملفات في الجهاز — استخدم رابط صورة", "Pas de gestionnaire de fichiers — utilisez un lien", "No file browser on this device — use an image link"),
    "font" to L("نوع الخط", "Police", "Font"),
    "bg_0" to L("أزرق وذهبي مع مسجد", "Bleu & or avec mosquée", "Blue & gold mosque"),
    "bg_1" to L("زمردي مع مسجد", "Émeraude avec mosquée", "Emerald mosque"),
    "bg_9" to L("مسجد ليلي (مرسوم)", "Mosquée de nuit", "Night mosque (drawn)"),
    "bg_10" to L("مسجد زمردي (مرسوم)", "Mosquée émeraude", "Emerald mosque (drawn)"),
    "bg_2" to L("أزرق ليلي هندسي", "Bleu nuit géométrique", "Geometric night blue"),
    "bg_3" to L("مسجد بنفسجي عند الغروب", "Mosquée violette au crépuscule", "Purple dusk mosque"),
    "bg_4" to L("مسجد عند الفجر الذهبي", "Mosquée à l'aube dorée", "Golden dawn mosque"),
    "bg_5" to L("كثبان صحراوية ليلاً", "Dunes du désert la nuit", "Desert dunes at night"),
    "bg_6" to L("زخارف زمردية", "Motifs émeraude", "Emerald pattern"),
    "bg_7" to L("أسود وذهبي", "Noir et or", "Black & gold"),
    "bg_8" to L("صورتي المخصصة", "Mon image", "My custom image"),
    "bg_url" to L("＋ خلفية من رابط صورة…", "＋ Fond depuis un lien image…", "＋ Background from image URL…"),
    "bg_url_title" to L("رابط صورة الخلفية (jpg/png)", "Lien de l'image (jpg/png)", "Background image URL (jpg/png)"),
    "bg_failed" to L("تعذّر تحميل الصورة", "Échec du chargement de l'image", "Could not load image"),
    "launcher_status" to L("الواجهة الرئيسية الافتراضية", "Lanceur par défaut", "Default launcher"),
    "launcher_on" to L("مفعّلة ✓ — اضغط لتغييرها أو تعطيلها", "Activé ✓ — appuyez pour changer/désactiver", "Enabled ✓ — press to change/disable"),
    "launcher_off" to L("غير مفعّلة — اضغط لتفعيلها", "Désactivé — appuyez pour activer", "Not enabled — press to enable"),
    "launcher_hint" to L("اختر «Islamic Smart TV Launcher» ثم «دائماً» للتفعيل، أو اختر واجهة أخرى للتعطيل", "Choisissez « Islamic Smart TV Launcher » puis « Toujours » pour activer, ou un autre lanceur pour désactiver", "Choose “Islamic Smart TV Launcher” then “Always” to enable, or another launcher to disable"),
    "about_app" to L("عن البرنامج", "À propos", "About"),
    "copied" to L("تم النسخ • Copied", "Copié • Copied", "Copied • تم النسخ"),
    "copy" to L("نسخ • Copy", "Copier • Copy", "Copy • نسخ"),
    "language" to L("اللغة", "Langue", "Language"),
    "internet" to L("الإنترنت", "Internet", "Internet"),
    "connected" to L("متصل", "Connecté", "Connected"),
    "disconnected" to L("غير متصل", "Hors ligne", "Offline"),
    "wifi_settings" to L("فتح إعدادات الشبكة", "Ouvrir les réglages réseau", "Open network settings"),
    "refresh_now" to L("تحديث البيانات الآن", "Actualiser maintenant", "Refresh data now"),
    "search_city" to L("ابحث عن مدينة بالاسم…", "Rechercher une ville…", "Search a city…"),
    "use_location" to L("استخدام موقعي الحالي", "Utiliser ma position", "Use my location"),
    "locating" to L("جارٍ تحديد الموقع…", "Localisation…", "Locating…"),
    "loc_failed" to L("تعذّر تحديد الموقع", "Position introuvable", "Could not get location"),
    "no_results" to L("لا توجد نتائج", "Aucun résultat", "No results"),
    "open" to L("فتح", "Ouvrir", "Open"),
    "add_fav" to L("إضافة إلى المفضلة", "Ajouter aux favoris", "Add to favorites"),
    "remove_fav" to L("إزالة من المفضلة", "Retirer des favoris", "Remove from favorites"),
    "move_up" to L("تقديم في الترتيب", "Avancer", "Move earlier"),
    "move_down" to L("تأخير في الترتيب", "Reculer", "Move later"),
    "add_app" to L("إضافة تطبيق", "Ajouter une app", "Add app"),
    "hint_long" to L("اضغط مطولاً على OK أو زر القائمة لخيارات التطبيق", "Appui long sur OK ou touche menu pour les options", "Long-press OK or press Menu for options"),
    "empty_fav" to L("لا توجد تطبيقات مفضلة بعد", "Aucun favori pour l'instant", "No favorites yet"),
    "search_surah" to L("ابحث عن سورة…", "Rechercher une sourate…", "Search a surah…"),
    "search_ayah" to L("بحث في الآيات", "Chercher dans les versets", "Search verses"),
    "continue_reading" to L("متابعة القراءة", "Reprendre la lecture", "Continue reading"),
    "ayahs" to L("آية", "versets", "verses"),
    "reciter" to L("القارئ", "Récitateur", "Reciter"),
    "play" to L("تشغيل", "Lecture", "Play"),
    "pause" to L("إيقاف مؤقت", "Pause", "Pause"),
    "translation" to L("الترجمة", "Traduction", "Translation"),
    "tafsir" to L("التفسير", "Tafsir", "Tafsir"),
    "download" to L("تحميل الصوت", "Télécharger l'audio", "Download audio"),
    "downloaded" to L("الصوت محمّل", "Audio téléchargé", "Audio saved"),
    "downloading" to L("جارٍ التحميل %s%%", "Téléchargement %s%%", "Downloading %s%%"),
    "back" to L("رجوع", "Retour", "Back"),
    "books" to L("الكتب", "Livres", "Books"),
    "sections" to L("الأبواب", "Chapitres", "Chapters"),
    "fav_hadiths" to L("الأحاديث المحفوظة", "Hadiths enregistrés", "Saved hadiths"),
    "search_hadith" to L("ابحث في نص الأحاديث…", "Rechercher dans les hadiths…", "Search hadith text…"),
    "narrator" to L("الراوي", "Narrateur", "Narrator"),
    "source" to L("المصدر", "Source", "Source"),
    "hadith_no" to L("حديث رقم", "Hadith n°", "Hadith no."),
    "grade" to L("الدرجة", "Degré", "Grade"),
    "save" to L("حفظ", "Enregistrer", "Save"),
    "saved" to L("محفوظ", "Enregistré", "Saved"),
    "first_download" to L("جارٍ تحميل الكتاب لأول مرة (للاستعمال دون إنترنت لاحقاً)…", "Téléchargement du livre (première fois)…", "Downloading book (first time, kept offline)…"),
    "hadith_src" to L("المصدر: sunnah.com عبر مجموعة hadith-api المفتوحة", "Source : sunnah.com via le jeu de données hadith-api", "Source: sunnah.com via the open hadith-api dataset"),
    "cancel" to L("إلغاء", "Annuler", "Cancel"),
    "reset" to L("إعادة الضبط", "Réinitialiser", "Reset"),
    "done" to L("تم", "Terminé", "Done"),
    "now_prayer" to L("حان الآن وقت صلاة %s", "C'est l'heure de la prière : %s", "It is time for %s prayer"),
    "stop" to L("إيقاف", "Arrêter", "Stop"),
    "audio_error" to L("تعذّر تشغيل الصوت", "Lecture audio impossible", "Audio playback failed"),
    "error_generic" to L("حدث خطأ — تحقق من الاتصال بالإنترنت", "Erreur — vérifiez Internet", "Error — check your internet connection"),
    "updated" to L("آخر تحديث", "Dernière mise à jour", "Last updated"),
    "tune_hint" to L("± دقيقة لكل صلاة", "± minutes par prière", "± minutes per prayer"),
    "toggle_on" to L("تم التفعيل", "Activé", "Enabled"),
    "toggle_off" to L("تم الإيقاف", "Désactivé", "Disabled"),
    "email" to L("البريد الإلكتروني", "E-mail", "Email"),
    "no_mail_app" to L("لا يوجد تطبيق بريد — راسل المطوّر على: %s", "Aucune app mail — écrivez à : %s", "No mail app — write to: %s"),
    "ayah_search_title" to L("نتائج البحث في الآيات", "Résultats de recherche", "Verse search results")
)

fun langIndex(l: String) = when (l) { "fr" -> 1; "en" -> 2; else -> 0 }
fun tr(key: String, lang: String): String = S[key]?.get(langIndex(lang)) ?: key
fun trf(key: String, lang: String, vararg a: Any): String = String.format(Locale.US, tr(key, lang), *a)

val LANGS = listOf("ar" to "العربية", "fr" to "Français", "en" to "English")

/** Calculation methods offered by the Aladhan engine (id -> label). */
val METHODS = listOf(
    19 to ("الجزائر – وزارة الشؤون الدينية" to "Algeria – Ministry of Religious Affairs"),
    21 to ("المغرب" to "Morocco"),
    18 to ("تونس" to "Tunisia"),
    5 to ("الهيئة المصرية العامة للمساحة" to "Egyptian General Authority of Survey"),
    4 to ("أم القرى – مكة المكرمة" to "Umm Al-Qura – Makkah"),
    3 to ("رابطة العالم الإسلامي" to "Muslim World League"),
    1 to ("جامعة العلوم الإسلامية – كراتشي" to "University of Islamic Sciences, Karachi"),
    2 to ("أمريكا الشمالية (ISNA)" to "Islamic Society of North America"),
    12 to ("فرنسا – UOIF" to "France – UOIF"),
    13 to ("تركيا – ديانت" to "Turkey – Diyanet"),
    23 to ("الأردن" to "Jordan"),
    9 to ("الكويت" to "Kuwait"),
    10 to ("قطر" to "Qatar"),
    8 to ("الخليج" to "Gulf Region"),
    16 to ("دبي" to "Dubai"),
    15 to ("رؤية الهلال" to "Moonsighting Committee")
)

fun methodLabel(id: Int, lang: String): String {
    val p = METHODS.firstOrNull { it.first == id }?.second ?: return "#$id"
    return if (lang == "ar") p.first else p.second
}

private val AR_DAYS = listOf("الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
private val AR_MONTHS = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
private val HIJRI_AR = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
private val HIJRI_LAT = listOf("Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani", "Jumada al-ula", "Jumada al-thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah")

fun gregorianLine(d: LocalDate, lang: String): String =
    if (lang == "ar") "${AR_DAYS[d.dayOfWeek.value - 1]} ${d.dayOfMonth} ${AR_MONTHS[d.monthValue - 1]} ${d.year}"
    else d.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale(lang))).replaceFirstChar { it.uppercase() }

/** Hijri date, computed on-device; adj = manual day shift. Never throws. */
private fun hijriParts(d: LocalDate): Triple<Int, Int, Int> {
    try {
        val cal = android.icu.util.IslamicCalendar()
        cal.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        cal.timeInMillis = d.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        return Triple(cal.get(android.icu.util.Calendar.DAY_OF_MONTH), cal.get(android.icu.util.Calendar.MONTH) + 1, cal.get(android.icu.util.Calendar.YEAR))
    } catch (e: Throwable) {
        // tabular civil algorithm fallback
        val jd = d.toEpochDay() + 2440588L
        var l = jd - 1948440L + 10632L
        val n = (l - 1) / 10631L
        l = l - 10631L * n + 354L
        val j = ((10985L - l) / 5316L) * ((50L * l) / 17719L) + (l / 5670L) * ((43L * l) / 15238L)
        l = l - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
        val m = (24L * l) / 709L
        val day = l - (709L * m) / 24L
        val year = 30L * n + j - 30L
        return Triple(day.toInt(), m.toInt().coerceIn(1, 12), year.toInt())
    }
}

fun hijriLine(d: LocalDate, adj: Int, lang: String): String {
    val (day, m, y) = hijriParts(d.plusDays(adj.toLong()))
    val mm = m.coerceIn(1, 12)
    return if (lang == "ar") "$day ${HIJRI_AR[mm - 1]} $y هـ" else "$day ${HIJRI_LAT[mm - 1]} $y AH"
}

fun weatherText(code: Int, lang: String): String {
    val i = langIndex(lang)
    val t = when (code) {
        0 -> L("صافٍ", "Dégagé", "Clear")
        1 -> L("صافٍ غالباً", "Plutôt dégagé", "Mainly clear")
        2 -> L("غائم جزئياً", "Partiellement nuageux", "Partly cloudy")
        3 -> L("غائم", "Couvert", "Overcast")
        45, 48 -> L("ضباب", "Brouillard", "Fog")
        in 51..57 -> L("رذاذ", "Bruine", "Drizzle")
        in 61..67 -> L("مطر", "Pluie", "Rain")
        in 71..77 -> L("ثلوج", "Neige", "Snow")
        in 80..82 -> L("زخات مطر", "Averses", "Rain showers")
        85, 86 -> L("زخات ثلج", "Averses de neige", "Snow showers")
        in 95..99 -> L("عاصفة رعدية", "Orage", "Thunderstorm")
        else -> L("—", "—", "—")
    }
    return t[i]
}

fun weatherEmoji(code: Int, day: Boolean): String = when (code) {
    0, 1 -> if (day) "☀️" else "🌙"
    2 -> if (day) "⛅" else "☁️"
    3 -> "☁️"
    45, 48 -> "🌫️"
    in 51..67, in 80..82 -> "🌧️"
    in 71..77, 85, 86 -> "❄️"
    in 95..99 -> "⛈️"
    else -> "🌡️"
}

fun arabicDigits(n: Int): String = n.toString().map { ('٠' + (it - '0')) }.joinToString("")
