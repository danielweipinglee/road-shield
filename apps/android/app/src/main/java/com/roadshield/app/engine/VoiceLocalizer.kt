package com.roadshield.app.engine

import com.roadshield.app.data.VoiceProfile

/**
 * Generates native, idiomatic driving alert voice prompts across 10 major
 * international languages (top global languages by population + Bay Area communities).
 */
object VoiceLocalizer {
    fun speedCameraPrompt(
        profile: VoiceProfile,
        limitMph: Int?,
        useMetric: Boolean,
        isEscalated: Boolean,
    ): String {
        val limitVal = limitMph?.let { UnitsFormatter.speedLimitValue(it, useMetric) }
        return when (profile) {
            VoiceProfile.ES -> when {
                limitVal != null && isEscalated ->
                    "Atención, cámara de velocidad adelante, límite $limitVal ${if (useMetric) "kilómetros por hora" else "millas por hora"}. Está excediendo el límite, reduzca la velocidad."
                limitVal != null ->
                    "Cámara de velocidad verificada adelante, $limitVal ${if (useMetric) "kilómetros por hora" else "millas por hora"}."
                else -> "Cámara de velocidad verificada adelante."
            }
            VoiceProfile.ZH_TW -> when {
                limitVal != null && isEscalated ->
                    "注意，前方有測速照相，限速 $limitVal ${if (useMetric) "公里" else "英里"}，您已超速，請減速。"
                limitVal != null ->
                    "前方有測速照相，限速 $limitVal ${if (useMetric) "公里" else "英里"}。"
                else -> "前方有測速照相。"
            }
            VoiceProfile.ZH_CN -> when {
                limitVal != null && isEscalated ->
                    "注意，前方有测速拍照，限速 $limitVal ${if (useMetric) "公里" else "英里"}，您已超速，请减速。"
                limitVal != null ->
                    "前方有测速拍照，限速 $limitVal ${if (useMetric) "公里" else "英里"}。"
                else -> "前方有测速拍照。"
            }
            VoiceProfile.HI -> when {
                limitVal != null && isEscalated ->
                    "सावधान, आगे स्पीड कैमरा है, सीमा $limitVal ${if (useMetric) "किलोमीटर प्रति घंटा" else "मील प्रति घंटा"}। कृपया गति कम करें।"
                limitVal != null ->
                    "आगे स्पीड कैमरा है, सीमा $limitVal ${if (useMetric) "किलोमीटर प्रति घंटा" else "मील प्रति घंटा"}।"
                else -> "आगे स्पीड कैमरा है।"
            }
            VoiceProfile.AR -> when {
                limitVal != null && isEscalated ->
                    "تحذير، كاميرا سرعة أمامك، الحد الأقصى $limitVal ${if (useMetric) "كيلومتر في الساعة" else "ميل في الساعة"}. خفف السرعة."
                limitVal != null ->
                    "كاميرا سرعة أمامك، الحد الأقصى $limitVal ${if (useMetric) "كيلومتر في الساعة" else "ميل في الساعة"}."
                else -> "كاميرا سرعة أمامك."
            }
            VoiceProfile.FR -> when {
                limitVal != null && isEscalated ->
                    "Attention, radar de vitesse devant vous, limite $limitVal ${if (useMetric) "kilomètres par heure" else "miles par heure"}. Ralentissez."
                limitVal != null ->
                    "Radar de vitesse vérifié devant vous, $limitVal ${if (useMetric) "kilomètres par heure" else "miles par heure"}."
                else -> "Radar de vitesse vérifié devant vous."
            }
            VoiceProfile.PT -> when {
                limitVal != null && isEscalated ->
                    "Atenção, radar de velocidade à frente, limite $limitVal ${if (useMetric) "quilômetros por hora" else "milhas por hora"}. Reduza a velocidade."
                limitVal != null ->
                    "Radar de velocidade verificado à frente, $limitVal ${if (useMetric) "quilômetros por hora" else "milhas por hora"}."
                else -> "Radar de velocidade verificado à frente."
            }
            VoiceProfile.JA -> when {
                limitVal != null && isEscalated ->
                    "注意、この先に速度違反取締カメラがあります。制限速度は時速 $limitVal ${if (useMetric) "キロ" else "マイル"}です。減速してください。"
                limitVal != null ->
                    "この先に速度違反取締カメラがあります。制限速度は時速 $limitVal ${if (useMetric) "キロ" else "マイル"}です。"
                else -> "この先に速度違反取締カメラがあります。"
            }
            VoiceProfile.KO -> when {
                limitVal != null && isEscalated ->
                    "주의, 전방에 과속 단속 카메라가 있습니다. 제한 속도 시속 $limitVal ${if (useMetric) "킬로미터" else "마일"}. 속도를 줄이세요."
                limitVal != null ->
                    "전방에 과속 단속 카메라가 있습니다. 제한 속도 시속 $limitVal ${if (useMetric) "킬로미터" else "마일"}."
                else -> "전방에 과속 단속 카메라가 있습니다."
            }
            VoiceProfile.VI -> when {
                limitVal != null && isEscalated ->
                    "Chú ý, phía trước có camera tốc độ, giới hạn $limitVal ${if (useMetric) "ki lô mét một giờ" else "dặm một giờ"}. Hãy giảm tốc độ."
                limitVal != null ->
                    "Phía trước có camera tốc độ, giới hạn $limitVal ${if (useMetric) "ki lô mét một giờ" else "dặm một giờ"}."
                else -> "Phía trước có camera tốc độ."
            }
            else -> when {
                limitVal != null && isEscalated ->
                    "Caution, verified speed camera ahead, $limitVal ${if (useMetric) "kilometers per hour" else "miles per hour"}. You are over the speed limit, slow down."
                limitVal != null ->
                    "Verified speed camera ahead, $limitVal ${if (useMetric) "kilometers per hour" else "miles per hour"}."
                else -> "Verified speed camera ahead."
            }
        }
    }

    fun redLightPrompt(profile: VoiceProfile, rightTurnOnRed: Boolean): String =
        when (profile) {
            VoiceProfile.ES -> if (rightTurnOnRed) "Cámara de semáforo adelante. Deténgase por completo al girar a la derecha." else "Cámara de semáforo adelante."
            VoiceProfile.ZH_TW -> if (rightTurnOnRed) "前方有闖紅燈照相，右轉請完全停車。" else "前方有闖紅燈照相。"
            VoiceProfile.ZH_CN -> if (rightTurnOnRed) "前方有闯红灯拍照，右转请完全停车。" else "前方有闯红灯拍照。"
            VoiceProfile.HI -> "आगे रेड लाइट कैमरा है। कृपया सावधानी से गाड़ी चलाएं।"
            VoiceProfile.AR -> "كاميرا إشارة حمراء أمامك. يرجى التوقف الكامل."
            VoiceProfile.FR -> "Radar de feu rouge devant vous. Arrêt complet requis."
            VoiceProfile.PT -> "Câmera de sinal vermelho à frente. Pare completamente."
            VoiceProfile.JA -> "この先に信号無視取締カメラがあります。"
            VoiceProfile.KO -> "전방에 신호 위반 단속 카메라가 있습니다."
            VoiceProfile.VI -> "Phía trước có camera vượt đèn đỏ. Hãy dừng hẳn khi rẽ phải."
            else -> if (rightTurnOnRed) "Verified red light camera ahead. Full stop required on right turn." else "Verified red light camera ahead."
        }

    fun mySpotPrompt(profile: VoiceProfile, name: String, isCommunity: Boolean): String =
        when (profile) {
            VoiceProfile.ES -> if (isCommunity) "Zona de precaución comunitaria adelante: $name. Conduzca con cuidado." else "Acercándose a su punto guardado: $name. Conduzca con cuidado."
            VoiceProfile.ZH_TW -> if (isCommunity) "前方有駕駛回報注意路段：$name，請小心駕駛。" else "接近您的經常出沒點：$name，請小心駕駛。"
            VoiceProfile.ZH_CN -> if (isCommunity) "前方有车友分享注意路段：$name，请小心驾驶。" else "接近您保存的常去提醒点：$name，请小心驾驶。"
            VoiceProfile.HI -> "आप अपने सहेजे गए स्थान $name के पास पहुँच रहे हैं। सुरक्षित ड्राइव करें।"
            VoiceProfile.AR -> "أنت تقترب من موقع التنبيه المحفوظ: $name. قد بأمان."
            VoiceProfile.FR -> "Vous approchez de votre point d'attention : $name. Conduisez prudemment."
            VoiceProfile.PT -> "Aproximando-se do seu ponto de atenção: $name. Dirija com segurança."
            VoiceProfile.JA -> "登録した注意ポイント、$name に近づいています。安全運転してください。"
            VoiceProfile.KO -> "저장된 주의 구간 $name 에 접근 중입니다. 안전 운전하세요."
            VoiceProfile.VI -> "Đang đến gần điểm lưu ý $name. Hãy lái xe an toàn."
            else -> if (isCommunity) "Community awareness spot ahead: $name. Drive safely." else "Approaching your saved awareness location: $name. Drive safely."
        }

    fun testPrompt(profile: VoiceProfile, useMetric: Boolean): String =
        speedCameraPrompt(profile, limitMph = 30, useMetric = useMetric, isEscalated = false)
}
