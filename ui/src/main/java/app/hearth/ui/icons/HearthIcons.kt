package app.hearth.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object HearthIcons {
    val Home: ImageVector
        get() = ImageVector.Builder(
            name = "Home",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.NonZero
        ) {
            moveTo(12f, 3f)
            lineTo(4f, 9f)
            lineTo(4f, 21f)
            lineTo(9f, 21f)
            lineTo(9f, 14f)
            lineTo(15f, 14f)
            lineTo(15f, 21f)
            lineTo(20f, 21f)
            lineTo(20f, 9f)
            lineTo(12f, 3f)
            close()
        }.build()

    val Server: ImageVector
        get() = ImageVector.Builder(
            name = "Server",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.NonZero
        ) {
            // Top rect
            moveTo(5f, 4f)
            lineTo(19f, 4f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, 2f)
            lineTo(21f, 8f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, 2f)
            lineTo(5f, 10f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, -2f)
            lineTo(3f, 6f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, -2f)
            close()
            // Bottom rect
            moveTo(5f, 14f)
            lineTo(19f, 14f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, 2f)
            lineTo(21f, 18f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, 2f)
            lineTo(5f, 20f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, -2f)
            lineTo(3f, 16f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, -2f)
            close()
        }.path(
            fill = SolidColor(Color.White),
            pathFillType = PathFillType.NonZero
        ) {
            // Top circle
            moveTo(8f, 7f)
            arcToRelative(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = true, -2f, 0f)
            arcToRelative(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 2f, 0f)
            close()
            // Bottom circle
            moveTo(8f, 17f)
            arcToRelative(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = true, -2f, 0f)
            arcToRelative(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 2f, 0f)
            close()
        }.build()

    val Settings: ImageVector
        get() = ImageVector.Builder(
            name = "Settings",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.NonZero
        ) {
            moveTo(19.14f, 12.94f)
            arcToRelative(7.14f, 7.14f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0f, -1.88f)
            lineToRelative(2.02f, -1.58f)
            arcToRelative(0.42f, 0.42f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.12f, -0.59f)
            lineToRelative(-1.92f, -3.33f)
            arcToRelative(0.43f, 0.43f, 0f, isMoreThanHalf = false, isPositiveArc = false, -0.56f, -0.19f)
            lineToRelative(-2.38f, 0.95f)
            arcToRelative(7.1f, 7.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, -1.61f, -0.93f)
            lineToRelative(-0.36f, -2.53f)
            arcToRelative(0.43f, 0.43f, 0f, isMoreThanHalf = false, isPositiveArc = false, -0.45f, -0.37f)
            lineTo(10.15f, 2.5f)
            arcToRelative(0.43f, 0.43f, 0f, isMoreThanHalf = false, isPositiveArc = false, -0.44f, 0.37f)
            lineToRelative(-0.36f, 2.53f)
            arcToRelative(7.1f, 7.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, -1.61f, 0.93f)
            lineToRelative(-2.38f, -0.95f)
            arcToRelative(0.43f, 0.43f, 0f, isMoreThanHalf = false, isPositiveArc = false, -0.57f, 0.19f)
            lineToRelative(-1.92f, 3.33f)
            arcToRelative(0.42f, 0.42f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.12f, 0.59f)
            lineToRelative(2.02f, 1.58f)
            arcToRelative(7.14f, 7.14f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0f, 1.88f)
            lineToRelative(-2.02f, 1.58f)
            arcToRelative(0.42f, 0.42f, 0f, isMoreThanHalf = false, isPositiveArc = false, -0.12f, 0.59f)
            lineToRelative(1.92f, 3.33f)
            arcToRelative(0.43f, 0.43f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.56f, 0.19f)
            lineToRelative(2.38f, -0.95f)
            arcToRelative(7.1f, 7.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, 1.61f, 0.93f)
            lineToRelative(0.36f, 2.53f)
            arcToRelative(0.43f, 0.43f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.45f, 0.37f)
            lineTo(14f, 21.51f)
            arcToRelative(0.43f, 0.43f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.44f, -0.37f)
            lineToRelative(0.36f, -2.53f)
            arcToRelative(7.1f, 7.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, 1.61f, -0.93f)
            lineToRelative(2.38f, 0.95f)
            arcToRelative(0.43f, 0.43f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.57f, -0.19f)
            lineToRelative(1.92f, -3.33f)
            arcToRelative(0.42f, 0.42f, 0f, isMoreThanHalf = false, isPositiveArc = false, -0.12f, -0.59f)
            lineToRelative(-2.02f, -1.58f)
            close()
            moveTo(12f, 15.5f)
            arcToRelative(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 0f, -7f)
            arcToRelative(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 0f, 7f)
            close()
        }.build()
}
