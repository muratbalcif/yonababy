package com.yonababy.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

internal val BookIcon: ImageVector = ImageVector.Builder(
    name = "Book",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    addPath(
        pathData = PathParser().parsePathString(
            "M21,5c-1.11,-0.35 -2.33,-0.5 -3.5,-0.5 -1.95,0 -4.05,0.4 -5.5,1.5 -1.45,-1.1 -3.55,-1.5 -5.5,-1.5S2.45,4.9 1,6v14.65c0,0.25 0.25,0.5 0.5,0.5 0.1,0 0.15,-0.05 0.25,-0.05C3.1,20.45 5.05,20 6.5,20c1.95,0 4.05,0.4 5.5,1.5 1.35,-0.85 3.8,-1.5 5.5,-1.5 1.65,0 3.35,0.3 4.75,1.05 0.1,0.05 0.15,0.05 0.25,0.05 0.25,0 0.5,-0.25 0.5,-0.5V6c-0.6,-0.45 -1.25,-0.75 -2,-1z",
        ).toNodes(),
        fill = SolidColor(Color.Black),
    )
}.build()

internal val CommunityIcon: ImageVector = ImageVector.Builder(
    name = "Community",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    addPath(
        pathData = PathParser().parsePathString(
            "M12,12.75c1.63,0 3.07,0.39 4.24,0.9 1.08,0.48 1.76,1.56 1.76,2.73V18H6v-1.61c0,-1.18 0.68,-2.26 1.76,-2.73 1.17,-0.52 2.61,-0.91 4.24,-0.91z" +
                "M4,13c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2 -2,0.9 -2,2 0.9,2 2,2z" +
                "M5.13,14.1C4.76,14.04 4.39,14 4,14c-1.73,0 -3.27,0.48 -4.24,0.9C-1.21,15.32 -2,16.46 -2,17.63V18h5.02C3.01,17.83 3,17.67 3,17.5c0,-1.2 0.46,-2.29 1.13,-3.4z" +
                "M20,13c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2 -2,0.9 -2,2 0.9,2 2,2z" +
                "M24.24,14.9c-0.97,-0.42 -2.51,-0.9 -4.24,-0.9 -0.39,0 -0.76,0.04 -1.13,0.1 0.67,1.11 1.13,2.2 1.13,3.4 0,0.17 -0.01,0.33 -0.02,0.5H24v-1.62c0,-1.17 -0.79,-2.31 -1.76,-2.73z" +
                "M12,6c1.66,0 3,1.34 3,3s-1.34,3 -3,3 -3,-1.34 -3,-3 1.34,-3 3,-3z",
        ).toNodes(),
        fill = SolidColor(Color.Black),
    )
}.build()
