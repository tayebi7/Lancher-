package com.tayebi.islamiclauncher.data

/** كتاب عبارات محلي (بدون إنترنت): العربية مع الإنجليزية والفرنسية والألمانية والإسبانية. النطق عبر محرك TTS في الجهاز. */
data class LangDef(val idx: Int, val code: String, val ar: String, val native: String, val tts: String)
data class Phrase(val ar: String, val tr: List<String>) // tr = [en, fr, de, es]
data class LessonCat(val ar: String, val en: String, val fr: String, val icon: String, val phrases: List<Phrase>)

object LanguageData {
    val langs = listOf(
        LangDef(0, "en", "الإنجليزية", "English", "en-US"),
        LangDef(1, "fr", "الفرنسية", "Français", "fr-FR"),
        LangDef(2, "de", "الألمانية", "Deutsch", "de-DE"),
        LangDef(3, "es", "الإسبانية", "Español", "es-ES")
    )
    private fun p(ar: String, en: String, fr: String, de: String, es: String) = Phrase(ar, listOf(en, fr, de, es))
    val cats: List<LessonCat> = listOf(
        LessonCat("التحية والتعارف", "Greetings", "Salutations", "👋", listOf(
            p("مرحباً", "Hello", "Bonjour", "Hallo", "Hola"),
            p("مساء الخير", "Good evening", "Bonsoir", "Guten Abend", "Buenas tardes"),
            p("كيف حالك؟", "How are you?", "Comment allez-vous ?", "Wie geht es Ihnen?", "¿Cómo está usted?"),
            p("أنا بخير، شكراً", "I am fine, thank you", "Je vais bien, merci", "Mir geht es gut, danke", "Estoy bien, gracias"),
            p("ما اسمك؟", "What is your name?", "Comment vous appelez-vous ?", "Wie heißen Sie?", "¿Cómo se llama usted?"),
            p("اسمي أحمد", "My name is Ahmed", "Je m'appelle Ahmed", "Ich heiße Ahmed", "Me llamo Ahmed"),
            p("تشرفنا", "Nice to meet you", "Enchanté", "Freut mich", "Mucho gusto"),
            p("إلى اللقاء", "Goodbye", "Au revoir", "Auf Wiedersehen", "Adiós"),
            p("شكراً جزيلاً", "Thank you very much", "Merci beaucoup", "Vielen Dank", "Muchas gracias"),
            p("من فضلك", "Please", "S'il vous plaît", "Bitte", "Por favor"),
            p("آسف", "Sorry", "Désolé", "Entschuldigung", "Lo siento"),
            p("نعم / لا", "Yes / No", "Oui / Non", "Ja / Nein", "Sí / No")
        )),
        LessonCat("الأعداد", "Numbers", "Nombres", "🔢", listOf(
            p("واحد", "One", "Un", "Eins", "Uno"),
            p("اثنان", "Two", "Deux", "Zwei", "Dos"),
            p("ثلاثة", "Three", "Trois", "Drei", "Tres"),
            p("أربعة", "Four", "Quatre", "Vier", "Cuatro"),
            p("خمسة", "Five", "Cinq", "Fünf", "Cinco"),
            p("ستة", "Six", "Six", "Sechs", "Seis"),
            p("سبعة", "Seven", "Sept", "Sieben", "Siete"),
            p("ثمانية", "Eight", "Huit", "Acht", "Ocho"),
            p("تسعة", "Nine", "Neuf", "Neun", "Nueve"),
            p("عشرة", "Ten", "Dix", "Zehn", "Diez")
        )),
        LessonCat("العائلة", "Family", "Famille", "👨‍👩‍👧", listOf(
            p("أب", "Father", "Père", "Vater", "Padre"),
            p("أم", "Mother", "Mère", "Mutter", "Madre"),
            p("أخ", "Brother", "Frère", "Bruder", "Hermano"),
            p("أخت", "Sister", "Sœur", "Schwester", "Hermana"),
            p("ابن", "Son", "Fils", "Sohn", "Hijo"),
            p("ابنة", "Daughter", "Fille", "Tochter", "Hija"),
            p("جد", "Grandfather", "Grand-père", "Großvater", "Abuelo"),
            p("جدة", "Grandmother", "Grand-mère", "Großmutter", "Abuela"),
            p("زوج", "Husband", "Mari", "Ehemann", "Marido"),
            p("زوجة", "Wife", "Femme", "Ehefrau", "Esposa"),
            p("صديق", "Friend", "Ami", "Freund", "Amigo")
        )),
        LessonCat("الأكل والشرب", "Food & drink", "Nourriture", "🍽", listOf(
            p("ماء", "Water", "Eau", "Wasser", "Agua"),
            p("خبز", "Bread", "Pain", "Brot", "Pan"),
            p("حليب", "Milk", "Lait", "Milch", "Leche"),
            p("قهوة", "Coffee", "Café", "Kaffee", "Café"),
            p("شاي", "Tea", "Thé", "Tee", "Té"),
            p("لحم", "Meat", "Viande", "Fleisch", "Carne"),
            p("دجاج", "Chicken", "Poulet", "Hähnchen", "Pollo"),
            p("سمك", "Fish", "Poisson", "Fisch", "Pescado"),
            p("أرز", "Rice", "Riz", "Reis", "Arroz"),
            p("تفاح", "Apple", "Pomme", "Apfel", "Manzana"),
            p("أنا جائع", "I am hungry", "J'ai faim", "Ich habe Hunger", "Tengo hambre"),
            p("أنا عطشان", "I am thirsty", "J'ai soif", "Ich habe Durst", "Tengo sed"),
            p("الحساب من فضلك", "The bill, please", "L'addition, s'il vous plaît", "Die Rechnung, bitte", "La cuenta, por favor")
        )),
        LessonCat("السفر والاتجاهات", "Travel", "Voyage", "✈", listOf(
            p("أين المحطة؟", "Where is the station?", "Où est la gare ?", "Wo ist der Bahnhof?", "¿Dónde está la estación?"),
            p("أين المطار؟", "Where is the airport?", "Où est l'aéroport ?", "Wo ist der Flughafen?", "¿Dónde está el aeropuerto?"),
            p("تذكرة واحدة من فضلك", "One ticket, please", "Un billet, s'il vous plaît", "Eine Fahrkarte, bitte", "Un billete, por favor"),
            p("على اليمين", "To the right", "À droite", "Rechts", "A la derecha"),
            p("على اليسار", "To the left", "À gauche", "Links", "A la izquierda"),
            p("مباشرة", "Straight ahead", "Tout droit", "Geradeaus", "Todo recto"),
            p("فندق", "Hotel", "Hôtel", "Hotel", "Hotel"),
            p("جواز السفر", "Passport", "Passeport", "Reisepass", "Pasaporte"),
            p("كم الساعة؟", "What time is it?", "Quelle heure est-il ?", "Wie spät ist es?", "¿Qué hora es?")
        )),
        LessonCat("التسوق", "Shopping", "Achats", "🛍", listOf(
            p("كم السعر؟", "How much is it?", "Combien ça coûte ?", "Was kostet das?", "¿Cuánto cuesta?"),
            p("غالٍ جداً", "Too expensive", "Trop cher", "Zu teuer", "Demasiado caro"),
            p("هل لديكم مقاس أكبر؟", "Do you have a bigger size?", "Avez-vous une taille plus grande ?", "Haben Sie eine größere Größe?", "¿Tiene una talla más grande?"),
            p("أريد هذا", "I would like this", "Je voudrais ceci", "Ich möchte das", "Quiero esto"),
            p("هل تقبلون البطاقة؟", "Do you accept cards?", "Acceptez-vous les cartes ?", "Akzeptieren Sie Karten?", "¿Aceptan tarjetas?"),
            p("مفتوح", "Open", "Ouvert", "Geöffnet", "Abierto"),
            p("مغلق", "Closed", "Fermé", "Geschlossen", "Cerrado"),
            p("سوق", "Market", "Marché", "Markt", "Mercado")
        )),
        LessonCat("الصحة والطوارئ", "Health", "Santé", "🏥", listOf(
            p("أحتاج طبيباً", "I need a doctor", "J'ai besoin d'un médecin", "Ich brauche einen Arzt", "Necesito un médico"),
            p("أشعر بألم", "I am in pain", "J'ai mal", "Ich habe Schmerzen", "Tengo dolor"),
            p("صيدلية", "Pharmacy", "Pharmacie", "Apotheke", "Farmacia"),
            p("مستشفى", "Hospital", "Hôpital", "Krankenhaus", "Hospital"),
            p("النجدة!", "Help!", "Au secours !", "Hilfe!", "¡Socorro!"),
            p("اتصل بالإسعاف", "Call an ambulance", "Appelez une ambulance", "Rufen Sie einen Krankenwagen", "Llame a una ambulancia"),
            p("أنا مريض", "I am sick", "Je suis malade", "Ich bin krank", "Estoy enfermo"),
            p("عندي حساسية", "I have an allergy", "J'ai une allergie", "Ich habe eine Allergie", "Tengo una alergia")
        )),
        LessonCat("الوقت والأيام", "Time & days", "Temps", "📅", listOf(
            p("اليوم", "Today", "Aujourd'hui", "Heute", "Hoy"),
            p("غداً", "Tomorrow", "Demain", "Morgen", "Mañana"),
            p("أمس", "Yesterday", "Hier", "Gestern", "Ayer"),
            p("الآن", "Now", "Maintenant", "Jetzt", "Ahora"),
            p("الاثنين", "Monday", "Lundi", "Montag", "Lunes"),
            p("الجمعة", "Friday", "Vendredi", "Freitag", "Viernes"),
            p("الأسبوع", "Week", "Semaine", "Woche", "Semana"),
            p("الشهر", "Month", "Mois", "Monat", "Mes"),
            p("السنة", "Year", "Année", "Jahr", "Año")
        ))
    )
}
