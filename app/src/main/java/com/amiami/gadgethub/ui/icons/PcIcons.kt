package com.amiami.gadgethub.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.PcSpecIconKey

/**
 * Material Symbols Rounded icons dedicated to PC specifications & categories.
 * Exposed through [AppIcons] and mapped cleanly via [forSpecKey].
 */
object PcIcons {

    fun forSpecKey(key: PcSpecIconKey): ImageVector = when (key) {
        PcSpecIconKey.LAPTOP -> Laptop
        PcSpecIconKey.COMPUTER -> Computer
        PcSpecIconKey.MEMORY -> AppIcons.Memory
        PcSpecIconKey.GPU -> DeveloperBoard
        PcSpecIconKey.SPEED -> Speed
        PcSpecIconKey.STORAGE -> Storage
        PcSpecIconKey.MONITOR -> Monitor
        PcSpecIconKey.WIFI -> AppIcons.Wifi
        PcSpecIconKey.LAN -> Lan
        PcSpecIconKey.USB -> Usb
        PcSpecIconKey.CABLE -> AppIcons.Cable
        PcSpecIconKey.BOLT -> AppIcons.Bolt
        PcSpecIconKey.BATTERY -> AppIcons.BatteryFull
        PcSpecIconKey.KEYBOARD -> Keyboard
        PcSpecIconKey.FINGERPRINT -> Fingerprint
        PcSpecIconKey.COOLING -> AcUnit
        PcSpecIconKey.SCALE -> AppIcons.Scale
        PcSpecIconKey.BUILD -> Build
        PcSpecIconKey.EVENT -> AppIcons.Today
    }

    // ===== laptop_mac / laptop (Material Symbols Rounded) =====
    val Laptop: ImageVector
        get() {
            if (_laptop != null) return _laptop!!
            _laptop = ImageVector.Builder(
                name = "pc_laptop",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    // Base deck
                    moveTo(2f, 19f)
                    quadTo(1.58f, 19f, 1.29f, 18.71f)
                    quadTo(1f, 18.42f, 1f, 18f)
                    quadTo(1f, 17.58f, 1.29f, 17.29f)
                    quadTo(1.58f, 17f, 2f, 17f)
                    horizontalLineTo(4f)
                    verticalLineTo(6f)
                    quadTo(4f, 5.18f, 4.59f, 4.59f)
                    quadTo(5.18f, 4f, 6f, 4f)
                    horizontalLineTo(18f)
                    quadTo(18.82f, 4f, 19.41f, 4.59f)
                    quadTo(20f, 5.18f, 20f, 6f)
                    verticalLineTo(17f)
                    horizontalLineTo(22f)
                    quadTo(22.42f, 17f, 22.71f, 17.29f)
                    quadTo(23f, 17.58f, 23f, 18f)
                    quadTo(23f, 18.42f, 22.71f, 18.71f)
                    quadTo(22.42f, 19f, 22f, 19f)
                    close()
                    // Inner screen cutout
                    moveTo(6f, 15.5f)
                    horizontalLineTo(18f)
                    verticalLineTo(6f)
                    horizontalLineTo(6f)
                    close()
                }
            }.build()
            return _laptop!!
        }
    private var _laptop: ImageVector? = null

    // ===== desktop_windows / computer (Material Symbols Rounded) =====
    val Computer: ImageVector
        get() {
            if (_computer != null) return _computer!!
            _computer = ImageVector.Builder(
                name = "pc_computer",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(9f, 21f)
                    quadTo(8.58f, 21f, 8.29f, 20.71f)
                    quadTo(8f, 20.42f, 8f, 20f)
                    quadTo(8f, 19.58f, 8.29f, 19.29f)
                    quadTo(8.58f, 19f, 9f, 19f)
                    horizontalLineTo(10f)
                    verticalLineTo(17f)
                    horizontalLineTo(4f)
                    quadTo(3.18f, 17f, 2.59f, 16.41f)
                    quadTo(2f, 15.82f, 2f, 15f)
                    verticalLineTo(5f)
                    quadTo(2f, 4.18f, 2.59f, 3.59f)
                    quadTo(3.18f, 3f, 4f, 3f)
                    horizontalLineTo(20f)
                    quadTo(20.82f, 3f, 21.41f, 3.59f)
                    quadTo(22f, 4.18f, 22f, 5f)
                    verticalLineTo(15f)
                    quadTo(22f, 15.82f, 21.41f, 16.41f)
                    quadTo(20.82f, 17f, 20f, 17f)
                    horizontalLineTo(14f)
                    verticalLineTo(19f)
                    horizontalLineTo(15f)
                    quadTo(15.42f, 19f, 15.71f, 19.29f)
                    quadTo(16f, 19.58f, 16f, 20f)
                    quadTo(16f, 20.42f, 15.71f, 20.71f)
                    quadTo(15.42f, 21f, 15f, 21f)
                    close()
                    moveTo(4f, 15f)
                    horizontalLineTo(20f)
                    verticalLineTo(5f)
                    horizontalLineTo(4f)
                    close()
                }
            }.build()
            return _computer!!
        }
    private var _computer: ImageVector? = null

    // ===== developer_board (GPU / Expansion board) =====
    val DeveloperBoard: ImageVector
        get() {
            if (_developerBoard != null) return _developerBoard!!
            _developerBoard = ImageVector.Builder(
                name = "pc_developer_board",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(5f, 20f)
                    quadTo(4.18f, 20f, 3.59f, 19.41f)
                    quadTo(3f, 18.82f, 3f, 18f)
                    verticalLineTo(6f)
                    quadTo(3f, 5.18f, 3.59f, 4.59f)
                    quadTo(4.18f, 4f, 5f, 4f)
                    horizontalLineTo(17f)
                    quadTo(17.82f, 4f, 18.41f, 4.59f)
                    quadTo(19f, 5.18f, 19f, 6f)
                    verticalLineTo(7f)
                    horizontalLineTo(20.5f)
                    quadTo(21.2f, 7f, 21.2f, 7.75f)
                    quadTo(21.2f, 8.5f, 20.5f, 8.5f)
                    horizontalLineTo(19f)
                    verticalLineTo(11.25f)
                    horizontalLineTo(20.5f)
                    quadTo(21.2f, 11.25f, 21.2f, 12f)
                    quadTo(21.2f, 12.75f, 20.5f, 12.75f)
                    horizontalLineTo(19f)
                    verticalLineTo(15.5f)
                    horizontalLineTo(20.5f)
                    quadTo(21.2f, 15.5f, 21.2f, 16.25f)
                    quadTo(21.2f, 17f, 20.5f, 17f)
                    horizontalLineTo(19f)
                    verticalLineTo(18f)
                    quadTo(19f, 18.82f, 18.41f, 19.41f)
                    quadTo(17.82f, 20f, 17f, 20f)
                    close()
                    moveTo(5f, 18f)
                    horizontalLineTo(17f)
                    verticalLineTo(6f)
                    horizontalLineTo(5f)
                    close()
                    // Inner GPU die & VRAM blocks
                    moveTo(7f, 12f)
                    horizontalLineTo(11.5f)
                    verticalLineTo(8f)
                    horizontalLineTo(7f)
                    close()
                    moveTo(13f, 10.5f)
                    horizontalLineTo(15.5f)
                    verticalLineTo(8f)
                    horizontalLineTo(13f)
                    close()
                    moveTo(7f, 16f)
                    horizontalLineTo(11.5f)
                    verticalLineTo(13.5f)
                    horizontalLineTo(7f)
                    close()
                    moveTo(13f, 16f)
                    horizontalLineTo(15.5f)
                    verticalLineTo(12f)
                    horizontalLineTo(13f)
                    close()
                }
            }.build()
            return _developerBoard!!
        }
    private var _developerBoard: ImageVector? = null

    // ===== speed (Clock / TDP / NPU) =====
    val Speed: ImageVector
        get() {
            if (_speed != null) return _speed!!
            _speed = ImageVector.Builder(
                name = "pc_speed",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(12f, 4f)
                    quadTo(16.15f, 4f, 19.07f, 6.92f)
                    quadTo(22f, 9.85f, 22f, 14f)
                    quadTo(22f, 16.05f, 21.15f, 17.85f)
                    quadTo(20.3f, 19.65f, 18.8f, 20.5f)
                    quadTo(18.2f, 20.85f, 17.65f, 20.4f)
                    quadTo(17.1f, 19.95f, 17.55f, 19.3f)
                    quadTo(18.75f, 18.55f, 19.37f, 17.12f)
                    quadTo(20f, 15.7f, 20f, 14f)
                    quadTo(20f, 10.68f, 17.66f, 8.34f)
                    quadTo(15.32f, 6f, 12f, 6f)
                    quadTo(8.68f, 6f, 6.34f, 8.34f)
                    quadTo(4f, 10.68f, 4f, 14f)
                    quadTo(4f, 15.7f, 4.62f, 17.12f)
                    quadTo(5.25f, 18.55f, 6.45f, 19.3f)
                    quadTo(6.9f, 19.95f, 6.35f, 20.4f)
                    quadTo(5.8f, 20.85f, 5.2f, 20.5f)
                    quadTo(3.7f, 19.65f, 2.85f, 17.85f)
                    quadTo(2f, 16.05f, 2f, 14f)
                    quadTo(2f, 9.85f, 4.92f, 6.92f)
                    quadTo(7.85f, 4f, 12f, 4f)
                    close()
                    moveTo(10.6f, 15.4f)
                    quadTo(10f, 14.8f, 10f, 14f)
                    quadTo(10f, 13.2f, 10.58f, 12.6f)
                    lineTo(15.65f, 8.95f)
                    quadTo(16.15f, 8.6f, 16.5f, 8.95f)
                    quadTo(16.85f, 9.3f, 16.5f, 9.8f)
                    lineTo(13.4f, 14.82f)
                    quadTo(12.8f, 15.9f, 11.7f, 15.9f)
                    quadTo(11.1f, 15.9f, 10.6f, 15.4f)
                    close()
                }
            }.build()
            return _speed!!
        }
    private var _speed: ImageVector? = null

    // ===== storage (SSD / NVMe) =====
    val Storage: ImageVector
        get() {
            if (_storage != null) return _storage!!
            _storage = ImageVector.Builder(
                name = "pc_storage",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    // Upper drive bay
                    moveTo(4f, 10f)
                    quadTo(3.18f, 10f, 2.59f, 9.41f)
                    quadTo(2f, 8.82f, 2f, 8f)
                    verticalLineTo(6f)
                    quadTo(2f, 5.18f, 2.59f, 4.59f)
                    quadTo(3.18f, 4f, 4f, 4f)
                    horizontalLineTo(20f)
                    quadTo(20.82f, 4f, 21.41f, 4.59f)
                    quadTo(22f, 5.18f, 22f, 6f)
                    verticalLineTo(8f)
                    quadTo(22f, 8.82f, 21.41f, 9.41f)
                    quadTo(20.82f, 10f, 20f, 10f)
                    close()
                    moveTo(6f, 8f)
                    quadTo(6.42f, 8f, 6.71f, 7.71f)
                    quadTo(7f, 7.42f, 7f, 7f)
                    quadTo(7f, 6.58f, 6.71f, 6.29f)
                    quadTo(6.42f, 6f, 6f, 6f)
                    quadTo(5.58f, 6f, 5.29f, 6.29f)
                    quadTo(5f, 6.58f, 5f, 7f)
                    quadTo(5f, 7.42f, 5.29f, 7.71f)
                    quadTo(5.58f, 8f, 6f, 8f)
                    close()
                    // Lower drive bay
                    moveTo(4f, 20f)
                    quadTo(3.18f, 20f, 2.59f, 19.41f)
                    quadTo(2f, 18.82f, 2f, 18f)
                    verticalLineTo(16f)
                    quadTo(2f, 15.18f, 2.59f, 14.59f)
                    quadTo(3.18f, 14f, 4f, 14f)
                    horizontalLineTo(20f)
                    quadTo(20.82f, 14f, 21.41f, 14.59f)
                    quadTo(22f, 15.18f, 22f, 16f)
                    verticalLineTo(18f)
                    quadTo(22f, 18.82f, 21.41f, 19.41f)
                    quadTo(20.82f, 20f, 20f, 20f)
                    close()
                    moveTo(6f, 18f)
                    quadTo(6.42f, 18f, 6.71f, 17.71f)
                    quadTo(7f, 17.42f, 7f, 17f)
                    quadTo(7f, 16.58f, 6.71f, 16.29f)
                    quadTo(6.42f, 16f, 6f, 16f)
                    quadTo(5.58f, 16f, 5.29f, 16.29f)
                    quadTo(5f, 16.58f, 5f, 17f)
                    quadTo(5f, 17.42f, 5.29f, 17.71f)
                    quadTo(5.58f, 18f, 6f, 18f)
                    close()
                }
            }.build()
            return _storage!!
        }
    private var _storage: ImageVector? = null

    // ===== monitor (Display) =====
    val Monitor: ImageVector
        get() = Computer

    // ===== lan (Wired Ethernet) =====
    val Lan: ImageVector
        get() {
            if (_lan != null) return _lan!!
            _lan = ImageVector.Builder(
                name = "pc_lan",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    // Top node
                    moveTo(9f, 3f)
                    horizontalLineTo(15f)
                    quadTo(16f, 3f, 16f, 4f)
                    verticalLineTo(8f)
                    quadTo(16f, 9f, 15f, 9f)
                    horizontalLineTo(13f)
                    verticalLineTo(11.5f)
                    horizontalLineTo(17.5f)
                    quadTo(18.5f, 11.5f, 18.5f, 12.5f)
                    verticalLineTo(15f)
                    horizontalLineTo(20f)
                    quadTo(21f, 15f, 21f, 16f)
                    verticalLineTo(20f)
                    quadTo(21f, 21f, 20f, 21f)
                    horizontalLineTo(15f)
                    quadTo(14f, 21f, 14f, 20f)
                    verticalLineTo(16f)
                    quadTo(14f, 15f, 15f, 15f)
                    horizontalLineTo(16.5f)
                    verticalLineTo(13.5f)
                    horizontalLineTo(7.5f)
                    verticalLineTo(15f)
                    horizontalLineTo(9f)
                    quadTo(10f, 15f, 10f, 16f)
                    verticalLineTo(20f)
                    quadTo(10f, 21f, 9f, 21f)
                    horizontalLineTo(4f)
                    quadTo(3f, 21f, 3f, 20f)
                    verticalLineTo(16f)
                    quadTo(3f, 15f, 4f, 15f)
                    horizontalLineTo(5.5f)
                    verticalLineTo(12.5f)
                    quadTo(5.5f, 11.5f, 6.5f, 11.5f)
                    horizontalLineTo(11f)
                    verticalLineTo(9f)
                    horizontalLineTo(9f)
                    quadTo(8f, 9f, 8f, 8f)
                    verticalLineTo(4f)
                    quadTo(8f, 3f, 9f, 3f)
                    close()
                }
            }.build()
            return _lan!!
        }
    private var _lan: ImageVector? = null

    // ===== usb (Ports / Thunderbolt / USB4) =====
    val Usb: ImageVector
        get() {
            if (_usb != null) return _usb!!
            _usb = ImageVector.Builder(
                name = "pc_usb",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(12f, 21.5f)
                    quadTo(10.85f, 21.5f, 10.05f, 20.7f)
                    quadTo(9.25f, 19.9f, 9.25f, 18.75f)
                    quadTo(9.25f, 17.85f, 9.8f, 17.15f)
                    quadTo(10.35f, 16.45f, 11.1f, 16.2f)
                    verticalLineTo(14.5f)
                    lineTo(7.4f, 12.3f)
                    quadTo(6.5f, 11.75f, 6.5f, 10.7f)
                    verticalLineTo(9.5f)
                    quadTo(5.5f, 9.15f, 5.5f, 8f)
                    quadTo(5.5f, 6.85f, 6.55f, 6.35f)
                    quadTo(7.6f, 5.85f, 8.45f, 6.55f)
                    quadTo(9.3f, 7.25f, 9.05f, 8.35f)
                    quadTo(8.8f, 9.1f, 8.2f, 9.45f)
                    verticalLineTo(10.7f)
                    lineTo(11.1f, 12.4f)
                    verticalLineTo(6.5f)
                    horizontalLineTo(9.5f)
                    lineTo(12f, 2.5f)
                    lineTo(14.5f, 6.5f)
                    horizontalLineTo(12.9f)
                    verticalLineTo(12.4f)
                    lineTo(15.8f, 10.7f)
                    verticalLineTo(9.5f)
                    horizontalLineTo(14.8f)
                    verticalLineTo(6.5f)
                    horizontalLineTo(18.5f)
                    verticalLineTo(9.5f)
                    horizontalLineTo(17.5f)
                    verticalLineTo(10.7f)
                    quadTo(17.5f, 11.75f, 16.6f, 12.3f)
                    lineTo(12.9f, 14.5f)
                    verticalLineTo(16.2f)
                    quadTo(13.65f, 16.45f, 14.2f, 17.15f)
                    quadTo(14.75f, 17.85f, 14.75f, 18.75f)
                    quadTo(14.75f, 19.9f, 13.95f, 20.7f)
                    quadTo(13.15f, 21.5f, 12f, 21.5f)
                    close()
                }
            }.build()
            return _usb!!
        }
    private var _usb: ImageVector? = null

    // ===== keyboard =====
    val Keyboard: ImageVector
        get() {
            if (_keyboard != null) return _keyboard!!
            _keyboard = ImageVector.Builder(
                name = "pc_keyboard",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(4f, 19f)
                    quadTo(3.18f, 19f, 2.59f, 18.41f)
                    quadTo(2f, 17.82f, 2f, 17f)
                    verticalLineTo(7f)
                    quadTo(2f, 6.18f, 2.59f, 5.59f)
                    quadTo(3.18f, 5f, 4f, 5f)
                    horizontalLineTo(20f)
                    quadTo(20.82f, 5f, 21.41f, 5.59f)
                    quadTo(22f, 6.18f, 22f, 7f)
                    verticalLineTo(17f)
                    quadTo(22f, 17.82f, 21.41f, 18.41f)
                    quadTo(20.82f, 19f, 20f, 19f)
                    close()
                    moveTo(4f, 17f)
                    horizontalLineTo(20f)
                    verticalLineTo(7f)
                    horizontalLineTo(4f)
                    close()
                    moveTo(8f, 15.5f)
                    horizontalLineTo(16f)
                    verticalLineTo(14f)
                    horizontalLineTo(8f)
                    close()
                    moveTo(6f, 10f)
                    horizontalLineTo(8f)
                    verticalLineTo(8.5f)
                    horizontalLineTo(6f)
                    close()
                    moveTo(9.5f, 10f)
                    horizontalLineTo(11.5f)
                    verticalLineTo(8.5f)
                    horizontalLineTo(9.5f)
                    close()
                    moveTo(13f, 10f)
                    horizontalLineTo(15f)
                    verticalLineTo(8.5f)
                    horizontalLineTo(13f)
                    close()
                    moveTo(16.5f, 10f)
                    horizontalLineTo(18.5f)
                    verticalLineTo(8.5f)
                    horizontalLineTo(16.5f)
                    close()
                    moveTo(6f, 12.75f)
                    horizontalLineTo(8f)
                    verticalLineTo(11.25f)
                    horizontalLineTo(6f)
                    close()
                    moveTo(9.5f, 12.75f)
                    horizontalLineTo(11.5f)
                    verticalLineTo(11.25f)
                    horizontalLineTo(9.5f)
                    close()
                    moveTo(13f, 12.75f)
                    horizontalLineTo(15f)
                    verticalLineTo(11.25f)
                    horizontalLineTo(13f)
                    close()
                    moveTo(16.5f, 12.75f)
                    horizontalLineTo(18.5f)
                    verticalLineTo(11.25f)
                    horizontalLineTo(16.5f)
                    close()
                }
            }.build()
            return _keyboard!!
        }
    private var _keyboard: ImageVector? = null

    // ===== fingerprint (Biometrics / Windows Hello / Touch ID) =====
    val Fingerprint: ImageVector
        get() {
            if (_fingerprint != null) return _fingerprint!!
            _fingerprint = ImageVector.Builder(
                name = "pc_fingerprint",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.9f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    // Outer arch
                    moveTo(5.5f, 12f)
                    curveTo(5.5f, 8.2f, 8.4f, 5.2f, 12f, 5.2f)
                    curveTo(15.6f, 5.2f, 18.5f, 8.2f, 18.5f, 12f)
                    verticalLineTo(15.2f)
                    // Middle arch
                    moveTo(8.3f, 12f)
                    curveTo(8.3f, 9.8f, 9.95f, 8.1f, 12f, 8.1f)
                    curveTo(14.05f, 8.1f, 15.7f, 9.8f, 15.7f, 12f)
                    verticalLineTo(16.8f)
                    // Inner stem
                    moveTo(12f, 11.2f)
                    verticalLineTo(18.8f)
                    // Lower left curve
                    moveTo(8.3f, 15f)
                    curveTo(8.3f, 17f, 7.6f, 18.4f, 6.4f, 19.4f)
                }
            }.build()
            return _fingerprint!!
        }
    private var _fingerprint: ImageVector? = null

    // ===== ac_unit (Cooling) =====
    val AcUnit: ImageVector
        get() {
            if (_acUnit != null) return _acUnit!!
            _acUnit = ImageVector.Builder(
                name = "pc_ac_unit",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2.0f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    moveTo(12f, 3f)
                    verticalLineTo(21f)
                    moveTo(3f, 12f)
                    horizontalLineTo(21f)
                    moveTo(5.6f, 5.6f)
                    lineTo(18.4f, 18.4f)
                    moveTo(18.4f, 5.6f)
                    lineTo(5.6f, 18.4f)
                    moveTo(9.5f, 4.5f)
                    lineTo(12f, 6.8f)
                    lineTo(14.5f, 4.5f)
                    moveTo(9.5f, 19.5f)
                    lineTo(12f, 17.2f)
                    lineTo(14.5f, 19.5f)
                    moveTo(4.5f, 9.5f)
                    lineTo(6.8f, 12f)
                    lineTo(4.5f, 14.5f)
                    moveTo(19.5f, 9.5f)
                    lineTo(17.2f, 12f)
                    lineTo(19.5f, 14.5f)
                }
            }.build()
            return _acUnit!!
        }
    private var _acUnit: ImageVector? = null

    // ===== build (Custom build / Motherboard / Upgrade history) =====
    val Build: ImageVector
        get() {
            if (_build != null) return _build!!
            _build = ImageVector.Builder(
                name = "pc_build",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(19.6f, 20.6f)
                    lineTo(13.3f, 14.3f)
                    quadTo(12.2f, 14.7f, 10.9f, 14.55f)
                    quadTo(9.6f, 14.4f, 8.55f, 13.35f)
                    quadTo(7.25f, 12.05f, 7.25f, 10.15f)
                    quadTo(7.25f, 8.25f, 8.6f, 7f)
                    quadTo(9.6f, 6f, 10.9f, 5.85f)
                    quadTo(12.2f, 5.7f, 13.3f, 6.25f)
                    lineTo(10.8f, 8.75f)
                    lineTo(12.9f, 10.85f)
                    lineTo(15.4f, 8.35f)
                    quadTo(15.95f, 9.45f, 15.8f, 10.75f)
                    quadTo(15.65f, 12.05f, 14.65f, 13.05f)
                    lineTo(20.95f, 19.35f)
                    quadTo(21.35f, 19.75f, 20.95f, 20.15f)
                    lineTo(20.4f, 20.6f)
                    quadTo(20f, 21f, 19.6f, 20.6f)
                    close()
                }
            }.build()
            return _build!!
        }
    private var _build: ImageVector? = null
}
