package com.luyan.dontstarve.domain.engine

/**
 * 去掉 Lua 的 nil 守卫写法（移植自 web 版 logic.js 的 simplify）：
 * - `(names.a or 0)` 视为 names.a
 * - `tags.x and tags.x >= 2` 只保留比较
 * - or / and 扁平化
 *
 * 简化只服务可读化翻译；在 [ExprEvaluator] 的语义下与原式等价。
 */
object ExprSimplifier {

    private val LOWER = setOf(CmpOp.GE, CmpOp.GT, CmpOp.EQ)

    private fun sameRef(a: Expr, b: Expr): Boolean =
        a is Expr.Ref && b is Expr.Ref && a.kind == b.kind && a.key == b.key

    fun simplify(n: Expr): Expr = when (n) {
        is Expr.Not -> Expr.Not(simplify(n.x))
        is Expr.Cmp -> Expr.Cmp(n.op, simplify(n.l), simplify(n.r))
        is Expr.Sum -> Expr.Sum(n.items.map { simplify(it) })
        is Expr.Or -> {
            val items = n.items.map { simplify(it) }.flatMap { if (it is Expr.Or) it.items else listOf(it) }
            // (ref or 0) → ref
            val a = items.getOrNull(0)
            val b = items.getOrNull(1)
            if (items.size == 2 && a is Expr.Ref && b is Expr.Num && b.v == 0.0) a
            else Expr.Or(items)
        }
        is Expr.And -> {
            val items = n.items.map { simplify(it) }.flatMap { if (it is Expr.And) it.items else listOf(it) }
            // `tags.x and tags.x >= 2` 里的裸 ref 是 nil 守卫，删掉只留比较
            val kept = items.filter { x ->
                x !is Expr.Ref || items.none { y ->
                    y is Expr.Cmp && y.op in LOWER && sameRef(y.l, x)
                }
            }
            if (kept.size == 1) kept[0] else Expr.And(kept)
        }
        else -> n
    }
}
