package kg.somflow

import org.junit.Assert.*
import org.junit.Test

class LedgerTest {
    private val a=Wallet("MBANK","Основной",CASH,250000)
    private val b=Wallet("O!Bank","Основной",CASH,10000)
    private val c=Wallet("MBANK","Вторая",CASH,50000)
    private val z=Wallet("ZERO","Кредит",CREDIT,-100000)
    private val s=Wallet("Компаньон","Копилка",SAVINGS,9000,1000000)
    private val outgoing=Alert("sent","MBANK",150000,false,100)
    private val incoming=Alert("received","O!Bank",150000,true,86400200)
    private val start=Book(listOf(a,b,c,s,z),alerts=listOf(outgoing,incoming)).checkBook()
    private val transfer=Tx(MOVE,150000,a.id,b.id)
    @Test fun decimals(){
        assertEquals(120050L,amount("1 200,50"))
        assertEquals(1L,amount("0.01"))
        assertNull(amount("2,341"));assertNull(amount("-2"))
        assertEquals("1 230,30",fmt(123030))
    }
    @Test fun keypadDisplaysTheAmountThatWillBeSaved(){
        assertEquals("0",formatInput(""))
        assertEquals("386",formatInput("386"))
        assertEquals("38 600",formatInput("38600"))
        assertEquals("386,",formatInput("386,"))
        assertEquals("386,5",formatInput("386,5"))
        assertEquals("1 234,50",formatInput("1234,50"))
        for(raw in listOf("0","1","386","38600","386,","386,5","1234,50","9999999999,99")){
            assertEquals(amount(raw),amount(formatInput(raw)))
        }
        val wallet=Wallet("MBANK","Основной",CASH,850000)
        val before=Book(listOf(wallet))
        val after=before.save(Tx(OUT,amount("386")!!,wallet.id,cat="Продукты"))
        assertEquals(811400L,after.balances[wallet.id])
        assertEquals(38600L,after.tx.single().n)
        assertThrows(IllegalArgumentException::class.java){
            before.save(Tx(OUT,amount("38600")!!,wallet.id,cat="Продукты"))
        }
    }
    @Test fun manualLinkInEitherOrder(){
        for(first in start.alerts){
            val second=start.alerts.single{it!=first}
            val once=start.save(transfer,first.key)
            assertEquals("",once.alerts.single{it.key==second.key}.link)
            val linked=once.link(second.key,transfer.id)
            assertEquals(1,linked.tx.size)
            assertEquals(100000L,linked.balances[a.id])
            assertEquals(160000L,linked.balances[b.id])
            assertEquals(start.total(CASH),linked.total(CASH))
            assertThrows(IllegalArgumentException::class.java){linked.save(transfer.copy(id=uid()),second.key)}
            assertEquals(start,linked.remove(transfer.id))
        }
    }
    @Test fun identicalAmountsCanBeSeparate(){
        val book=start.save(Tx(OUT,150000,a.id,cat="Еда"),outgoing.key)
            .save(Tx(IN,150000,b.id,cat="Зарплата"),incoming.key)
        assertEquals(2,book.tx.size)
        assertEquals(start.total(CASH),book.total(CASH))
    }
    @Test fun editsAndLimits(){
        assertThrows(IllegalArgumentException::class.java){start.save(transfer.copy(to=a.id))}
        assertThrows(IllegalArgumentException::class.java){start.save(transfer.copy(n=9999999))}
        assertThrows(IllegalArgumentException::class.java){start.save(transfer.copy(to=z.id))}
        assertThrows(IllegalArgumentException::class.java){start.save(transfer.copy(n=1),incoming.key)}
        val updated=start.save(transfer,outgoing.key).save(transfer.copy(n=1),edit=true)
        assertEquals("",updated.alerts.first().link)
        assertEquals(249999L,updated.balances[a.id])
    }
    @Test fun creditAndSavings(){
        val book=start.save(Tx(OUT,12000,z.id,cat="Покупки"))
            .save(Tx(MOVE,12000,c.id,z.id)).save(Tx(MOVE,18000,c.id,s.id))
        assertEquals(-100000L,book.total(CREDIT))
        assertEquals(27000L,book.total(SAVINGS))
        assertEquals(20000L,book.balances[c.id])
        assertEquals(12000L,book.tx.filter{it.type==OUT}.sumOf{it.n})
    }
    @Test fun onlyExplicitSignals(){
        assertEquals(150000L to false,Parser.read("Списание 1 500 сом. Баланс 3000 KGS"))
        assertEquals(120035L to true,Parser.read("Зачисление +1 200,35 KGS"))
        assertNull(Parser.read("Код 1234 для оплаты 500 сом"))
        assertNull(Parser.read("Оплата 300 сом отклонена"))
        assertNull(Parser.read("Баланс 4 000 сом"))
        assertNull(Parser.read("Покупка 300 сом. Зачисление 300 сом"))
        assertNull(Parser.read("Перевод 800 сом"))
    }
    @Test fun bankTitlesAndBodies(){
        assertEquals(2500L to true,Parser.inspect(listOf("Top-up: 25 KGS","Cash-in ...")).value)
        assertEquals(2500L to false,Parser.inspect(listOf("Purchase : 25 KGS","O!Bank...")).value)
        assertEquals(2500L to true,Parser.inspect(listOf("O!Bank","Входящий платеж на 25.00 KGS.")).value)
        assertEquals(2500L to false,Parser.inspect(listOf("25.00 сом оплачено","Сервис: MBANK по номеру телефона")).value)
        assertEquals(500L to true,Parser.read("Cash-in: 5 KGS"))
        assertEquals(510L to true,Parser.read("Top‑up 5,10 сом"))
        assertEquals(3000000L to true,Parser.read("Заработная плата: 30000.00 KGS"))
        assertEquals(1500000L to true,Parser.inspect(listOf("O!Bank","Зарплата 15 000 сом")).value)
        assertEquals(500000L to true,Parser.read("Salary 5000 KGS"))
    }
    @Test fun simbankEmojiAndSomSign(){
        fun sim(vararg p:String)=Parser.inspect(p.toList(),"Simbank")
        assertEquals(2000L to true,sim("\uD83E\uDD11 20 \u20c0","Компаньон Банк\nБаланс 520 \u20c0").value)
        assertEquals(300L to true,sim("\uD83E\uDD11 3 \u20c0","Снятие средств с Копилки «На mark 2»\nБаланс 520 \u20c0").value)
        assertEquals(2000L to false,sim("\uD83D\uDCB8 20 \u20c0","Пополнение Копилки На mark 2\nБаланс 500 \u20c0").value)
        assertEquals(2000L to false,sim("\uD83D\uDCB8 20 \u20c0","АЙДИНА А....").value)
        assertEquals(20000L to false,sim("\uD83C\uDF7D\uFE0F 200 \u20c0","Giraffe Coffee\nБаланс 500 \u20c0 \uD83C\uDF81 Кешбэк 6.00 \u20c0").value)
        for(gap in listOf(" ","\u00a0","\u202f","\u2009","\u2007"))
            assertEquals(3000000L to false,sim("\uD83D\uDCB8 30${gap}000 \u20c0","Пополнение Копилки На mark 2\nБаланс 500 \u20c0").value)
        assertEquals(1700L to true,sim("\uD83E\uDD11 17 с\u0332","Баланс 517 с\u0332").value)
        assertEquals(Parser.Status.NO_AMOUNT,sim("\uD83E\uDD11","Баланс 517 \u20c0").status)
        assertEquals(Parser.Status.UNKNOWN,Parser.inspect(listOf("\uD83C\uDF7D\uFE0F 200 \u20c0","Giraffe Coffee")).status)
    }
    @Test fun duplicateExpandedTextAndConflicts(){
        assertEquals(8800L to false,Parser.inspect(listOf("Purchase : 88 KGS","", "Purchase: 88.00 KGS. Balance 100 KGS")).value)
        assertEquals(Parser.Status.MANY,Parser.inspect(listOf("Purchase 81 KGS","Purchase 82 KGS")).status)
        assertEquals(Parser.Status.NO_TEXT,Parser.inspect(listOf(""," ")).status)
        assertNull(Parser.read("Purchase declined 100 KGS"))
        assertNull(Parser.read("Purchase 40 KGS. OTP 123456"))
        assertNull(Parser.read("40 сом не оплачено"))
        assertNull(Parser.read("Top-up +15 KGS failed"))
        assertNull(Parser.read("Purchase +15 KGS"))
        assertNull(Parser.read("Сумма к оплате 250 сом"))
    }
    @Test fun bakaiWalletsAndNotifications(){
        assertTrue("Бакай Банк" in banks.dropLast(1))
        val bakai=Wallet("Бакай Банк","Основной",CASH,100000)
        val other=Wallet("Бакай Банк","Второй",CASH,0)
        val notice=Alert("bakai","Бакай Банк",150000,true,300)
        val original=start.copy(wallets=start.wallets+listOf(bakai,other),alerts=start.alerts+notice)
        val move=Tx(MOVE,150000,a.id,bakai.id)
        val changed=original.save(move,outgoing.key).link(notice.key,move.id)
        assertEquals(250000L,changed.balances[bakai.id])
        assertEquals(original.total(CASH),changed.total(CASH))
        assertEquals(1,changed.tx.size)
        val second=changed.save(Tx(MOVE,50000,bakai.id,other.id))
        assertEquals(200000L,second.balances[bakai.id])
        assertEquals(50000L,second.balances[other.id])
        assertEquals(second,decode(second.bytes()))
    }
    @Test fun quickExpenseRequiresConfirmationAndAllowsOverrides(){
        val q=QuickTemplate("Автобус","🚌",OUT,1700,cat="Транспорт")
        val configured=start.template(q)
        assertEquals(start.balances,configured.balances)
        assertEquals(start.tx,configured.tx)
        assertThrows(IllegalArgumentException::class.java){configured.save(q.draft())}
        val transaction=q.draft(n=1800,from=a.id,time=1000)
        val recorded=configured.save(transaction)
        assertEquals(248200L,recorded.balances[a.id])
        assertEquals("Автобус",transaction.note)
        assertEquals(1700L,recorded.templates.single().n)
        assertEquals(1,recorded.tx.size)
        val second=recorded.save(q.draft(from=b.id))
        assertEquals(8300L,second.balances[b.id])
        assertEquals(2,second.tx.size)
    }
    @Test fun quickTransferIncomeAndInvalidDefaults(){
        val q=QuickTemplate("Копилка","🐷",MOVE,5000,a.id,s.id)
        val income=QuickTemplate("Зарплата","💼",IN,10000,b.id,cat="Зарплата")
        val configured=start.template(q).template(income)
        val moved=configured.save(q.draft())
        assertEquals(configured.total(CASH)-5000,moved.total(CASH))
        assertEquals(14000L,moved.balances[s.id])
        assertEquals(20000L,moved.save(income.draft()).balances[b.id])
        assertThrows(IllegalArgumentException::class.java){configured.template(q.copy(to=a.id))}
        assertThrows(IllegalArgumentException::class.java){configured.template(income.copy(from=z.id))}
        assertThrows(IllegalArgumentException::class.java){configured.template(q.copy(n=0))}
    }
    @Test fun quickTemplatesMigrationOrderingAndDeletion(){
        val a1=QuickTemplate("Автобус","🚌",OUT,1700,c.id,cat="Транспорт")
        val a2=QuickTemplate("Хостел","🏠",OUT,900000,cat="Дом")
        val configured=start.template(a1).template(a2)
        val old=org.json.JSONObject(String(start.bytes(),Charsets.UTF_8)).apply{remove("templates")}
        assertEquals(start,decode(old.toString().toByteArray()))
        val ordered=configured.moveTemplate(a2.id,-1)
        assertEquals(listOf(a2,a1),ordered.templates)
        assertEquals(ordered,decode(ordered.bytes()))
        val edited=ordered.template(a1.copy(n=1800))
        assertEquals(1800L,edited.templates.last().n)
        val removed=edited.removeWallet(c.id)
        assertEquals("",removed.templates.last().from)
        assertEquals(edited.tx,removed.tx)
    }
    @Test fun backupRoundTrip(){
        val data=start.save(transfer,outgoing.key).copy(custom=listOf("Авто"),budgets=mapOf("Авто" to 150000L))
        val pass="секретный тест".toCharArray()
        val packed=Backup.pack(data.bytes(),pass)
        assertEquals(data,decode(Backup.unpack(packed,pass)))
        assertThrows(java.security.GeneralSecurityException::class.java){Backup.unpack(packed,"wrong pass".toCharArray())}
        packed[60]=(packed[60].toInt() xor 1).toByte()
        assertThrows(java.security.GeneralSecurityException::class.java){Backup.unpack(packed,pass)}
    }
}
