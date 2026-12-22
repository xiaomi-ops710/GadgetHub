package com.amiami.gadgethub.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import com.amiami.gadgethub.data.AudioSpecIconKey

/**
 * Official Material Symbols Rounded vector icons for Audio / Earphones
 * and extensible hardware detail sections.
 */
object AudioIcons {

    // headphones (Material Symbols Rounded, official SVG)
    val Headphones: ImageVector by lazy {
        materialSymbolSvg(
            "headphones",
            "M280-120h-80q-33 0-56.5-23.5T120-200v-280q0-75 28.5-140.5t77-114q48.5-48.5 114-77T480-840q75 0 140.5 28.5t114 77q48.5 48.5 77 114T840-480v280q0 33-23.5 56.5T760-120h-80q-33 0-56.5-23.5T600-200v-160q0-33 23.5-56.5T680-440h80v-40q0-117-81.5-198.5T480-760q-117 0-198.5 81.5T200-480v40h80q33 0 56.5 23.5T360-360v160q0 33-23.5 56.5T280-120Zm0-240h-80v160h80v-160Zm400 0v160h80v-160h-80Zm-400 0h-80 80Zm400 0h80-80Z",
        )
    }

    // bluetooth (Material Symbols Rounded, official SVG)
    val Bluetooth: ImageVector by lazy {
        materialSymbolSvg(
            "bluetooth",
            "M440-137v-247L284-228q-11 11-28 11t-28-11q-11-11-11-28t11-28l196-196-196-196q-11-11-11-28t11-28q11-11 28-11t28 11l156 156v-247q0-18 12-29.5t28-11.5q8 0 15 3t13 9l172 172q6 6 8.5 13t2.5 15q0 8-2.5 15t-8.5 13L536-480l144 144q6 6 8.5 13t2.5 15q0 8-2.5 15t-8.5 13L508-108q-6 6-13 9t-15 3q-16 0-28-11.5T440-137Zm80-439 76-76-76-74v150Zm0 342 76-74-76-76v150Z",
        )
    }

    // graphic_eq (Material Symbols Rounded, official SVG)
    val GraphicEq: ImageVector by lazy {
        materialSymbolSvg(
            "graphic_eq",
            "M280-280v-400q0-17 11.5-28.5T320-720q17 0 28.5 11.5T360-680v400q0 17-11.5 28.5T320-240q-17 0-28.5-11.5T280-280Zm160 160v-720q0-17 11.5-28.5T480-880q17 0 28.5 11.5T520-840v720q0 17-11.5 28.5T480-80q-17 0-28.5-11.5T440-120ZM120-440v-80q0-17 11.5-28.5T160-560q17 0 28.5 11.5T200-520v80q0 17-11.5 28.5T160-400q-17 0-28.5-11.5T120-440Zm480 160v-400q0-17 11.5-28.5T640-720q17 0 28.5 11.5T680-680v400q0 17-11.5 28.5T640-240q-17 0-28.5-11.5T600-280Zm160-160v-80q0-17 11.5-28.5T800-560q17 0 28.5 11.5T840-520v80q0 17-11.5 28.5T800-400q-17 0-28.5-11.5T760-440Z",
        )
    }

    // noise_control_off (Material Symbols Rounded, official SVG)
    val NoiseControlOff: ImageVector by lazy {
        materialSymbolSvg(
            "noise_control_off",
            "M390-89.5Q350-99 313-116q-16-8-22-24.5t2-31.5q8-15 25-18.5t33 3.5q30 13 62 20t67 7q35 0 67-7t62-20q16-7 33-3.5t25 18.5q8 15 2 31.5T647-116q-37 17-77 26.5T480-80q-50 0-90-9.5ZM167-413q7 32 20 62 7 16 3.5 33T172-293q-15 8-31.5 2T116-313q-17-37-26.5-77T80-480q0-50 9.5-90t26.5-77q8-16 24.5-22t31.5 2q15 8 18.5 25t-3.5 33q-13 30-20 62t-7 67q0 35 7 67Zm633-67q0-35-7-67t-20-62q-7-16-3.5-33t18.5-25q15-8 31.5-2t24.5 22q17 37 26.5 77t9.5 90q0 50-9.5 90T844-313q-8 16-24.5 22t-31.5-2q-15-8-18.5-25t3.5-33q13-30 20-62t7-67ZM480-800q-35 0-67 7t-62 20q-16 7-33 3.5T293-788q-8-15-2-31.5t22-24.5q37-17 77-26.5t90-9.5q50 0 90 9.5t77 26.5q16 8 22 24.5t-2 31.5q-8 15-25 18.5t-33-3.5q-30-13-62-20t-67-7Zm39 560q-39 0-70-24t-45-62q-3-8-6.5-15.5T388-355l-50-51q-26-26-42-60t-16-72q0-75 52.5-128.5T460-720q52 0 95.5 27.5T622-618q10 20-1.5 39T586-560q-12 0-21.5-6.5T550-584q-13-26-37-41t-53-15q-42 0-71 29t-29 71q0 21 7.5 40t22.5 34l55 54q14 14 22.5 30.5T482-347q5 12 15 19.5t23 7.5q11 0 20.5-5.5T555-341q5-9 14-14t20-5q23 0 35 19t1 39q-16 29-44.5 45.5T519-240Zm63.5-177.5Q600-435 600-460t-17.5-42.5Q565-520 540-520t-42.5 17.5Q480-485 480-460t17.5 42.5Q515-400 540-400t42.5-17.5Z",
        )
    }

    // hearing (Material Symbols Rounded, official SVG)
    val Hearing: ImageVector by lazy {
        materialSymbolSvg(
            "hearing",
            "M760-600q0 63-20.5 119.5T682-377q-11 14-11 30.5t12 28.5q13 12 30 10.5t28-15.5q46-57 72.5-128T840-600q0-80-26.5-151T741-879q-11-14-28-15.5T683-884q-12 12-12 28.5t11 30.5q37 47 57.5 104T760-600Zm-289 70.5q29-29.5 29-70.5 0-42-29-71t-71-29q-42 0-71 29t-29 71q0 41 29 70.5t71 29.5q42 0 71-29.5ZM200-240q0-17-11.5-28.5T160-280q-17 0-28.5 11.5T120-240q0 66 47 113t113 47q62 0 101.5-31t60.5-91q17-50 32.5-70t71.5-64q62-50 98-113t36-151q0-119-80.5-199.5T400-880q-119 0-199.5 80.5T120-600q0 17 11.5 28.5T160-560q17 0 28.5-11.5T200-600q0-85 57.5-142.5T400-800q85 0 142.5 57.5T600-600q0 68-27 116t-77 86q-52 38-81 74t-43 78q-14 44-33.5 65T280-160q-33 0-56.5-23.5T200-240Z",
        )
    }

    // battery_full (Material Symbols Rounded, official SVG)
    val BatteryFull: ImageVector by lazy {
        materialSymbolSvg(
            "battery_full",
            "M320-80q-17 0-28.5-11.5T280-120v-640q0-17 11.5-28.5T320-800h80v-40q0-17 11.5-28.5T440-880h80q17 0 28.5 11.5T560-840v40h80q17 0 28.5 11.5T680-760v640q0 17-11.5 28.5T640-80H320Z",
        )
    }

    // water_drop (Material Symbols Rounded, official SVG)
    val WaterDrop: ImageVector by lazy {
        materialSymbolSvg(
            "water_drop",
            "M251.5-174Q160-268 160-408q0-62 28-124t70-119q42-57 91-107t91-87q8-8 18.5-11.5T480-860q11 0 21.5 3.5T520-845q42 37 91 87t91 107q42 57 70 119t28 124q0 140-91.5 234T480-80q-137 0-228.5-94ZM652-230.5Q720-301 720-408q0-73-60.5-165T480-774Q361-665 300.5-573T240-408q0 107 68 177.5T480-160q104 0 172-70.5ZM480-480Zm11 280q12-1 20.5-9.5T520-230q0-14-9-22.5t-23-7.5q-41 3-87-22.5T343-375q-2-11-10.5-18t-19.5-7q-14 0-23 10.5t-6 24.5q17 91 80 130t127 35Z",
        )
    }

    // cable (Material Symbols Rounded, official SVG)
    val Cable: ImageVector by lazy {
        materialSymbolSvg(
            "cable",
            "M200-120q-17 0-28.5-11.5T160-160v-40q-11-11-25.5-17.5T120-240v-120q0-17 11.5-28.5T160-400h40v-280q0-66 47-113t113-47q66 0 113 47t47 113v400q0 33 23.5 56.5T600-200q33 0 56.5-23.5T680-280v-280h-40q-17 0-28.5-11.5T600-600v-120q0-16 14.5-22.5T640-760v-40q0-17 11.5-28.5T680-840h80q17 0 28.5 11.5T800-800v40q11 11 25.5 17.5T840-720v120q0 17-11.5 28.5T800-560h-40v280q0 66-47 113t-113 47q-66 0-113-47t-47-113v-400q0-33-23.5-56.5T360-760q-33 0-56.5 23.5T280-680v280h40q17 0 28.5 11.5T360-360v120q0 16-14.5 22.5T320-200v40q0 17-11.5 28.5T280-120h-80Z",
        )
    }

    // scale (Material Symbols Rounded, official SVG)
    val Scale: ImageVector by lazy {
        materialSymbolSvg(
            "scale",
            "M280-80H122q-17 0-28.5-12.5T83-122q9-151 86-259.5T400-520v-120q-39-5-88-19t-94.5-38Q172-721 137-754.5T92-831q-5-19 6.5-34t31.5-15h700q20 0 31.5 15t6.5 34q-10 43-45 76.5T742.5-697Q697-673 648-659t-88 19v120q154 30 231 138.5T877-122q1 17-10.5 29.5T838-80H680q-17 0-28.5-11.5T640-120q0-17 11.5-28.5T680-160h115q-18-152-113.5-220T480-448q-106 0-201.5 68T165-160h115q17 0 28.5 11.5T320-120q0 17-11.5 28.5T280-80Zm362-659.5Q713-764 755-800H205q42 36 113 60.5T480-715q91 0 162-24.5ZM480-80q-33 0-56.5-23.5T400-160q0-17 6.5-31t17.5-25q12-12 32.5-24.5T505-266l92-37q12-5 21.5 4.5T623-277l-37 92q-13 28-25.5 48.5T536-104q-11 11-25 17.5T480-80Zm0-635Z",
        )
    }

    // apps (Material Symbols Rounded, official SVG)
    val Apps: ImageVector by lazy {
        materialSymbolSvg(
            "apps",
            "M183.5-183.5Q160-207 160-240t23.5-56.5Q207-320 240-320t56.5 23.5Q320-273 320-240t-23.5 56.5Q273-160 240-160t-56.5-23.5Zm240 0Q400-207 400-240t23.5-56.5Q447-320 480-320t56.5 23.5Q560-273 560-240t-23.5 56.5Q513-160 480-160t-56.5-23.5Zm240 0Q640-207 640-240t23.5-56.5Q687-320 720-320t56.5 23.5Q800-273 800-240t-23.5 56.5Q753-160 720-160t-56.5-23.5Zm-480-240Q160-447 160-480t23.5-56.5Q207-560 240-560t56.5 23.5Q320-513 320-480t-23.5 56.5Q273-400 240-400t-56.5-23.5Zm240 0Q400-447 400-480t23.5-56.5Q447-560 480-560t56.5 23.5Q560-513 560-480t-23.5 56.5Q513-400 480-400t-56.5-23.5Zm240 0Q640-447 640-480t23.5-56.5Q687-560 720-560t56.5 23.5Q800-513 800-480t-23.5 56.5Q753-400 720-400t-56.5-23.5Zm-480-240Q160-687 160-720t23.5-56.5Q207-800 240-800t56.5 23.5Q320-753 320-720t-23.5 56.5Q273-640 240-640t-56.5-23.5Zm240 0Q400-687 400-720t23.5-56.5Q447-800 480-800t56.5 23.5Q560-753 560-720t-23.5 56.5Q513-640 480-640t-56.5-23.5Zm240 0Q640-687 640-720t23.5-56.5Q687-800 720-800t56.5 23.5Q800-753 800-720t-23.5 56.5Q753-640 720-640t-56.5-23.5Z",
        )
    }

    // bolt (Material Symbols Rounded, official SVG)
    val Bolt: ImageVector by lazy {
        materialSymbolSvg(
            "bolt",
            "m422-232 207-248H469l29-227-185 267h139l-30 208Zm-62-128H236q-24 0-35.5-21.5T203-423l299-430q10-14 26-19.5t33 .5q17 6 25 21t6 32l-32 259h155q26 0 36.5 23t-6.5 43L416-100q-11 13-27 17t-31-3q-15-7-23.5-21.5T328-139l32-221Zm111-110Z",
        )
    }

    // spatial_audio (Material Symbols Rounded, official SVG)
    val SpatialAudio: ImageVector by lazy {
        materialSymbolSvg(
            "spatial_audio",
            "M594.5-764Q568-819 561-880q-2-17 9.5-28.5T599-920q17 0 29 11.5t14 28.5q6 45 26.5 86t52.5 73q32 32 73 52.5t86 27.5q17 2 28.5 13.5T920-599q0 17-11.5 28.5T880-561q-61-7-116-33.5T665-665q-44-44-70.5-99ZM777-777q-22-22-36-48.5T722-882q-3-15 8-26.5t28-11.5q16 0 28 10.5t17 26.5q5 14 12 26.5t18 23.5q11 11 23 17.5t26 11.5q16 5 27 17t11 29q0 17-12 28t-28 8q-29-6-55-20t-48-35ZM400-440q-66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47ZM80-200v-32q0-33 17-62t47-44q51-26 115-44t141-18q77 0 141 18t115 44q30 15 47 44t17 62v32q0 33-23.5 56.5T640-120H160q-33 0-56.5-23.5T80-200Zm80 0h480v-32q0-11-5.5-20T620-266q-36-18-92.5-36T400-320q-71 0-127.5 18T180-266q-9 5-14.5 14t-5.5 20v32Zm240-320q33 0 56.5-23.5T480-600q0-33-23.5-56.5T400-680q-33 0-56.5 23.5T320-600q0 33 23.5 56.5T400-520Zm0-80Zm0 400Z",
        )
    }

    fun forSpecKey(key: AudioSpecIconKey): ImageVector = when (key) {
        AudioSpecIconKey.HEADPHONES -> Headphones
        AudioSpecIconKey.GRAPHIC_EQ -> GraphicEq
        AudioSpecIconKey.BLUETOOTH -> Bluetooth
        AudioSpecIconKey.NOISE_CONTROL -> NoiseControlOff
        AudioSpecIconKey.HEARING -> Hearing
        AudioSpecIconKey.BATTERY -> BatteryFull
        AudioSpecIconKey.BOLT -> Bolt
        AudioSpecIconKey.WATER_DROP -> WaterDrop
        AudioSpecIconKey.SCALE -> Scale
        AudioSpecIconKey.MIC -> AppIcons.Mic
        AudioSpecIconKey.CABLE -> Cable
        AudioSpecIconKey.APPS -> Apps
        AudioSpecIconKey.SPATIAL -> SpatialAudio
        AudioSpecIconKey.PAYMENTS -> AppIcons.Payments
        AudioSpecIconKey.EVENT -> AppIcons.Today
    }
}
