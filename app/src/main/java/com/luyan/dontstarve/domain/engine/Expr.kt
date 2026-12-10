package com.luyan.dontstarve.domain.engine

/**
 * Lua 判定式子集的 AST。
 * 只覆盖 cooking 判定式里实际出现的语法：and / or / not / 比较 / + / 括号 / 数字 / true / names.x / tags.x。
 */

sealed interface Expr {

    /** names.x（食材计数）或 tags.x（标签累加值） */
    data class Ref(val kind: RefKind, val key: String) : Expr

    data class Num(val v: Double) : Expr

    data class BoolLit(val v: Boolean) : Expr

    data class Not(val x: Expr) : Expr

    data class Cmp(val op: CmpOp, val l: Expr, val r: Expr) : Expr

    data class Sum(val items: List<Expr>) : Expr

    data class And(val items: List<Expr>) : Expr

    data class Or(val items: List<Expr>) : Expr
}

enum class RefKind { NAMES, TAGS }

enum class CmpOp { GE, LE, EQ, NE, LT, GT }

/** 判定式语法错误，带位置信息 */
class ExprParseException(message: String) : IllegalArgumentException(message)
