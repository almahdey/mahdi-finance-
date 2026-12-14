#!/usr/bin/env python3
"""Reference oracle for the MAHDI FINANCE money / FX precision model.

Spec: docs/blueprint/05_FINANCIAL_POSITION_PRECISION_FX.md, section 5 (Rev 3).

1. Recomputes every golden vector in money_fx_v1.json with exact rational
   arithmetic (fractions.Fraction) and compares it with the stored expectation.
2. Runs randomized cross-checks against a second, independent method
   (decimal.Decimal at 120 digits, and an integer-only divmod rounding) plus
   the model's invariants (allocation sums, pool conservation, sign rules).

The Kotlin `:core:money` / `:core:ledger` tests (P1/P2) load the same JSON
file and must reproduce every vector exactly.

Standard library only. Usage:
    python3 tools/money_oracle/verify_money_vectors.py docs/blueprint/vectors/money_fx_v1.json [--random N] [--seed S]
Exit status 0 = all checks passed.
"""
import json
import random
import sys
from decimal import ROUND_HALF_EVEN, Decimal, localcontext
from fractions import Fraction as F

LONG_MIN, LONG_MAX = -(2 ** 63), 2 ** 63 - 1
MAX_RATE_SCALE, MAX_RATE_DIGITS = 18, 38
DIGITS = {**{chr(0x0660 + i): str(i) for i in range(10)},  # Arabic-Indic
          **{chr(0x06F0 + i): str(i) for i in range(10)}}  # Extended Arabic-Indic
DECIMAL_SEPARATORS = {".", "٫"}
GROUPING = {",", "٬"}


class ModelError(Exception):
    pass


def half_even(x: F) -> int:
    """HALF_EVEN, symmetric around zero."""
    sign = -1 if x < 0 else 1
    a = abs(x)
    q, r = divmod(a.numerator, a.denominator)
    twice = 2 * r
    if twice > a.denominator or (twice == a.denominator and q % 2 == 1):
        q += 1
    return sign * q


def check_long(v: int) -> int:
    if not LONG_MIN <= v <= LONG_MAX:
        raise ModelError("OVERFLOW")
    return v


def normalize_number(text: str, allow_grouping: bool):
    s = "".join(DIGITS.get(c, c) for c in text)
    if not s:
        raise ModelError("FORMAT")
    seps = [i for i, c in enumerate(s) if c in DECIMAL_SEPARATORS]
    if len(seps) > 1:
        raise ModelError("FORMAT")
    int_part, frac_part = (s[:seps[0]], s[seps[0] + 1:]) if seps else (s, "")
    if allow_grouping:
        int_part = "".join(c for c in int_part if c not in GROUPING)
    if not int_part or not int_part.isdigit() or (frac_part and not frac_part.isdigit()):
        raise ModelError("FORMAT")
    if not all(c in "0123456789" for c in int_part + frac_part):
        raise ModelError("FORMAT")
    return int_part, frac_part


def parse_amount(text: str, exponent: int, bounded: bool) -> int:
    int_part, frac_part = normalize_number(text, allow_grouping=True)
    frac_part = frac_part.rstrip("0")
    if len(frac_part) > exponent:
        raise ModelError("PRECISION")  # never rounded
    minor = int(int_part) * 10 ** exponent + (int(frac_part.ljust(exponent, "0")) if exponent else 0)
    return check_long(minor) if bounded else minor


def canonical_rate(text: str) -> str:
    int_part, frac_part = normalize_number(text, allow_grouping=False)
    frac_part = frac_part.rstrip("0")
    int_part = int_part.lstrip("0") or "0"
    if int_part == "0" and not frac_part:
        raise ModelError("NON_POSITIVE")
    if len(frac_part) > MAX_RATE_SCALE:
        raise ModelError("SCALE")
    if len((int_part + frac_part).lstrip("0")) > MAX_RATE_DIGITS:
        raise ModelError("SIZE")
    return int_part + ("." + frac_part if frac_part else "")


def frac(text: str) -> F:
    return F(canonical_rate(text))


def allocate(total: int, weights):
    """Largest remainder; ties to the lower index. Sum equals total exactly."""
    w = [F(x) for x in weights]
    s = sum(w)
    if total < 0 or any(x < 0 for x in w) or (s == 0 and total != 0):
        raise ModelError("ALLOCATION_INPUT")
    if s == 0:
        return [0] * len(w)
    shares = [F(total) * x / s for x in w]
    floors = [x.numerator // x.denominator for x in shares]
    rest = total - sum(floors)
    order = sorted(range(len(w)), key=lambda i: (-(shares[i] - floors[i]), i))
    for i in order[:rest]:
        floors[i] += 1
    return floors


def relieve(book: int, out: int, balance: int) -> int:
    if not 0 < out <= balance:
        raise ModelError("RELIEF_INPUT")
    return book if out == balance else half_even(F(book * out, balance))


class Model:
    def __init__(self, doc):
        self.cur = doc["currencies"]
        self.assets = doc["assets"]

    def exponent(self, unit):
        return self.cur[unit] if unit in self.cur else self.assets[unit]

    def convert(self, amount, frm, to, rate, direction):
        r = frac(rate)
        scale = F(10) ** (self.cur[to] - self.cur[frm])
        x = F(amount) * r * scale if direction == "multiply" else F(amount) / r * scale
        return check_long(half_even(x))

    def value(self, q_atomic, asset, price, fx, to):
        x = F(int(q_atomic), 10 ** self.assets[asset]) * frac(price) * frac(fx) * 10 ** self.cur[to]
        return check_long(half_even(x))

    # ---- weighted-average pool (foreign balance Q in minor units, book B) ----
    @staticmethod
    def pool_out(pool, q, value):
        Q, B = pool
        if Q > 0:
            close = min(q, Q)
            opened = q - close
            relieved = relieve(B, close, Q)
            v_close, v_open = allocate(value, [close, opened])
            fx = v_close - relieved
            new_b = B - relieved - v_open
        else:
            relieved, fx, new_b = 0, 0, B - value
        return (Q - q, new_b), relieved, fx

    @staticmethod
    def pool_in(pool, q, value):
        Q, B = pool
        if Q < 0:
            close = min(q, -Q)
            opened = q - close
            relieved = B if close == -Q else half_even(F(B * close, -Q))
            v_close, v_open = allocate(value, [close, opened])
            fx = -relieved - v_close
            new_b = B - relieved + v_open
        else:
            relieved, fx, new_b = 0, 0, B + value
        return (Q + q, new_b), relieved, fx

    def pool_sequence(self, vec):
        ccy = vec["currency"]
        pools, results, fx_total = {}, [], 0
        for ev in vec["events"]:
            acct = ev["acct"]
            pool = pools.get(acct, (0, 0))
            q = ev["amount"]
            if ev["type"] == "transfer":
                Q, B = pool
                if not 0 < q <= Q:
                    raise ModelError("TRANSFER_BEYOND_BALANCE_NOT_VECTORED")
                moved = relieve(B, q, Q)
                pools[acct] = (Q - q, B - moved)
                pools[ev["to"]] = self.pool_in(pools.get(ev["to"], (0, 0)), q, moved)[0]
                results.append({"relieved": moved, "value": moved, "fx": 0, "book_change": -moved})
                continue
            value = ev["value"] if "value" in ev else self.convert(q, ccy, "IQD", ev["rate"], "multiply")
            step = self.pool_out if ev["type"] == "out" else self.pool_in
            new_pool, relieved, fx = step(pool, q, value)
            results.append({"relieved": relieved, "value": value, "fx": fx, "book_change": new_pool[1] - pool[1]})
            pools[acct] = new_pool
            fx_total += fx
        out = {"events": results, "final": {k: list(v) for k, v in pools.items()}, "fx_total": fx_total}
        exp = vec["expect"]
        if "unrealized_at" in exp:
            rate = exp["unrealized_at"]["rate"]
            out["unrealized_at"] = {"rate": rate, **{k: self.convert(v[0], ccy, "IQD", rate, "multiply") - v[1]
                                                    for k, v in pools.items()}}
        return out

    def run(self, v):
        op = v["op"]
        if op == "round":
            return half_even(F(int(v["num"]), int(v["den"])))
        if op == "parse":
            unit = v["unit"]
            return parse_amount(v["input"], self.exponent(unit), bounded=unit in self.cur)
        if op == "rate":
            return canonical_rate(v["input"])
        if op == "convert":
            return self.convert(v["amount_minor"], v["from_"], v["to"], v["rate"], v["direction"])
        if op == "quantity_amount":
            return check_long(half_even(F(v["quantity"]) * F(v["unit_price"]) * 10 ** self.cur[v["currency"]]))
        if op == "allocate":
            return allocate(v["total"], v["weights"])
        if op == "relieve":
            return relieve(v["book"], int(v["out"]), int(v["balance"]))
        if op == "value":
            return self.value(v["quantity_atomic"], v["asset"], v["price"], v["fx"], v["to"])
        if op == "report_convert":
            r = frac(v["rate"])
            scale = F(10) ** (self.cur[v["to"]] - self.cur[v["from_"]])
            exact = [F(x) / r * scale for x in v["lines_minor"]]
            total = half_even(sum(exact))
            return {"lines": allocate(total, exact), "total": total}
        if op == "display_quantity":
            d, k = self.assets[v["asset"]], v["digits"]
            q = int(v["quantity_atomic"])
            whole, rest = divmod(q, 10 ** d)
            shown, hidden = divmod(rest, 10 ** (d - k))
            return {"text": f"{whole}.{shown:0{k}d}" if k else str(whole), "approx": hidden != 0}
        if op == "add":
            return check_long(v["a"] + v["b"])
        if op == "pool_sequence":
            return self.pool_sequence(v)
        raise ModelError("UNKNOWN_OP " + op)


def check_vectors(doc):
    m, fails = Model(doc), []
    for v in doc["vectors"]:
        try:
            got, err = m.run(v), None
        except ModelError as e:
            got, err = None, str(e)
        ok = (err == v["expect_error"]) if "expect_error" in v else (err is None and got == v["expect"])
        if not ok:
            fails.append((v["id"], v.get("expect", v.get("expect_error")), got if err is None else err))
    return len(doc["vectors"]), fails


def random_checks(n, seed):
    rnd, fails = random.Random(seed), []

    def dec_half_even(num_dec):
        return int(num_dec.quantize(Decimal(1), rounding=ROUND_HALF_EVEN))

    with localcontext() as ctx:
        ctx.prec = 120
        for i in range(n):
            # 1. conversion: Fraction vs Decimal, multiply and divide, exponent pairs
            amount = rnd.randrange(1, 10 ** rnd.randint(1, 15))
            scale = rnd.randint(0, MAX_RATE_SCALE)
            digits = str(rnd.randrange(1, 10 ** rnd.randint(1, 20))).rjust(scale + 1, "0")
            rate_s = canonical_rate(digits[:len(digits) - scale] + ("." + digits[len(digits) - scale:] if scale else ""))
            e_from, e_to = rnd.choice([(2, 0), (0, 2), (2, 2), (0, 0), (8, 0), (18, 0)])
            for direction in ("multiply", "divide"):
                x = F(amount) * F(rate_s) if direction == "multiply" else F(amount) / F(rate_s)
                x *= F(10) ** (e_to - e_from)
                d = Decimal(amount) * Decimal(rate_s) if direction == "multiply" else Decimal(amount) / Decimal(rate_s)
                d = d.scaleb(e_to - e_from)
                if half_even(x) != dec_half_even(d):
                    fails.append(("convert", amount, rate_s, direction, e_from, e_to))
            # 2. relief: Fraction vs integer-only divmod rounding (the Kotlin algorithm)
            Q = rnd.randrange(1, 10 ** rnd.randint(1, 12))
            q = rnd.randrange(1, Q + 1)
            B = rnd.randrange(0, 10 ** rnd.randint(1, 15))
            n_, d_ = B * q, Q
            quo, rem = divmod(n_, d_)
            if 2 * rem > d_ or (2 * rem == d_ and quo % 2):
                quo += 1
            expect_relief = B if q == Q else quo
            if relieve(B, q, Q) != expect_relief or not 0 <= expect_relief <= B:
                fails.append(("relieve", B, q, Q))
            # 3. allocation invariants
            k = rnd.randint(1, 8)
            weights = [rnd.randrange(0, 10 ** rnd.randint(1, 9)) for _ in range(k)]
            if sum(weights) == 0:
                weights[0] = 1
            total = rnd.randrange(0, 10 ** rnd.randint(1, 12))
            parts = allocate(total, weights)
            shares = [F(total * w, sum(weights)) for w in weights]
            if sum(parts) != total or any(abs(p - s) >= 1 for p, s in zip(parts, shares)) or allocate(total, weights) != parts:
                fails.append(("allocate", total, weights))
            # 4. single-currency foreign entry: debit side and credit side books always equal
            if i % 10 == 0:
                debits = [rnd.randrange(1, 10 ** 7) for _ in range(rnd.randint(1, 5))]
                credits = allocate(sum(debits), [rnd.randrange(1, 100) for _ in range(rnd.randint(1, 5))])
                credits = [c for c in credits if c > 0] or [sum(debits)]
                total_book = half_even(F(sum(debits)) * F(rate_s) / 100)
                if sum(allocate(total_book, debits)) != sum(allocate(total_book, credits)):
                    fails.append(("entry_balance", debits, credits, rate_s))
        # 5. pool sequences with zero crossings: conservation and sign invariants
        for _ in range(max(1, n // 20)):
            pool, total_in, total_out, total_fx = (0, 0), 0, 0, 0
            for _ in range(rnd.randint(1, 40)):
                q = rnd.randrange(1, 10 ** rnd.randint(1, 7))
                value = half_even(F(q) * F(rnd.randrange(1_200_000, 1_500_000), 1000) / 100)
                if rnd.random() < 0.5:
                    pool, _, fx = Model.pool_out(pool, q, value)
                    total_out += value
                else:
                    pool, _, fx = Model.pool_in(pool, q, value)
                    total_in += value
                total_fx += fx
                Q, B = pool
                if (Q == 0 and B != 0) or (Q > 0 and B < 0) or (Q < 0 and B > 0):
                    fails.append(("pool_sign", pool))
                    break
            if pool[1] != total_in - total_out + total_fx:
                fails.append(("pool_conservation", pool, total_in, total_out, total_fx))
    return fails


def main(argv):
    path = argv[1]
    n = int(argv[argv.index("--random") + 1]) if "--random" in argv else 20000
    seed = int(argv[argv.index("--seed") + 1]) if "--seed" in argv else 20261214
    doc = json.load(open(path, encoding="utf-8"))
    count, fails = check_vectors(doc)
    for f in fails:
        print("VECTOR FAIL", f)
    rfails = random_checks(n, seed)
    for f in rfails[:20]:
        print("RANDOM FAIL", f)
    print(f"vectors: {count - len(fails)}/{count} pass; random cases: {n} (seed {seed}), failures: {len(rfails)}")
    return 0 if not fails and not rfails else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
