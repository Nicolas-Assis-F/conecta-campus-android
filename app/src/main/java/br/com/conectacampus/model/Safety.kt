package br.com.conectacampus.model

import java.util.Calendar

/**
 * Níveis de confiança. Cada nível libera mais coisas e exige mais verificação.
 * Carona é o ponto mais sensível do app: só motorista verificado oferece, e só
 * estudante verificado e maior de idade embarca.
 */
enum class TrustLevel(val step: Int, val title: String, val emoji: String, val requires: String, val unlocks: String) {
    BASIC(1, "Conta básica", "🔓", "Conta criada com e-mail", "Ver o campus, pedir ajuda, mercado, eventos e achados"),
    STUDENT(2, "Estudante verificado", "🎓", "E-mail institucional confirmado + data de nascimento", "Entrar em squads e reservar caronas (18+)"),
    DRIVER(3, "Motorista verificado", "🛡️", "18+, CNH válida para carro, 1 ano de habilitação e veículo cadastrado", "Oferecer caronas"),
}

enum class DriverStatus(val label: String) {
    NONE("Não enviado"), PENDING("Em análise"), APPROVED("Aprovado"), REJECTED("Recusado");
    companion object { fun from(v: String?) = entries.find { it.name == v } ?: NONE }
}

data class Vehicle(val model: String = "", val color: String = "", val plate: String = "") {
    val isComplete: Boolean get() = model.isNotBlank() && color.isNotBlank() && plate.isNotBlank()
    val summary: String get() = listOf(model, color).filter { it.isNotBlank() }.joinToString(" · ")
}

/** O que a pessoa envia para virar motorista. O número da CNH nunca vai para o perfil público. */
data class DriverApplication(
    val cnhNumber: String = "",
    val cnhCategory: String = "",
    val cnhExpiry: Long = 0L,
    val firstLicenseYear: Int = 0,
    val vehicle: Vehicle = Vehicle(),
    val acceptedTerms: Boolean = false,
)

enum class ReportReason(val label: String) {
    BEHAVIOR("Comportamento inadequado ou assédio"),
    DANGEROUS_DRIVING("Direção perigosa"),
    FAKE_PROFILE("Perfil falso ou dados divergentes"),
    WRONG_VEHICLE("Carro ou placa diferente do cadastro"),
    OVERCHARGE("Cobrança diferente da combinada"),
    OTHER("Outro motivo"),
}

object Safety {
    const val MIN_DRIVER_AGE = 18
    const val MIN_RIDE_PASSENGER_AGE = 18
    const val MIN_LICENSE_YEARS = 1
    const val MAX_RIDE_SEATS = 8

    /** Categorias que permitem dirigir carro. "A" sozinha é só moto. */
    val CAR_CATEGORIES = listOf("B", "AB", "C", "AC", "D", "AD", "E", "AE")
    val ALL_CATEGORIES = listOf("A", "B", "AB", "C", "D", "E")

    fun age(birthDate: Long, now: Long = System.currentTimeMillis()): Int {
        if (birthDate <= 0) return -1
        val b = Calendar.getInstance().apply { timeInMillis = birthDate }
        val n = Calendar.getInstance().apply { timeInMillis = now }
        var years = n.get(Calendar.YEAR) - b.get(Calendar.YEAR)
        val beforeBirthday = n.get(Calendar.MONTH) < b.get(Calendar.MONTH) ||
            (n.get(Calendar.MONTH) == b.get(Calendar.MONTH) && n.get(Calendar.DAY_OF_MONTH) < b.get(Calendar.DAY_OF_MONTH))
        if (beforeBirthday) years--
        return years
    }

    fun isInstitutionalEmail(email: String): Boolean {
        val domain = email.trim().lowercase().substringAfter('@', "")
        return domain.endsWith(".edu.br") || domain.endsWith(".edu")
    }

    /** Dígitos verificadores da CNH (algoritmo oficial do Denatran). */
    fun isValidCnh(raw: String): Boolean {
        val cnh = raw.filter(Char::isDigit)
        if (cnh.length != 11 || cnh.all { it == cnh[0] }) return false
        val d = cnh.map { it - '0' }
        var sum = (0 until 9).sumOf { d[it] * (9 - it) }
        var dv1 = sum % 11
        var discount = 0
        if (dv1 >= 10) { dv1 = 0; discount = 2 }
        sum = (0 until 9).sumOf { d[it] * (it + 1) }
        val x = sum % 11
        val dv2 = if (x >= 10) 0 else x - discount
        return dv2 >= 0 && d[9] == dv1 && d[10] == dv2
    }

    fun normalizePlate(raw: String): String = raw.uppercase().filter { it.isLetterOrDigit() }.take(7)

    /** Placa antiga (ABC1234) ou Mercosul (ABC1D23). */
    fun isValidPlate(raw: String): Boolean = Regex("^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$").matches(normalizePlate(raw))

    fun formatPlate(raw: String): String {
        val p = normalizePlate(raw)
        return if (p.length == 7 && p[4].isDigit()) "${p.take(3)}-${p.drop(3)}" else p
    }

    fun maskCnh(raw: String): String {
        val c = raw.filter(Char::isDigit)
        return if (c.length < 4) c else "•••••••" + c.takeLast(4)
    }

    /** Valida o cadastro de motorista. Devolve o primeiro problema, ou null se está tudo certo. */
    fun validateDriver(app: DriverApplication, birthDate: Long, now: Long = System.currentTimeMillis()): String? {
        val currentYear = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.YEAR)
        val age = age(birthDate, now)
        return when {
            birthDate <= 0 -> "Informe sua data de nascimento."
            age < MIN_DRIVER_AGE -> "Motoristas precisam ter $MIN_DRIVER_AGE anos ou mais."
            !isValidCnh(app.cnhNumber) -> "Número da CNH inválido. Confira os 11 dígitos."
            app.cnhCategory !in CAR_CATEGORIES -> "Sua CNH precisa permitir dirigir carro (categoria B ou superior)."
            app.cnhExpiry <= now -> "Sua CNH está vencida. Renove para oferecer caronas."
            app.firstLicenseYear !in 1950..currentYear -> "Informe o ano da sua primeira habilitação."
            currentYear - app.firstLicenseYear < MIN_LICENSE_YEARS -> "É preciso ter pelo menos $MIN_LICENSE_YEARS ano de habilitação (fora da permissão para dirigir)."
            app.firstLicenseYear - Calendar.getInstance().apply { timeInMillis = birthDate }.get(Calendar.YEAR) < 18 -> "O ano da primeira habilitação não bate com sua idade."
            app.vehicle.model.trim().length < 2 -> "Informe o modelo do carro."
            app.vehicle.color.trim().length < 3 -> "Informe a cor do carro."
            !isValidPlate(app.vehicle.plate) -> "Placa inválida. Use o formato ABC1D23 ou ABC-1234."
            !app.acceptedTerms -> "Confirme a declaração para enviar."
            else -> null
        }
    }

    /** Pode publicar este tipo? Devolve o motivo do bloqueio, ou null. */
    fun publishBlock(kind: ItemKind, profile: Profile): String? = when {
        kind == ItemKind.RIDE && profile.driverStatus != DriverStatus.APPROVED -> "Só motoristas verificados podem oferecer carona."
        else -> null
    }

    /** Pode entrar/reservar? Devolve o motivo do bloqueio, ou null. */
    fun joinBlock(item: CampusItem, me: Profile, author: Profile?, blockedByMe: Boolean, now: Long = System.currentTimeMillis()): String? = when {
        blockedByMe -> "Você bloqueou esta pessoa."
        item.kind == ItemKind.RIDE && author != null && author.driverStatus != DriverStatus.APPROVED -> "Este motorista ainda não foi verificado."
        (item.kind == ItemKind.RIDE || item.kind == ItemKind.SQUAD) && !me.studentVerified -> "Verifique sua conta de estudante para entrar."
        item.kind == ItemKind.RIDE && me.birthDate <= 0 -> "Informe sua data de nascimento para pegar carona."
        item.kind == ItemKind.RIDE && age(me.birthDate, now) < MIN_RIDE_PASSENGER_AGE -> "Caronas são só para maiores de $MIN_RIDE_PASSENGER_AGE anos."
        else -> null
    }

    /** Pode avaliar? Só quem estava na carona, depois do horário de saída e uma vez. */
    fun canRate(item: CampusItem, myId: String, alreadyRated: Boolean, now: Long = System.currentTimeMillis()): Boolean =
        item.kind == ItemKind.RIDE && myId in item.participants && item.authorId != myId && !alreadyRated &&
            (item.status == ItemStatus.DONE || (item.startsAt in 1..now))

    fun shareTripText(item: CampusItem, driver: Profile?): String = buildString {
        appendLine("🚗 Estou numa carona pelo Conecta Campus")
        appendLine("Motorista: ${item.authorName}${driver?.rating?.let { " (★ %.1f)".format(it) } ?: ""}")
        driver?.vehicle?.takeIf { it.isComplete }?.let { appendLine("Carro: ${it.summary} — placa ${formatPlate(it.plate)}") }
        appendLine("Trajeto: ${item.origin} → ${item.destination}")
        if (item.startsAt > 0) appendLine("Saída: ${java.text.SimpleDateFormat("dd/MM 'às' HH:mm", java.util.Locale("pt", "BR")).format(item.startsAt)}")
        append("Se eu não responder, me liga.")
    }

    val RIDE_TIPS = listOf(
        "🔍" to "Confira modelo, cor e placa antes de entrar",
        "📍" to "Combine o embarque em local público e movimentado",
        "📤" to "Compartilhe a viagem com alguém de confiança",
        "💬" to "Mantenha a conversa pelo chat do app",
        "🚨" to "Em perigo, ligue 190. Depois, denuncie no app",
    )
}
