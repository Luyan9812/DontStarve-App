package com.luyan.dontstarve.domain.engine

/**
 * 按 Lua 语义求值判定式 AST。
 *
 * 真值语义（Lua）：nil 与 false 为假，其余（含数字 0）为真。
 * 当前数据里 names 只在计数 ≥1 时存在、tags 恒为正小数，
 * 因此「键存在 ⟺ 值 > 0 ⟺ 真」，与 web 版 eval JS 判定式逐例一致。
 *
 * and / 返回操作数值（支撑 `(names.a or 0)` 参与运算）；not 返回 Bool。
 * 序比较遇非数字（含 nil）返回 false —— 真 Lua 会报错，web 的 JS 得 false，
 * 这里选「可测的假」而不是崩溃（81 条判定式均有守卫，属防御性分支）。
 * Sum 的 nil 操作数按 0 处理 —— 数据里所有加法都写成 `(x or 0)`，属防御性分支。
 */
class ExprEvaluator {

    private sealed interface Value {
        data object Nil : Value
        data class Num(val v: Double) : Value
        data class Bool(val v: Boolean) : Value
    }

    fun matches(expr: Expr, names: Map<String, Double>, tags: Map<String, Double>): Boolean =
        truthy(eval(expr, names, tags))

    private fun truthy(v: Value): Boolean = when (v) {
        is Value.Nil -> false
        is Value.Bool -> v.v
        is Value.Num -> true // Lua：0 也是真
    }

    private fun eval(expr: Expr, names: Map<String, Double>, tags: Map<String, Double>): Value = when (expr) {
        is Expr.Ref -> {
            val m = if (expr.kind == RefKind.NAMES) names else tags
            m[expr.key]?.let { Value.Num(it) } ?: Value.Nil
        }
        is Expr.Num -> Value.Num(expr.v)
        is Expr.BoolLit -> Value.Bool(expr.v)
        is Expr.Not -> Value.Bool(!truthy(eval(expr.x, names, tags)))
        is Expr.Cmp -> Value.Bool(compare(expr, names, tags))
        is Expr.Sum -> Value.Num(expr.items.sumOf { (eval(it, names, tags) as? Value.Num)?.v ?: 0.0 })
        // and / or 返回操作数值（Lua 语义），短路求值
        is Expr.And -> andOr(expr.items, names, tags, shortCircuitOn = false, initial = Value.Bool(true))
        is Expr.Or -> andOr(expr.items, names, tags, shortCircuitOn = true, initial = Value.Bool(false))
    }

    private fun andOr(
        items: List<Expr>,
        names: Map<String, Double>,
        tags: Map<String, Double>,
        shortCircuitOn: Boolean,
        initial: Value,
    ): Value {
        var last = initial
        for (item in items) {
            last = eval(item, names, tags)
            if (truthy(last) == shortCircuitOn) return last
        }
        return last
    }

    private fun compare(cmp: Expr.Cmp, names: Map<String, Double>, tags: Map<String, Double>): Boolean {
        val l = eval(cmp.l, names, tags)
        val r = eval(cmp.r, names, tags)
        return when (cmp.op) {
            CmpOp.EQ -> equals(l, r)
            CmpOp.NE -> !equals(l, r)
            else -> {
                // 序比较只对数字有定义；nil 等按 false 处理（web JS 的 NaN 比较同为 false）
                val ln = (l as? Value.Num)?.v ?: return false
                val rn = (r as? Value.Num)?.v ?: return false
                when (cmp.op) {
                    CmpOp.GE -> ln >= rn
                    CmpOp.LE -> ln <= rn
                    CmpOp.LT -> ln < rn
                    CmpOp.GT -> ln > rn
                    else -> false
                }
            }
        }
    }

    private fun equals(l: Value, r: Value): Boolean = when {
        l is Value.Nil && r is Value.Nil -> true
        l is Value.Num && r is Value.Num -> l.v == r.v
        l is Value.Bool && r is Value.Bool -> l.v == r.v
        else -> false
    }
}
