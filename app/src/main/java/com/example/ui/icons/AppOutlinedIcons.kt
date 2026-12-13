package com.example.ui.icons.outlined

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private inline fun outlinedIcon24(
    name: String,
    crossinline block: PathBuilder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(Color.Black),
        fillAlpha = 1f,
        stroke = null,
        strokeAlpha = 1f,
        strokeLineWidth = 1f,
        strokeLineCap = StrokeCap.Butt,
        strokeLineJoin = StrokeJoin.Bevel,
        strokeLineMiter = 1f,
        pathFillType = PathFillType.NonZero
    ) {
        block()
    }
}.build()

private var _fitnessCenter: ImageVector? = null
val Icons.Outlined.FitnessCenter: ImageVector
    get() = _fitnessCenter ?: outlinedIcon24("OutlinedFitnessCenter") {
        moveTo(20.57f, 14.86f)
        lineTo(22f, 13.43f)
        lineTo(20.57f, 12f)
        lineTo(17f, 15.57f)
        lineTo(8.43f, 7f)
        lineTo(12f, 3.43f)
        lineTo(10.57f, 2f)
        lineTo(9.14f, 3.43f)
        lineTo(7.71f, 2f)
        lineTo(5.57f, 4.14f)
        lineTo(4.14f, 2.71f)
        lineTo(2.71f, 4.14f)
        lineTo(4.14f, 5.57f)
        lineTo(2f, 7.71f)
        lineTo(3.43f, 9.14f)
        lineTo(2f, 10.57f)
        lineTo(3.43f, 12f)
        lineTo(7f, 8.43f)
        lineTo(15.57f, 17f)
        lineTo(12f, 20.57f)
        lineTo(13.43f, 22f)
        lineTo(14.86f, 20.57f)
        lineTo(16.29f, 22f)
        lineTo(18.43f, 19.86f)
        lineTo(19.86f, 21.29f)
        lineTo(21.29f, 19.86f)
        lineTo(19.86f, 18.43f)
        lineTo(22f, 16.29f)
        close()
    }.also { _fitnessCenter = it }

private var _motionPhotosOff: ImageVector? = null
val Icons.Outlined.MotionPhotosOff: ImageVector
    get() = _motionPhotosOff ?: outlinedIcon24("OutlinedMotionPhotosOff") {
        moveTo(2.81f, 2.81f)
        lineTo(1.39f, 4.22f)
        lineTo(4.66f, 7.49f)
        curveTo(3.61f, 8.85f, 3f, 10.56f, 3f, 12.42f)
        curveTo(3f, 17.39f, 7.03f, 21.42f, 12f, 21.42f)
        curveTo(13.86f, 21.42f, 15.57f, 20.81f, 16.93f, 19.76f)
        lineTo(19.78f, 22.61f)
        lineTo(21.19f, 21.19f)
        lineTo(2.81f, 2.81f)
        close()
        moveTo(12f, 19.42f)
        curveTo(8.13f, 19.42f, 5f, 16.29f, 5f, 12.42f)
        curveTo(5f, 11.12f, 5.36f, 9.91f, 5.98f, 8.87f)
        lineTo(15.55f, 18.44f)
        curveTo(14.51f, 19.06f, 13.3f, 19.42f, 12f, 19.42f)
        close()
        moveTo(12f, 5.42f)
        curveTo(15.87f, 5.42f, 19f, 8.55f, 19f, 12.42f)
        curveTo(19f, 13.72f, 18.64f, 14.93f, 18.02f, 15.97f)
        lineTo(19.49f, 17.44f)
        curveTo(20.44f, 16.02f, 21f, 14.29f, 21f, 12.42f)
        curveTo(21f, 7.45f, 16.97f, 3.42f, 12f, 3.42f)
        curveTo(10.13f, 3.42f, 8.4f, 3.98f, 6.98f, 4.93f)
        lineTo(8.45f, 6.4f)
        curveTo(9.49f, 5.78f, 10.7f, 5.42f, 12f, 5.42f)
        close()
    }.also { _motionPhotosOff = it }

private var _qrCodeScanner: ImageVector? = null
val Icons.Outlined.QrCodeScanner: ImageVector
    get() = _qrCodeScanner ?: outlinedIcon24("OutlinedQrCodeScanner") {
        moveTo(9.5f, 6.5f)
        verticalLineTo(9.5f)
        horizontalLineTo(6.5f)
        verticalLineTo(6.5f)
        horizontalLineTo(9.5f)
        moveTo(11f, 5f)
        horizontalLineTo(5f)
        verticalLineTo(11f)
        horizontalLineTo(11f)
        verticalLineTo(5f)
        close()
        moveTo(9.5f, 14.5f)
        verticalLineTo(17.5f)
        horizontalLineTo(6.5f)
        verticalLineTo(14.5f)
        horizontalLineTo(9.5f)
        moveTo(11f, 13f)
        horizontalLineTo(5f)
        verticalLineTo(19f)
        horizontalLineTo(11f)
        verticalLineTo(13f)
        close()
        moveTo(17.5f, 6.5f)
        verticalLineTo(9.5f)
        horizontalLineTo(14.5f)
        verticalLineTo(6.5f)
        horizontalLineTo(17.5f)
        moveTo(19f, 5f)
        horizontalLineTo(13f)
        verticalLineTo(11f)
        horizontalLineTo(19f)
        verticalLineTo(5f)
        close()
        moveTo(13f, 13f)
        horizontalLineTo(15f)
        verticalLineTo(15f)
        horizontalLineTo(13f)
        close()
        moveTo(15f, 15f)
        horizontalLineTo(17f)
        verticalLineTo(17f)
        horizontalLineTo(15f)
        close()
        moveTo(17f, 17f)
        horizontalLineTo(19f)
        verticalLineTo(19f)
        horizontalLineTo(17f)
        close()
        moveTo(17f, 13f)
        horizontalLineTo(19f)
        verticalLineTo(15f)
        horizontalLineTo(17f)
        close()
        moveTo(13f, 17f)
        horizontalLineTo(15f)
        verticalLineTo(19f)
        horizontalLineTo(13f)
        close()
        moveTo(2f, 2f)
        horizontalLineTo(6f)
        verticalLineTo(4f)
        horizontalLineTo(4f)
        verticalLineTo(6f)
        horizontalLineTo(2f)
        close()
        moveTo(22f, 2f)
        verticalLineTo(6f)
        horizontalLineTo(20f)
        verticalLineTo(4f)
        horizontalLineTo(18f)
        verticalLineTo(2f)
        close()
        moveTo(2f, 22f)
        verticalLineTo(18f)
        horizontalLineTo(4f)
        verticalLineTo(20f)
        horizontalLineTo(6f)
        verticalLineTo(22f)
        close()
        moveTo(22f, 22f)
        horizontalLineTo(18f)
        verticalLineTo(20f)
        horizontalLineTo(20f)
        verticalLineTo(18f)
        horizontalLineTo(22f)
        close()
    }.also { _qrCodeScanner = it }

private var _restaurant: ImageVector? = null
val Icons.Outlined.Restaurant: ImageVector
    get() = _restaurant ?: outlinedIcon24("OutlinedRestaurant") {
        moveTo(16f, 6f)
        verticalLineTo(14f)
        horizontalLineTo(19f)
        verticalLineTo(22f)
        horizontalLineTo(21f)
        verticalLineTo(2f)
        curveTo(18.24f, 2f, 16f, 4.24f, 16f, 6f)
        close()
        moveTo(11f, 9f)
        horizontalLineTo(9f)
        verticalLineTo(2f)
        horizontalLineTo(7f)
        verticalLineTo(9f)
        horizontalLineTo(5f)
        verticalLineTo(2f)
        horizontalLineTo(3f)
        verticalLineTo(9f)
        curveTo(3f, 11.21f, 4.79f, 13f, 7f, 13f)
        verticalLineTo(22f)
        horizontalLineTo(9f)
        verticalLineTo(13f)
        curveTo(11.21f, 13f, 13f, 11.21f, 13f, 9f)
        verticalLineTo(2f)
        horizontalLineTo(11f)
        verticalLineTo(9f)
        close()
    }.also { _restaurant = it }

private var _spa: ImageVector? = null
val Icons.Outlined.Spa: ImageVector
    get() = _spa ?: outlinedIcon24("OutlinedSpa") {
        moveTo(15.49f, 9.63f)
        curveTo(15.31f, 6.86f, 14.05f, 4.21f, 12f, 2.34f)
        curveTo(9.95f, 4.21f, 8.69f, 6.86f, 8.51f, 9.63f)
        curveTo(9.81f, 10.37f, 10.98f, 11.32f, 12f, 12.44f)
        curveTo(13.02f, 11.32f, 14.19f, 10.37f, 15.49f, 9.63f)
        close()
        moveTo(12f, 15.45f)
        curveTo(9.85f, 12.17f, 6.18f, 10f, 2f, 10f)
        curveTo(2f, 15.32f, 5.47f, 19.82f, 10.27f, 21.37f)
        curveTo(10.83f, 21.55f, 11.41f, 21.66f, 12f, 21.66f)
        curveTo(12.59f, 21.66f, 13.17f, 21.55f, 13.73f, 21.37f)
        curveTo(18.53f, 19.82f, 22f, 15.32f, 22f, 10f)
        curveTo(17.82f, 10f, 14.15f, 12.17f, 12f, 15.45f)
        close()
    }.also { _spa = it }

private var _notificationsNone: ImageVector? = null
val Icons.Outlined.NotificationsNone: ImageVector
    get() = _notificationsNone ?: outlinedIcon24("OutlinedNotificationsNone") {
        moveTo(12f, 22f)
        curveTo(13.1f, 22f, 14f, 21.1f, 14f, 20f)
        horizontalLineTo(10f)
        curveTo(10f, 21.1f, 10.9f, 22f, 12f, 22f)
        close()
        moveTo(18f, 16f)
        verticalLineTo(11f)
        curveTo(18f, 7.93f, 16.37f, 5.36f, 13.5f, 4.68f)
        verticalLineTo(4f)
        curveTo(13.5f, 3.17f, 12.83f, 2.5f, 12f, 2.5f)
        reflectiveCurveTo(10.5f, 3.17f, 10.5f, 4f)
        verticalLineTo(4.68f)
        curveTo(7.64f, 5.36f, 6f, 7.92f, 6f, 11f)
        verticalLineTo(16f)
        lineTo(4f, 18f)
        verticalLineTo(19f)
        horizontalLineTo(20f)
        verticalLineTo(18f)
        lineTo(18f, 16f)
        close()
        moveTo(16f, 17f)
        horizontalLineTo(8f)
        verticalLineTo(11f)
        curveTo(8f, 8.52f, 9.51f, 6.5f, 12f, 6.5f)
        reflectiveCurveTo(16f, 8.52f, 16f, 11f)
        verticalLineTo(17f)
        close()
    }.also { _notificationsNone = it }
