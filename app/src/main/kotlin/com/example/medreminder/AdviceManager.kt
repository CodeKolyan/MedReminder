package com.example.medreminder

import java.util.*

object AdviceManager {

    private val generalAdvices = listOf(
        "Не забывайте пить достаточно воды в течение дня.",
        "Легкая прогулка на свежем воздухе улучшает кровообращение.",
        "Старайтесь ложиться спать в одно и то же время.",
        "Проветривайте комнату перед сном для лучшего отдыха.",
        "Соблюдайте режим питания — это поможет лекарствам работать лучше."
    )

    private val allergyAdvices = listOf(
        "В период цветения старайтесь промывать нос после прогулки.",
        "Следите за прогнозом пыльцы в вашем регионе.",
        "Дома лучше делать влажную уборку чаще, если есть аллергия на пыль."
    )

    private val chronicAdvices = listOf(
        "Следите за уровнем давления, даже если чувствуете себя хорошо.",
        "Регулярная проверка показателей — залог успешного лечения.",
        "Не пропускайте приемы лекарств, это важно для стабильного состояния."
    )

    private val badMoodAdvices = listOf(
        "Если чувствуете слабость, дайте себе время на отдых.",
        "При плохом самочувствии лучше отложить активные дела.",
        "Не стесняйтесь обратиться к врачу, если симптомы сохраняются."
    )

    fun getAdvice(profile: MedicalProfileEntity?, lastWellBeing: WellBeingEntity?): String {
        val pool = mutableListOf<String>()
        pool.addAll(generalAdvices)

        // Добавляем специфические советы на основе профиля
        if (profile != null) {
            if (profile.allergies.isNotBlank() && profile.allergies != "Нет") {
                pool.addAll(allergyAdvices)
            }
            if (profile.chronicDiseases.isNotBlank() && profile.chronicDiseases != "Нет") {
                pool.addAll(chronicAdvices)
            }
        }

        // Добавляем советы по самочувствию
        if (lastWellBeing != null && lastWellBeing.rating <= 2) {
            pool.addAll(badMoodAdvices)
        }

        // Используем день года как сид для рандома, чтобы совет менялся раз в сутки
        val seed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR).toLong()
        val random = Random(seed)
        
        return pool[random.nextInt(pool.size)]
    }
}
