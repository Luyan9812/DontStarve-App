package com.luyan.dontstarve.domain.engine

import com.luyan.dontstarve.domain.format.Formats

/** 判定条件清单条目：need = ✓ 需要，avoid = ✕ 会导致失败 */
data class Condition(val kind: Kind, val text: String) {
    enum class Kind { NEED, AVOID }
}

/**
 * 把 Lua 判定式翻译成中文条件清单（移植自 web 版 logic.js 的 makeDescriber）。
 * 先 simplify 去掉 nil 守卫，再按 and 拆成子句逐条翻译。
 */
class ConditionDescriber(
    private val ingName: (String) -> String,
    private val tagName: (String) -> String,
) {

    private fun refName(r: Expr.Ref): String =
        if (r.kind == RefKind.NAMES) ingName(r.key) else tagName(r.key) + "值"

    private fun countText(op: CmpOp, v: Double): String = when (op) {
        CmpOp.EQ -> "恰好 ${Formats.fmtNum(v)} 个"
        CmpOp.GE -> "至少 ${Formats.fmtNum(v)} 个"
        CmpOp.GT -> "至少 ${Formats.fmtNum(Math.floor(v) + 1)} 个"
        CmpOp.LE -> "不超过 ${Formats.fmtNum(v)} 个"
        CmpOp.LT -> "少于 ${Formats.fmtNum(v)} 个"
        else -> "${op.name} ${Formats.fmtNum(v)}"
    }

    private fun sym(op: CmpOp): String = when (op) {
        CmpOp.GE -> "≥"
        CmpOp.LE -> "≤"
        CmpOp.EQ -> "="
        CmpOp.NE -> "≠"
        CmpOp.GT -> ">"
        CmpOp.LT -> "<"
    }

    /** 兜底：识别不了的子句按符号式输出 */
    private fun generic(n: Expr): String = when (n) {
        is Expr.Ref -> refName(n)
        is Expr.Num -> Formats.fmtNum(n.v)
        is Expr.BoolLit -> if (n.v) "任意" else "不可能"
        is Expr.Not -> "没有" + generic(n.x)
        is Expr.Sum -> n.items.joinToString(" + ") { generic(it) }
        is Expr.Cmp -> {
            val l = n.l
            if (l is Expr.Ref && l.kind == RefKind.NAMES && n.r is Expr.Num) {
                ingName(l.key) + countText(n.op, n.r.v)
            } else {
                generic(n.l) + " " + sym(n.op) + " " + generic(n.r)
            }
        }
        is Expr.And -> n.items.joinToString(" 且 ") { generic(it) }
        is Expr.Or -> n.items.joinToString(" 或 ") { x ->
            if (x is Expr.And) "（${generic(x)}）" else generic(x)
        }
    }

    private fun need(text: String) = Condition(Condition.Kind.NEED, text)
    private fun avoid(text: String) = Condition(Condition.Kind.AVOID, text)

    private fun isUpper(op: CmpOp): Boolean = op == CmpOp.LT || op == CmpOp.LE

    /** 「两种原料合计 ≥2」在 Lua 里写成三段 or：a≥2 / b≥2 / (a 且 b) */
    private fun pairAtLeastTwo(n: Expr.Or): Condition? {
        if (n.items.size != 3) return null
        val (x, y, z) = n.items
        fun two(c: Expr): Boolean {
            if (c !is Expr.Cmp || c.l !is Expr.Ref || c.l.kind != RefKind.NAMES || c.r !is Expr.Num) return false
            return (c.op == CmpOp.GE && c.r.v == 2.0) || (c.op == CmpOp.GT && c.r.v == 1.0)
        }
        if (!two(x) || !two(y)) return null
        if (z !is Expr.And || z.items.size != 2) return null
        if (!z.items.all { it is Expr.Ref && it.kind == RefKind.NAMES }) return null
        val keys = z.items.map { (it as Expr.Ref).key }.toSet()
        val xKey = (x as Expr.Cmp).l.let { (it as Expr.Ref).key }
        val yKey = (y as Expr.Cmp).l.let { (it as Expr.Ref).key }
        if (xKey !in keys || yKey !in keys) return null
        return need(ingName(xKey) + " / " + ingName(yKey) + " 合计至少 2 个")
    }

    private fun clause(n: Expr): Condition {
        if (n is Expr.BoolLit) {
            return need(if (n.v) "放什么都行（兜底：其他菜都不成立时出锅）" else "永远不成立")
        }
        if (n is Expr.Ref) {
            return need(if (n.kind == RefKind.NAMES) "放入" + ingName(n.key) else "含有" + tagName(n.key))
        }
        if (n is Expr.Not && n.x is Expr.Ref) {
            val r = n.x
            return avoid(if (r.kind == RefKind.NAMES) "不能放" + ingName(r.key) else "不能有" + tagName(r.key))
        }
        if (n is Expr.Cmp && n.r is Expr.Num) {
            val v = n.r.v
            val l = n.l
            if (l is Expr.Ref && l.kind == RefKind.NAMES) {
                val text = ingName(l.key) + " " + countText(n.op, v)
                return if (isUpper(n.op)) avoid(text) else need(text)
            }
            if (l is Expr.Ref && l.kind == RefKind.TAGS) {
                val t = tagName(l.key) + "值"
                return when (n.op) {
                    CmpOp.LE -> avoid(t + "不超过 " + Formats.fmtNum(v))
                    CmpOp.LT -> avoid(t + "低于 " + Formats.fmtNum(v))
                    else -> need("$t ${sym(n.op)} ${Formats.fmtNum(v)}")
                }
            }
            if (l is Expr.Sum && l.items.all { it is Expr.Ref && it.kind == RefKind.NAMES }) {
                val names = l.items.joinToString(" + ") { ingName((it as Expr.Ref).key) }
                return need(names + " 合计" + countText(n.op, v))
            }
        }
        if (n is Expr.Or) {
            if (n.items.all { it is Expr.Ref && it.kind == RefKind.NAMES }) {
                val opts = n.items.map { ingName((it as Expr.Ref).key) }
                return need(opts.joinToString(" / ") + if (opts.size > 1) "（任选其一）" else "")
            }
            // (not tags.x or tags.x <= n)：没有也行，有的话不能超过 n
            if (n.items.size == 2) {
                val a = n.items[0]
                val b = n.items[1]
                if (a is Expr.Not && a.x is Expr.Ref && b is Expr.Cmp &&
                    isUpper(b.op) && b.r is Expr.Num && sameRef(a.x, b.l)
                ) {
                    val opText = if (b.op == CmpOp.LE) "不超过 " else "低于 "
                    return avoid(refName(b.l as Expr.Ref) + opText + Formats.fmtNum(b.r.v))
                }
            }
            pairAtLeastTwo(n)?.let { return it }
        }
        return need(generic(n))
    }

    private fun sameRef(a: Expr, b: Expr): Boolean =
        a is Expr.Ref && b is Expr.Ref && a.kind == b.kind && a.key == b.key

    fun describe(lua: String): List<Condition> {
        val ast = ExprSimplifier.simplify(LuaExprParser.parse(lua))
        val items = if (ast is Expr.And) ast.items else listOf(ast)
        return items.map { clause(it) }
    }
}
