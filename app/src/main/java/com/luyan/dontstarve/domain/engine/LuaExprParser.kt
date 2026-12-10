package com.luyan.dontstarve.domain.engine

/**
 * Lua 判定式子集解析器（移植自 web 版 logic.js 的 tokenize/parse）。
 * 文法：or → and → cmp(>= <= == ~= < >) → sum(+) → unary(not) → atom。
 * 非法输入抛 [ExprParseException]，绝不静默放行。
 */
object LuaExprParser {

    private val TOKEN = Regex("""\s*(\d+(?:\.\d+)?|[A-Za-z_][\w.]*|>=|<=|==|~=|[<>()+])""")
    private val REF = Regex("""(names|tags)\.(\w+)""")
    private val CMP_OPS = mapOf(
        ">=" to CmpOp.GE, "<=" to CmpOp.LE, "==" to CmpOp.EQ,
        "~=" to CmpOp.NE, "<" to CmpOp.LT, ">" to CmpOp.GT,
    )

    fun parse(src: String): Expr = Parser(src).parse()

    private fun tokenize(src: String): List<String> {
        val out = mutableListOf<String>()
        var pos = 0
        while (pos < src.length) {
            if (src.substring(pos).isBlank()) break
            val m = TOKEN.find(src, pos)
            if (m == null || m.range.first != pos) {
                throw ExprParseException("无法解析判定式（位置 $pos）：$src")
            }
            out += m.groupValues[1]
            pos = m.range.last + 1
        }
        return out
    }

    private class Parser(src: String) {
        private val src = src
        private val toks = tokenize(src)
        private var i = 0

        private fun peek(): String? = toks.getOrNull(i)

        private fun eat(t: String) {
            if (toks.getOrNull(i) != t) {
                throw ExprParseException("判定式期望 $t，实际 ${toks.getOrNull(i)}：$src")
            }
            i++
        }

        /** 同级左结合的序列（or / and / +）；只有一项时不包裹 */
        private fun list(next: () -> Expr, sep: String, build: (List<Expr>) -> Expr): Expr {
            val items = mutableListOf(next())
            while (peek() == sep) {
                i++
                items += next()
            }
            return if (items.size == 1) items[0] else build(items)
        }

        private fun orExpr(): Expr = list(::andExpr, "or") { Expr.Or(it) }

        private fun andExpr(): Expr = list(::cmpExpr, "and") { Expr.And(it) }

        private fun cmpExpr(): Expr {
            val l = sumExpr()
            val op = peek()
            val cmpOp = op?.let { CMP_OPS[it] }
            if (cmpOp != null) {
                i++
                return Expr.Cmp(cmpOp, l, sumExpr())
            }
            return l
        }

        private fun sumExpr(): Expr = list(::unary, "+") { Expr.Sum(it) }

        private fun unary(): Expr {
            if (peek() == "not") {
                i++
                return Expr.Not(unary())
            }
            return atom()
        }

        private fun atom(): Expr {
            val tk = toks.getOrNull(i++)
                ?: throw ExprParseException("判定式意外结束：$src")
            if (tk == "(") {
                val e = orExpr()
                eat(")")
                return e
            }
            if (tk == "true" || tk == "false") return Expr.BoolLit(tk == "true")
            if (tk[0].isDigit()) return Expr.Num(tk.toDouble())
            val ref = REF.matchEntire(tk)
            if (ref != null) {
                val kind = if (ref.groupValues[1] == "names") RefKind.NAMES else RefKind.TAGS
                return Expr.Ref(kind, ref.groupValues[2])
            }
            throw ExprParseException("判定式里出现未知记号 $tk：$src")
        }

        fun parse(): Expr {
            val ast = orExpr()
            if (i != toks.size) throw ExprParseException("判定式有多余内容：$src")
            return ast
        }
    }
}
