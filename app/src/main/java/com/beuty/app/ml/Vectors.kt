package com.beuty.app.ml

import kotlin.math.sqrt

fun dot(a: FloatArray, b: FloatArray): Float {
    var sum = 0f
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}

fun FloatArray.normalized(): FloatArray {
    val norm = sqrt(dot(this, this))
    return if (norm == 0f) this else FloatArray(size) { this[it] / norm }
}

fun pearson(x: FloatArray, y: FloatArray): Float {
    val n = x.size
    if (n < 2) return 0f
    val mx = x.average()
    val my = y.average()
    var sxy = 0.0
    var sxx = 0.0
    var syy = 0.0
    for (i in 0 until n) {
        val dx = x[i] - mx
        val dy = y[i] - my
        sxy += dx * dy
        sxx += dx * dx
        syy += dy * dy
    }
    val denom = sqrt(sxx * syy)
    return if (denom == 0.0) 0f else (sxy / denom).toFloat()
}
