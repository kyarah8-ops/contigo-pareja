package com.contigo.pareja.data

import com.contigo.pareja.model.CommunicationGuide
import com.contigo.pareja.model.CoupleAgreement
import com.contigo.pareja.model.DateBudget
import com.contigo.pareja.model.DateEnergy
import com.contigo.pareja.model.DatePlace
import com.contigo.pareja.model.DatePlanItem
import com.contigo.pareja.model.DatePlanStatus
import com.contigo.pareja.model.GameCardCategory
import com.contigo.pareja.model.GamePromptCard
import com.contigo.pareja.model.PartnerRole
import com.contigo.pareja.model.QuizQuestion
import com.contigo.pareja.model.SpecialDateCategory
import com.contigo.pareja.model.SpecialDateItem
import com.contigo.pareja.model.TruthOrDareIntensity
import com.contigo.pareja.model.TruthOrDareItem
import com.contigo.pareja.model.TruthOrDareType
import java.time.LocalDate

object CuratedContent {

    val dailyQuestionsPool: List<String> = listOf(
        "¿Qué pequeño momento de esta semana te hizo sentir más cerca de mí?",
        "Si pudiéramos teletransportarnos hoy por 3 horas a cualquier lugar, ¿a dónde iríamos?",
        "¿Qué es algo que hoy necesitas que yo sepa o entienda mejor de tu semana?",
        "¿Cuál fue una risa nuestra que todavía recuerdas con cariño?",
        "¿De qué manera concreta te sientes más amada/o en esta etapa?",
        "¿Qué sueño te gustaría que construyamos juntos en los próximos 12 meses?",
        "¿Qué detalle cotidiano mío valoras pero casi nunca mencionas?",
        "Si nuestra relación tuviera una canción para esta semana, ¿cuál sería y por qué?",
        "¿En qué momento reciente te sentiste muy orgullosa/o de nosotros como equipo?",
        "¿Qué actividad tranquila podríamos hacer este fin de semana sin celulares?",
        "¿Qué recuerdo de nuestros inicios te sigue sacando una sonrisa?",
        "¿Hay algo que te preocupe últimamente en lo que pueda acompañarte mejor?",
        "¿Qué nueva tradición de pareja te gustaría empezar este mes?",
        "¿Qué parte de mi personalidad sientes que complementa mejor la tuya?",
        "¿Cómo sería para ti una noche perfecta en casa entre semana?",
        "¿Qué lugar nuevo te gustaría que conozcamos juntos este año?",
        "¿Qué aprendizaje importante nos dejó nuestro último momento difícil?",
        "¿Qué comida o bebida te prepararía hoy para mimarte el corazón?",
        "¿En qué área de nuestra vida sientes que estamos creciendo más?",
        "¿Qué palabra describe cómo te sientes hoy conmigo?",
        "¿Qué aventura pendiente de nuestra lista te emociona más?"
    )

    fun dailyQuestionFor(date: LocalDate): String {
        val index = Math.floorMod(date.toEpochDay().toInt(), dailyQuestionsPool.size)
        return dailyQuestionsPool[index]
    }

    val spinWheelChallenges: List<String> = listOf(
        "Masaje relajante de hombros y cuello por 5 minutos",
        "Decirle 3 cosas específicas que admiras de su forma de ser",
        "Prepararle su bebida o snack favorito con una nota escrita",
        "Un abrazo lento de 30 segundos en silencio",
        "Bailar juntos una canción lenta en la sala",
        "Regalarle un vale válido por elegir la próxima película o cena",
        "Escribirle ahora un mensaje bonito para que lo lea mañana",
        "Mirarse a los ojos 20 segundos y contar un recuerdo favorito juntos"
    )

    val communicationGuides: List<CommunicationGuide> = listOf(
        CommunicationGuide(
            id = "guide_pause",
            title = "Regla de pausa de 20 minutos",
            subtitle = "Cómo frenar una discusión antes de herirse",
            steps = listOf(
                "Si uno siente el pulso acelerado o tono defensivo, pide una pausa con respeto.",
                "Di siempre cuándo volverán: 'Te quiero y quiero resolver esto; tomemos 20 minutos y retomamos a las...'",
                "Durante la pausa, respiren o caminen sin ensayar ataques mentales.",
                "Al volver, comiencen escuchando 2 minutos sin interrumpir."
            ),
            examplePhrase = "Me importas mucho y no quiero hablar desde el enojo. ¿Tomamos 15 minutos para calmarnos y seguimos?"
        ),
        CommunicationGuide(
            id = "guide_nvc",
            title = "Fórmula Yo-Siento (sin reproches)",
            subtitle = "Cambia el 'tú siempre / tú nunca' por conexión real",
            steps = listOf(
                "1. Observación concreta sin juicio: 'Cuando ocurrió...'",
                "2. Emoción propia: '...me sentí preocupada/o o sola/o...'",
                "3. Necesidad detrás: '...porque valoro mucho nuestro tiempo o tranquilidad...'",
                "4. Petición clara y amable: '...¿podríamos intentar...?'"
            ),
            examplePhrase = "Cuando llegaste sin avisar me sentí intranquila porque me gusta saber que estás bien. ¿Me avisas la próxima vez con un mensaje corto?"
        ),
        CommunicationGuide(
            id = "guide_weekly",
            title = "Café semanal de 15 minutos",
            subtitle = "Mantenimiento preventivo de la pareja",
            steps = listOf(
                "Elijan un día fijo sin pantallas (por ejemplo, domingo en la mañana).",
                "Pregunta 1: ¿Qué salió muy bien esta semana entre nosotros?",
                "Pregunta 2: ¿Cómo está nuestro nivel de energía para los próximos días?",
                "Pregunta 3: ¿Qué pequeño ajuste nos haría la semana más liviana?"
            ),
            examplePhrase = "Antes de organizar pendientes, ¿qué fue lo que más agradeciste de nosotros esta semana?"
        ),
        CommunicationGuide(
            id = "guide_repair",
            title = "Disculpa que realmente sana",
            subtitle = "Pasos para reparar después de un malentendido",
            steps = listOf(
                "Reconoce tu parte sin agregar un 'pero tú...'",
                "Valida cómo se sintió tu pareja aunque no fuera tu intención.",
                "Propón qué harás distinto la próxima vez.",
                "Cierren con un gesto físico de paz: abrazo o tomarse las manos."
            ),
            examplePhrase = "Entiendo que mi tono te lastimó y lo siento mucho. La próxima vez quiero escucharte primero antes de responder rápido."
        ),
        CommunicationGuide(
            id = "guide_languages",
            title = "Los 5 lenguajes del amor en casa",
            subtitle = "Descubre cómo recarga energía tu pareja",
            steps = listOf(
                "Palabras de afirmación: notas, elogios sinceros, gratitud diaria.",
                "Tiempo de calidad: atención plena sin teléfono ni distracciones.",
                "Actos de servicio: aliviar una tarea pesada del otro por cariño.",
                "Contacto físico: abrazos largos, tomarse de la mano, caricias cotidianas.",
                "Detalles significativos: sorprender con algo pensado en sus gustos."
            ),
            examplePhrase = "Esta semana quiero demostrarte cariño en tu idioma: ¿qué gesto te haría sentir más amado/a?"
        )
    )

    fun starterCards(): List<GamePromptCard> = listOf(
        GamePromptCard("card_h1", GameCardCategory.HISTORIA, "¿Cuál fue el momento exacto en que pensaste 'con esta persona quiero caminar la vida'?"),
        GamePromptCard("card_h2", GameCardCategory.HISTORIA, "¿Qué primera impresión tuviste de mí que luego cambió completamente?"),
        GamePromptCard("card_h3", GameCardCategory.HISTORIA, "¿Cuál ha sido nuestra cita más caótica o inesperada que hoy recordamos riendo?"),
        GamePromptCard("card_h4", GameCardCategory.HISTORIA, "¿Qué canción, lugar u olor te transporta inmediatamente a nuestros comienzos?"),
        GamePromptCard("card_h5", GameCardCategory.HISTORIA, "¿Cuál ha sido el reto más grande que superamos juntos y qué aprendiste de mí ahí?"),

        GamePromptCard("card_s1", GameCardCategory.SUENOS, "Si dentro de 5 años miramos atrás, ¿qué aventura nos alegrará haber vivido?"),
        GamePromptCard("card_s2", GameCardCategory.SUENOS, "¿Cómo imaginas nuestro hogar ideal en pequeños detalles cotidianos?"),
        GamePromptCard("card_s3", GameCardCategory.SUENOS, "¿Qué meta personal tuya te gustaría que yo apoye con más fuerza este año?"),
        GamePromptCard("card_s4", GameCardCategory.SUENOS, "Si tuviéramos un fin de semana libre sin responsabilidades, ¿cómo lo diseñarías paso a paso?"),
        GamePromptCard("card_s5", GameCardCategory.SUENOS, "¿Qué tradición familiar o de pareja quieres que conservemos para siempre?"),

        GamePromptCard("card_c1", GameCardCategory.COMPLICIDAD, "¿Qué manía mía te parece secretamente tierna o graciosa?"),
        GamePromptCard("card_c2", GameCardCategory.COMPLICIDAD, "Si fuéramos un dúo en una película, ¿qué género sería y quién sería el más dramático?"),
        GamePromptCard("card_c3", GameCardCategory.COMPLICIDAD, "¿Qué cosa pequeña te hace saber de inmediato cuando estoy de mal humor o cansado/a?"),
        GamePromptCard("card_c4", GameCardCategory.COMPLICIDAD, "¿Qué chiste interno nuestro nunca deja de darte risa?"),
        GamePromptCard("card_c5", GameCardCategory.COMPLICIDAD, "¿En qué somos completamente opuestos pero terminamos funcionando increíble?"),

        GamePromptCard("card_i1", GameCardCategory.INTIMIDAD, "¿Qué necesitas de mí cuando estás teniendo un día difícil y no quieres dar muchas explicaciones?"),
        GamePromptCard("card_i2", GameCardCategory.INTIMIDAD, "¿En qué momentos te sientes más escuchado/a y segura/o conmigo?"),
        GamePromptCard("card_i3", GameCardCategory.INTIMIDAD, "¿Hay algo que antes te costaba pedir en pareja y ahora te animas a pedirme?"),
        GamePromptCard("card_i4", GameCardCategory.INTIMIDAD, "¿Qué gesto físico o palabra mía te calma casi al instante?"),
        GamePromptCard("card_i5", GameCardCategory.INTIMIDAD, "¿Cómo te gustaría que cuidemos más nuestra cercanía romántica entre las obligaciones diarias?"),

        GamePromptCard("card_g1", GameCardCategory.GRATITUD, "¿Qué sacrificio silencioso o esfuerzo mío de este último mes te gustaría agradecerme hoy?"),
        GamePromptCard("card_g2", GameCardCategory.GRATITUD, "¿Qué virtud mía sientes que hace mejor nuestro matrimonio?"),
        GamePromptCard("card_g3", GameCardCategory.GRATITUD, "¿Cuál fue el último detalle mío que te alegró el día más de lo que imaginé?"),
        GamePromptCard("card_g4", GameCardCategory.GRATITUD, "¿Por qué motivo estás agradecido/a de habernos elegido hoy?"),
        GamePromptCard("card_g5", GameCardCategory.GRATITUD, "¿Qué versión mejor de ti mismo/a sientes que florece cuando estamos bien?")
    )

    fun starterTruthOrDares(): List<TruthOrDareItem> = listOf(
        TruthOrDareItem("td_1", TruthOrDareType.VERDAD, TruthOrDareIntensity.TIERNO, "¿Qué es lo primero que piensas cuando me ves dormir o despertar?"),
        TruthOrDareItem("td_2", TruthOrDareType.VERDAD, TruthOrDareIntensity.TIERNO, "¿Qué foto nuestra es tu favorita y por qué?"),
        TruthOrDareItem("td_3", TruthOrDareType.VERDAD, TruthOrDareIntensity.DIVERTIDO, "¿Cuál fue el momento más torpe o gracioso que pasaste intentando impresionarme?"),
        TruthOrDareItem("td_4", TruthOrDareType.VERDAD, TruthOrDareIntensity.DIVERTIDO, "Si mañana intercambiáramos cuerpos por un día, ¿qué harías primero?"),
        TruthOrDareItem("td_5", TruthOrDareType.VERDAD, TruthOrDareIntensity.PROFUNDO, "¿Cuál es un miedo tuyo sobre el futuro en el que te gustaría sentir mi apoyo?"),
        TruthOrDareItem("td_6", TruthOrDareType.VERDAD, TruthOrDareIntensity.PROFUNDO, "¿Qué parte de nuestro vínculo sientes que merece más mimos este mes?"),
        TruthOrDareItem("td_7", TruthOrDareType.VERDAD, TruthOrDareIntensity.ROMANTICO, "¿Qué momento romántico nuestro te gustaría repetir exactamente igual?"),
        TruthOrDareItem("td_8", TruthOrDareType.VERDAD, TruthOrDareIntensity.ROMANTICO, "¿Qué detalle o caricia mía te derrite siempre sin importar el día?"),

        TruthOrDareItem("td_9", TruthOrDareType.RETO, TruthOrDareIntensity.TIERNO, "Dale un abrazo de 30 segundos completos sin soltar ni mirar el reloj."),
        TruthOrDareItem("td_10", TruthOrDareType.RETO, TruthOrDareIntensity.TIERNO, "Dile al oído 3 razones por las que te volverías a casar o elegirle hoy."),
        TruthOrDareItem("td_11", TruthOrDareType.RETO, TruthOrDareIntensity.DIVERTIDO, "Imita durante 20 segundos cómo se pone tu pareja cuando tiene hambre o sueño."),
        TruthOrDareItem("td_12", TruthOrDareType.RETO, TruthOrDareIntensity.DIVERTIDO, "Improvisen un comercial de 15 segundos vendiendo su relación como el mejor equipo."),
        TruthOrDareItem("td_13", TruthOrDareType.RETO, TruthOrDareIntensity.PROFUNDO, "Tómense de las manos y cuéntense algo que admiran del crecimiento del otro este año."),
        TruthOrDareItem("td_14", TruthOrDareType.RETO, TruthOrDareIntensity.PROFUNDO, "Escríbele una mini carta de 3 líneas en el Buzón de Conectar antes de dormir."),
        TruthOrDareItem("td_15", TruthOrDareType.RETO, TruthOrDareIntensity.ROMANTICO, "Haz un masaje relajante de manos o espalda durante 3 minutos con total atención."),
        TruthOrDareItem("td_16", TruthOrDareType.RETO, TruthOrDareIntensity.ROMANTICO, "Elige una canción romántica y bailen juntos un minuto en la sala.")
    )

    fun starterQuizQuestions(): List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "quiz_1",
            prompt = "¿Qué plan de domingo perfecto recarga más mi energía?",
            options = listOf("Desayuno lento y peli en casa", "Paseo al aire libre y café", "Salir a almorzar a un lugar nuevo", "Dormir tarde y improvisar")
        ),
        QuizQuestion(
            id = "quiz_2",
            prompt = "Cuando tengo un mal día, ¿qué me ayuda más primero?",
            options = listOf("Un abrazo largo sin palabras", "Que me escuchen desahogarme", "Soluciones prácticas y ayuda", "Reírme con algo ligero")
        ),
        QuizQuestion(
            id = "quiz_3",
            prompt = "¿Cuál es mi lenguaje del amor principal?",
            options = listOf("Palabras bonitas", "Tiempo de calidad", "Contacto físico", "Actos de servicio / detalles")
        ),
        QuizQuestion(
            id = "quiz_4",
            prompt = "¿Qué tipo de escapada romántica elegiría sin dudar?",
            options = listOf("Cabaña tranquila en la montaña", "Playa y atardecer junto al mar", "Ciudad cultural y buena comida", "Hotel spa cerca de casa")
        ),
        QuizQuestion(
            id = "quiz_5",
            prompt = "¿Qué detalle sorpresa cotidiano me alegra más?",
            options = listOf("Nota escrita a mano", "Mi bebida o dulce favorito", "Que organicen una cita sorpresa", "Un mensaje bonito a mitad del día")
        ),
        QuizQuestion(
            id = "quiz_6",
            prompt = "En una noche de cita en casa, ¿qué no puede faltar?",
            options = listOf("Luz cálida y música", "Comida rica pedida o hecha juntos", "Juego de preguntas o mesa", "Película abrazados")
        )
    )

    fun starterDatePlans(now: Long): List<DatePlanItem> = listOf(
        DatePlanItem(
            id = "date_idea_1",
            title = "Noche de picnic en la sala",
            description = "Manta en el piso, velas o luces suaves, tabla de quesos o snacks favoritos y playlist sin pantallas.",
            budget = DateBudget.ECONOMICA,
            place = DatePlace.EN_CASA,
            energy = DateEnergy.ROMANTICA,
            status = DatePlanStatus.DESEO,
            createdBy = PartnerRole.PARTNER_A,
            votesCount = 2,
            updatedAt = now
        ),
        DatePlanItem(
            id = "date_idea_2",
            title = "Caminata al atardecer con café",
            description = "Salir 45 minutos antes del atardecer, comprar dos bebidas calientes y caminar hablando sin prisa.",
            budget = DateBudget.GRATIS,
            place = DatePlace.AIRE_LIBRE,
            energy = DateEnergy.RELAJADA,
            status = DatePlanStatus.DESEO,
            createdBy = PartnerRole.PARTNER_B,
            votesCount = 2,
            updatedAt = now
        ),
        DatePlanItem(
            id = "date_idea_3",
            title = "Reto de cocina en equipo",
            description = "Elegir una receta nueva (tacos, pasta casera o postre) y prepararla juntos con música de fondo.",
            budget = DateBudget.ECONOMICA,
            place = DatePlace.EN_CASA,
            energy = DateEnergy.AVENTURA,
            status = DatePlanStatus.DESEO,
            createdBy = PartnerRole.PARTNER_A,
            votesCount = 1,
            updatedAt = now
        ),
        DatePlanItem(
            id = "date_idea_4",
            title = "Cita de desayuno temprano",
            description = "Escaparse antes de empezar las obligaciones a desayunar juntos como si fuera la primera cita.",
            budget = DateBudget.ECONOMICA,
            place = DatePlace.SALIR,
            energy = DateEnergy.ROMANTICA,
            status = DatePlanStatus.DESEO,
            createdBy = PartnerRole.PARTNER_B,
            votesCount = 1,
            updatedAt = now
        ),
        DatePlanItem(
            id = "date_idea_5",
            title = "Noche de spa y masajes en casa",
            description = "Ducha tibia, crema o aceite aromático, 15 minutos de masaje por turno y cero pendientes.",
            budget = DateBudget.GRATIS,
            place = DatePlace.EN_CASA,
            energy = DateEnergy.RELAJADA,
            status = DatePlanStatus.DESEO,
            createdBy = PartnerRole.PARTNER_A,
            votesCount = 2,
            updatedAt = now
        ),
        DatePlanItem(
            id = "date_idea_6",
            title = "Cena elegante como de aniversario",
            description = "Arreglarse especialmente para el otro, reservar un lugar especial y brindar por lo vivido.",
            budget = DateBudget.ESPECIAL,
            place = DatePlace.SALIR,
            energy = DateEnergy.ROMANTICA,
            status = DatePlanStatus.DESEO,
            createdBy = PartnerRole.PARTNER_B,
            votesCount = 2,
            updatedAt = now
        ),
        DatePlanItem(
            id = "date_idea_7",
            title = "Ver estrellas o amanecer juntos",
            description = "Llevar termos con té o chocolate y mirar el cielo nocturno o el amanecer desde un mirador o terraza.",
            budget = DateBudget.GRATIS,
            place = DatePlace.AIRE_LIBRE,
            energy = DateEnergy.ROMANTICA,
            status = DatePlanStatus.DESEO,
            createdBy = PartnerRole.PARTNER_A,
            votesCount = 1,
            updatedAt = now
        ),
        DatePlanItem(
            id = "date_idea_8",
            title = "Tour de postres o helados",
            description = "Caminar por una zona bonita y compartir un postre distinto en dos lugares para puntuar el favorito.",
            budget = DateBudget.ECONOMICA,
            place = DatePlace.SALIR,
            energy = DateEnergy.AVENTURA,
            status = DatePlanStatus.DESEO,
            createdBy = PartnerRole.PARTNER_B,
            votesCount = 1,
            updatedAt = now
        )
    )

    fun starterAgreements(now: Long): List<CoupleAgreement> = listOf(
        CoupleAgreement(
            id = "agr_1",
            title = "Cenas sin pantallas al menos 3 noches por semana",
            detail = "Dejar los teléfonos en silencio fuera de la mesa para escucharnos de verdad.",
            proposedBy = PartnerRole.PARTNER_A,
            acceptedByPartner = true,
            active = true,
            updatedAt = now
        ),
        CoupleAgreement(
            id = "agr_2",
            title = "No irnos a dormir enojados sin un gesto de paz",
            detail = "Aunque quede algo pendiente para mañana, nos damos un abrazo y acordamos hora para hablar con calma.",
            proposedBy = PartnerRole.PARTNER_B,
            acceptedByPartner = true,
            active = true,
            updatedAt = now
        ),
        CoupleAgreement(
            id = "agr_3",
            title = "Una cita al menos cada dos semanas",
            detail = "Nos turnamos para planear algo sencillo o especial, pero sagrado en la agenda.",
            proposedBy = PartnerRole.PARTNER_A,
            acceptedByPartner = true,
            active = true,
            updatedAt = now
        )
    )

    fun starterSpecialDates(relationshipStartIso: String, title: String, now: Long): List<SpecialDateItem> = listOf(
        SpecialDateItem(
            id = "anniversary_main",
            title = title.ifBlank { "Nuestro aniversario" },
            dateIso = relationshipStartIso,
            category = SpecialDateCategory.ANIVERSARIO,
            repeatYearly = true,
            giftOrPlanIdea = "Cena romántica, carta escrita a mano y recordar nuestras fotos favoritas.",
            remindDaysBefore = listOf(30, 7, 1, 0),
            updatedAt = now
        )
    )
}
