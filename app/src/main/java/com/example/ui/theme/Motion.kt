package com.example.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

object CadenceMotion {
    const val DAMPING_RATIO = 0.8f
    const val STIFFNESS = 380f

    val SizeSpring: SpringSpec<IntSize> = spring(
        dampingRatio = DAMPING_RATIO,
        stiffness = STIFFNESS,
    )

    val FloatSpring: SpringSpec<Float> = spring(
        dampingRatio = DAMPING_RATIO,
        stiffness = STIFFNESS,
    )

    val DpSpring: SpringSpec<Dp> = spring(
        dampingRatio = DAMPING_RATIO,
        stiffness = STIFFNESS,
    )
}
