package com.example.core.nlp

import java.text.Normalizer

enum class MobbingCategory(val code: String, val title: String, val ntpRef: String) {
    NONE("none", "Comunicación Profesional Neutra", "NTP 854 · Sin riesgo"),
    HUMILIATION("humiliation", "Descalificación / Humillación", "NTP 854 INSST · Ataque a dignidad"),
    COERCION("coercion_threat", "Coacción / Amenaza Velada", "ITSS 104/2021 · Abuso jerárquico"),
    ISOLATION("isolation_exclusion", "Aislamiento / Bloqueo Informativo", "NTP 854 · Exclusión organizativa"),
    EXTERNAL_VIOLENCE("external_violence", "Violencia Verbal Externa", "Convenio 190 OIT · Atención Pública")
}

data class MobbingFlag(
    val category: MobbingCategory,
    val label: String,
    val severity: Int,
    val ntpReference: String
)

data class TextAnalysisResult(
    val riskScore: Int,
    val severity: Int,
    val dominantCategory: MobbingCategory,
    val summaryLabel: String,
    val flags: List<MobbingFlag>,
    val purgedCharCount: Int
)

data class CnvRewriteResult(
    val analysis: TextAnalysisResult,
    val assertiveDraft: String
)

object AntiMobbingAnalyzer {
    private val humiliationPatterns = listOf(
        "inutil", "incapaz", "no sirves", "ridiculo", "tonto", "idiota",
        "incompetente", "das pena", "siempre igual", "no vales", "patetico",
        "no vales para nada", "eres prescindible", "torpe", "desastre"
    )
    private val coercionPatterns = listOf(
        "atente a las consecuencias", "te vas a enterar", "mas te vale",
        "o si no", "despedido", "expediente", "te echo", "tu sabras",
        "ultima advertencia", "hoy si o si", "no te muevas de aqui",
        "haz horas", "si no firmas", "te quedas sin"
    )
    private val isolationPatterns = listOf(
        "nadie cuenta contigo", "no te metas", "sobras", "callate",
        "no opinas", "fuera de la reunion", "sin copia", "ignoren",
        "nadie te quiere", "no pintas nada", "apartado"
    )
    private val externalViolencePatterns = listOf(
        "sinverguenza", "vagos", "os voy a denunciar", "quiero tu nombre",
        "sois unos ladrones", "te espero fuera", "impresentables", "queja oficial ya",
        "panda de", "me vais a oir", "incompetentes de ventanilla"
    )

    private fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    }

    fun analyzeWorkplaceText(transientText: String): TextAnalysisResult {
        val charCount = transientText.length
        val norm = normalize(transientText)
        val flags = mutableListOf<MobbingFlag>()

        if (humiliationPatterns.any { it in norm }) {
            flags.add(
                MobbingFlag(
                    category = MobbingCategory.HUMILIATION,
                    label = "Descalificación personal o menoscabo profesional",
                    severity = 3,
                    ntpReference = MobbingCategory.HUMILIATION.ntpRef
                )
            )
        }
        if (coercionPatterns.any { it in norm }) {
            flags.add(
                MobbingFlag(
                    category = MobbingCategory.COERCION,
                    label = "Coacción / Amenaza velada o presión impropia",
                    severity = 3,
                    ntpReference = MobbingCategory.COERCION.ntpRef
                )
            )
        }
        if (isolationPatterns.any { it in norm }) {
            flags.add(
                MobbingFlag(
                    category = MobbingCategory.ISOLATION,
                    label = "Exclusión grupal o bloqueo comunicativo",
                    severity = 2,
                    ntpReference = MobbingCategory.ISOLATION.ntpRef
                )
            )
        }
        if (externalViolencePatterns.any { it in norm }) {
            flags.add(
                MobbingFlag(
                    category = MobbingCategory.EXTERNAL_VIOLENCE,
                    label = "Hostilidad verbal externa hacia personal de mostrador",
                    severity = 3,
                    ntpReference = MobbingCategory.EXTERNAL_VIOLENCE.ntpRef
                )
            )
        }

        val hasAggressiveCapsOrExclamation =
            transientText.count { it == '!' } >= 2 ||
                (transientText.length > 10 && transientText.count { it.isUpperCase() } > transientText.length * 0.45)

        val baseScore = when {
            flags.size >= 2 -> 88
            flags.any { it.severity == 3 } -> 78
            flags.any { it.severity == 2 } -> 62
            hasAggressiveCapsOrExclamation -> 38
            else -> 8
        }
        val finalScore = (baseScore + if (hasAggressiveCapsOrExclamation && flags.isNotEmpty()) 8 else 0).coerceIn(0, 100)
        val severity = when {
            finalScore >= 70 -> 3
            finalScore >= 35 -> 2
            else -> 1
        }
        val dominant = flags.firstOrNull()?.category ?: MobbingCategory.NONE
        val summary = when (severity) {
            3 -> "Riesgo Alto · Posible vulneración NTP 854 / ITSS 104-2021"
            2 -> "Tono Tensado · Recomendada reformulación asertiva CNV"
            else -> "Comunicación Saludable y Respetuosa"
        }

        return TextAnalysisResult(
            riskScore = finalScore,
            severity = severity,
            dominantCategory = dominant,
            summaryLabel = summary,
            flags = flags,
            purgedCharCount = charCount
        )
    }

    fun rewriteToCnv(draftText: String): CnvRewriteResult {
        val analysis = analyzeWorkplaceText(draftText)
        val assertive = when {
            analysis.flags.size >= 2 ->
                "Observo tensión acumulada en este punto y quiero priorizar un entorno de trabajo respetuoso. Propongo centrarnos en los hechos operativos y acordar por escrito los próximos pasos concretos."
            analysis.dominantCategory == MobbingCategory.COERCION ->
                "Observo que necesitamos cerrar este entregable hoy para cumplir el plazo del área. ¿Podemos revisar juntos los bloqueos actuales y acordar un horario realista de entrega?"
            analysis.dominantCategory == MobbingCategory.HUMILIATION ->
                "He detectado incidencias concretas en el procedimiento que conviene ajustar. ¿Te parece si revisamos paso a paso los criterios técnicos en una reunión breve de apoyo?"
            analysis.dominantCategory == MobbingCategory.ISOLATION ->
                "Para coordinar bien el proyecto es importante contar con la visión de todo el equipo. Te invito a aportar tus observaciones antes de cerrar la decisión."
            analysis.dominantCategory == MobbingCategory.EXTERNAL_VIOLENCE ->
                "Entiendo su malestar con el trámite y quiero ayudarle a resolverlo dentro del protocolo vigente. Mantengamos un trato respetuoso para agilizar la gestión."
            analysis.riskScore >= 35 ->
                "Propongo plantear este punto con un tono sereno y centrado en los hechos: «Necesitamos revisar la prioridad de esta tarea para avanzar con claridad»."
            else ->
                "Tu mensaje ya mantiene un tono respetuoso y alineado con la Comunicación No Violenta (CNV)."
        }
        return CnvRewriteResult(analysis = analysis, assertiveDraft = assertive)
    }
}
