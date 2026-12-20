package kg.somflow

// Only amount and direction leave this function. Ambiguous text requires manual entry.
object Parser {
    private val excluded=Regex("""(?i)\b(код|пароль|otp|pin|пин|кодом|code|отказ|отклон\p{L}*|отмен\p{L}*|ошиб\p{L}*|неуспеш\p{L}*|недостаточно|failed|declined|не\s+прош\p{L}*|не\s+выполн\p{L}*)\b""")
    private val number=Regex("""(?i)(?<![\d.,])([+−-]?)\s*((?:\d{1,3}(?:[ \u00a0\u202f]\d{3})+|\d{1,10})(?:[.,]\d{1,2})?)\s*(?:сом(?:ов|а)?|kgs|с)(?!\p{L})""")
    private val debit=Regex("""(?i)\b(списа\p{L}*|оплат\p{L}*|покупк\p{L}*|перевод со сч[её]та|отправ\p{L}*|снятие|расход|debit|payment)\b""")
    private val credit=Regex("""(?i)\b(зачисл\p{L}*|пополн\p{L}*|поступ\p{L}*|входящ\p{L}*|получен\p{L}*|возврат|credited|received)\b""")
    fun read(text:String):Pair<Long,Boolean>?{
        val body=text.lowercase()
        if(body.length>3000||excluded.containsMatchIn(body))return null
        val s=body.split(Regex("(?i)баланс|остаток|доступно|balance|комиссия"),limit=2)[0]
        val m=number.findAll(s).singleOrNull()?:return null
        val n=amount(m.groupValues[2])?.takeIf{it>0}?:return null
        val incoming=credit.containsMatchIn(s)||m.groupValues[1]=="+"
        val outgoing=debit.containsMatchIn(s)||m.groupValues[1] in listOf("-","−")
        if(incoming==outgoing)return null
        return n to incoming
    }
}
