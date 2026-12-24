package kg.somflow

// The parser never decides if two messages describe the same transfer.
object Parser {
    private val excluded = Regex("""\b(код|пароль|otp|pin|пин|кодом|code|password|отказ\p{L}*|отклон\p{L}*|отмен\p{L}*|ошиб\p{L}*|неуспеш\p{L}*|недостаточно|failed|declined|cancelled|canceled|unsuccessful|pending|reversed|не\s+(прош|выполн|оплач|спис|зачисл)\p{L}*|к\s+оплате|подтвердите|ожидает|запрос\s+на\s+оплату)\b""")
    private val number = Regex("""(?<![\d.,])([+−-]?)[ \t]*((?:\d{1,3}(?:[ \u00a0\u202f]\d{3})+|\d{1,10})(?:[.,]\d{1,2})?)[ \t\u00a0\u202f]*(?:сом(?:ов|а)?|kgs|\u20c0|[сc][\u0331\u0332]|с)(?!\p{L})""")
    private val debit = Regex("""\b(списа\p{L}*|оплат\p{L}*|оплачен[аоы]?|покупк\p{L}*|перевод со сч[её]та|отправ\p{L}*|снятие|расход|debit|purchase|cash[ ‐‑–-]?out)\b""")
    private val credit = Regex("""\b(зачисл\p{L}*|пополн\p{L}*|поступ\p{L}*|входящ\p{L}*|получен\p{L}*|возврат|заработн\p{L}*|зарплат\p{L}*|аванс|стипенди\p{L}*|кешб[эе]к|salary|cashback|credited|received|top[ ‐‑–-]?up|cash[ ‐‑–-]?in)\b""")
    private val payment = Regex("""\bpayment\b""")
    private const val inflow = "\uD83E\uDD11"
    private val pictogram = Regex("""\p{So}""")
    private val tail = Regex("""\b(баланс|остаток|доступно|balance|комиссия|fee)\b""")

    enum class Status(val label:String){
        OK("Распознано"), NO_TEXT("Нет доступного текста"), FILTERED("Пропущено фильтром"),
        NO_AMOUNT("Не найдена сумма в сомах"), MANY("Несколько сумм"), UNKNOWN("Неясное направление")
    }
    data class Result(val status:Status, val value:Pair<Long,Boolean>?=null)
    fun read(text:String) = inspect(listOf(text)).value

    // Expanded and collapsed text can repeat the same amount, or one can be empty.
    fun inspect(parts:List<String>,bank:String?=null):Result {
        val fields=parts.map{it.trim().lowercase()}.filter{it.isNotBlank()}.distinct()
        if(fields.isEmpty())return Result(Status.NO_TEXT)
        val body=fields.joinToString("\n")
        if(body.length>4096 || excluded.containsMatchIn(body))return Result(Status.FILTERED)
        val segments=fields.map{it.split(tail,limit=2).first()}
        val s=segments.joinToString("\n")
        val amounts=segments.map { piece ->
            val found=number.findAll(piece).take(2).toList()
            if(found.size>1)return Result(Status.MANY)
            found.firstOrNull()
        }.filterNotNull()
        if(amounts.isEmpty())return Result(Status.NO_AMOUNT)
        val values=amounts.map{amount(it.groupValues[2])}.distinct()
        if(values.size!=1)return Result(Status.MANY)
        val n=values.first()?.takeIf{it>0}?:return Result(Status.NO_AMOUNT)
        if(bank=="Simbank"){
            if(inflow in s)return Result(Status.OK,n to true)
            if(pictogram.containsMatchIn(s))return Result(Status.OK,n to false)
        }
        val incoming=credit.containsMatchIn(s)||amounts.any{it.groupValues[1]=="+"}
        val outgoing=debit.containsMatchIn(s)||amounts.any{it.groupValues[1] in listOf("-","−")}||
            (!incoming && payment.containsMatchIn(s))
        if(incoming==outgoing)return Result(Status.UNKNOWN)
        return Result(Status.OK,n to incoming)
    }
}
