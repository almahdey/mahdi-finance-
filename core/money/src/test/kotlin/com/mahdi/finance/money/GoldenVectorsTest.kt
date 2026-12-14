package com.mahdi.finance.money

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.io.File
import java.math.BigInteger

/**
 * Mandatory acceptance test: every golden vector in docs/blueprint/vectors/money_fx_v1.json
 * (TD-057) must be reproduced exactly by the Kotlin implementation.
 */
class GoldenVectorsTest {
    private val doc: JsonObject = Json.parseToJsonElement(
        File(System.getProperty("mahdi.vectors") ?: error("mahdi.vectors not set")).readText(),
    ).jsonObject

    private val currencies: Map<String, CurrencyUnit> =
        doc["currencies"]!!.jsonObject.mapValues { (k, v) -> CurrencyUnit(k, v.jsonPrimitive.int) }
    private val assets: Map<String, AssetUnit> =
        doc["assets"]!!.jsonObject.mapValues { (k, v) -> AssetUnit(k, v.jsonPrimitive.int) }

    private fun JsonObject.str(key: String) = this[key]!!.jsonPrimitive.content
    private fun JsonObject.lng(key: String) = this[key]!!.jsonPrimitive.long
    private fun JsonObject.big(key: String) = BigInteger(this[key]!!.jsonPrimitive.content)

    private fun direction(v: JsonObject) =
        if (v.str("direction") == "multiply") Money.Direction.MULTIPLY else Money.Direction.DIVIDE

    @Test
    fun vectorFileHasAll81Vectors() {
        assertEquals(81, doc["vectors"]!!.jsonArray.size)
    }

    @TestFactory
    fun goldenVectors(): List<DynamicTest> = doc["vectors"]!!.jsonArray.map { el ->
        val v = el.jsonObject
        DynamicTest.dynamicTest(v.str("id")) {
            val (got, err) = try {
                run(v) to null
            } catch (e: MoneyException) {
                null to e.error.name
            }
            if (v.containsKey("expect_error")) {
                assertEquals(v.str("expect_error"), err, "${v.str("id")} expected error")
            } else {
                assertEquals(null, err, "${v.str("id")} unexpected error")
                assertEquals(v["expect"], got, "${v.str("id")} value")
            }
        }
    }

    private fun run(v: JsonObject): JsonElement = when (val op = v.str("op")) {
        "round" -> JsonPrimitive(Money.round(Ratio.of(v.big("num"), v.big("den"))))
        "parse" -> {
            val unit = v.str("unit")
            val input = v.str("input")
            currencies[unit]?.let { JsonPrimitive(DecimalText.parseAmount(input, it)) }
                ?: JsonPrimitive(DecimalText.parseQuantity(input, assets.getValue(unit)))
        }
        "rate" -> JsonPrimitive(Rate.parse(v.str("input")).canonical)
        "convert" -> JsonPrimitive(
            Money.convert(
                v.lng("amount_minor"), currencies.getValue(v.str("from_")), currencies.getValue(v.str("to")),
                Rate.parse(v.str("rate")), direction(v),
            ),
        )
        "quantity_amount" -> JsonPrimitive(
            Money.quantityAmount(v.str("quantity"), v.str("unit_price"), currencies.getValue(v.str("currency"))),
        )
        "allocate" -> JsonArray(
            Money.allocate(
                v.lng("total"),
                v["weights"]!!.jsonArray.map { DecimalText.ratioOf(it.jsonPrimitive.content) },
            ).map { JsonPrimitive(it) },
        )
        "relieve" -> JsonPrimitive(Money.relieve(v.lng("book"), v.big("out"), v.big("balance")))
        "value" -> JsonPrimitive(
            Money.value(
                v.big("quantity_atomic"), assets.getValue(v.str("asset")), Rate.parse(v.str("price")),
                Rate.parse(v.str("fx")), currencies.getValue(v.str("to")),
            ),
        )
        "report_convert" -> {
            val r = Money.reportConvert(
                v["lines_minor"]!!.jsonArray.map { it.jsonPrimitive.long },
                currencies.getValue(v.str("from_")), currencies.getValue(v.str("to")), Rate.parse(v.str("rate")),
            )
            buildJsonObject {
                put("lines", JsonArray(r.lines.map { JsonPrimitive(it) }))
                put("total", r.total)
            }
        }
        "display_quantity" -> {
            val r = Money.displayQuantity(v.big("quantity_atomic"), assets.getValue(v.str("asset")), v["digits"]!!.jsonPrimitive.int)
            buildJsonObject {
                put("text", r.text)
                put("approx", r.approx)
            }
        }
        "add" -> JsonPrimitive(Money.add(v.lng("a"), v.lng("b")))
        "pool_sequence" -> poolSequence(v)
        else -> error("unknown op $op")
    }

    private fun poolSequence(v: JsonObject): JsonElement {
        val ccy = currencies.getValue(v.str("currency"))
        val iqd = currencies.getValue("IQD")
        val pools = LinkedHashMap<String, FxPool>()
        val events = mutableListOf<JsonElement>()
        var fxTotal = 0L
        for (e in v["events"]!!.jsonArray.map { it.jsonObject }) {
            val acct = e.str("acct")
            val pool = pools[acct] ?: FxPool.EMPTY
            val q = e.lng("amount")
            if (e.str("type") == "transfer") {
                val (src, moved) = pool.transferOut(q)
                pools[acct] = src
                val to = e.str("to")
                pools[to] = (pools[to] ?: FxPool.EMPTY).inflow(q, moved).pool
                events += event(moved, moved, 0, -moved)
                continue
            }
            val value = if (e.containsKey("value")) e.lng("value") else Money.convert(q, ccy, iqd, Rate.parse(e.str("rate")))
            val step = if (e.str("type") == "out") pool.out(q, value) else pool.inflow(q, value)
            events += event(step.relieved, value, step.fx, step.pool.bookMinor - pool.bookMinor)
            pools[acct] = step.pool
            fxTotal += step.fx
        }
        val expect = v["expect"]!!.jsonObject
        return buildJsonObject {
            put("events", JsonArray(events))
            put("final", JsonObject(pools.mapValues { (_, p) -> JsonArray(listOf(JsonPrimitive(p.balanceMinor), JsonPrimitive(p.bookMinor))) }))
            put("fx_total", fxTotal)
            expect["unrealized_at"]?.let { u ->
                val rate = u.jsonObject.str("rate")
                put(
                    "unrealized_at",
                    buildJsonObject {
                        put("rate", rate)
                        pools.forEach { (k, p) -> put(k, p.unrealized(ccy, iqd, Rate.parse(rate))) }
                    },
                )
            }
        }
    }

    private fun event(relieved: Long, value: Long, fx: Long, bookChange: Long) = buildJsonObject {
        put("relieved", relieved)
        put("value", value)
        put("fx", fx)
        put("book_change", bookChange)
    }

    @Test
    fun everyVectorIdIsUnique() {
        val ids = doc["vectors"]!!.jsonArray.map { it.jsonObject.str("id") }
        assertTrue(ids.size == ids.toSet().size)
    }
}
