package com.amiami.gadgethub.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import com.amiami.gadgethub.data.WatchSpecIconKey

/**
 * Official Material Symbols Rounded vector icons for Smartwatches
 * and utility actions (clipboard paste, connectivity, sensors).
 */
object WatchIcons {

    // watch (Material Symbols Rounded, official SVG)
    val Watch: ImageVector by lazy {
        materialSymbolSvg(
            "watch",
            "M420-800h120-120Zm0 640h120-120Zm0 80q-26 0-47.5-15.5T343-137l-23-77q-6-20-18.5-40.5T269-297q-34-37-51.5-84T200-480q0-51 17.5-98t51.5-85q20-23 32.5-43t18.5-40l23-77q8-26 29.5-41.5T420-880h120q26 0 47.5 15.5T617-823l23 77q6 20 18.5 40.5T691-663q34 37 51.5 84t17.5 99q0 51-17.5 98T691-297q-20 23-32.5 43T640-214l-23 77q-8 26-29.5 41.5T540-80H420Zm201.5-258.5Q680-397 680-480t-58.5-141.5Q563-680 480-680t-141.5 58.5Q280-563 280-480t58.5 141.5Q397-280 480-280t141.5-58.5ZM404-750q20-5 38.5-8t37.5-3q19 0 37.5 3t38.5 8l-16-50H420l-16 50Zm16 590h120l16-50q-20 5-38.5 7.5T480-200q-19 0-37.5-2.5T404-210l16 50Z",
        )
    }

    // monitor_heart (Material Symbols Rounded, official SVG)
    val MonitorHeart: ImageVector by lazy {
        materialSymbolSvg(
            "monitor_heart",
            "M80-720q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v80q0 17-11.5 28.5T840-600q-17 0-28.5-11.5T800-640v-80H160v80q0 17-11.5 28.5T120-600q-17 0-28.5-11.5T80-640v-80Zm80 560q-33 0-56.5-23.5T80-240v-80q0-17 11.5-28.5T120-360q17 0 28.5 11.5T160-320v80h640v-80q0-17 11.5-28.5T840-360q17 0 28.5 11.5T880-320v80q0 33-23.5 56.5T800-160H160Zm261-125.5q10-5.5 15-16.5l124-248 44 88q5 11 15 16.5t21 5.5h200q17 0 28.5-11.5T880-480q0-17-11.5-28.5T840-520H665l-69-138q-5-11-15-15.5t-21-4.5q-11 0-21 4.5T524-658L400-410l-44-88q-5-11-15-16.5t-21-5.5H120q-17 0-28.5 11.5T80-480q0 17 11.5 28.5T120-440h175l69 138q5 11 15 16.5t21 5.5q11 0 21-5.5ZM480-480Z",
        )
    }

    // location_on (Material Symbols Rounded, official SVG)
    val LocationOn: ImageVector by lazy {
        materialSymbolSvg(
            "location_on",
            "M480-186q122-112 181-203.5T720-552q0-109-69.5-178.5T480-800q-101 0-170.5 69.5T240-552q0 71 59 162.5T480-186Zm-28 74q-14-5-25-15-65-60-115-117t-83.5-110.5q-33.5-53.5-51-103T160-552q0-150 96.5-239T480-880q127 0 223.5 89T800-552q0 45-17.5 94.5t-51 103Q698-301 648-244T533-127q-11 10-25 15t-28 5q-14 0-28-5Zm28-448Zm56.5 56.5Q560-527 560-560t-23.5-56.5Q513-640 480-640t-56.5 23.5Q400-593 400-560t23.5 56.5Q447-480 480-480t56.5-23.5Z",
        )
    }

    // contactless (Material Symbols Rounded, official SVG)
    val Contactless: ImageVector by lazy {
        materialSymbolSvg(
            "contactless",
            "M275-461.5q-1 9.5-3 18.5-3 17 4 32.5t23 21.5q16 6 30.5-1t18.5-23q4-16 6-33t2-34q0-17-2-34t-6-33q-4-16-18.5-23t-30.5-1q-16 6-23 21.5t-4 32.5q2 9 3 18.5t1 18.5q0 9-1 18.5ZM413-433q-3 23-9 45-5 17 1.5 32t21.5 21q16 7 31.5-.5T479-360q9-29 13-59t4-61q0-31-4-61t-13-59q-5-17-20.5-24.5T427-625q-15 6-21.5 21t-1.5 32q6 22 9 45t3 47q0 24-3 47Zm138 25.5q-5 35.5-16 69.5-5 17 .5 33t21.5 23q16 7 31.5 0t20.5-24q14-42 20.5-85t6.5-89q0-46-6.5-89T609-654q-5-17-20.5-24t-31.5 0q-16 7-21.5 23t-.5 33q11 34 16 69.5t5 72.5q0 37-5 72.5ZM480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-320Z",
        )
    }

    // call (Material Symbols Rounded, official SVG)
    val Call: ImageVector by lazy {
        materialSymbolSvg(
            "call",
            "M798-120q-125 0-247-54.5T329-329Q229-429 174.5-551T120-798q0-18 12-30t30-12h162q14 0 25 9.5t13 22.5l26 140q2 16-1 27t-11 19l-97 98q20 37 47.5 71.5T387-386q31 31 65 57.5t72 48.5l94-94q9-9 23.5-13.5T670-390l138 28q14 4 23 14.5t9 23.5v162q0 18-12 30t-30 12ZM241-600l66-66-17-94h-89q5 41 14 81t26 79Zm358 358q39 17 79.5 27t81.5 13v-88l-94-19-67 67ZM241-600Zm358 358Z",
        )
    }

    // brightness_high (Material Symbols Rounded, official SVG)
    val BrightnessHigh: ImageVector by lazy {
        materialSymbolSvg(
            "brightness_high",
            "M346-160H240q-33 0-56.5-23.5T160-240v-106l-77-78q-11-12-17-26.5T60-480q0-15 6-29.5T83-536l77-78v-106q0-33 23.5-56.5T240-800h106l78-77q12-11 26.5-17t29.5-6q15 0 29.5 6t26.5 17l78 77h106q33 0 56.5 23.5T800-720v106l77 78q11 12 17 26.5t6 29.5q0 15-6 29.5T877-424l-77 78v106q0 33-23.5 56.5T720-160H614l-78 77q-12 11-26.5 17T480-60q-15 0-29.5-6T424-83l-78-77Zm275.5-178.5Q680-397 680-480t-58.5-141.5Q563-680 480-680t-141.5 58.5Q280-563 280-480t58.5 141.5Q397-280 480-280t141.5-58.5ZM380-240l100 100 100-100h140v-140l100-100-100-100v-140H580L480-820 380-720H240v140L140-480l100 100v140h140Zm100-240Z",
        )
    }

    // shield (Material Symbols Rounded, official SVG)
    val Shield: ImageVector by lazy {
        materialSymbolSvg(
            "shield",
            "M467-85q-6-1-12-3-135-45-215-166.5T160-516v-189q0-25 14.5-45t37.5-29l240-90q14-5 28-5t28 5l240 90q23 9 37.5 29t14.5 45v189q0 140-80 261.5T505-88q-6 2-12 3t-13 1q-7 0-13-1Zm13-79q104-33 172-132t68-220v-189l-240-90-240 90v189q0 121 68 220t172 132Zm0-316Z",
        )
    }

    // wifi (Material Symbols Rounded, official SVG)
    val Wifi: ImageVector by lazy {
        materialSymbolSvg(
            "wifi",
            "M409-149q-29-29-29-71t29-71q29-29 71-29t71 29q29 29 29 71t-29 71q-29 29-71 29t-71-29Zm213.5-387Q690-512 745-470q20 15 20.5 39.5T748-388q-17 17-42 17.5T661-384q-38-26-84-41t-97-15q-51 0-97 15t-84 41q-20 14-45 13t-42-18q-17-18-17-42.5t20-39.5q55-42 122.5-65.5T480-560q75 0 142.5 24Zm93-223Q826-718 914-643q20 17 21 42t-17 43q-17 17-42 17.5T831-556q-72-59-161.5-91.5T480-680q-100 0-189.5 32.5T129-556q-20 16-45 15.5T42-558q-18-18-17-43t21-42q88-75 198.5-116T480-800q125 0 235.5 41Z",
        )
    }

    // signal_cellular_alt (Material Symbols Rounded, official SVG)
    val SignalCellular: ImageVector by lazy {
        materialSymbolSvg(
            "signal_cellular_alt",
            "M217.5-177.5Q200-195 200-220v-120q0-25 17.5-42.5T260-400q25 0 42.5 17.5T320-340v120q0 25-17.5 42.5T260-160q-25 0-42.5-17.5Zm240 0Q440-195 440-220v-320q0-25 17.5-42.5T500-600q25 0 42.5 17.5T560-540v320q0 25-17.5 42.5T500-160q-25 0-42.5-17.5Zm240 0Q680-195 680-220v-520q0-25 17.5-42.5T740-800q25 0 42.5 17.5T800-740v520q0 25-17.5 42.5T740-160q-25 0-42.5-17.5Z",
        )
    }

    // Unified with official `monitor` (Material Symbols Rounded)
    val Display: ImageVector get() = PcIcons.Monitor

    // content_paste (Material Symbols Rounded, official SVG)
    val ContentPaste: ImageVector by lazy {
        materialSymbolSvg(
            "content_paste",
            "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h167q11-35 43-57.5t70-22.5q40 0 71.5 22.5T594-840h166q33 0 56.5 23.5T840-760v560q0 33-23.5 56.5T760-120H200Zm0-80h560v-560h-80v80q0 17-11.5 28.5T640-640H320q-17 0-28.5-11.5T280-680v-80h-80v560Zm308.5-571.5Q520-783 520-800t-11.5-28.5Q497-840 480-840t-28.5 11.5Q440-817 440-800t11.5 28.5Q463-760 480-760t28.5-11.5Z",
        )
    }

    fun forSpecKey(key: WatchSpecIconKey): ImageVector = when (key) {
        WatchSpecIconKey.WATCH -> Watch
        WatchSpecIconKey.DISPLAY -> Display
        WatchSpecIconKey.BRIGHTNESS -> BrightnessHigh
        WatchSpecIconKey.OS -> AppIcons.Apps
        WatchSpecIconKey.CHIP -> AppIcons.Memory
        WatchSpecIconKey.STORAGE -> AppIcons.Storage
        WatchSpecIconKey.BLUETOOTH -> AppIcons.Bluetooth
        WatchSpecIconKey.WIFI -> Wifi
        WatchSpecIconKey.CELLULAR -> SignalCellular
        WatchSpecIconKey.CONTACTLESS -> Contactless
        WatchSpecIconKey.LOCATION -> LocationOn
        WatchSpecIconKey.HEART -> MonitorHeart
        WatchSpecIconKey.CALL -> Call
        WatchSpecIconKey.BATTERY -> AppIcons.BatteryFull
        WatchSpecIconKey.BOLT -> AppIcons.Bolt
        WatchSpecIconKey.WATER_DROP -> AppIcons.WaterDrop
        WatchSpecIconKey.SCALE -> AppIcons.Scale
        WatchSpecIconKey.SHIELD -> Shield
        WatchSpecIconKey.PAYMENTS -> AppIcons.Payments
        WatchSpecIconKey.EVENT -> AppIcons.Today
    }
}
