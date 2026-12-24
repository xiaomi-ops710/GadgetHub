package com.amiami.gadgethub.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Centralized Material Symbols Rounded icon registry.
 *
 * All icons are defined as Compose [ImageVector] instances using verbatim official
 * Material Symbols Rounded geometry (plus the monochrome [GeminiSparkle] glyph).
 */
object AppIcons {

    // ===== Official Material Symbols Rounded (migrated from XML & v2.0-v2.2 additions) =====
    val Notifications: ImageVector by lazy {
        materialSymbolSvg(
            "notifications",
            "M160-200v-80h80v-280q0-83 50-147.5T420-792v-28q0-25 17.5-42.5T480-880q25 0 42.5 17.5T540-820v28q80 20 130 84.5T720-560v280h80v80H160Zm320-300Zm0 420q-33 0-56.5-23.5T400-160h160q0 33-23.5 56.5T480-80ZM320-280h320v-280q0-66-47-113t-113-47q-66 0-113 47t-47 113v280Z",
        )
    }

    val Lock: ImageVector by lazy {
        materialSymbolSvg(
            "lock",
            "M240-80q-33 0-56.5-23.5T160-160v-400q0-33 23.5-56.5T240-640h40v-80q0-83 58.5-141.5T480-920q83 0 141.5 58.5T680-720v80h40q33 0 56.5 23.5T800-560v400q0 33-23.5 56.5T720-80H240Zm0-80h480v-400H240v400Zm240-120q33 0 56.5-23.5T560-360q0-33-23.5-56.5T480-440q-33 0-56.5 23.5T400-360q0 33 23.5 56.5T480-280ZM360-640h240v-80q0-50-35-85t-85-35q-50 0-85 35t-35 85v80ZM240-160v-400 400Z",
        )
    }

    val PushPin: ImageVector by lazy {
        materialSymbolSvg(
            "push_pin",
            "m640-480 80 80v80H520v240l-40 40-40-40v-240H240v-80l80-80v-280h-40v-80h400v80h-40v280Zm-286 80h252l-46-46v-314H400v314l-46 46Zm126 0Z",
        )
    }

    val Public: ImageVector by lazy {
        materialSymbolSvg(
            "public",
            "M480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm-40-82v-78q-33 0-56.5-23.5T360-320v-40L168-552q-3 18-5.5 36t-2.5 36q0 121 79.5 212T440-162Zm276-102q20-22 36-47.5t26.5-53q10.5-27.5 16-56.5t5.5-59q0-98-54.5-179T600-776v16q0 33-23.5 56.5T520-680h-80v80q0 17-11.5 28.5T400-560h-80v80h240q17 0 28.5 11.5T600-440v120h40q26 0 47 15.5t29 40.5Z",
        )
    }

    val Remove: ImageVector by lazy {
        materialSymbolSvg(
            "remove",
            "M240-440q-17 0-28.5-11.5T200-480q0-17 11.5-28.5T240-520h480q17 0 28.5 11.5T760-480q0 17-11.5 28.5T720-440H240Z",
        )
    }

    val PhotoCamera: ImageVector by lazy {
        materialSymbolSvg(
            "photo_camera",
            "M480-260q75 0 127.5-52.5T660-440q0-75-52.5-127.5T480-620q-75 0-127.5 52.5T300-440q0 75 52.5 127.5T480-260Zm0-80q-42 0-71-29t-29-71q0-42 29-71t71-29q42 0 71 29t29 71q0 42-29 71t-71 29ZM160-120q-33 0-56.5-23.5T80-200v-480q0-33 23.5-56.5T160-760h126l50-54q11-12 26.5-19t32.5-7h170q17 0 32.5 7t26.5 19l50 54h126q33 0 56.5 23.5T880-680v480q0 33-23.5 56.5T800-120H160Zm0-80h640v-480H638l-73-80H395l-73 80H160v480Zm320-240Z",
        )
    }

    val MoreVert: ImageVector by lazy {
        materialSymbolSvg(
            "more_vert",
            "M480-160q-33 0-56.5-23.5T400-240q0-33 23.5-56.5T480-320q33 0 56.5 23.5T560-240q0 33-23.5 56.5T480-160Zm0-240q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 33-23.5 56.5T480-400Zm0-240q-33 0-56.5-23.5T400-720q0-33 23.5-56.5T480-800q33 0 56.5 23.5T560-720q0 33-23.5 56.5T480-640Z",
        )
    }

    val SystemUpdate: ImageVector by lazy {
        materialSymbolSvg(
            "system_update",
            "M280-40q-33 0-56.5-23.5T200-120v-720q0-33 23.5-56.5T280-920h400q33 0 56.5 23.5T760-840v124q18 7 29 22t11 34v80q0 19-11 34t-29 22v404q0 33-23.5 56.5T680-40H280Zm0-80h400v-720H280v720Zm0 0v-720 720Zm215-219.5q7-2.5 13-8.5l104-104q11-11 11.5-27.5T612-508q-11-11-27.5-11.5T556-509l-36 35v-126q0-17-11.5-28.5T480-640q-17 0-28.5 11.5T440-600v126l-36-35q-11-11-27.5-11T348-508q-11 11-11 28t11 28l104 104q6 6 13 8.5t15 2.5q8 0 15-2.5Z",
        )
    }

    val FolderZip: ImageVector by lazy {
        materialSymbolSvg(
            "folder_zip",
            "M640-480v-80h80v80h-80Zm0 80h-80v-80h80v80Zm0 80v-80h80v80h-80ZM447-640l-80-80H160v480h400v-80h80v80h160v-400H640v80h-80v-80H447ZM160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h207q16 0 30.5 6t25.5 17l57 57h320q33 0 56.5 23.5T880-640v400q0 33-23.5 56.5T800-160H160Zm0-80v-480 480Z",
        )
    }

    val DataObject: ImageVector by lazy {
        materialSymbolSvg(
            "data_object",
            "M600-160q-17 0-28.5-11.5T560-200q0-17 11.5-28.5T600-240h80q17 0 28.5-11.5T720-280v-80q0-38 22-69t58-44v-14q-36-13-58-44t-22-69v-80q0-17-11.5-28.5T680-720h-80q-17 0-28.5-11.5T560-760q0-17 11.5-28.5T600-800h80q50 0 85 35t35 85v80q0 17 11.5 28.5T840-560t28.5 11.5Q880-537 880-520v80q0 17-11.5 28.5T840-400t-28.5 11.5Q800-377 800-360v80q0 50-35 85t-85 35h-80Zm-320 0q-50 0-85-35t-35-85v-80q0-17-11.5-28.5T120-400t-28.5-11.5Q80-423 80-440v-80q0-17 11.5-28.5T120-560t28.5-11.5Q160-583 160-600v-80q0-50 35-85t85-35h80q17 0 28.5 11.5T400-760q0 17-11.5 28.5T360-720h-80q-17 0-28.5 11.5T240-680v80q0 38-22 69t-58 44v14q36 13 58 44t22 69v80q0 17 11.5 28.5T280-240h80q17 0 28.5 11.5T400-200q0 17-11.5 28.5T360-160h-80Z",
        )
    }

    val Code: ImageVector by lazy {
        materialSymbolSvg(
            "code",
            "m193-479 155 155q11 11 11 28t-11 28q-11 11-28 11t-28-11L108-452q-6-6-8.5-13T97-480q0-8 2.5-15t8.5-13l184-184q12-12 28.5-12t28.5 12q12 12 12 28.5T349-635L193-479Zm574-2L612-636q-11-11-11-28t11-28q11-11 28-11t28 11l184 184q6 6 8.5 13t2.5 15q0 8-2.5 15t-8.5 13L668-268q-12 12-28 11.5T612-269q-12-12-12-28.5t12-28.5l155-155Z",
        )
    }

    val NewReleases: ImageVector by lazy {
        materialSymbolSvg(
            "new_releases",
            "m438-452-58-57q-11-11-27.5-11T324-508q-11 11-11 28t11 28l86 86q12 12 28 12t28-12l170-170q12-12 11.5-28T636-592q-12-12-28.5-12.5T579-593L438-452ZM326-90l-58-98-110-24q-15-3-24-15.5t-7-27.5l11-113-75-86q-10-11-10-26t10-26l75-86-11-113q-2-15 7-27.5t24-15.5l110-24 58-98q8-13 22-17.5t28 1.5l104 44 104-44q14-6 28-1.5t22 17.5l58 98 110 24q15 3 24 15.5t7 27.5l-11 113 75 86q10 11 10 26t-10 26l-75 86 11 113q2 15-7 27.5T802-212l-110 24-58 98q-8 13-22 17.5T584-74l-104-44-104 44q-14 6-28 1.5T326-90Zm52-72 102-44 104 44 56-96 110-26-10-112 74-84-74-86 10-112-110-24-58-96-102 44-104-44-56 96-110 24 10 112-74 86 74 84-10 114 110 24 58 96Zm102-318Z",
        )
    }

    val BugReport: ImageVector by lazy {
        materialSymbolSvg(
            "bug_report",
            "M480-120q-65 0-120.5-32T272-240h-72q-17 0-28.5-11.5T160-280q0-17 11.5-28.5T200-320h44q-3-20-3.5-40t-.5-40h-40q-17 0-28.5-11.5T160-440q0-17 11.5-28.5T200-480h40q0-20 .5-40t3.5-40h-44q-17 0-28.5-11.5T160-600q0-17 11.5-28.5T200-640h72q14-23 31.5-43t40.5-35l-37-38q-11-11-11-27.5t12-28.5q11-11 28-11t28 11l58 58q28-9 57-9t57 9l60-59q11-11 27.5-11t28.5 12q11 11 11 28t-11 28l-38 38q23 15 41.5 34.5T688-640h72q17 0 28.5 11.5T800-600q0 17-11.5 28.5T760-560h-44q3 20 3.5 40t.5 40h40q17 0 28.5 11.5T800-440q0 17-11.5 28.5T760-400h-40q0 20-.5 40t-3.5 40h44q17 0 28.5 11.5T800-280q0 17-11.5 28.5T760-240h-72q-32 56-87.5 88T480-120Zm0-80q66 0 113-47t47-113v-160q0-66-47-113t-113-47q-66 0-113 47t-47 113v160q0 66 47 113t113 47Zm-40-120h80q17 0 28.5-11.5T560-360q0-17-11.5-28.5T520-400h-80q-17 0-28.5 11.5T400-360q0 17 11.5 28.5T440-320Zm0-160h80q17 0 28.5-11.5T560-520q0-17-11.5-28.5T520-560h-80q-17 0-28.5 11.5T400-520q0 17 11.5 28.5T440-480Zm40 40Z",
        )
    }

    val Payments: ImageVector by lazy {
        materialSymbolSvg(
            "payments",
            "M560-440q-50 0-85-35t-35-85q0-50 35-85t85-35q50 0 85 35t35 85q0 50-35 85t-85 35ZM280-320q-33 0-56.5-23.5T200-400v-320q0-33 23.5-56.5T280-800h560q33 0 56.5 23.5T920-720v320q0 33-23.5 56.5T840-320H280Zm80-80h400q0-33 23.5-56.5T840-480v-160q-33 0-56.5-23.5T760-720H360q0 33-23.5 56.5T280-640v160q33 0 56.5 23.5T360-400Zm400 240H120q-33 0-56.5-23.5T40-240v-400q0-17 11.5-28.5T80-680q17 0 28.5 11.5T120-640v400h640q17 0 28.5 11.5T800-200q0 17-11.5 28.5T760-160ZM280-400v-320 320Z",
        )
    }

    val Speaker: ImageVector by lazy {
        materialSymbolSvg(
            "speaker",
            "M680-80H280q-33 0-56.5-23.5T200-160v-640q0-33 23.5-56.5T280-880h400q33 0 56.5 23.5T760-800v640q0 33-23.5 56.5T680-80Zm0-80v-640H280v640h400ZM536.5-623.5Q560-647 560-680t-23.5-56.5Q513-760 480-760t-56.5 23.5Q400-713 400-680t23.5 56.5Q447-600 480-600t56.5-23.5ZM593-247q47-47 47-113t-47-113q-47-47-113-47t-113 47q-47 47-47 113t47 113q47 47 113 47t113-47Zm-169.5-56.5Q400-327 400-360t23.5-56.5Q447-440 480-440t56.5 23.5Q560-393 560-360t-23.5 56.5Q513-280 480-280t-56.5-23.5ZM280-800v640-640Z",
        )
    }

    val Brush: ImageVector by lazy {
        materialSymbolSvg(
            "brush",
            "M240-120q-45 0-89-22t-71-58q26 0 53-20.5t27-59.5q0-50 35-85t85-35q50 0 85 35t35 85q0 66-47 113t-113 47Zm0-80q33 0 56.5-23.5T320-280q0-17-11.5-28.5T280-320q-17 0-28.5 11.5T240-280q0 23-5.5 42T220-202q5 2 10 2h10Zm230-160L360-470l358-358q11-11 27.5-11.5T774-828l54 54q12 12 12 28t-12 28L470-360Zm-190 80Z",
        )
    }

    val EditNote: ImageVector by lazy {
        materialSymbolSvg(
            "edit_note",
            "M200-400q-17 0-28.5-11.5T160-440q0-17 11.5-28.5T200-480h200q17 0 28.5 11.5T440-440q0 17-11.5 28.5T400-400H200Zm0-160q-17 0-28.5-11.5T160-600q0-17 11.5-28.5T200-640h360q17 0 28.5 11.5T600-600q0 17-11.5 28.5T560-560H200Zm0-160q-17 0-28.5-11.5T160-760q0-17 11.5-28.5T200-800h360q17 0 28.5 11.5T600-760q0 17-11.5 28.5T560-720H200Zm320 520v-66q0-8 3-15.5t9-13.5l209-208q9-9 20-13t22-4q12 0 23 4.5t20 13.5l37 37q8 9 12.5 20t4.5 22q0 11-4 22.5T863-380L655-172q-6 6-13.5 9t-15.5 3h-66q-17 0-28.5-11.5T520-200Zm300-223-37-37 37 37ZM580-220h38l121-122-18-19-19-18-122 121v38Zm141-141-19-18 37 37-18-19Z",
        )
    }

    val SwapHoriz: ImageVector by lazy {
        materialSymbolSvg(
            "swap_horiz",
            "m233-320 75 75q11 11 11 27.5T308-189q-12 12-28.5 12T251-189L108-332q-6-6-8.5-13T97-360q0-8 2.5-15t8.5-13l144-144q12-12 28-11.5t28 12.5q11 12 11.5 28T308-475l-75 75h247q17 0 28.5 11.5T520-360q0 17-11.5 28.5T480-320H233Zm494-240H480q-17 0-28.5-11.5T440-600q0-17 11.5-28.5T480-640h247l-75-75q-11-11-11-27.5t11-28.5q12-12 28.5-12t28.5 12l143 143q6 6 8.5 13t2.5 15q0 8-2.5 15t-8.5 13L708-428q-12 12-28 11.5T652-429q-11-12-11.5-28t11.5-28l75-75Z",
        )
    }

    val Archive: ImageVector by lazy {
        materialSymbolSvg(
            "archive",
            "M451.5-548.5Q440-537 440-520v128l-36-36q-11-11-28-11t-28 11q-11 11-11 28t11 28l104 104q12 12 28 12t28-12l104-104q11-11 11-28t-11-28q-11-11-28-11t-28 11l-36 36v-128q0-17-11.5-28.5T480-560q-17 0-28.5 11.5ZM200-640v440h560v-440H200Zm0 520q-33 0-56.5-23.5T120-200v-499q0-14 4.5-27t13.5-24l50-61q11-14 27.5-21.5T250-840h460q18 0 34.5 7.5T772-811l50 61q9 11 13.5 24t4.5 27v499q0 33-23.5 56.5T760-120H200Zm16-600h528l-34-40H250l-34 40Zm264 300Z",
        )
    }

    val Unarchive: ImageVector by lazy {
        materialSymbolSvg(
            "unarchive",
            "M508.5-264.5Q520-276 520-293v-128l36 36q11 11 28 11t28-11q11-11 11-28t-11-28L508-544q-12-12-28-12t-28 12L348-441q-11 11-11 28t11 28q11 11 28 11t28-11l36-36v128q0 17 11.5 28.5T480-253q17 0 28.5-11.5ZM200-640v440h560v-440H200Zm0 520q-33 0-56.5-23.5T120-200v-499q0-14 4.5-27t13.5-24l50-61q11-14 27.5-21.5T250-840h460q18 0 34.5 7.5T772-811l50 61q9 11 13.5 24t4.5 27v499q0 33-23.5 56.5T760-120H200Zm16-600h528l-34-40H250l-34 40Zm264 300Z",
        )
    }

    val Menu: ImageVector by lazy {
        materialSymbolSvg(
            "menu",
            "M160-240q-17 0-28.5-11.5T120-280q0-17 11.5-28.5T160-320h640q17 0 28.5 11.5T840-280q0 17-11.5 28.5T800-240H160Zm0-200q-17 0-28.5-11.5T120-480q0-17 11.5-28.5T160-520h640q17 0 28.5 11.5T840-480q0 17-11.5 28.5T800-440H160Zm0-200q-17 0-28.5-11.5T120-680q0-17 11.5-28.5T160-720h640q17 0 28.5 11.5T840-680q0 17-11.5 28.5T800-640H160Z",
        )
    }

    val MenuOpen: ImageVector by lazy {
        materialSymbolSvg(
            "menu_open",
            "M160-240q-17 0-28.5-11.5T120-280q0-17 11.5-28.5T160-320h440q17 0 28.5 11.5T640-280q0 17-11.5 28.5T600-240H160Zm596-68L612-452q-12-12-12-28t12-28l144-144q11-11 28-11t28 11q11 11 11 28t-11 28L696-480l116 116q11 11 11 28t-11 28q-11 11-28 11t-28-11ZM160-440q-17 0-28.5-11.5T120-480q0-17 11.5-28.5T160-520h320q17 0 28.5 11.5T520-480q0 17-11.5 28.5T480-440H160Zm0-200q-17 0-28.5-11.5T120-680q0-17 11.5-28.5T160-720h440q17 0 28.5 11.5T640-680q0 17-11.5 28.5T600-640H160Z",
        )
    }

    val ChevronLeft: ImageVector by lazy {
        materialSymbolSvg(
            "chevron_left",
            "m432-480 156 156q11 11 11 28t-11 28q-11 11-28 11t-28-11L348-452q-6-6-8.5-13t-2.5-15q0-8 2.5-15t8.5-13l184-184q11-11 28-11t28 11q11 11 11 28t-11 28L432-480Z",
        )
    }

    // ===== Audio / Earphones Material Symbols Rounded (delegated to AudioIcons) =====
    val Headphones: ImageVector get() = AudioIcons.Headphones
    val Bluetooth: ImageVector get() = AudioIcons.Bluetooth
    val GraphicEq: ImageVector get() = AudioIcons.GraphicEq
    val NoiseControlOff: ImageVector get() = AudioIcons.NoiseControlOff
    val Hearing: ImageVector get() = AudioIcons.Hearing
    val BatteryFull: ImageVector get() = AudioIcons.BatteryFull
    val WaterDrop: ImageVector get() = AudioIcons.WaterDrop
    val Cable: ImageVector get() = AudioIcons.Cable
    val Scale: ImageVector get() = AudioIcons.Scale
    val Apps: ImageVector get() = AudioIcons.Apps
    val Bolt: ImageVector get() = AudioIcons.Bolt
    val SpatialAudio: ImageVector get() = AudioIcons.SpatialAudio

    // ===== Smartwatch & Utility Material Symbols Rounded (delegated to WatchIcons) =====
    val Watch: ImageVector get() = WatchIcons.Watch
    val MonitorHeart: ImageVector get() = WatchIcons.MonitorHeart
    val LocationOn: ImageVector get() = WatchIcons.LocationOn
    val Contactless: ImageVector get() = WatchIcons.Contactless
    val Call: ImageVector get() = WatchIcons.Call
    val BrightnessHigh: ImageVector get() = WatchIcons.BrightnessHigh
    val Shield: ImageVector get() = WatchIcons.Shield
    val Wifi: ImageVector get() = WatchIcons.Wifi
    val SignalCellular: ImageVector get() = WatchIcons.SignalCellular
    val Display: ImageVector get() = WatchIcons.Display
    val ContentPaste: ImageVector get() = WatchIcons.ContentPaste

    // ===== PC Material Symbols Rounded (delegated to PcIcons) =====
    val Laptop: ImageVector get() = PcIcons.Laptop
    val Computer: ImageVector get() = PcIcons.Computer
    val DeveloperBoard: ImageVector get() = PcIcons.DeveloperBoard
    val Speed: ImageVector get() = PcIcons.Speed
    val Storage: ImageVector get() = PcIcons.Storage
    val Monitor: ImageVector get() = PcIcons.Monitor
    val Lan: ImageVector get() = PcIcons.Lan
    val Usb: ImageVector get() = PcIcons.Usb
    val Keyboard: ImageVector get() = PcIcons.Keyboard
    val Fingerprint: ImageVector get() = PcIcons.Fingerprint
    val AcUnit: ImageVector get() = PcIcons.AcUnit
    val Build: ImageVector get() = PcIcons.Build

    // ===== bar_chart (Material Symbols Rounded) =====
    @Suppress("CheckReturnValue")
    public val BarChart: ImageVector
      get() {
        if (_bar_chart != null) {
          return _bar_chart!!
        }
        _bar_chart =
          ImageVector.Builder(
              name = "bar_chart",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(5f, 20f)
                quadTo(4.58f, 20f, 4.29f, 19.71f)
                quadTo(4f, 19.43f, 4f, 19f)
                verticalLineTo(10f)
                quadTo(4f, 9.58f, 4.29f, 9.29f)
                quadTo(4.58f, 9f, 5f, 9f)
                horizontalLineTo(7f)
                quadTo(7.43f, 9f, 7.71f, 9.29f)
                quadTo(8f, 9.58f, 8f, 10f)
                verticalLineTo(19f)
                quadTo(8f, 19.43f, 7.71f, 19.71f)
                quadTo(7.43f, 20f, 7f, 20f)
                close()
                moveTo(11f, 20f)
                quadTo(10.58f, 20f, 10.29f, 19.71f)
                quadTo(10f, 19.43f, 10f, 19f)
                verticalLineTo(5f)
                quadTo(10f, 4.58f, 10.29f, 4.29f)
                quadTo(10.58f, 4f, 11f, 4f)
                horizontalLineTo(13f)
                quadTo(13.43f, 4f, 13.71f, 4.29f)
                quadTo(14f, 4.58f, 14f, 5f)
                verticalLineTo(19f)
                quadTo(14f, 19.43f, 13.71f, 19.71f)
                quadTo(13.43f, 20f, 13f, 20f)
                close()
                moveTo(17f, 20f)
                quadTo(16.58f, 20f, 16.29f, 19.71f)
                quadTo(16f, 19.43f, 16f, 19f)
                verticalLineTo(14f)
                quadTo(16f, 13.58f, 16.29f, 13.29f)
                quadTo(16.58f, 13f, 17f, 13f)
                horizontalLineTo(19f)
                quadTo(19.43f, 13f, 19.71f, 13.29f)
                quadTo(20f, 13.58f, 20f, 14f)
                verticalLineTo(19f)
                quadTo(20f, 19.43f, 19.71f, 19.71f)
                quadTo(19.43f, 20f, 19f, 20f)
                close()
              }
            }
            .build()
        return _bar_chart!!
      }

    private var _bar_chart: ImageVector? = null

    // ===== download (Material Symbols Rounded) =====
    @Suppress("CheckReturnValue")
    public val Download: ImageVector
      get() {
        if (_download != null) {
          return _download!!
        }
        _download =
          ImageVector.Builder(
              name = "download",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 15.58f)
                quadTo(11.8f, 15.58f, 11.63f, 15.5f)
                quadTo(11.45f, 15.43f, 11.3f, 15.28f)
                lineTo(7.7f, 11.68f)
                quadTo(7.4f, 11.38f, 7.41f, 10.98f)
                quadTo(7.43f, 10.58f, 7.7f, 10.28f)
                quadTo(8f, 9.98f, 8.41f, 9.96f)
                quadTo(8.83f, 9.95f, 9.13f, 10.25f)
                lineTo(11f, 12.13f)
                verticalLineTo(5f)
                quadTo(11f, 4.58f, 11.29f, 4.29f)
                quadTo(11.58f, 4f, 12f, 4f)
                quadTo(12.43f, 4f, 12.71f, 4.29f)
                quadTo(13f, 4.58f, 13f, 5f)
                verticalLineTo(12.13f)
                lineTo(14.88f, 10.25f)
                quadTo(15.18f, 9.95f, 15.59f, 9.96f)
                quadTo(16f, 9.98f, 16.3f, 10.28f)
                quadTo(16.58f, 10.58f, 16.59f, 10.98f)
                quadTo(16.6f, 11.38f, 16.3f, 11.68f)
                lineTo(12.7f, 15.28f)
                quadTo(12.55f, 15.43f, 12.38f, 15.5f)
                quadTo(12.2f, 15.58f, 12f, 15.58f)
                close()
                moveTo(6f, 20f)
                quadTo(5.18f, 20f, 4.59f, 19.41f)
                quadTo(4f, 18.83f, 4f, 18f)
                verticalLineTo(16f)
                quadTo(4f, 15.58f, 4.29f, 15.29f)
                quadTo(4.58f, 15f, 5f, 15f)
                quadTo(5.43f, 15f, 5.71f, 15.29f)
                quadTo(6f, 15.58f, 6f, 16f)
                verticalLineTo(18f)
                horizontalLineTo(18f)
                verticalLineTo(16f)
                quadTo(18f, 15.58f, 18.29f, 15.29f)
                quadTo(18.58f, 15f, 19f, 15f)
                quadTo(19.43f, 15f, 19.71f, 15.29f)
                quadTo(20f, 15.58f, 20f, 16f)
                verticalLineTo(18f)
                quadTo(20f, 18.83f, 19.41f, 19.41f)
                quadTo(18.83f, 20f, 18f, 20f)
                close()
              }
            }
            .build()
        return _download!!
      }

    private var _download: ImageVector? = null

    // ===== home =====
    @Suppress("CheckReturnValue")
    public val Home: ImageVector
      get() {
        if (_home != null) {
          return _home!!
        }
        _home =
          ImageVector.Builder(
              name = "home",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(4f, 19f)
                verticalLineTo(10f)
                quadTo(4f, 9.52f, 4.21f, 9.1f)
                quadTo(4.43f, 8.67f, 4.8f, 8.4f)
                lineToRelative(6f, -4.5f)
                quadTo(11.33f, 3.5f, 12f, 3.5f)
                reflectiveQuadToRelative(1.2f, 0.4f)
                lineToRelative(6f, 4.5f)
                quadToRelative(0.38f, 0.28f, 0.59f, 0.7f)
                quadTo(20f, 9.52f, 20f, 10f)
                verticalLineToRelative(9f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(18f, 21f)
                horizontalLineTo(15f)
                quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
                quadTo(14f, 20.43f, 14f, 20f)
                verticalLineTo(15f)
                quadToRelative(0f, -0.43f, -0.29f, -0.71f)
                reflectiveQuadTo(13f, 14f)
                horizontalLineTo(11f)
                quadToRelative(-0.42f, 0f, -0.71f, 0.29f)
                reflectiveQuadTo(10f, 15f)
                verticalLineToRelative(5f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(9f, 21f)
                horizontalLineTo(6f)
                quadTo(5.18f, 21f, 4.59f, 20.41f)
                reflectiveQuadTo(4f, 19f)
                close()
              }
            }
            .build()
        return _home!!
      }

    private var _home: ImageVector? = null

    // ===== settings =====
    @Suppress("CheckReturnValue")
    public val Settings: ImageVector
      get() {
        if (_settings != null) {
          return _settings!!
        }
        _settings =
          ImageVector.Builder(
              name = "settings",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(10.83f, 22f)
                quadTo(10.15f, 22f, 9.66f, 21.55f)
                reflectiveQuadTo(9.08f, 20.45f)
                lineTo(8.85f, 18.8f)
                quadTo(8.53f, 18.68f, 8.24f, 18.5f)
                reflectiveQuadTo(7.68f, 18.13f)
                lineTo(6.13f, 18.77f)
                quadTo(5.5f, 19.05f, 4.88f, 18.83f)
                reflectiveQuadTo(3.9f, 18.02f)
                lineTo(2.73f, 15.98f)
                quadTo(2.38f, 15.4f, 2.53f, 14.75f)
                reflectiveQuadTo(3.2f, 13.68f)
                lineToRelative(1.33f, -1f)
                quadTo(4.5f, 12.5f, 4.5f, 12.34f)
                quadToRelative(0f, -0.16f, 0f, -0.34f)
                reflectiveQuadToRelative(0f, -0.34f)
                reflectiveQuadTo(4.53f, 11.33f)
                lineToRelative(-1.33f, -1f)
                quadTo(2.68f, 9.9f, 2.53f, 9.25f)
                reflectiveQuadTo(2.73f, 8.02f)
                lineTo(3.9f, 5.97f)
                quadTo(4.25f, 5.4f, 4.88f, 5.18f)
                reflectiveQuadTo(6.13f, 5.22f)
                lineTo(7.68f, 5.88f)
                quadTo(7.95f, 5.68f, 8.25f, 5.5f)
                reflectiveQuadTo(8.85f, 5.2f)
                lineTo(9.08f, 3.55f)
                quadTo(9.18f, 2.9f, 9.66f, 2.45f)
                reflectiveQuadTo(10.83f, 2f)
                horizontalLineToRelative(2.35f)
                quadToRelative(0.68f, 0f, 1.16f, 0.45f)
                reflectiveQuadToRelative(0.59f, 1.1f)
                lineTo(15.15f, 5.2f)
                quadToRelative(0.33f, 0.13f, 0.61f, 0.3f)
                reflectiveQuadToRelative(0.56f, 0.38f)
                lineTo(17.88f, 5.22f)
                quadTo(18.5f, 4.95f, 19.13f, 5.18f)
                reflectiveQuadToRelative(0.98f, 0.8f)
                lineToRelative(1.18f, 2.05f)
                quadToRelative(0.35f, 0.58f, 0.2f, 1.23f)
                reflectiveQuadTo(20.8f, 10.33f)
                lineToRelative(-1.32f, 1f)
                quadToRelative(0.02f, 0.18f, 0.02f, 0.34f)
                reflectiveQuadToRelative(0f, 0.34f)
                reflectiveQuadToRelative(0f, 0.34f)
                reflectiveQuadToRelative(-0.05f, 0.34f)
                lineToRelative(1.32f, 1f)
                quadToRelative(0.52f, 0.43f, 0.68f, 1.08f)
                reflectiveQuadToRelative(-0.2f, 1.22f)
                lineToRelative(-1.2f, 2.05f)
                quadToRelative(-0.35f, 0.58f, -0.98f, 0.8f)
                reflectiveQuadTo(17.83f, 18.77f)
                lineToRelative(-1.5f, -0.65f)
                quadToRelative(-0.27f, 0.2f, -0.57f, 0.38f)
                reflectiveQuadToRelative(-0.6f, 0.3f)
                lineToRelative(-0.22f, 1.65f)
                quadToRelative(-0.1f, 0.65f, -0.59f, 1.1f)
                reflectiveQuadTo(13.18f, 22f)
                horizontalLineTo(10.83f)
                close()
                moveToRelative(1.22f, -6.5f)
                quadToRelative(1.45f, 0f, 2.47f, -1.03f)
                reflectiveQuadTo(15.55f, 12f)
                reflectiveQuadTo(14.53f, 9.52f)
                reflectiveQuadTo(12.05f, 8.5f)
                quadToRelative(-1.47f, 0f, -2.49f, 1.02f)
                reflectiveQuadTo(8.55f, 12f)
                reflectiveQuadToRelative(1.01f, 2.47f)
                reflectiveQuadToRelative(2.49f, 1.03f)
                close()
              }
            }
            .build()
        return _settings!!
      }

    private var _settings: ImageVector? = null

    // ===== devices =====
    @Suppress("CheckReturnValue")
    public val Devices: ImageVector
      get() {
        if (_devices != null) {
          return _devices!!
        }
        _devices =
          ImageVector.Builder(
              name = "devices",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(11f, 20f)
                horizontalLineTo(3f)
                quadTo(2.58f, 20f, 2.29f, 19.71f)
                quadTo(2f, 19.43f, 2f, 19f)
                reflectiveQuadTo(2.29f, 18.29f)
                reflectiveQuadTo(3f, 18f)
                horizontalLineToRelative(8f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(12f, 19f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(11f, 20f)
                close()
                moveTo(5f, 17f)
                quadTo(4.18f, 17f, 3.59f, 16.41f)
                reflectiveQuadTo(3f, 15f)
                verticalLineTo(6f)
                quadTo(3f, 5.18f, 3.59f, 4.59f)
                reflectiveQuadTo(5f, 4f)
                horizontalLineTo(19f)
                quadToRelative(0.83f, 0f, 1.41f, 0.59f)
                quadTo(21f, 5.18f, 21f, 6f)
                horizontalLineTo(15.5f)
                quadTo(14.05f, 6f, 13.03f, 7.02f)
                reflectiveQuadTo(12f, 9.5f)
                verticalLineTo(16f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(11f, 17f)
                horizontalLineTo(5f)
                close()
                moveToRelative(10.5f, 3f)
                quadToRelative(-0.63f, 0f, -1.06f, -0.44f)
                reflectiveQuadTo(14f, 18.5f)
                verticalLineToRelative(-9f)
                quadTo(14f, 8.88f, 14.44f, 8.44f)
                reflectiveQuadTo(15.5f, 8f)
                horizontalLineToRelative(5f)
                quadToRelative(0.63f, 0f, 1.06f, 0.44f)
                reflectiveQuadTo(22f, 9.5f)
                verticalLineToRelative(9f)
                quadToRelative(0f, 0.63f, -0.44f, 1.06f)
                reflectiveQuadTo(20.5f, 20f)
                horizontalLineToRelative(-5f)
                close()
                moveTo(18f, 12.5f)
                quadToRelative(0.32f, 0f, 0.54f, -0.23f)
                reflectiveQuadToRelative(0.21f, -0.52f)
                quadToRelative(0f, -0.33f, -0.21f, -0.54f)
                reflectiveQuadTo(18f, 11f)
                quadToRelative(-0.3f, 0f, -0.52f, 0.21f)
                quadToRelative(-0.23f, 0.21f, -0.23f, 0.54f)
                quadToRelative(0f, 0.3f, 0.23f, 0.52f)
                reflectiveQuadTo(18f, 12.5f)
                close()
              }
            }
            .build()
        return _devices!!
      }

    private var _devices: ImageVector? = null

    // ===== compare_arrows =====
    @Suppress("CheckReturnValue")
    public val CompareArrows: ImageVector
      get() {
        if (_compare_arrows != null) {
          return _compare_arrows!!
        }
        _compare_arrows =
          ImageVector.Builder(
              name = "compare_arrows",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9.18f, 16f)
                horizontalLineTo(3f)
                quadTo(2.58f, 16f, 2.29f, 15.71f)
                reflectiveQuadTo(2f, 15f)
                reflectiveQuadTo(2.29f, 14.29f)
                reflectiveQuadTo(3f, 14f)
                horizontalLineTo(9.18f)
                lineTo(7.3f, 12.13f)
                quadTo(7.03f, 11.85f, 7.03f, 11.44f)
                quadToRelative(0f, -0.41f, 0.28f, -0.71f)
                quadToRelative(0.3f, -0.3f, 0.71f, -0.3f)
                reflectiveQuadToRelative(0.71f, 0.3f)
                lineTo(12.3f, 14.3f)
                quadToRelative(0.15f, 0.15f, 0.21f, 0.33f)
                reflectiveQuadTo(12.58f, 15f)
                reflectiveQuadToRelative(-0.06f, 0.38f)
                reflectiveQuadTo(12.3f, 15.7f)
                lineTo(8.7f, 19.3f)
                quadTo(8.4f, 19.6f, 8f, 19.59f)
                quadTo(7.6f, 19.58f, 7.3f, 19.27f)
                quadTo(7.03f, 18.98f, 7.01f, 18.58f)
                quadTo(7f, 18.18f, 7.3f, 17.88f)
                lineTo(9.18f, 16f)
                close()
                moveToRelative(5.65f, -6f)
                lineToRelative(1.87f, 1.88f)
                quadToRelative(0.28f, 0.27f, 0.28f, 0.69f)
                reflectiveQuadTo(16.7f, 13.27f)
                quadToRelative(-0.3f, 0.3f, -0.71f, 0.3f)
                reflectiveQuadToRelative(-0.71f, -0.3f)
                lineTo(11.7f, 9.7f)
                quadTo(11.55f, 9.55f, 11.49f, 9.38f)
                reflectiveQuadTo(11.43f, 9f)
                reflectiveQuadTo(11.49f, 8.63f)
                reflectiveQuadTo(11.7f, 8.3f)
                lineTo(15.3f, 4.7f)
                quadTo(15.6f, 4.4f, 16f, 4.41f)
                reflectiveQuadToRelative(0.7f, 0.31f)
                quadToRelative(0.28f, 0.3f, 0.29f, 0.7f)
                quadTo(17f, 5.82f, 16.7f, 6.13f)
                lineTo(14.83f, 8f)
                horizontalLineTo(21f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(22f, 9f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(21f, 10f)
                horizontalLineTo(14.83f)
                close()
              }
            }
            .build()
        return _compare_arrows!!
      }

    private var _compare_arrows: ImageVector? = null

    // ===== add =====
    @Suppress("CheckReturnValue")
    public val Add: ImageVector
      get() {
        if (_add != null) {
          return _add!!
        }
        _add =
          ImageVector.Builder(
              name = "add",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(11f, 13f)
                horizontalLineTo(6f)
                quadTo(5.58f, 13f, 5.29f, 12.71f)
                quadTo(5f, 12.43f, 5f, 12f)
                reflectiveQuadTo(5.29f, 11.29f)
                reflectiveQuadTo(6f, 11f)
                horizontalLineToRelative(5f)
                verticalLineTo(6f)
                quadTo(11f, 5.57f, 11.29f, 5.29f)
                reflectiveQuadTo(12f, 5f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(13f, 6f)
                verticalLineToRelative(5f)
                horizontalLineToRelative(5f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(19f, 12f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(18f, 13f)
                horizontalLineTo(13f)
                verticalLineToRelative(5f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(12f, 19f)
                reflectiveQuadTo(11.29f, 18.71f)
                quadTo(11f, 18.43f, 11f, 18f)
                verticalLineTo(13f)
                close()
              }
            }
            .build()
        return _add!!
      }

    private var _add: ImageVector? = null

    // ===== tune =====
    @Suppress("CheckReturnValue")
    public val Tune: ImageVector
      get() {
        if (_tune != null) {
          return _tune!!
        }
        _tune =
          ImageVector.Builder(
              name = "tune",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(11.29f, 20.71f)
                quadTo(11f, 20.43f, 11f, 20f)
                verticalLineTo(16f)
                quadToRelative(0f, -0.43f, 0.29f, -0.71f)
                reflectiveQuadTo(12f, 15f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(13f, 16f)
                verticalLineToRelative(1f)
                horizontalLineToRelative(7f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 18f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(20f, 19f)
                horizontalLineTo(13f)
                verticalLineToRelative(1f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(12f, 21f)
                reflectiveQuadTo(11.29f, 20.71f)
                close()
                moveTo(4f, 19f)
                quadTo(3.58f, 19f, 3.29f, 18.71f)
                quadTo(3f, 18.43f, 3f, 18f)
                reflectiveQuadTo(3.29f, 17.29f)
                reflectiveQuadTo(4f, 17f)
                horizontalLineTo(8f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(9f, 18f)
                reflectiveQuadTo(8.71f, 18.71f)
                reflectiveQuadTo(8f, 19f)
                horizontalLineTo(4f)
                close()
                moveTo(7.29f, 14.71f)
                quadTo(7f, 14.43f, 7f, 14f)
                verticalLineTo(13f)
                horizontalLineTo(4f)
                quadTo(3.58f, 13f, 3.29f, 12.71f)
                quadTo(3f, 12.43f, 3f, 12f)
                reflectiveQuadTo(3.29f, 11.29f)
                reflectiveQuadTo(4f, 11f)
                horizontalLineTo(7f)
                verticalLineTo(10f)
                quadTo(7f, 9.57f, 7.29f, 9.29f)
                reflectiveQuadTo(8f, 9f)
                reflectiveQuadTo(8.71f, 9.29f)
                reflectiveQuadTo(9f, 10f)
                verticalLineToRelative(4f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(8f, 15f)
                quadTo(7.58f, 15f, 7.29f, 14.71f)
                close()
                moveTo(12f, 13f)
                quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
                quadTo(11f, 12.43f, 11f, 12f)
                reflectiveQuadToRelative(0.29f, -0.71f)
                reflectiveQuadTo(12f, 11f)
                horizontalLineToRelative(8f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 12f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(20f, 13f)
                horizontalLineTo(12f)
                close()
                moveTo(15.29f, 8.71f)
                quadTo(15f, 8.42f, 15f, 8f)
                verticalLineTo(4f)
                quadTo(15f, 3.57f, 15.29f, 3.29f)
                reflectiveQuadTo(16f, 3f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(17f, 4f)
                verticalLineTo(5f)
                horizontalLineToRelative(3f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 6f)
                reflectiveQuadTo(20.71f, 6.71f)
                reflectiveQuadTo(20f, 7f)
                horizontalLineTo(17f)
                verticalLineTo(8f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(16f, 9f)
                reflectiveQuadTo(15.29f, 8.71f)
                close()
                moveTo(4f, 7f)
                quadTo(3.58f, 7f, 3.29f, 6.71f)
                quadTo(3f, 6.43f, 3f, 6f)
                reflectiveQuadTo(3.29f, 5.29f)
                reflectiveQuadTo(4f, 5f)
                horizontalLineToRelative(8f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(13f, 6f)
                reflectiveQuadTo(12.71f, 6.71f)
                reflectiveQuadTo(12f, 7f)
                horizontalLineTo(4f)
                close()
              }
            }
            .build()
        return _tune!!
      }

    private var _tune: ImageVector? = null

    // ===== today =====
    @Suppress("CheckReturnValue")
    public val Today: ImageVector
      get() {
        if (_today != null) {
          return _today!!
        }
        _today =
          ImageVector.Builder(
              name = "today",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(7.23f, 15.78f)
                quadTo(6.5f, 15.05f, 6.5f, 14f)
                reflectiveQuadTo(7.23f, 12.23f)
                reflectiveQuadTo(9f, 11.5f)
                reflectiveQuadToRelative(1.78f, 0.72f)
                reflectiveQuadTo(11.5f, 14f)
                reflectiveQuadToRelative(-0.72f, 1.78f)
                reflectiveQuadTo(9f, 16.5f)
                reflectiveQuadTo(7.23f, 15.78f)
                close()
                moveTo(5f, 22f)
                quadTo(4.18f, 22f, 3.59f, 21.41f)
                reflectiveQuadTo(3f, 20f)
                verticalLineTo(6f)
                quadTo(3f, 5.18f, 3.59f, 4.59f)
                reflectiveQuadTo(5f, 4f)
                horizontalLineTo(6f)
                verticalLineTo(3f)
                quadTo(6f, 2.57f, 6.29f, 2.29f)
                reflectiveQuadTo(7f, 2f)
                reflectiveQuadTo(7.71f, 2.29f)
                reflectiveQuadTo(8f, 3f)
                verticalLineTo(4f)
                horizontalLineToRelative(8f)
                verticalLineTo(3f)
                quadTo(16f, 2.57f, 16.29f, 2.29f)
                reflectiveQuadTo(17f, 2f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(18f, 3f)
                verticalLineTo(4f)
                horizontalLineToRelative(1f)
                quadToRelative(0.83f, 0f, 1.41f, 0.59f)
                quadTo(21f, 5.18f, 21f, 6f)
                verticalLineTo(20f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(19f, 22f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 20f)
                horizontalLineTo(19f)
                verticalLineTo(10f)
                horizontalLineTo(5f)
                verticalLineTo(20f)
                close()
              }
            }
            .build()
        return _today!!
      }

    private var _today: ImageVector? = null

    // ===== filter_list =====
    @Suppress("CheckReturnValue")
    public val FilterList: ImageVector
      get() {
        if (_filter_list != null) {
          return _filter_list!!
        }
        _filter_list =
          ImageVector.Builder(
              name = "filter_list",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(11f, 18f)
                quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
                quadTo(10f, 17.43f, 10f, 17f)
                reflectiveQuadToRelative(0.29f, -0.71f)
                reflectiveQuadTo(11f, 16f)
                horizontalLineToRelative(2f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(14f, 17f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(13f, 18f)
                horizontalLineTo(11f)
                close()
                moveTo(7f, 13f)
                quadTo(6.58f, 13f, 6.29f, 12.71f)
                quadTo(6f, 12.43f, 6f, 12f)
                reflectiveQuadTo(6.29f, 11.29f)
                reflectiveQuadTo(7f, 11f)
                horizontalLineTo(17f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(18f, 12f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(17f, 13f)
                horizontalLineTo(7f)
                close()
                moveTo(4f, 8f)
                quadTo(3.58f, 8f, 3.29f, 7.71f)
                quadTo(3f, 7.43f, 3f, 7f)
                reflectiveQuadTo(3.29f, 6.29f)
                reflectiveQuadTo(4f, 6f)
                horizontalLineTo(20f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 7f)
                reflectiveQuadTo(20.71f, 7.71f)
                reflectiveQuadTo(20f, 8f)
                horizontalLineTo(4f)
                close()
              }
            }
            .build()
        return _filter_list!!
      }

    private var _filter_list: ImageVector? = null

    // ===== arrow_back =====
    @Suppress("CheckReturnValue")
    public val ArrowBack: ImageVector
      get() {
        if (_arrow_back != null) {
          return _arrow_back!!
        }
        _arrow_back =
          ImageVector.Builder(
              name = "arrow_back",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(7.83f, 13f)
                lineToRelative(4.9f, 4.9f)
                quadToRelative(0.3f, 0.3f, 0.29f, 0.7f)
                reflectiveQuadTo(12.7f, 19.3f)
                quadTo(12.4f, 19.58f, 12f, 19.59f)
                reflectiveQuadTo(11.3f, 19.3f)
                lineTo(4.7f, 12.7f)
                quadTo(4.55f, 12.55f, 4.49f, 12.38f)
                reflectiveQuadTo(4.43f, 12f)
                reflectiveQuadTo(4.49f, 11.63f)
                reflectiveQuadTo(4.7f, 11.3f)
                lineTo(11.3f, 4.7f)
                quadTo(11.58f, 4.42f, 11.99f, 4.42f)
                reflectiveQuadTo(12.7f, 4.7f)
                quadTo(13f, 5f, 13f, 5.41f)
                reflectiveQuadTo(12.7f, 6.13f)
                lineTo(7.83f, 11f)
                horizontalLineTo(19f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(20f, 12f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(19f, 13f)
                horizontalLineTo(7.83f)
                close()
              }
            }
            .build()
        return _arrow_back!!
      }

    private var _arrow_back: ImageVector? = null

    // ===== restart_alt =====
    @Suppress("CheckReturnValue")
    public val RestartAlt: ImageVector
      get() {
        if (_restart_alt != null) {
          return _restart_alt!!
        }
        _restart_alt =
          ImageVector.Builder(
              name = "restart_alt",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9.83f, 20.7f)
                quadTo(7.25f, 19.98f, 5.63f, 17.86f)
                reflectiveQuadTo(4f, 13f)
                quadTo(4f, 11.58f, 4.48f, 10.29f)
                reflectiveQuadTo(5.83f, 7.93f)
                quadTo(6.1f, 7.63f, 6.5f, 7.61f)
                reflectiveQuadTo(7.23f, 7.93f)
                quadTo(7.5f, 8.2f, 7.51f, 8.6f)
                reflectiveQuadTo(7.25f, 9.35f)
                quadToRelative(-0.6f, 0.78f, -0.92f, 1.7f)
                quadTo(6f, 11.98f, 6f, 13f)
                quadToRelative(0f, 2.03f, 1.19f, 3.61f)
                reflectiveQuadToRelative(3.06f, 2.16f)
                quadToRelative(0.33f, 0.1f, 0.54f, 0.38f)
                quadTo(11f, 19.43f, 11f, 19.75f)
                quadToRelative(0f, 0.5f, -0.35f, 0.79f)
                reflectiveQuadTo(9.83f, 20.7f)
                close()
                moveToRelative(4.35f, 0f)
                quadTo(13.7f, 20.83f, 13.35f, 20.53f)
                quadTo(13f, 20.23f, 13f, 19.73f)
                quadToRelative(0f, -0.3f, 0.21f, -0.58f)
                quadToRelative(0.21f, -0.27f, 0.54f, -0.38f)
                quadToRelative(1.88f, -0.6f, 3.06f, -2.17f)
                reflectiveQuadTo(18f, 13f)
                quadTo(18f, 10.5f, 16.25f, 8.75f)
                reflectiveQuadTo(12f, 7f)
                horizontalLineTo(11.93f)
                lineToRelative(0.4f, 0.4f)
                quadTo(12.6f, 7.68f, 12.6f, 8.1f)
                reflectiveQuadTo(12.33f, 8.8f)
                reflectiveQuadToRelative(-0.7f, 0.28f)
                reflectiveQuadTo(10.93f, 8.8f)
                lineTo(8.83f, 6.7f)
                quadTo(8.68f, 6.55f, 8.61f, 6.38f)
                reflectiveQuadTo(8.55f, 6f)
                reflectiveQuadTo(8.61f, 5.63f)
                reflectiveQuadTo(8.83f, 5.3f)
                lineToRelative(2.1f, -2.1f)
                quadTo(11.2f, 2.92f, 11.63f, 2.92f)
                reflectiveQuadToRelative(0.7f, 0.28f)
                quadTo(12.6f, 3.47f, 12.6f, 3.9f)
                reflectiveQuadTo(12.33f, 4.6f)
                lineTo(11.93f, 5f)
                horizontalLineTo(12f)
                quadToRelative(3.35f, 0f, 5.68f, 2.32f)
                reflectiveQuadTo(20f, 13f)
                quadToRelative(0f, 2.72f, -1.63f, 4.85f)
                reflectiveQuadToRelative(-4.2f, 2.85f)
                close()
              }
            }
            .build()
        return _restart_alt!!
      }

    private var _restart_alt: ImageVector? = null

    // ===== dark_mode =====
    @Suppress("CheckReturnValue")
    public val DarkMode: ImageVector
      get() {
        if (_dark_mode != null) {
          return _dark_mode!!
        }
        _dark_mode =
          ImageVector.Builder(
              name = "dark_mode",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 21f)
                quadTo(8.23f, 21f, 5.61f, 18.39f)
                quadTo(3f, 15.78f, 3f, 12f)
                quadTo(3f, 8.55f, 5.25f, 6.01f)
                reflectiveQuadTo(11f, 3.05f)
                quadTo(11.33f, 3f, 11.58f, 3.14f)
                reflectiveQuadToRelative(0.4f, 0.36f)
                quadToRelative(0.15f, 0.22f, 0.16f, 0.52f)
                reflectiveQuadTo(11.95f, 4.6f)
                quadTo(11.53f, 5.25f, 11.31f, 5.97f)
                reflectiveQuadTo(11.1f, 7.5f)
                quadToRelative(0f, 2.25f, 1.57f, 3.82f)
                reflectiveQuadTo(16.5f, 12.9f)
                quadToRelative(0.78f, 0f, 1.54f, -0.22f)
                reflectiveQuadTo(19.4f, 12.05f)
                quadToRelative(0.27f, -0.17f, 0.56f, -0.16f)
                reflectiveQuadToRelative(0.51f, 0.14f)
                quadToRelative(0.25f, 0.13f, 0.39f, 0.38f)
                reflectiveQuadTo(20.95f, 13f)
                quadToRelative(-0.35f, 3.45f, -2.94f, 5.73f)
                quadTo(15.43f, 21f, 12f, 21f)
                close()
              }
            }
            .build()
        return _dark_mode!!
      }

    private var _dark_mode: ImageVector? = null

    // ===== palette =====
    @Suppress("CheckReturnValue")
    public val Palette: ImageVector
      get() {
        if (_palette != null) {
          return _palette!!
        }
        _palette =
          ImageVector.Builder(
              name = "palette",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 22f)
                quadTo(9.95f, 22f, 8.13f, 21.21f)
                quadTo(6.3f, 20.43f, 4.94f, 19.06f)
                quadTo(3.58f, 17.7f, 2.79f, 15.88f)
                reflectiveQuadTo(2f, 12f)
                quadTo(2f, 9.92f, 2.81f, 8.1f)
                quadTo(3.63f, 6.27f, 5.01f, 4.93f)
                quadTo(6.4f, 3.57f, 8.25f, 2.79f)
                reflectiveQuadTo(12.2f, 2f)
                quadToRelative(2f, 0f, 3.78f, 0.69f)
                reflectiveQuadToRelative(3.11f, 1.9f)
                reflectiveQuadToRelative(2.13f, 2.88f)
                quadTo(22f, 9.13f, 22f, 11.05f)
                quadToRelative(0f, 2.88f, -1.75f, 4.41f)
                reflectiveQuadTo(16f, 17f)
                horizontalLineTo(14.15f)
                quadToRelative(-0.22f, 0f, -0.31f, 0.13f)
                reflectiveQuadTo(13.75f, 17.4f)
                quadToRelative(0f, 0.3f, 0.38f, 0.86f)
                reflectiveQuadToRelative(0.38f, 1.29f)
                quadToRelative(0f, 1.25f, -0.69f, 1.85f)
                reflectiveQuadTo(12f, 22f)
                close()
                moveTo(7.58f, 12.58f)
                quadTo(8f, 12.15f, 8f, 11.5f)
                reflectiveQuadTo(7.58f, 10.43f)
                reflectiveQuadTo(6.5f, 10f)
                reflectiveQuadTo(5.43f, 10.43f)
                reflectiveQuadTo(5f, 11.5f)
                reflectiveQuadToRelative(0.43f, 1.07f)
                reflectiveQuadTo(6.5f, 13f)
                reflectiveQuadTo(7.58f, 12.58f)
                close()
                moveToRelative(3f, -4f)
                quadTo(11f, 8.15f, 11f, 7.5f)
                reflectiveQuadTo(10.58f, 6.43f)
                reflectiveQuadTo(9.5f, 6f)
                reflectiveQuadTo(8.43f, 6.43f)
                reflectiveQuadTo(8f, 7.5f)
                reflectiveQuadTo(8.43f, 8.57f)
                reflectiveQuadTo(9.5f, 9f)
                reflectiveQuadTo(10.58f, 8.57f)
                close()
                moveToRelative(5f, 0f)
                quadTo(16f, 8.15f, 16f, 7.5f)
                reflectiveQuadTo(15.58f, 6.43f)
                reflectiveQuadTo(14.5f, 6f)
                reflectiveQuadTo(13.43f, 6.43f)
                reflectiveQuadTo(13f, 7.5f)
                reflectiveQuadToRelative(0.43f, 1.07f)
                reflectiveQuadTo(14.5f, 9f)
                reflectiveQuadTo(15.58f, 8.57f)
                close()
                moveToRelative(3f, 4f)
                quadTo(19f, 12.15f, 19f, 11.5f)
                reflectiveQuadTo(18.58f, 10.43f)
                reflectiveQuadTo(17.5f, 10f)
                reflectiveQuadToRelative(-1.07f, 0.42f)
                reflectiveQuadTo(16f, 11.5f)
                reflectiveQuadToRelative(0.43f, 1.07f)
                reflectiveQuadTo(17.5f, 13f)
                reflectiveQuadToRelative(1.07f, -0.43f)
                close()
              }
            }
            .build()
        return _palette!!
      }

    private var _palette: ImageVector? = null

    // ===== edit_calendar =====
    @Suppress("CheckReturnValue")
    public val EditCalendar: ImageVector
      get() {
        if (_edit_calendar != null) {
          return _edit_calendar!!
        }
        _edit_calendar =
          ImageVector.Builder(
              name = "edit_calendar",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(5f, 22f)
                quadTo(4.18f, 22f, 3.59f, 21.41f)
                reflectiveQuadTo(3f, 20f)
                verticalLineTo(6f)
                quadTo(3f, 5.18f, 3.59f, 4.59f)
                reflectiveQuadTo(5f, 4f)
                horizontalLineTo(6f)
                verticalLineTo(3f)
                quadTo(6f, 2.57f, 6.29f, 2.29f)
                reflectiveQuadTo(7f, 2f)
                reflectiveQuadTo(7.71f, 2.29f)
                reflectiveQuadTo(8f, 3f)
                verticalLineTo(4f)
                horizontalLineToRelative(8f)
                verticalLineTo(3f)
                quadTo(16f, 2.57f, 16.29f, 2.29f)
                reflectiveQuadTo(17f, 2f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(18f, 3f)
                verticalLineTo(4f)
                horizontalLineToRelative(1f)
                quadToRelative(0.83f, 0f, 1.41f, 0.59f)
                quadTo(21f, 5.18f, 21f, 6f)
                verticalLineToRelative(4.02f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(20f, 11.02f)
                reflectiveQuadTo(19.29f, 10.74f)
                reflectiveQuadTo(19f, 10.02f)
                verticalLineTo(10f)
                horizontalLineTo(5f)
                verticalLineTo(20f)
                horizontalLineToRelative(6f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(12f, 21f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(11f, 22f)
                horizontalLineTo(5f)
                close()
                moveToRelative(9f, -1f)
                verticalLineTo(19.35f)
                quadToRelative(0f, -0.2f, 0.08f, -0.39f)
                reflectiveQuadTo(14.3f, 18.63f)
                lineToRelative(5.23f, -5.2f)
                quadToRelative(0.22f, -0.22f, 0.5f, -0.32f)
                reflectiveQuadTo(20.58f, 13f)
                quadToRelative(0.3f, 0f, 0.57f, 0.11f)
                quadToRelative(0.27f, 0.11f, 0.5f, 0.34f)
                lineToRelative(0.93f, 0.93f)
                quadToRelative(0.2f, 0.22f, 0.31f, 0.5f)
                reflectiveQuadTo(23f, 15.43f)
                reflectiveQuadToRelative(-0.1f, 0.56f)
                reflectiveQuadTo(22.58f, 16.5f)
                lineToRelative(-5.2f, 5.2f)
                quadToRelative(-0.15f, 0.15f, -0.34f, 0.23f)
                reflectiveQuadTo(16.65f, 22f)
                horizontalLineTo(15f)
                quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
                quadTo(14f, 21.43f, 14f, 21f)
                close()
                moveToRelative(6.58f, -4.6f)
                lineTo(21.5f, 15.43f)
                lineTo(20.58f, 14.5f)
                lineToRelative(-0.95f, 0.95f)
                lineToRelative(0.95f, 0.95f)
                close()
              }
            }
            .build()
        return _edit_calendar!!
      }

    private var _edit_calendar: ImageVector? = null

    // ===== gemini_sparkle (symmetric rounded 4-point star, monochrome tintable) =====
    @Suppress("CheckReturnValue")
    public val GeminiSparkle: ImageVector
      get() {
        if (_gemini_sparkle != null) {
          return _gemini_sparkle!!
        }
        _gemini_sparkle =
          ImageVector.Builder(
              name = "gemini_sparkle",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(11.70f, 2.65f)
                quadTo(12.00f, 1.45f, 12.30f, 2.65f)
                curveTo(13.74f, 8.41f, 15.59f, 10.26f, 21.35f, 11.70f)
                quadTo(22.55f, 12.00f, 21.35f, 12.30f)
                curveTo(15.59f, 13.74f, 13.74f, 15.59f, 12.30f, 21.35f)
                quadTo(12.00f, 22.55f, 11.70f, 21.35f)
                curveTo(10.26f, 15.59f, 8.41f, 13.74f, 2.65f, 12.30f)
                quadTo(1.45f, 12.00f, 2.65f, 11.70f)
                curveTo(8.41f, 10.26f, 10.26f, 8.41f, 11.70f, 2.65f)
                close()
              }
            }
            .build()
        return _gemini_sparkle!!
      }

    private var _gemini_sparkle: ImageVector? = null

    // ===== vibration =====
    @Suppress("CheckReturnValue")
    public val Vibration: ImageVector
      get() {
        if (_vibration != null) {
          return _vibration!!
        }
        _vibration =
          ImageVector.Builder(
              name = "vibration",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(8f, 21f)
                quadTo(7.18f, 21f, 6.59f, 20.41f)
                reflectiveQuadTo(6f, 19f)
                verticalLineTo(5f)
                quadTo(6f, 4.17f, 6.59f, 3.59f)
                reflectiveQuadTo(8f, 3f)
                horizontalLineToRelative(8f)
                quadToRelative(0.82f, 0f, 1.41f, 0.59f)
                reflectiveQuadTo(18f, 5f)
                verticalLineTo(19f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(16f, 21f)
                horizontalLineTo(8f)
                close()
                moveTo(12.71f, 7.71f)
                quadTo(13f, 7.43f, 13f, 7f)
                reflectiveQuadTo(12.71f, 6.29f)
                reflectiveQuadTo(12f, 6f)
                reflectiveQuadTo(11.29f, 6.29f)
                reflectiveQuadTo(11f, 7f)
                reflectiveQuadToRelative(0.29f, 0.71f)
                reflectiveQuadTo(12f, 8f)
                reflectiveQuadTo(12.71f, 7.71f)
                close()
                moveTo(0f, 14f)
                verticalLineTo(10f)
                quadTo(0f, 9.57f, 0.29f, 9.29f)
                reflectiveQuadTo(1f, 9f)
                quadTo(1.43f, 9f, 1.71f, 9.29f)
                reflectiveQuadTo(2f, 10f)
                verticalLineToRelative(4f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(1f, 15f)
                quadTo(0.58f, 15f, 0.29f, 14.71f)
                reflectiveQuadTo(0f, 14f)
                close()
                moveToRelative(3f, 2f)
                verticalLineTo(8f)
                quadTo(3f, 7.57f, 3.29f, 7.29f)
                reflectiveQuadTo(4f, 7f)
                reflectiveQuadTo(4.71f, 7.29f)
                reflectiveQuadTo(5f, 8f)
                verticalLineToRelative(8f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(4f, 17f)
                reflectiveQuadTo(3.29f, 16.71f)
                quadTo(3f, 16.43f, 3f, 16f)
                close()
                moveTo(22f, 14f)
                verticalLineTo(10f)
                quadTo(22f, 9.57f, 22.29f, 9.29f)
                reflectiveQuadTo(23f, 9f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(24f, 10f)
                verticalLineToRelative(4f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(23f, 15f)
                reflectiveQuadTo(22.29f, 14.71f)
                reflectiveQuadTo(22f, 14f)
                close()
                moveToRelative(-3f, 2f)
                verticalLineTo(8f)
                quadTo(19f, 7.57f, 19.29f, 7.29f)
                reflectiveQuadTo(20f, 7f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 8f)
                verticalLineToRelative(8f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(20f, 17f)
                reflectiveQuadTo(19.29f, 16.71f)
                quadTo(19f, 16.43f, 19f, 16f)
                close()
              }
            }
            .build()
        return _vibration!!
      }

    private var _vibration: ImageVector? = null

    // ===== animation =====
    @Suppress("CheckReturnValue")
    public val Animation: ImageVector
      get() {
        if (_animation != null) {
          return _animation!!
        }
        _animation =
          ImageVector.Builder(
              name = "animation",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9f, 22f)
                quadTo(7.55f, 22f, 6.28f, 21.45f)
                reflectiveQuadTo(4.05f, 19.95f)
                reflectiveQuadTo(2.55f, 17.73f)
                reflectiveQuadTo(2f, 15f)
                quadTo(2f, 12.98f, 3.05f, 11.3f)
                quadTo(4.1f, 9.63f, 5.8f, 8.75f)
                quadTo(6.3f, 7.77f, 7.04f, 7.04f)
                reflectiveQuadTo(8.75f, 5.8f)
                quadTo(9.58f, 4.1f, 11.28f, 3.05f)
                reflectiveQuadTo(15f, 2f)
                quadToRelative(1.45f, 0f, 2.73f, 0.55f)
                reflectiveQuadToRelative(2.23f, 1.5f)
                reflectiveQuadToRelative(1.5f, 2.23f)
                reflectiveQuadTo(22f, 9f)
                quadToRelative(0f, 2.13f, -1.05f, 3.75f)
                reflectiveQuadToRelative(-2.75f, 2.5f)
                quadToRelative(-0.5f, 0.98f, -1.24f, 1.71f)
                reflectiveQuadTo(15.25f, 18.2f)
                quadToRelative(-0.88f, 1.7f, -2.55f, 2.75f)
                reflectiveQuadTo(9f, 22f)
                close()
                moveTo(9f, 20f)
                quadToRelative(0.83f, 0f, 1.59f, -0.25f)
                reflectiveQuadTo(12f, 19f)
                quadTo(10.55f, 19f, 9.28f, 18.45f)
                reflectiveQuadTo(7.05f, 16.95f)
                reflectiveQuadTo(5.55f, 14.73f)
                reflectiveQuadTo(5f, 12f)
                quadTo(4.5f, 12.65f, 4.25f, 13.41f)
                reflectiveQuadTo(4f, 15f)
                quadToRelative(0f, 1.05f, 0.4f, 1.95f)
                reflectiveQuadToRelative(1.08f, 1.57f)
                reflectiveQuadTo(7.05f, 19.6f)
                reflectiveQuadTo(9f, 20f)
                close()
                moveToRelative(3f, -3f)
                quadToRelative(0.83f, 0f, 1.61f, -0.25f)
                reflectiveQuadTo(15.05f, 16f)
                quadTo(13.58f, 16f, 12.3f, 15.44f)
                reflectiveQuadTo(10.08f, 13.93f)
                quadTo(9.13f, 12.98f, 8.56f, 11.7f)
                reflectiveQuadTo(8f, 8.95f)
                quadTo(7.5f, 9.6f, 7.25f, 10.39f)
                reflectiveQuadTo(7f, 12f)
                quadToRelative(0f, 1.05f, 0.39f, 1.95f)
                reflectiveQuadToRelative(1.09f, 1.58f)
                quadToRelative(0.68f, 0.7f, 1.58f, 1.09f)
                reflectiveQuadTo(12f, 17f)
                close()
              }
            }
            .build()
        return _animation!!
      }

    private var _animation: ImageVector? = null

    // ===== key =====
    @Suppress("CheckReturnValue")
    public val Key: ImageVector
      get() {
        if (_key != null) {
          return _key!!
        }
        _key =
          ImageVector.Builder(
              name = "key",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(4.88f, 14.13f)
                quadTo(4f, 13.25f, 4f, 12f)
                reflectiveQuadTo(4.88f, 9.88f)
                reflectiveQuadTo(7f, 9f)
                reflectiveQuadTo(9.13f, 9.88f)
                reflectiveQuadTo(10f, 12f)
                reflectiveQuadTo(9.13f, 14.13f)
                reflectiveQuadTo(7f, 15f)
                reflectiveQuadTo(4.88f, 14.13f)
                close()
                moveTo(7f, 18f)
                quadToRelative(1.93f, 0f, 3.48f, -1.1f)
                reflectiveQuadTo(12.65f, 14f)
                horizontalLineTo(13f)
                lineToRelative(1.3f, 1.3f)
                quadToRelative(0.15f, 0.15f, 0.32f, 0.21f)
                reflectiveQuadTo(15f, 15.58f)
                reflectiveQuadToRelative(0.38f, -0.06f)
                reflectiveQuadTo(15.7f, 15.3f)
                lineTo(17f, 14f)
                lineToRelative(1.75f, 1.38f)
                quadToRelative(0.15f, 0.13f, 0.34f, 0.19f)
                reflectiveQuadToRelative(0.39f, 0.04f)
                reflectiveQuadToRelative(0.36f, -0.11f)
                reflectiveQuadToRelative(0.29f, -0.24f)
                lineToRelative(2.25f, -2.58f)
                quadToRelative(0.13f, -0.15f, 0.19f, -0.32f)
                reflectiveQuadToRelative(0.06f, -0.38f)
                quadToRelative(0f, -0.2f, -0.07f, -0.36f)
                reflectiveQuadToRelative(-0.2f, -0.29f)
                lineTo(21.33f, 10.3f)
                quadTo(21.18f, 10.15f, 20.99f, 10.07f)
                reflectiveQuadTo(20.6f, 10f)
                horizontalLineTo(12.65f)
                quadTo(12.05f, 8.3f, 10.54f, 7.15f)
                reflectiveQuadTo(7f, 6f)
                quadTo(4.5f, 6f, 2.75f, 7.75f)
                reflectiveQuadTo(1f, 12f)
                reflectiveQuadToRelative(1.75f, 4.25f)
                reflectiveQuadTo(7f, 18f)
                close()
              }
            }
            .build()
        return _key!!
      }

    private var _key: ImageVector? = null

    // ===== network_check =====
    @Suppress("CheckReturnValue")
    public val NetworkCheck: ImageVector
      get() {
        if (_network_check != null) {
          return _network_check!!
        }
        _network_check =
          ImageVector.Builder(
              name = "network_check",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(1.05f, 10.05f)
                quadTo(0.6f, 9.6f, 0.63f, 8.96f)
                reflectiveQuadTo(1.15f, 7.93f)
                quadTo(2.28f, 7.02f, 3.51f, 6.29f)
                reflectiveQuadTo(6.13f, 5.05f)
                reflectiveQuadTo(8.93f, 4.29f)
                reflectiveQuadTo(11.8f, 4f)
                quadToRelative(0.6f, 0f, 0.99f, 0.46f)
                quadToRelative(0.39f, 0.46f, 0.31f, 1.09f)
                reflectiveQuadTo(12.55f, 6.57f)
                reflectiveQuadTo(11.43f, 7f)
                quadTo(10.35f, 7.05f, 9.31f, 7.26f)
                quadTo(8.28f, 7.47f, 7.28f, 7.82f)
                quadTo(6.15f, 8.23f, 5.14f, 8.8f)
                quadTo(4.13f, 9.38f, 3.23f, 10.1f)
                quadTo(2.73f, 10.5f, 2.1f, 10.49f)
                quadTo(1.48f, 10.48f, 1.05f, 10.05f)
                close()
                moveToRelative(6.43f, 4.38f)
                quadTo(6.8f, 14.93f, 6.19f, 14.78f)
                quadTo(5.58f, 14.63f, 5.23f, 14.2f)
                reflectiveQuadToRelative(-0.35f, -1f)
                reflectiveQuadToRelative(0.5f, -0.97f)
                quadTo(6.18f, 11.6f, 7.09f, 11.16f)
                reflectiveQuadTo(8.95f, 10.45f)
                quadToRelative(0.7f, -0.2f, 1.17f, 0.14f)
                quadToRelative(0.48f, 0.34f, 0.65f, 0.86f)
                reflectiveQuadToRelative(-0.04f, 1.07f)
                quadTo(10.53f, 13.08f, 9.8f, 13.3f)
                quadTo(9.18f, 13.5f, 8.59f, 13.77f)
                reflectiveQuadTo(7.48f, 14.43f)
                close()
                moveToRelative(3.83f, 5.43f)
                quadTo(10.5f, 19.58f, 10.13f, 18.79f)
                reflectiveQuadTo(10.1f, 17.3f)
                lineToRelative(6f, -12.2f)
                quadTo(16.2f, 4.9f, 16.39f, 4.84f)
                reflectiveQuadTo(16.8f, 4.85f)
                quadTo(17f, 4.93f, 17.1f, 5.11f)
                reflectiveQuadTo(17.15f, 5.5f)
                lineTo(13.9f, 18.65f)
                quadToRelative(-0.2f, 0.8f, -0.99f, 1.16f)
                reflectiveQuadTo(11.3f, 19.85f)
                close()
                moveTo(22.98f, 9.95f)
                quadTo(22.6f, 10.38f, 22f, 10.49f)
                reflectiveQuadTo(20.75f, 10.07f)
                quadTo(20.55f, 9.88f, 20.26f, 9.69f)
                reflectiveQuadTo(19.75f, 9.35f)
                quadTo(19.08f, 8.9f, 19f, 8.3f)
                reflectiveQuadTo(19.2f, 7.22f)
                reflectiveQuadTo(20.01f, 6.55f)
                reflectiveQuadTo(21.13f, 6.7f)
                quadToRelative(0.43f, 0.27f, 0.89f, 0.61f)
                reflectiveQuadToRelative(0.84f, 0.64f)
                quadToRelative(0.52f, 0.43f, 0.51f, 1f)
                reflectiveQuadToRelative(-0.39f, 1f)
                close()
                moveToRelative(-4.19f, 5.83f)
                quadTo(18.2f, 15.85f, 17.63f, 15.35f)
                quadTo(17.58f, 15.3f, 17.49f, 15.21f)
                reflectiveQuadTo(17.33f, 15.08f)
                quadToRelative(-0.6f, -0.5f, -0.6f, -1.1f)
                reflectiveQuadToRelative(0.35f, -1.05f)
                quadToRelative(0.35f, -0.45f, 0.95f, -0.59f)
                reflectiveQuadToRelative(1.18f, 0.34f)
                quadToRelative(0.13f, 0.13f, 0.29f, 0.26f)
                reflectiveQuadToRelative(0.29f, 0.26f)
                quadToRelative(0.5f, 0.5f, 0.45f, 1.1f)
                reflectiveQuadToRelative(-0.45f, 1f)
                reflectiveQuadToRelative(-0.99f, 0.48f)
                close()
              }
            }
            .build()
        return _network_check!!
      }

    private var _network_check: ImageVector? = null

    // ===== flare =====
    @Suppress("CheckReturnValue")
    public val Flare: ImageVector
      get() {
        if (_flare != null) {
          return _flare!!
        }
        _flare =
          ImageVector.Builder(
              name = "flare",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(6.71f, 12.71f)
                quadTo(6.43f, 13f, 6f, 13f)
                horizontalLineTo(2f)
                quadTo(1.58f, 13f, 1.29f, 12.71f)
                quadTo(1f, 12.43f, 1f, 12f)
                reflectiveQuadTo(1.29f, 11.29f)
                reflectiveQuadTo(2f, 11f)
                horizontalLineTo(6f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(7f, 12f)
                reflectiveQuadTo(6.71f, 12.71f)
                close()
                moveTo(8.45f, 8.45f)
                quadTo(8.18f, 8.73f, 7.75f, 8.73f)
                quadToRelative(-0.42f, 0f, -0.7f, -0.28f)
                lineTo(6.35f, 7.75f)
                quadTo(6.08f, 7.47f, 6.08f, 7.05f)
                reflectiveQuadTo(6.35f, 6.35f)
                reflectiveQuadTo(7.05f, 6.07f)
                reflectiveQuadToRelative(0.7f, 0.27f)
                lineToRelative(0.7f, 0.7f)
                quadToRelative(0.27f, 0.27f, 0.27f, 0.7f)
                quadToRelative(0f, 0.42f, -0.27f, 0.7f)
                close()
                moveTo(11f, 6f)
                verticalLineTo(2f)
                quadTo(11f, 1.57f, 11.29f, 1.29f)
                reflectiveQuadTo(12f, 1f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(13f, 2f)
                verticalLineTo(6f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(12f, 7f)
                reflectiveQuadTo(11.29f, 6.71f)
                quadTo(11f, 6.43f, 11f, 6f)
                close()
                moveToRelative(4.55f, 2.45f)
                quadTo(15.28f, 8.17f, 15.28f, 7.75f)
                quadToRelative(0f, -0.43f, 0.28f, -0.7f)
                lineToRelative(0.7f, -0.7f)
                quadToRelative(0.28f, -0.27f, 0.7f, -0.27f)
                quadToRelative(0.43f, 0f, 0.7f, 0.27f)
                quadToRelative(0.27f, 0.28f, 0.27f, 0.7f)
                quadToRelative(0f, 0.42f, -0.27f, 0.7f)
                lineToRelative(-0.7f, 0.7f)
                quadToRelative(-0.27f, 0.28f, -0.7f, 0.28f)
                reflectiveQuadTo(15.55f, 8.45f)
                close()
                moveToRelative(1.74f, 2.84f)
                quadTo(17.58f, 11f, 18f, 11f)
                horizontalLineToRelative(4f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(23f, 12f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(22f, 13f)
                horizontalLineTo(18f)
                quadToRelative(-0.43f, 0f, -0.71f, -0.29f)
                quadTo(17f, 12.43f, 17f, 12f)
                reflectiveQuadToRelative(0.29f, -0.71f)
                close()
                moveTo(9.88f, 14.13f)
                quadTo(9f, 13.25f, 9f, 12f)
                reflectiveQuadTo(9.88f, 9.88f)
                reflectiveQuadTo(12f, 9f)
                reflectiveQuadToRelative(2.13f, 0.88f)
                reflectiveQuadTo(15f, 12f)
                reflectiveQuadToRelative(-0.88f, 2.13f)
                reflectiveQuadTo(12f, 15f)
                reflectiveQuadTo(9.88f, 14.13f)
                close()
                moveToRelative(5.68f, 1.42f)
                quadToRelative(0.28f, -0.27f, 0.7f, -0.27f)
                quadToRelative(0.43f, 0f, 0.7f, 0.27f)
                lineToRelative(0.7f, 0.7f)
                quadToRelative(0.27f, 0.27f, 0.27f, 0.7f)
                reflectiveQuadToRelative(-0.27f, 0.7f)
                quadToRelative(-0.28f, 0.28f, -0.7f, 0.28f)
                quadToRelative(-0.42f, 0f, -0.7f, -0.28f)
                lineToRelative(-0.7f, -0.7f)
                quadToRelative(-0.28f, -0.27f, -0.28f, -0.7f)
                reflectiveQuadToRelative(0.28f, -0.7f)
                close()
                moveToRelative(-7.1f, 0f)
                quadToRelative(0.27f, 0.28f, 0.27f, 0.7f)
                reflectiveQuadToRelative(-0.27f, 0.7f)
                lineToRelative(-0.7f, 0.7f)
                quadToRelative(-0.27f, 0.28f, -0.7f, 0.28f)
                reflectiveQuadTo(6.35f, 17.65f)
                quadTo(6.08f, 17.38f, 6.08f, 16.95f)
                reflectiveQuadToRelative(0.28f, -0.7f)
                lineToRelative(0.7f, -0.7f)
                quadToRelative(0.27f, -0.27f, 0.7f, -0.27f)
                reflectiveQuadToRelative(0.7f, 0.27f)
                close()
                moveToRelative(4.26f, 1.74f)
                quadTo(13f, 17.58f, 13f, 18f)
                verticalLineToRelative(4f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(12f, 23f)
                reflectiveQuadTo(11.29f, 22.71f)
                quadTo(11f, 22.43f, 11f, 22f)
                verticalLineTo(18f)
                quadToRelative(0f, -0.43f, 0.29f, -0.71f)
                reflectiveQuadTo(12f, 17f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                close()
              }
            }
            .build()
        return _flare!!
      }

    private var _flare: ImageVector? = null

    // ===== rss_feed =====
    @Suppress("CheckReturnValue")
    public val RssFeed: ImageVector
      get() {
        if (_rss_feed != null) {
          return _rss_feed!!
        }
        _rss_feed =
          ImageVector.Builder(
              name = "rss_feed",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(3.59f, 20.41f)
                quadTo(3f, 19.83f, 3f, 19f)
                reflectiveQuadTo(3.59f, 17.59f)
                reflectiveQuadTo(5f, 17f)
                reflectiveQuadToRelative(1.41f, 0.59f)
                quadTo(7f, 18.18f, 7f, 19f)
                reflectiveQuadTo(6.41f, 20.41f)
                reflectiveQuadTo(5f, 21f)
                reflectiveQuadTo(3.59f, 20.41f)
                close()
                moveTo(18.5f, 21f)
                quadToRelative(-0.65f, 0f, -1.09f, -0.48f)
                reflectiveQuadTo(16.9f, 19.4f)
                quadTo(16.63f, 16.98f, 15.59f, 14.86f)
                reflectiveQuadTo(12.9f, 11.1f)
                reflectiveQuadTo(9.14f, 8.41f)
                reflectiveQuadTo(4.6f, 7.1f)
                quadTo(3.95f, 7.02f, 3.48f, 6.59f)
                reflectiveQuadTo(3f, 5.5f)
                reflectiveQuadTo(3.45f, 4.44f)
                quadTo(3.9f, 4.02f, 4.53f, 4.07f)
                quadTo(7.6f, 4.35f, 10.29f, 5.64f)
                reflectiveQuadToRelative(4.74f, 3.34f)
                reflectiveQuadToRelative(3.34f, 4.74f)
                reflectiveQuadToRelative(1.56f, 5.76f)
                quadToRelative(0.05f, 0.63f, -0.36f, 1.07f)
                reflectiveQuadTo(18.5f, 21f)
                close()
                moveToRelative(-6f, 0f)
                quadToRelative(-0.63f, 0f, -1.07f, -0.44f)
                reflectiveQuadTo(10.85f, 19.5f)
                quadTo(10.63f, 18.27f, 10.06f, 17.24f)
                reflectiveQuadTo(8.65f, 15.35f)
                reflectiveQuadTo(6.76f, 13.94f)
                reflectiveQuadTo(4.5f, 13.15f)
                quadTo(3.88f, 13.02f, 3.44f, 12.58f)
                reflectiveQuadTo(3f, 11.5f)
                quadTo(3f, 10.85f, 3.45f, 10.43f)
                reflectiveQuadTo(4.53f, 10.1f)
                quadToRelative(1.83f, 0.25f, 3.41f, 1.06f)
                quadToRelative(1.59f, 0.81f, 2.84f, 2.06f)
                reflectiveQuadToRelative(2.06f, 2.84f)
                reflectiveQuadToRelative(1.06f, 3.41f)
                quadTo(14f, 20.1f, 13.58f, 20.55f)
                reflectiveQuadTo(12.5f, 21f)
                close()
              }
            }
            .build()
        return _rss_feed!!
      }

    private var _rss_feed: ImageVector? = null

    // ===== delete =====
    @Suppress("CheckReturnValue")
    public val Delete: ImageVector
      get() {
        if (_delete != null) {
          return _delete!!
        }
        _delete =
          ImageVector.Builder(
              name = "delete",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(7f, 21f)
                quadTo(6.18f, 21f, 5.59f, 20.41f)
                reflectiveQuadTo(5f, 19f)
                verticalLineTo(6f)
                quadTo(4.58f, 6f, 4.29f, 5.71f)
                quadTo(4f, 5.43f, 4f, 5f)
                reflectiveQuadTo(4.29f, 4.29f)
                reflectiveQuadTo(5f, 4f)
                horizontalLineTo(9f)
                quadTo(9f, 3.57f, 9.29f, 3.29f)
                quadTo(9.58f, 3f, 10f, 3f)
                horizontalLineToRelative(4f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(15f, 4f)
                horizontalLineToRelative(4f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(20f, 5f)
                reflectiveQuadTo(19.71f, 5.71f)
                reflectiveQuadTo(19f, 6f)
                verticalLineTo(19f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(17f, 21f)
                horizontalLineTo(7f)
                close()
                moveToRelative(3.71f, -4.29f)
                quadTo(11f, 16.43f, 11f, 16f)
                verticalLineTo(9f)
                quadTo(11f, 8.57f, 10.71f, 8.29f)
                reflectiveQuadTo(10f, 8f)
                quadTo(9.58f, 8f, 9.29f, 8.29f)
                reflectiveQuadTo(9f, 9f)
                verticalLineToRelative(7f)
                quadToRelative(0f, 0.43f, 0.29f, 0.71f)
                quadTo(9.58f, 17f, 10f, 17f)
                reflectiveQuadToRelative(0.71f, -0.29f)
                close()
                moveToRelative(4f, 0f)
                quadTo(15f, 16.43f, 15f, 16f)
                verticalLineTo(9f)
                quadTo(15f, 8.57f, 14.71f, 8.29f)
                reflectiveQuadTo(14f, 8f)
                reflectiveQuadTo(13.29f, 8.29f)
                reflectiveQuadTo(13f, 9f)
                verticalLineToRelative(7f)
                quadToRelative(0f, 0.43f, 0.29f, 0.71f)
                reflectiveQuadTo(14f, 17f)
                reflectiveQuadToRelative(0.71f, -0.29f)
                close()
              }
            }
            .build()
        return _delete!!
      }

    private var _delete: ImageVector? = null

    // ===== edit =====
    @Suppress("CheckReturnValue")
    public val Edit: ImageVector
      get() {
        if (_edit != null) {
          return _edit!!
        }
        _edit =
          ImageVector.Builder(
              name = "edit",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(4f, 21f)
                quadTo(3.58f, 21f, 3.29f, 20.71f)
                quadTo(3f, 20.43f, 3f, 20f)
                verticalLineTo(17.58f)
                quadToRelative(0f, -0.4f, 0.15f, -0.76f)
                reflectiveQuadTo(3.58f, 16.18f)
                lineTo(16.2f, 3.57f)
                quadTo(16.5f, 3.3f, 16.86f, 3.15f)
                reflectiveQuadTo(17.63f, 3f)
                quadToRelative(0.4f, 0f, 0.78f, 0.15f)
                reflectiveQuadTo(19.05f, 3.6f)
                lineTo(20.43f, 5f)
                quadToRelative(0.3f, 0.27f, 0.44f, 0.65f)
                reflectiveQuadTo(21f, 6.4f)
                quadToRelative(0f, 0.4f, -0.14f, 0.76f)
                reflectiveQuadTo(20.43f, 7.82f)
                lineTo(7.83f, 20.43f)
                quadTo(7.55f, 20.7f, 7.19f, 20.85f)
                quadTo(6.83f, 21f, 6.43f, 21f)
                horizontalLineTo(4f)
                close()
                moveTo(17.6f, 7.8f)
                lineTo(19f, 6.4f)
                lineTo(17.6f, 5f)
                lineTo(16.2f, 6.4f)
                lineToRelative(1.4f, 1.4f)
                close()
              }
            }
            .build()
        return _edit!!
      }

    private var _edit: ImageVector? = null

    // ===== search =====
    @Suppress("CheckReturnValue")
    public val Search: ImageVector
      get() {
        if (_search != null) {
          return _search!!
        }
        _search =
          ImageVector.Builder(
              name = "search",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9.5f, 16f)
                quadTo(6.78f, 16f, 4.89f, 14.11f)
                quadTo(3f, 12.23f, 3f, 9.5f)
                quadTo(3f, 6.77f, 4.89f, 4.89f)
                reflectiveQuadTo(9.5f, 3f)
                reflectiveQuadToRelative(4.61f, 1.89f)
                reflectiveQuadTo(16f, 9.5f)
                quadToRelative(0f, 1.1f, -0.35f, 2.07f)
                reflectiveQuadTo(14.7f, 13.3f)
                lineToRelative(5.6f, 5.6f)
                quadToRelative(0.28f, 0.28f, 0.28f, 0.7f)
                quadToRelative(0f, 0.42f, -0.28f, 0.7f)
                quadToRelative(-0.27f, 0.27f, -0.7f, 0.27f)
                reflectiveQuadTo(18.9f, 20.3f)
                lineTo(13.3f, 14.7f)
                quadToRelative(-0.75f, 0.6f, -1.72f, 0.95f)
                reflectiveQuadTo(9.5f, 16f)
                close()
                moveToRelative(0f, -2f)
                quadToRelative(1.88f, 0f, 3.19f, -1.31f)
                reflectiveQuadTo(14f, 9.5f)
                reflectiveQuadTo(12.69f, 6.31f)
                reflectiveQuadTo(9.5f, 5f)
                reflectiveQuadTo(6.31f, 6.31f)
                reflectiveQuadTo(5f, 9.5f)
                reflectiveQuadToRelative(1.31f, 3.19f)
                reflectiveQuadTo(9.5f, 14f)
                close()
              }
            }
            .build()
        return _search!!
      }

    private var _search: ImageVector? = null

    // ===== smartphone =====
    @Suppress("CheckReturnValue")
    public val Smartphone: ImageVector
      get() {
        if (_smartphone != null) {
          return _smartphone!!
        }
        _smartphone =
          ImageVector.Builder(
              name = "smartphone",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(7f, 23f)
                quadTo(6.18f, 23f, 5.59f, 22.41f)
                reflectiveQuadTo(5f, 21f)
                verticalLineTo(3f)
                quadTo(5f, 2.17f, 5.59f, 1.59f)
                reflectiveQuadTo(7f, 1f)
                horizontalLineTo(17f)
                quadToRelative(0.82f, 0f, 1.41f, 0.59f)
                reflectiveQuadTo(19f, 3f)
                verticalLineTo(6.1f)
                quadToRelative(0.45f, 0.18f, 0.73f, 0.55f)
                reflectiveQuadTo(20f, 7.5f)
                verticalLineToRelative(2f)
                quadToRelative(0f, 0.47f, -0.27f, 0.85f)
                reflectiveQuadTo(19f, 10.9f)
                verticalLineTo(21f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(17f, 23f)
                horizontalLineTo(7f)
                close()
                moveTo(12.71f, 5.71f)
                quadTo(13f, 5.43f, 13f, 5f)
                reflectiveQuadTo(12.71f, 4.29f)
                reflectiveQuadTo(12f, 4f)
                reflectiveQuadTo(11.29f, 4.29f)
                reflectiveQuadTo(11f, 5f)
                reflectiveQuadToRelative(0.29f, 0.71f)
                reflectiveQuadTo(12f, 6f)
                reflectiveQuadTo(12.71f, 5.71f)
                close()
              }
            }
            .build()
        return _smartphone!!
      }

    private var _smartphone: ImageVector? = null

    // ===== tablet =====
    @Suppress("CheckReturnValue")
    public val Tablet: ImageVector
      get() {
        if (_tablet != null) {
          return _tablet!!
        }
        _tablet =
          ImageVector.Builder(
              name = "tablet",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(3f, 20f)
                quadTo(2.18f, 20f, 1.59f, 19.41f)
                reflectiveQuadTo(1f, 18f)
                verticalLineTo(6f)
                quadTo(1f, 5.18f, 1.59f, 4.59f)
                reflectiveQuadTo(3f, 4f)
                horizontalLineTo(21f)
                quadToRelative(0.83f, 0f, 1.41f, 0.59f)
                quadTo(23f, 5.18f, 23f, 6f)
                verticalLineTo(18f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(21f, 20f)
                horizontalLineTo(3f)
                close()
                moveTo(6f, 18f)
                horizontalLineTo(18f)
                verticalLineTo(6f)
                horizontalLineTo(6f)
                verticalLineTo(18f)
                close()
              }
            }
            .build()
        return _tablet!!
      }

    private var _tablet: ImageVector? = null

    // ===== check =====
    @Suppress("CheckReturnValue")
    public val Check: ImageVector
      get() {
        if (_check != null) {
          return _check!!
        }
        _check =
          ImageVector.Builder(
              name = "check",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9.55f, 15.15f)
                lineTo(18.03f, 6.68f)
                quadToRelative(0.3f, -0.3f, 0.7f, -0.3f)
                reflectiveQuadToRelative(0.7f, 0.3f)
                quadToRelative(0.3f, 0.3f, 0.3f, 0.71f)
                reflectiveQuadTo(19.43f, 8.1f)
                lineToRelative(-9.18f, 9.2f)
                quadToRelative(-0.3f, 0.3f, -0.7f, 0.3f)
                reflectiveQuadTo(8.85f, 17.3f)
                lineTo(4.55f, 13f)
                quadTo(4.25f, 12.7f, 4.26f, 12.29f)
                reflectiveQuadTo(4.58f, 11.58f)
                reflectiveQuadToRelative(0.71f, -0.3f)
                reflectiveQuadTo(6f, 11.58f)
                lineToRelative(3.55f, 3.58f)
                close()
              }
            }
            .build()
        return _check!!
      }

    private var _check: ImageVector? = null

    // ===== check_circle =====
    @Suppress("CheckReturnValue")
    public val CheckCircle: ImageVector
      get() {
        if (_check_circle != null) {
          return _check_circle!!
        }
        _check_circle =
          ImageVector.Builder(
              name = "check_circle",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(10.6f, 13.8f)
                lineTo(8.45f, 11.65f)
                quadTo(8.18f, 11.38f, 7.75f, 11.38f)
                quadToRelative(-0.42f, 0f, -0.7f, 0.27f)
                quadToRelative(-0.28f, 0.28f, -0.28f, 0.7f)
                quadToRelative(0f, 0.42f, 0.28f, 0.7f)
                lineTo(9.9f, 15.9f)
                quadToRelative(0.3f, 0.3f, 0.7f, 0.3f)
                reflectiveQuadToRelative(0.7f, -0.3f)
                lineToRelative(5.65f, -5.65f)
                quadToRelative(0.28f, -0.28f, 0.28f, -0.7f)
                quadToRelative(0f, -0.42f, -0.28f, -0.7f)
                quadTo(16.68f, 8.57f, 16.25f, 8.57f)
                reflectiveQuadToRelative(-0.7f, 0.28f)
                lineTo(10.6f, 13.8f)
                close()
                moveTo(12f, 22f)
                quadTo(9.93f, 22f, 8.1f, 21.21f)
                quadTo(6.28f, 20.43f, 4.93f, 19.08f)
                quadTo(3.58f, 17.73f, 2.79f, 15.9f)
                reflectiveQuadTo(2f, 12f)
                quadTo(2f, 9.92f, 2.79f, 8.1f)
                quadTo(3.58f, 6.27f, 4.93f, 4.93f)
                quadTo(6.28f, 3.57f, 8.1f, 2.79f)
                quadTo(9.93f, 2f, 12f, 2f)
                reflectiveQuadToRelative(3.9f, 0.79f)
                reflectiveQuadToRelative(3.17f, 2.14f)
                quadToRelative(1.35f, 1.35f, 2.14f, 3.17f)
                quadTo(22f, 9.92f, 22f, 12f)
                reflectiveQuadToRelative(-0.79f, 3.9f)
                reflectiveQuadToRelative(-2.14f, 3.17f)
                quadToRelative(-1.35f, 1.35f, -3.17f, 2.14f)
                reflectiveQuadTo(12f, 22f)
                close()
              }
            }
            .build()
        return _check_circle!!
      }

    private var _check_circle: ImageVector? = null

    // ===== close =====
    @Suppress("CheckReturnValue")
    public val Close: ImageVector
      get() {
        if (_close != null) {
          return _close!!
        }
        _close =
          ImageVector.Builder(
              name = "close",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 13.4f)
                lineTo(7.1f, 18.3f)
                quadTo(6.83f, 18.58f, 6.4f, 18.58f)
                reflectiveQuadTo(5.7f, 18.3f)
                quadTo(5.43f, 18.02f, 5.43f, 17.6f)
                reflectiveQuadTo(5.7f, 16.9f)
                lineTo(10.6f, 12f)
                lineTo(5.7f, 7.1f)
                quadTo(5.43f, 6.82f, 5.43f, 6.4f)
                reflectiveQuadTo(5.7f, 5.7f)
                reflectiveQuadTo(6.4f, 5.43f)
                reflectiveQuadTo(7.1f, 5.7f)
                lineTo(12f, 10.6f)
                lineTo(16.9f, 5.7f)
                quadTo(17.18f, 5.43f, 17.6f, 5.43f)
                reflectiveQuadTo(18.3f, 5.7f)
                reflectiveQuadToRelative(0.27f, 0.7f)
                reflectiveQuadTo(18.3f, 7.1f)
                lineTo(13.4f, 12f)
                lineToRelative(4.9f, 4.9f)
                quadToRelative(0.27f, 0.28f, 0.27f, 0.7f)
                quadToRelative(0f, 0.42f, -0.27f, 0.7f)
                reflectiveQuadToRelative(-0.7f, 0.27f)
                reflectiveQuadTo(16.9f, 18.3f)
                lineTo(12f, 13.4f)
                close()
              }
            }
            .build()
        return _close!!
      }

    private var _close: ImageVector? = null

    // ===== content_copy =====
    @Suppress("CheckReturnValue")
    public val ContentCopy: ImageVector
      get() {
        if (_content_copy != null) {
          return _content_copy!!
        }
        _content_copy =
          ImageVector.Builder(
              name = "content_copy",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9f, 18f)
                quadTo(8.18f, 18f, 7.59f, 17.41f)
                reflectiveQuadTo(7f, 16f)
                verticalLineTo(4f)
                quadTo(7f, 3.17f, 7.59f, 2.59f)
                reflectiveQuadTo(9f, 2f)
                horizontalLineToRelative(9f)
                quadToRelative(0.82f, 0f, 1.41f, 0.59f)
                reflectiveQuadTo(20f, 4f)
                verticalLineTo(16f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(18f, 18f)
                horizontalLineTo(9f)
                close()
                moveTo(5f, 22f)
                quadTo(4.18f, 22f, 3.59f, 21.41f)
                reflectiveQuadTo(3f, 20f)
                verticalLineTo(7f)
                quadTo(3f, 6.57f, 3.29f, 6.29f)
                reflectiveQuadTo(4f, 6f)
                reflectiveQuadTo(4.71f, 6.29f)
                reflectiveQuadTo(5f, 7f)
                verticalLineTo(20f)
                horizontalLineTo(15f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(16f, 21f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(15f, 22f)
                horizontalLineTo(5f)
                close()
              }
            }
            .build()
        return _content_copy!!
      }

    private var _content_copy: ImageVector? = null

    // ===== open_in_new =====
    @Suppress("CheckReturnValue")
    public val OpenInNew: ImageVector
      get() {
        if (_open_in_new != null) {
          return _open_in_new!!
        }
        _open_in_new =
          ImageVector.Builder(
              name = "open_in_new",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(5f, 21f)
                quadTo(4.18f, 21f, 3.59f, 20.41f)
                reflectiveQuadTo(3f, 19f)
                verticalLineTo(5f)
                quadTo(3f, 4.17f, 3.59f, 3.59f)
                reflectiveQuadTo(5f, 3f)
                horizontalLineToRelative(6f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(12f, 4f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(11f, 5f)
                horizontalLineTo(5f)
                verticalLineTo(19f)
                horizontalLineTo(19f)
                verticalLineTo(13f)
                quadToRelative(0f, -0.43f, 0.29f, -0.71f)
                reflectiveQuadTo(20f, 12f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 13f)
                verticalLineToRelative(6f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(19f, 21f)
                horizontalLineTo(5f)
                close()
                moveTo(19f, 6.4f)
                lineTo(10.4f, 15f)
                quadToRelative(-0.28f, 0.28f, -0.7f, 0.28f)
                reflectiveQuadTo(9f, 15f)
                reflectiveQuadTo(8.73f, 14.3f)
                quadTo(8.73f, 13.88f, 9f, 13.6f)
                lineTo(17.6f, 5f)
                horizontalLineTo(15f)
                quadTo(14.58f, 5f, 14.29f, 4.71f)
                reflectiveQuadTo(14f, 4f)
                quadTo(14f, 3.57f, 14.29f, 3.29f)
                reflectiveQuadTo(15f, 3f)
                horizontalLineToRelative(5f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 4f)
                verticalLineTo(9f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(20f, 10f)
                reflectiveQuadTo(19.29f, 9.71f)
                reflectiveQuadTo(19f, 9f)
                verticalLineTo(6.4f)
                close()
              }
            }
            .build()
        return _open_in_new!!
      }

    private var _open_in_new: ImageVector? = null

    // ===== photo_library =====
    @Suppress("CheckReturnValue")
    public val PhotoLibrary: ImageVector
      get() {
        if (_photo_library != null) {
          return _photo_library!!
        }
        _photo_library =
          ImageVector.Builder(
              name = "photo_library",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9f, 14f)
                horizontalLineTo(19f)
                lineTo(15.55f, 9.5f)
                lineToRelative(-2.3f, 3f)
                lineToRelative(-1.55f, -2f)
                lineTo(9f, 14f)
                close()
                moveTo(8f, 18f)
                quadTo(7.18f, 18f, 6.59f, 17.41f)
                reflectiveQuadTo(6f, 16f)
                verticalLineTo(4f)
                quadTo(6f, 3.17f, 6.59f, 2.59f)
                reflectiveQuadTo(8f, 2f)
                horizontalLineTo(20f)
                quadToRelative(0.83f, 0f, 1.41f, 0.59f)
                reflectiveQuadTo(22f, 4f)
                verticalLineTo(16f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(20f, 18f)
                horizontalLineTo(8f)
                close()
                moveTo(8f, 16f)
                horizontalLineTo(20f)
                verticalLineTo(4f)
                horizontalLineTo(8f)
                verticalLineTo(16f)
                close()
                moveTo(4f, 22f)
                quadTo(3.18f, 22f, 2.59f, 21.41f)
                reflectiveQuadTo(2f, 20f)
                verticalLineTo(6f)
                horizontalLineTo(4f)
                verticalLineTo(20f)
                horizontalLineTo(18f)
                verticalLineToRelative(2f)
                horizontalLineTo(4f)
                close()
                moveTo(8f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(16f)
                horizontalLineTo(8f)
                verticalLineTo(4f)
                close()
              }
            }
            .build()
        return _photo_library!!
      }

    private var _photo_library: ImageVector? = null

    // ===== content_cut =====
    @Suppress("CheckReturnValue")
    public val ContentCut: ImageVector
      get() {
        if (_content_cut != null) {
          return _content_cut!!
        }
        _content_cut =
          ImageVector.Builder(
              name = "content_cut",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 14f)
                lineTo(9.65f, 16.35f)
                quadToRelative(0.2f, 0.38f, 0.28f, 0.8f)
                quadTo(10f, 17.58f, 10f, 18f)
                quadToRelative(0f, 1.65f, -1.17f, 2.82f)
                reflectiveQuadTo(6f, 22f)
                reflectiveQuadTo(3.18f, 20.83f)
                reflectiveQuadTo(2f, 18f)
                reflectiveQuadTo(3.18f, 15.18f)
                reflectiveQuadTo(6f, 14f)
                quadToRelative(0.43f, 0f, 0.85f, 0.07f)
                reflectiveQuadToRelative(0.8f, 0.28f)
                lineTo(10f, 12f)
                lineTo(7.65f, 9.65f)
                quadTo(7.28f, 9.85f, 6.85f, 9.92f)
                reflectiveQuadTo(6f, 10f)
                quadTo(4.35f, 10f, 3.18f, 8.82f)
                reflectiveQuadTo(2f, 6f)
                reflectiveQuadTo(3.18f, 3.17f)
                reflectiveQuadTo(6f, 2f)
                reflectiveQuadTo(8.83f, 3.17f)
                reflectiveQuadTo(10f, 6f)
                quadTo(10f, 6.43f, 9.93f, 6.85f)
                reflectiveQuadTo(9.65f, 7.65f)
                lineTo(20.6f, 18.6f)
                quadToRelative(0.68f, 0.67f, 0.3f, 1.54f)
                reflectiveQuadTo(19.58f, 21f)
                quadTo(19.3f, 21f, 19.04f, 20.89f)
                reflectiveQuadTo(18.58f, 20.58f)
                lineTo(12f, 14f)
                close()
                moveToRelative(3f, -3f)
                lineTo(13f, 9f)
                lineTo(18.58f, 3.42f)
                quadToRelative(0.2f, -0.2f, 0.46f, -0.31f)
                reflectiveQuadTo(19.58f, 3f)
                quadToRelative(0.95f, 0f, 1.31f, 0.88f)
                reflectiveQuadTo(20.58f, 5.43f)
                lineTo(15f, 11f)
                close()
                moveTo(7.41f, 7.41f)
                quadTo(8f, 6.82f, 8f, 6f)
                reflectiveQuadTo(7.41f, 4.59f)
                reflectiveQuadTo(6f, 4f)
                reflectiveQuadTo(4.59f, 4.59f)
                quadTo(4f, 5.18f, 4f, 6f)
                reflectiveQuadTo(4.59f, 7.41f)
                reflectiveQuadTo(6f, 8f)
                quadTo(6.83f, 8f, 7.41f, 7.41f)
                close()
                moveToRelative(4.94f, 4.94f)
                quadTo(12.5f, 12.2f, 12.5f, 12f)
                reflectiveQuadTo(12.35f, 11.65f)
                reflectiveQuadTo(12f, 11.5f)
                reflectiveQuadToRelative(-0.35f, 0.15f)
                reflectiveQuadTo(11.5f, 12f)
                reflectiveQuadToRelative(0.15f, 0.35f)
                reflectiveQuadTo(12f, 12.5f)
                reflectiveQuadToRelative(0.35f, -0.15f)
                close()
                moveTo(7.41f, 19.41f)
                quadTo(8f, 18.83f, 8f, 18f)
                reflectiveQuadTo(7.41f, 16.59f)
                reflectiveQuadTo(6f, 16f)
                reflectiveQuadTo(4.59f, 16.59f)
                quadTo(4f, 17.18f, 4f, 18f)
                reflectiveQuadToRelative(0.59f, 1.41f)
                reflectiveQuadTo(6f, 20f)
                quadToRelative(0.83f, 0f, 1.41f, -0.59f)
                close()
              }
            }
            .build()
        return _content_cut!!
      }

    private var _content_cut: ImageVector? = null

    // ===== bookmark_add =====
    @Suppress("CheckReturnValue")
    public val BookmarkAdd: ImageVector
      get() {
        if (_bookmark_add != null) {
          return _bookmark_add!!
        }
        _bookmark_add =
          ImageVector.Builder(
              name = "bookmark_add",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(17f, 7f)
                horizontalLineTo(16f)
                quadTo(15.58f, 7f, 15.29f, 6.71f)
                quadTo(15f, 6.43f, 15f, 6f)
                reflectiveQuadTo(15.29f, 5.29f)
                reflectiveQuadTo(16f, 5f)
                horizontalLineToRelative(1f)
                verticalLineTo(4f)
                quadTo(17f, 3.57f, 17.29f, 3.29f)
                reflectiveQuadTo(18f, 3f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(19f, 4f)
                verticalLineTo(5f)
                horizontalLineToRelative(1f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 6f)
                reflectiveQuadTo(20.71f, 6.71f)
                reflectiveQuadTo(20f, 7f)
                horizontalLineTo(19f)
                verticalLineTo(8f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(18f, 9f)
                reflectiveQuadTo(17.29f, 8.71f)
                reflectiveQuadTo(17f, 8f)
                verticalLineTo(7f)
                close()
                moveTo(12f, 18f)
                lineTo(7.8f, 19.8f)
                quadToRelative(-1f, 0.43f, -1.9f, -0.16f)
                reflectiveQuadTo(5f, 17.98f)
                verticalLineTo(5f)
                quadTo(5f, 4.17f, 5.59f, 3.59f)
                reflectiveQuadTo(7f, 3f)
                horizontalLineToRelative(5.63f)
                quadToRelative(0.45f, 0f, 0.68f, 0.4f)
                reflectiveQuadToRelative(0.03f, 0.82f)
                quadTo(13.15f, 4.65f, 13.08f, 5.07f)
                reflectiveQuadTo(13f, 6f)
                quadToRelative(0f, 1.8f, 1.14f, 3.17f)
                reflectiveQuadTo(17f, 10.9f)
                quadToRelative(0.3f, 0.05f, 0.54f, 0.06f)
                quadToRelative(0.24f, 0.01f, 0.46f, 0.01f)
                quadToRelative(0.43f, 0f, 0.71f, 0.26f)
                reflectiveQuadTo(19f, 11.9f)
                verticalLineToRelative(6.08f)
                quadToRelative(0f, 1.07f, -0.9f, 1.66f)
                quadToRelative(-0.9f, 0.59f, -1.9f, 0.16f)
                lineTo(12f, 18f)
                close()
              }
            }
            .build()
        return _bookmark_add!!
      }

    private var _bookmark_add: ImageVector? = null

    // ===== bookmark =====
    @Suppress("CheckReturnValue")
    public val Bookmark: ImageVector
      get() {
        if (_bookmark != null) {
          return _bookmark!!
        }
        _bookmark =
          ImageVector.Builder(
              name = "bookmark",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 18f)
                lineTo(7.8f, 19.8f)
                quadToRelative(-1f, 0.43f, -1.9f, -0.16f)
                reflectiveQuadTo(5f, 17.98f)
                verticalLineTo(5f)
                quadTo(5f, 4.17f, 5.59f, 3.59f)
                reflectiveQuadTo(7f, 3f)
                horizontalLineTo(17f)
                quadToRelative(0.82f, 0f, 1.41f, 0.59f)
                reflectiveQuadTo(19f, 5f)
                verticalLineTo(17.98f)
                quadToRelative(0f, 1.07f, -0.9f, 1.66f)
                quadToRelative(-0.9f, 0.59f, -1.9f, 0.16f)
                lineTo(12f, 18f)
                close()
              }
            }
            .build()
        return _bookmark!!
      }

    private var _bookmark: ImageVector? = null

    // ===== refresh =====
    @Suppress("CheckReturnValue")
    public val Refresh: ImageVector
      get() {
        if (_refresh != null) {
          return _refresh!!
        }
        _refresh =
          ImageVector.Builder(
              name = "refresh",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 20f)
                quadTo(8.65f, 20f, 6.33f, 17.68f)
                reflectiveQuadTo(4f, 12f)
                reflectiveQuadTo(6.33f, 6.32f)
                reflectiveQuadTo(12f, 4f)
                quadToRelative(1.73f, 0f, 3.3f, 0.71f)
                quadTo(16.88f, 5.43f, 18f, 6.75f)
                verticalLineTo(5f)
                quadTo(18f, 4.57f, 18.29f, 4.29f)
                reflectiveQuadTo(19f, 4f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(20f, 5f)
                verticalLineToRelative(5f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(19f, 11f)
                horizontalLineTo(14f)
                quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
                quadTo(13f, 10.43f, 13f, 10f)
                quadTo(13f, 9.57f, 13.29f, 9.29f)
                reflectiveQuadTo(14f, 9f)
                horizontalLineToRelative(3.2f)
                quadTo(16.4f, 7.6f, 15.01f, 6.8f)
                reflectiveQuadTo(12f, 6f)
                quadTo(9.5f, 6f, 7.75f, 7.75f)
                reflectiveQuadTo(6f, 12f)
                reflectiveQuadToRelative(1.75f, 4.25f)
                reflectiveQuadTo(12f, 18f)
                quadToRelative(1.7f, 0f, 3.11f, -0.86f)
                quadToRelative(1.41f, -0.86f, 2.19f, -2.31f)
                quadToRelative(0.2f, -0.35f, 0.56f, -0.49f)
                reflectiveQuadTo(18.6f, 14.33f)
                quadToRelative(0.4f, 0.13f, 0.57f, 0.53f)
                reflectiveQuadTo(19.15f, 15.6f)
                quadToRelative(-1.03f, 2f, -2.93f, 3.2f)
                reflectiveQuadTo(12f, 20f)
                close()
              }
            }
            .build()
        return _refresh!!
      }

    private var _refresh: ImageVector? = null

    // ===== history =====
    @Suppress("CheckReturnValue")
    public val History: ImageVector
      get() {
        if (_history != null) {
          return _history!!
        }
        _history =
          ImageVector.Builder(
              name = "history",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 21f)
                quadTo(8.85f, 21f, 6.43f, 19.09f)
                quadTo(4f, 17.18f, 3.28f, 14.2f)
                quadTo(3.18f, 13.83f, 3.43f, 13.51f)
                reflectiveQuadTo(4.1f, 13.15f)
                quadTo(4.5f, 13.1f, 4.83f, 13.3f)
                reflectiveQuadToRelative(0.45f, 0.6f)
                quadToRelative(0.6f, 2.25f, 2.47f, 3.68f)
                reflectiveQuadTo(12f, 19f)
                quadToRelative(2.93f, 0f, 4.96f, -2.04f)
                quadTo(19f, 14.93f, 19f, 12f)
                quadTo(19f, 9.07f, 16.96f, 7.04f)
                reflectiveQuadTo(12f, 5f)
                quadTo(10.28f, 5f, 8.78f, 5.8f)
                reflectiveQuadTo(6.25f, 8f)
                horizontalLineTo(8f)
                quadTo(8.43f, 8f, 8.71f, 8.29f)
                reflectiveQuadTo(9f, 9f)
                quadTo(9f, 9.42f, 8.71f, 9.71f)
                reflectiveQuadTo(8f, 10f)
                horizontalLineTo(4f)
                quadTo(3.58f, 10f, 3.29f, 9.71f)
                reflectiveQuadTo(3f, 9f)
                verticalLineTo(5f)
                quadTo(3f, 4.57f, 3.29f, 4.29f)
                reflectiveQuadTo(4f, 4f)
                reflectiveQuadTo(4.71f, 4.29f)
                reflectiveQuadTo(5f, 5f)
                verticalLineTo(6.35f)
                quadTo(6.28f, 4.75f, 8.11f, 3.88f)
                reflectiveQuadTo(12f, 3f)
                quadToRelative(1.88f, 0f, 3.51f, 0.71f)
                reflectiveQuadToRelative(2.85f, 1.93f)
                reflectiveQuadToRelative(1.93f, 2.85f)
                reflectiveQuadTo(21f, 12f)
                reflectiveQuadToRelative(-0.71f, 3.51f)
                reflectiveQuadToRelative(-1.93f, 2.85f)
                reflectiveQuadToRelative(-2.85f, 1.93f)
                reflectiveQuadTo(12f, 21f)
                close()
                moveToRelative(1f, -9.4f)
                lineToRelative(2.5f, 2.5f)
                quadToRelative(0.28f, 0.28f, 0.28f, 0.7f)
                quadToRelative(0f, 0.43f, -0.28f, 0.7f)
                reflectiveQuadToRelative(-0.7f, 0.28f)
                reflectiveQuadTo(14.1f, 15.5f)
                lineTo(11.3f, 12.7f)
                quadTo(11.15f, 12.55f, 11.08f, 12.36f)
                reflectiveQuadTo(11f, 11.98f)
                verticalLineTo(8f)
                quadTo(11f, 7.57f, 11.29f, 7.29f)
                reflectiveQuadTo(12f, 7f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(13f, 8f)
                verticalLineToRelative(3.6f)
                close()
              }
            }
            .build()
        return _history!!
      }

    private var _history: ImageVector? = null

    // ===== backup =====
    @Suppress("CheckReturnValue")
    public val Backup: ImageVector
      get() {
        if (_backup != null) {
          return _backup!!
        }
        _backup =
          ImageVector.Builder(
              name = "backup",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(6.5f, 20f)
                quadTo(4.23f, 20f, 2.61f, 18.43f)
                reflectiveQuadTo(1f, 14.58f)
                quadTo(1f, 12.63f, 2.18f, 11.1f)
                reflectiveQuadTo(5.25f, 9.15f)
                quadTo(5.88f, 6.85f, 7.75f, 5.43f)
                reflectiveQuadTo(12f, 4f)
                quadToRelative(2.93f, 0f, 4.96f, 2.04f)
                reflectiveQuadTo(19f, 11f)
                quadToRelative(1.73f, 0.2f, 2.86f, 1.49f)
                reflectiveQuadTo(23f, 15.5f)
                quadToRelative(0f, 1.88f, -1.31f, 3.19f)
                reflectiveQuadTo(18.5f, 20f)
                horizontalLineTo(13f)
                verticalLineTo(12.85f)
                lineToRelative(0.9f, 0.88f)
                quadTo(14.18f, 14f, 14.59f, 14f)
                reflectiveQuadTo(15.3f, 13.7f)
                quadTo(15.58f, 13.43f, 15.58f, 13f)
                reflectiveQuadTo(15.3f, 12.3f)
                lineTo(12.7f, 9.7f)
                quadTo(12.4f, 9.4f, 12f, 9.4f)
                reflectiveQuadTo(11.3f, 9.7f)
                lineTo(8.7f, 12.3f)
                quadTo(8.43f, 12.58f, 8.41f, 12.99f)
                reflectiveQuadTo(8.7f, 13.7f)
                quadToRelative(0.27f, 0.28f, 0.69f, 0.29f)
                reflectiveQuadTo(10.1f, 13.73f)
                lineTo(11f, 12.85f)
                verticalLineTo(20f)
                horizontalLineTo(6.5f)
                close()
              }
            }
            .build()
        return _backup!!
      }

    private var _backup: ImageVector? = null

    // ===== newspaper =====
    @Suppress("CheckReturnValue")
    public val Newspaper: ImageVector
      get() {
        if (_newspaper != null) {
          return _newspaper!!
        }
        _newspaper =
          ImageVector.Builder(
              name = "newspaper",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(4f, 21f)
                quadTo(3.18f, 21f, 2.59f, 20.41f)
                reflectiveQuadTo(2f, 19f)
                verticalLineTo(3.6f)
                quadTo(2f, 3.42f, 2.15f, 3.36f)
                reflectiveQuadTo(2.43f, 3.42f)
                lineTo(3.68f, 4.67f)
                lineTo(4.98f, 3.35f)
                quadTo(5.13f, 3.2f, 5.33f, 3.2f)
                reflectiveQuadTo(5.68f, 3.35f)
                lineTo(7f, 4.67f)
                lineTo(8.33f, 3.35f)
                quadTo(8.48f, 3.2f, 8.68f, 3.2f)
                reflectiveQuadTo(9.03f, 3.35f)
                lineToRelative(1.3f, 1.32f)
                lineTo(11.65f, 3.35f)
                quadTo(11.8f, 3.2f, 12f, 3.2f)
                reflectiveQuadToRelative(0.35f, 0.15f)
                lineToRelative(1.32f, 1.32f)
                lineToRelative(1.3f, -1.32f)
                quadTo(15.13f, 3.2f, 15.33f, 3.2f)
                reflectiveQuadToRelative(0.35f, 0.15f)
                lineTo(17f, 4.67f)
                lineTo(18.33f, 3.35f)
                quadTo(18.48f, 3.2f, 18.68f, 3.2f)
                reflectiveQuadToRelative(0.35f, 0.15f)
                lineToRelative(1.3f, 1.32f)
                lineTo(21.58f, 3.42f)
                quadTo(21.7f, 3.3f, 21.85f, 3.36f)
                reflectiveQuadTo(22f, 3.6f)
                verticalLineTo(19f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(20f, 21f)
                horizontalLineTo(4f)
                close()
                moveTo(4f, 19f)
                horizontalLineToRelative(7f)
                verticalLineTo(13f)
                horizontalLineTo(4f)
                verticalLineToRelative(6f)
                close()
                moveToRelative(9f, 0f)
                horizontalLineToRelative(7f)
                verticalLineTo(17f)
                horizontalLineTo(13f)
                verticalLineToRelative(2f)
                close()
                moveToRelative(0f, -4f)
                horizontalLineToRelative(7f)
                verticalLineTo(13f)
                horizontalLineTo(13f)
                verticalLineToRelative(2f)
                close()
                moveTo(4f, 11f)
                horizontalLineTo(20f)
                verticalLineTo(8f)
                horizontalLineTo(4f)
                verticalLineToRelative(3f)
                close()
              }
            }
            .build()
        return _newspaper!!
      }

    private var _newspaper: ImageVector? = null

    // ===== two_line_menu (Gemini-style 2-line rounded menu) =====
    @Suppress("CheckReturnValue")
    public val TwoLineMenu: ImageVector
      get() {
        if (_two_line_menu != null) {
          return _two_line_menu!!
        }
        _two_line_menu =
          ImageVector.Builder(
              name = "two_line_menu",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(5f, 10f)
                quadTo(4.58f, 10f, 4.29f, 9.71f)
                reflectiveQuadTo(4f, 9f)
                reflectiveQuadToRelative(0.29f, -0.71f)
                reflectiveQuadTo(5f, 8f)
                horizontalLineTo(19f)
                quadToRelative(0.42f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(20f, 9f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(19f, 10f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 16f)
                quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
                reflectiveQuadTo(4f, 15f)
                reflectiveQuadToRelative(0.29f, -0.71f)
                reflectiveQuadTo(5f, 14f)
                horizontalLineTo(19f)
                quadToRelative(0.42f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(20f, 15f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(19f, 16f)
                horizontalLineTo(5f)
                close()
              }
            }
            .build()
        return _two_line_menu!!
      }

    private var _two_line_menu: ImageVector? = null

    // ===== mic =====
    @Suppress("CheckReturnValue")
    public val Mic: ImageVector
      get() {
        if (_mic != null) {
          return _mic!!
        }
        _mic =
          ImageVector.Builder(
              name = "mic",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9.88f, 13.13f)
                quadTo(9f, 12.25f, 9f, 11f)
                verticalLineTo(5f)
                quadTo(9f, 3.75f, 9.88f, 2.88f)
                reflectiveQuadTo(12f, 2f)
                reflectiveQuadToRelative(2.13f, 0.88f)
                reflectiveQuadTo(15f, 5f)
                verticalLineToRelative(6f)
                quadToRelative(0f, 1.25f, -0.88f, 2.13f)
                reflectiveQuadTo(12f, 14f)
                reflectiveQuadTo(9.88f, 13.13f)
                close()
                moveTo(11f, 20f)
                verticalLineTo(17.93f)
                quadTo(8.7f, 17.6f, 7.06f, 15.98f)
                quadTo(5.43f, 14.35f, 5.08f, 12.02f)
                quadTo(5.03f, 11.6f, 5.3f, 11.3f)
                reflectiveQuadTo(6f, 11f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(7.1f, 12f)
                quadToRelative(0.35f, 1.75f, 1.74f, 2.88f)
                reflectiveQuadTo(12f, 16f)
                quadToRelative(1.8f, 0f, 3.18f, -1.14f)
                quadTo(16.55f, 13.73f, 16.9f, 12f)
                quadTo(17f, 11.58f, 17.29f, 11.29f)
                reflectiveQuadTo(18f, 11f)
                reflectiveQuadToRelative(0.7f, 0.3f)
                quadToRelative(0.28f, 0.3f, 0.23f, 0.72f)
                quadToRelative(-0.35f, 2.28f, -1.98f, 3.93f)
                reflectiveQuadTo(13f, 17.93f)
                verticalLineTo(20f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(12f, 21f)
                reflectiveQuadTo(11.29f, 20.71f)
                quadTo(11f, 20.43f, 11f, 20f)
                close()
              }
            }
            .build()
        return _mic!!
      }

    private var _mic: ImageVector? = null

    // ===== arrow_upward =====
    @Suppress("CheckReturnValue")
    public val ArrowUpward: ImageVector
      get() {
        if (_arrow_upward != null) {
          return _arrow_upward!!
        }
        _arrow_upward =
          ImageVector.Builder(
              name = "arrow_upward",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(11f, 7.82f)
                lineToRelative(-4.9f, 4.9f)
                quadToRelative(-0.3f, 0.3f, -0.7f, 0.29f)
                reflectiveQuadTo(4.7f, 12.7f)
                quadTo(4.43f, 12.4f, 4.41f, 12f)
                reflectiveQuadTo(4.7f, 11.3f)
                lineTo(11.3f, 4.7f)
                quadTo(11.45f, 4.55f, 11.63f, 4.49f)
                reflectiveQuadTo(12f, 4.42f)
                reflectiveQuadToRelative(0.38f, 0.06f)
                reflectiveQuadTo(12.7f, 4.7f)
                lineToRelative(6.6f, 6.6f)
                quadToRelative(0.28f, 0.28f, 0.28f, 0.69f)
                reflectiveQuadTo(19.3f, 12.7f)
                quadTo(19f, 13f, 18.59f, 13f)
                reflectiveQuadTo(17.88f, 12.7f)
                lineTo(13f, 7.82f)
                verticalLineTo(19f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(12f, 20f)
                reflectiveQuadTo(11.29f, 19.71f)
                quadTo(11f, 19.43f, 11f, 19f)
                verticalLineTo(7.82f)
                close()
              }
            }
            .build()
        return _arrow_upward!!
      }

    private var _arrow_upward: ImageVector? = null

    // ===== stop =====
    @Suppress("CheckReturnValue")
    public val Stop: ImageVector
      get() {
        if (_stop != null) {
          return _stop!!
        }
        _stop =
          ImageVector.Builder(
              name = "stop",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(6f, 16f)
                verticalLineTo(8f)
                quadTo(6f, 7.18f, 6.59f, 6.59f)
                reflectiveQuadTo(8f, 6f)
                horizontalLineToRelative(8f)
                quadToRelative(0.82f, 0f, 1.41f, 0.59f)
                quadTo(18f, 7.18f, 18f, 8f)
                verticalLineToRelative(8f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(16f, 18f)
                horizontalLineTo(8f)
                quadTo(7.18f, 18f, 6.59f, 17.41f)
                reflectiveQuadTo(6f, 16f)
                close()
              }
            }
            .build()
        return _stop!!
      }

    private var _stop: ImageVector? = null

    // ===== edit_square =====
    @Suppress("CheckReturnValue")
    public val EditSquare: ImageVector
      get() {
        if (_edit_square != null) {
          return _edit_square!!
        }
        _edit_square =
          ImageVector.Builder(
              name = "edit_square",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(10f, 15f)
                quadTo(9.58f, 15f, 9.29f, 14.71f)
                reflectiveQuadTo(9f, 14f)
                verticalLineTo(11.58f)
                quadToRelative(0f, -0.4f, 0.15f, -0.76f)
                reflectiveQuadTo(9.58f, 10.17f)
                lineToRelative(8.6f, -8.6f)
                quadToRelative(0.3f, -0.3f, 0.68f, -0.45f)
                quadTo(19.23f, 0.97f, 19.6f, 0.97f)
                quadToRelative(0.4f, 0f, 0.76f, 0.15f)
                quadToRelative(0.36f, 0.15f, 0.66f, 0.45f)
                lineTo(22.43f, 3f)
                quadToRelative(0.28f, 0.3f, 0.43f, 0.66f)
                reflectiveQuadTo(23f, 4.4f)
                reflectiveQuadTo(22.86f, 5.14f)
                reflectiveQuadTo(22.43f, 5.8f)
                lineToRelative(-8.6f, 8.6f)
                quadToRelative(-0.28f, 0.28f, -0.64f, 0.44f)
                reflectiveQuadTo(12.43f, 15f)
                horizontalLineTo(10f)
                close()
                moveTo(19.6f, 5.8f)
                lineTo(21.03f, 4.4f)
                lineTo(19.63f, 3f)
                lineTo(18.2f, 4.4f)
                lineToRelative(1.4f, 1.4f)
                close()
                moveTo(5f, 21f)
                quadTo(4.18f, 21f, 3.59f, 20.41f)
                reflectiveQuadTo(3f, 19f)
                verticalLineTo(5f)
                quadTo(3f, 4.17f, 3.59f, 3.59f)
                reflectiveQuadTo(5f, 3f)
                horizontalLineToRelative(6.5f)
                quadToRelative(0.35f, 0f, 0.58f, 0.17f)
                reflectiveQuadToRelative(0.35f, 0.45f)
                reflectiveQuadToRelative(0.09f, 0.55f)
                reflectiveQuadTo(12.23f, 4.7f)
                lineTo(7.58f, 9.35f)
                quadTo(7.3f, 9.63f, 7.15f, 9.99f)
                reflectiveQuadTo(7f, 10.75f)
                verticalLineTo(15f)
                quadToRelative(0f, 0.82f, 0.59f, 1.41f)
                reflectiveQuadTo(9f, 17f)
                horizontalLineToRelative(4.23f)
                quadToRelative(0.4f, 0f, 0.76f, -0.15f)
                reflectiveQuadToRelative(0.64f, -0.43f)
                lineTo(19.3f, 11.75f)
                quadToRelative(0.25f, -0.25f, 0.53f, -0.29f)
                quadToRelative(0.27f, -0.04f, 0.55f, 0.09f)
                reflectiveQuadToRelative(0.45f, 0.35f)
                quadTo(21f, 12.13f, 21f, 12.48f)
                verticalLineTo(19f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(19f, 21f)
                horizontalLineTo(5f)
                close()
              }
            }
            .build()
        return _edit_square!!
      }

    private var _edit_square: ImageVector? = null

    // ===== expand_more (unified with keyboard_arrow_down) =====
    public val ExpandMore: ImageVector
      get() = KeyboardArrowDown


    // ===== memory =====
    @Suppress("CheckReturnValue")
    public val Memory: ImageVector
      get() {
        if (_memory != null) {
          return _memory!!
        }
        _memory =
          ImageVector.Builder(
              name = "memory",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(9f, 14f)
                verticalLineTo(10f)
                quadTo(9f, 9.57f, 9.29f, 9.29f)
                quadTo(9.58f, 9f, 10f, 9f)
                horizontalLineToRelative(4f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(15f, 10f)
                verticalLineToRelative(4f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(14f, 15f)
                horizontalLineTo(10f)
                quadTo(9.58f, 15f, 9.29f, 14.71f)
                reflectiveQuadTo(9f, 14f)
                close()
                moveToRelative(0f, 6f)
                verticalLineTo(19f)
                horizontalLineTo(7f)
                quadTo(6.18f, 19f, 5.59f, 18.41f)
                reflectiveQuadTo(5f, 17f)
                verticalLineTo(15f)
                horizontalLineTo(4f)
                quadTo(3.58f, 15f, 3.29f, 14.71f)
                reflectiveQuadTo(3f, 14f)
                reflectiveQuadTo(3.29f, 13.29f)
                reflectiveQuadTo(4f, 13f)
                horizontalLineTo(5f)
                verticalLineTo(11f)
                horizontalLineTo(4f)
                quadTo(3.58f, 11f, 3.29f, 10.71f)
                quadTo(3f, 10.43f, 3f, 10f)
                quadTo(3f, 9.57f, 3.29f, 9.29f)
                reflectiveQuadTo(4f, 9f)
                horizontalLineTo(5f)
                verticalLineTo(7f)
                quadTo(5f, 6.18f, 5.59f, 5.59f)
                reflectiveQuadTo(7f, 5f)
                horizontalLineTo(9f)
                verticalLineTo(4f)
                quadTo(9f, 3.57f, 9.29f, 3.29f)
                quadTo(9.58f, 3f, 10f, 3f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(11f, 4f)
                verticalLineTo(5f)
                horizontalLineToRelative(2f)
                verticalLineTo(4f)
                quadTo(13f, 3.57f, 13.29f, 3.29f)
                reflectiveQuadTo(14f, 3f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(15f, 4f)
                verticalLineTo(5f)
                horizontalLineToRelative(2f)
                quadToRelative(0.82f, 0f, 1.41f, 0.59f)
                quadTo(19f, 6.18f, 19f, 7f)
                verticalLineTo(9f)
                horizontalLineToRelative(1f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 10f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(20f, 11f)
                horizontalLineTo(19f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(1f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 14f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(20f, 15f)
                horizontalLineTo(19f)
                verticalLineToRelative(2f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(17f, 19f)
                horizontalLineTo(15f)
                verticalLineToRelative(1f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(14f, 21f)
                reflectiveQuadTo(13.29f, 20.71f)
                quadTo(13f, 20.43f, 13f, 20f)
                verticalLineTo(19f)
                horizontalLineTo(11f)
                verticalLineToRelative(1f)
                quadToRelative(0f, 0.43f, -0.29f, 0.71f)
                reflectiveQuadTo(10f, 21f)
                quadTo(9.58f, 21f, 9.29f, 20.71f)
                quadTo(9f, 20.43f, 9f, 20f)
                close()
                moveToRelative(8f, -3f)
                verticalLineTo(7f)
                horizontalLineTo(7f)
                verticalLineTo(17f)
                horizontalLineTo(17f)
                close()
              }
            }
            .build()
        return _memory!!
      }

    private var _memory: ImageVector? = null

    // ===== style =====
    @Suppress("CheckReturnValue")
    public val Style: ImageVector
      get() {
        if (_style != null) {
          return _style!!
        }
        _style =
          ImageVector.Builder(
              name = "style",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(3.98f, 19.8f)
                lineTo(3.13f, 19.45f)
                quadTo(2.35f, 19.13f, 2.09f, 18.33f)
                quadTo(1.83f, 17.52f, 2.18f, 16.75f)
                lineToRelative(1.8f, -3.9f)
                verticalLineTo(19.8f)
                close()
                moveToRelative(4f, 2.2f)
                quadTo(7.15f, 22f, 6.56f, 21.41f)
                reflectiveQuadTo(5.98f, 20f)
                verticalLineTo(14f)
                lineToRelative(2.65f, 7.35f)
                quadToRelative(0.08f, 0.17f, 0.15f, 0.34f)
                reflectiveQuadTo(8.98f, 22f)
                horizontalLineToRelative(-1f)
                close()
                moveToRelative(5.15f, -0.1f)
                quadToRelative(-0.8f, 0.3f, -1.55f, -0.07f)
                reflectiveQuadTo(10.53f, 20.65f)
                lineTo(6.08f, 8.45f)
                quadTo(5.78f, 7.65f, 6.13f, 6.89f)
                reflectiveQuadTo(7.28f, 5.85f)
                lineTo(14.83f, 3.1f)
                quadToRelative(0.8f, -0.3f, 1.55f, 0.07f)
                reflectiveQuadToRelative(1.05f, 1.18f)
                lineToRelative(4.45f, 12.2f)
                quadToRelative(0.3f, 0.8f, -0.05f, 1.56f)
                reflectiveQuadToRelative(-1.15f, 1.04f)
                lineTo(13.13f, 21.9f)
                close()
                moveTo(11.69f, 9.71f)
                quadTo(11.98f, 9.42f, 11.98f, 9f)
                quadToRelative(0f, -0.43f, -0.29f, -0.71f)
                reflectiveQuadTo(10.98f, 8f)
                reflectiveQuadTo(10.26f, 8.29f)
                reflectiveQuadTo(9.98f, 9f)
                quadToRelative(0f, 0.42f, 0.29f, 0.71f)
                reflectiveQuadTo(10.98f, 10f)
                reflectiveQuadTo(11.69f, 9.71f)
                close()
              }
            }
            .build()
        return _style!!
      }

    private var _style: ImageVector? = null

    // ===== restore =====
    @Suppress("CheckReturnValue")
    public val Restore: ImageVector
      get() {
        if (_restore != null) {
          return _restore!!
        }
        _restore =
          ImageVector.Builder(
              name = "restore",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12f, 21f)
                quadTo(8.85f, 21f, 6.43f, 19.09f)
                quadTo(4f, 17.18f, 3.28f, 14.2f)
                quadTo(3.18f, 13.83f, 3.43f, 13.51f)
                reflectiveQuadTo(4.1f, 13.15f)
                quadTo(4.5f, 13.1f, 4.83f, 13.3f)
                reflectiveQuadToRelative(0.45f, 0.6f)
                quadToRelative(0.6f, 2.25f, 2.47f, 3.68f)
                reflectiveQuadTo(12f, 19f)
                quadToRelative(2.93f, 0f, 4.96f, -2.04f)
                quadTo(19f, 14.93f, 19f, 12f)
                quadTo(19f, 9.07f, 16.96f, 7.04f)
                reflectiveQuadTo(12f, 5f)
                quadTo(10.28f, 5f, 8.78f, 5.8f)
                reflectiveQuadTo(6.25f, 8f)
                horizontalLineTo(8f)
                quadTo(8.43f, 8f, 8.71f, 8.29f)
                reflectiveQuadTo(9f, 9f)
                quadTo(9f, 9.42f, 8.71f, 9.71f)
                reflectiveQuadTo(8f, 10f)
                horizontalLineTo(4f)
                quadTo(3.58f, 10f, 3.29f, 9.71f)
                reflectiveQuadTo(3f, 9f)
                verticalLineTo(5f)
                quadTo(3f, 4.57f, 3.29f, 4.29f)
                reflectiveQuadTo(4f, 4f)
                reflectiveQuadTo(4.71f, 4.29f)
                reflectiveQuadTo(5f, 5f)
                verticalLineTo(6.35f)
                quadTo(6.28f, 4.75f, 8.11f, 3.88f)
                reflectiveQuadTo(12f, 3f)
                quadToRelative(1.88f, 0f, 3.51f, 0.71f)
                reflectiveQuadToRelative(2.85f, 1.93f)
                reflectiveQuadToRelative(1.93f, 2.85f)
                reflectiveQuadTo(21f, 12f)
                reflectiveQuadToRelative(-0.71f, 3.51f)
                reflectiveQuadToRelative(-1.93f, 2.85f)
                reflectiveQuadToRelative(-2.85f, 1.93f)
                reflectiveQuadTo(12f, 21f)
                close()
                moveToRelative(1f, -9.4f)
                lineToRelative(2.5f, 2.5f)
                quadToRelative(0.28f, 0.28f, 0.28f, 0.7f)
                quadToRelative(0f, 0.43f, -0.28f, 0.7f)
                reflectiveQuadToRelative(-0.7f, 0.28f)
                reflectiveQuadTo(14.1f, 15.5f)
                lineTo(11.3f, 12.7f)
                quadTo(11.15f, 12.55f, 11.08f, 12.36f)
                reflectiveQuadTo(11f, 11.98f)
                verticalLineTo(8f)
                quadTo(11f, 7.57f, 11.29f, 7.29f)
                reflectiveQuadTo(12f, 7f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(13f, 8f)
                verticalLineToRelative(3.6f)
                close()
              }
            }
            .build()
        return _restore!!
      }

    private var _restore: ImageVector? = null

    // ===== drag_handle =====
    @Suppress("CheckReturnValue")
    public val DragHandle: ImageVector
      get() {
        if (_drag_handle != null) {
          return _drag_handle!!
        }
        _drag_handle =
          ImageVector.Builder(
              name = "drag_handle",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(5f, 15f)
                quadTo(4.58f, 15f, 4.29f, 14.71f)
                reflectiveQuadTo(4f, 14f)
                reflectiveQuadTo(4.29f, 13.29f)
                reflectiveQuadTo(5f, 13f)
                horizontalLineTo(19f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(20f, 14f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(19f, 15f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 11f)
                quadTo(4.58f, 11f, 4.29f, 10.71f)
                quadTo(4f, 10.43f, 4f, 10f)
                quadTo(4f, 9.57f, 4.29f, 9.29f)
                reflectiveQuadTo(5f, 9f)
                horizontalLineTo(19f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(20f, 10f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(19f, 11f)
                horizontalLineTo(5f)
                close()
              }
            }
            .build()
        return _drag_handle!!
      }

    private var _drag_handle: ImageVector? = null

    // ===== contrast =====
    @Suppress("CheckReturnValue")
    public val Contrast: ImageVector
      get() {
        if (_contrast != null) {
          return _contrast!!
        }
        _contrast =
          ImageVector.Builder(
              name = "contrast",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(8.1f, 21.21f)
                quadTo(6.28f, 20.43f, 4.93f, 19.08f)
                quadTo(3.58f, 17.73f, 2.79f, 15.9f)
                reflectiveQuadTo(2f, 12f)
                quadTo(2f, 9.92f, 2.79f, 8.1f)
                quadTo(3.58f, 6.27f, 4.93f, 4.93f)
                quadTo(6.28f, 3.57f, 8.1f, 2.79f)
                quadTo(9.93f, 2f, 12f, 2f)
                reflectiveQuadToRelative(3.9f, 0.79f)
                reflectiveQuadToRelative(3.17f, 2.14f)
                quadToRelative(1.35f, 1.35f, 2.14f, 3.17f)
                quadTo(22f, 9.92f, 22f, 12f)
                reflectiveQuadToRelative(-0.79f, 3.9f)
                reflectiveQuadToRelative(-2.14f, 3.17f)
                quadToRelative(-1.35f, 1.35f, -3.17f, 2.14f)
                reflectiveQuadTo(12f, 22f)
                quadTo(9.93f, 22f, 8.1f, 21.21f)
                close()
                moveTo(13f, 19.93f)
                quadToRelative(2.98f, -0.38f, 4.99f, -2.61f)
                reflectiveQuadTo(20f, 12f)
                quadTo(20f, 8.92f, 17.99f, 6.69f)
                reflectiveQuadTo(13f, 4.07f)
                verticalLineTo(19.93f)
                close()
              }
            }
            .build()
        return _contrast!!
      }

    private var _contrast: ImageVector? = null

    // ===== cloud_off =====
    @Suppress("CheckReturnValue")
    public val CloudOff: ImageVector
      get() {
        if (_cloud_off != null) {
          return _cloud_off!!
        }
        _cloud_off =
          ImageVector.Builder(
              name = "cloud_off",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(6.5f, 20f)
                quadTo(4.2f, 20f, 2.6f, 18.4f)
                reflectiveQuadTo(1f, 14.5f)
                quadTo(1f, 12.58f, 2.19f, 11.08f)
                reflectiveQuadTo(5.25f, 9.15f)
                quadTo(5.33f, 8.95f, 5.4f, 8.76f)
                reflectiveQuadTo(5.55f, 8.35f)
                lineTo(2.1f, 4.9f)
                quadTo(1.83f, 4.63f, 1.83f, 4.2f)
                reflectiveQuadTo(2.1f, 3.5f)
                quadTo(2.38f, 3.22f, 2.8f, 3.22f)
                reflectiveQuadTo(3.5f, 3.5f)
                lineToRelative(17f, 17f)
                quadToRelative(0.28f, 0.27f, 0.29f, 0.69f)
                reflectiveQuadTo(20.5f, 21.9f)
                quadToRelative(-0.27f, 0.28f, -0.69f, 0.29f)
                reflectiveQuadTo(19.1f, 21.93f)
                lineTo(17.15f, 20f)
                horizontalLineTo(6.5f)
                close()
                moveTo(21.6f, 18.75f)
                lineTo(8.05f, 5.22f)
                quadTo(8.93f, 4.63f, 9.91f, 4.31f)
                reflectiveQuadTo(12f, 4f)
                quadToRelative(2.93f, 0f, 4.96f, 2.04f)
                reflectiveQuadTo(19f, 11f)
                quadToRelative(1.73f, 0.2f, 2.86f, 1.49f)
                reflectiveQuadTo(23f, 15.5f)
                quadToRelative(0f, 0.98f, -0.38f, 1.81f)
                reflectiveQuadTo(21.6f, 18.75f)
                close()
              }
            }
            .build()
        return _cloud_off!!
      }

    private var _cloud_off: ImageVector? = null

    // ===== visibility =====
    @Suppress("CheckReturnValue")
    public val Visibility: ImageVector
      get() {
        if (_visibility != null) {
          return _visibility!!
        }
        _visibility =
          ImageVector.Builder(
              name = "visibility",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(15.19f, 14.69f)
                quadTo(16.5f, 13.38f, 16.5f, 11.5f)
                reflectiveQuadTo(15.19f, 8.31f)
                reflectiveQuadTo(12f, 7f)
                reflectiveQuadTo(8.81f, 8.31f)
                reflectiveQuadTo(7.5f, 11.5f)
                reflectiveQuadToRelative(1.31f, 3.19f)
                reflectiveQuadTo(12f, 16f)
                reflectiveQuadToRelative(3.19f, -1.31f)
                close()
                moveToRelative(-5.1f, -1.28f)
                quadTo(9.3f, 12.63f, 9.3f, 11.5f)
                reflectiveQuadTo(10.09f, 9.59f)
                reflectiveQuadTo(12f, 8.8f)
                reflectiveQuadToRelative(1.91f, 0.79f)
                quadToRelative(0.79f, 0.79f, 0.79f, 1.91f)
                reflectiveQuadToRelative(-0.79f, 1.91f)
                reflectiveQuadTo(12f, 14.2f)
                reflectiveQuadTo(10.09f, 13.41f)
                close()
                moveTo(5.89f, 17.2f)
                quadTo(3.13f, 15.4f, 1.53f, 12.45f)
                quadTo(1.4f, 12.23f, 1.34f, 11.99f)
                reflectiveQuadTo(1.28f, 11.5f)
                reflectiveQuadTo(1.34f, 11.01f)
                reflectiveQuadTo(1.53f, 10.55f)
                quadTo(3.13f, 7.6f, 5.89f, 5.8f)
                reflectiveQuadTo(12f, 4f)
                reflectiveQuadToRelative(6.11f, 1.8f)
                reflectiveQuadToRelative(4.36f, 4.75f)
                quadToRelative(0.13f, 0.22f, 0.19f, 0.46f)
                reflectiveQuadToRelative(0.06f, 0.49f)
                reflectiveQuadToRelative(-0.06f, 0.49f)
                quadToRelative(-0.06f, 0.24f, -0.19f, 0.46f)
                quadToRelative(-1.6f, 2.95f, -4.36f, 4.75f)
                reflectiveQuadTo(12f, 19f)
                reflectiveQuadTo(5.89f, 17.2f)
                close()
              }
            }
            .build()
        return _visibility!!
      }

    private var _visibility: ImageVector? = null

    // ===== visibility_off =====
    @Suppress("CheckReturnValue")
    public val VisibilityOff: ImageVector
      get() {
        if (_visibility_off != null) {
          return _visibility_off!!
        }
        _visibility_off =
          ImageVector.Builder(
              name = "visibility_off",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(19.1f, 21.9f)
                lineTo(15.6f, 18.45f)
                quadToRelative(-0.88f, 0.28f, -1.78f, 0.41f)
                reflectiveQuadTo(12f, 19f)
                quadTo(8.65f, 19f, 5.88f, 17.2f)
                reflectiveQuadTo(1.53f, 12.45f)
                quadTo(1.4f, 12.23f, 1.34f, 11.99f)
                reflectiveQuadTo(1.28f, 11.5f)
                reflectiveQuadTo(1.34f, 11.01f)
                reflectiveQuadTo(1.53f, 10.55f)
                quadTo(2.08f, 9.57f, 2.7f, 8.65f)
                reflectiveQuadTo(4.15f, 7f)
                lineTo(2.08f, 4.9f)
                quadTo(1.8f, 4.63f, 1.8f, 4.21f)
                reflectiveQuadTo(2.1f, 3.5f)
                quadTo(2.38f, 3.22f, 2.8f, 3.22f)
                reflectiveQuadTo(3.5f, 3.5f)
                lineToRelative(17f, 17f)
                quadToRelative(0.28f, 0.27f, 0.29f, 0.69f)
                reflectiveQuadTo(20.5f, 21.9f)
                quadToRelative(-0.27f, 0.28f, -0.7f, 0.28f)
                reflectiveQuadTo(19.1f, 21.9f)
                close()
                moveTo(12f, 16f)
                quadToRelative(0.28f, 0f, 0.53f, -0.03f)
                reflectiveQuadToRelative(0.5f, -0.1f)
                lineToRelative(-5.4f, -5.4f)
                quadToRelative(-0.07f, 0.25f, -0.1f, 0.5f)
                reflectiveQuadTo(7.5f, 11.5f)
                quadToRelative(0f, 1.88f, 1.31f, 3.19f)
                reflectiveQuadTo(12f, 16f)
                close()
                moveTo(12f, 4f)
                quadToRelative(3.35f, 0f, 6.14f, 1.81f)
                quadToRelative(2.79f, 1.81f, 4.36f, 4.76f)
                quadToRelative(0.13f, 0.2f, 0.19f, 0.44f)
                reflectiveQuadToRelative(0.06f, 0.49f)
                reflectiveQuadTo(22.7f, 11.99f)
                quadToRelative(-0.05f, 0.24f, -0.18f, 0.44f)
                quadToRelative(-0.48f, 0.93f, -1.06f, 1.75f)
                reflectiveQuadToRelative(-1.31f, 1.55f)
                quadToRelative(-0.35f, 0.35f, -0.82f, 0.33f)
                quadTo(18.85f, 16.02f, 18.5f, 15.68f)
                lineToRelative(-2f, -2f)
                quadTo(16.33f, 13.5f, 16.28f, 13.26f)
                reflectiveQuadTo(16.3f, 12.77f)
                quadToRelative(0.1f, -0.32f, 0.15f, -0.63f)
                reflectiveQuadTo(16.5f, 11.5f)
                quadToRelative(0f, -1.88f, -1.31f, -3.19f)
                reflectiveQuadTo(12f, 7f)
                quadTo(11.65f, 7f, 11.35f, 7.05f)
                reflectiveQuadTo(10.73f, 7.2f)
                quadToRelative(-0.25f, 0.07f, -0.5f, 0.02f)
                quadTo(9.98f, 7.18f, 9.8f, 7f)
                lineTo(8.98f, 6.18f)
                quadTo(8.5f, 5.7f, 8.66f, 5.07f)
                quadTo(8.83f, 4.45f, 9.45f, 4.27f)
                quadToRelative(0.63f, -0.13f, 1.26f, -0.2f)
                reflectiveQuadTo(12f, 4f)
                close()
                moveToRelative(1.98f, 5.65f)
                quadToRelative(0.27f, 0.33f, 0.46f, 0.71f)
                reflectiveQuadToRelative(0.24f, 0.81f)
                quadToRelative(0.03f, 0.2f, -0.15f, 0.28f)
                reflectiveQuadTo(14.2f, 11.38f)
                lineTo(12.15f, 9.32f)
                quadTo(12f, 9.17f, 12.09f, 9f)
                quadTo(12.18f, 8.82f, 12.38f, 8.82f)
                quadToRelative(0.48f, 0.05f, 0.88f, 0.26f)
                reflectiveQuadToRelative(0.73f, 0.56f)
                close()
              }
            }
            .build()
        return _visibility_off!!
      }

    private var _visibility_off: ImageVector? = null

    // ===== chevron_right =====
    @Suppress("CheckReturnValue")
    public val ChevronRight: ImageVector
      get() {
        if (_chevron_right != null) {
          return _chevron_right!!
        }
        _chevron_right =
          ImageVector.Builder(
              name = "chevron_right",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12.6f, 12f)
                lineTo(8.7f, 8.1f)
                quadTo(8.43f, 7.82f, 8.43f, 7.4f)
                reflectiveQuadTo(8.7f, 6.7f)
                reflectiveQuadTo(9.4f, 6.43f)
                reflectiveQuadTo(10.1f, 6.7f)
                lineToRelative(4.6f, 4.6f)
                quadToRelative(0.15f, 0.15f, 0.21f, 0.33f)
                reflectiveQuadTo(14.98f, 12f)
                reflectiveQuadToRelative(-0.06f, 0.38f)
                reflectiveQuadTo(14.7f, 12.7f)
                lineToRelative(-4.6f, 4.6f)
                quadTo(9.83f, 17.58f, 9.4f, 17.58f)
                reflectiveQuadTo(8.7f, 17.3f)
                quadTo(8.43f, 17.02f, 8.43f, 16.6f)
                reflectiveQuadTo(8.7f, 15.9f)
                lineTo(12.6f, 12f)
                close()
              }
            }
            .build()
        return _chevron_right!!
      }

    private var _chevron_right: ImageVector? = null

    // ===== info =====
    @Suppress("CheckReturnValue")
    public val Info: ImageVector
      get() {
        if (_info != null) {
          return _info!!
        }
        _info =
          ImageVector.Builder(
              name = "info",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(12.71f, 16.71f)
                quadTo(13f, 16.43f, 13f, 16f)
                verticalLineTo(12f)
                quadToRelative(0f, -0.43f, -0.29f, -0.71f)
                reflectiveQuadTo(12f, 11f)
                reflectiveQuadToRelative(-0.71f, 0.29f)
                reflectiveQuadTo(11f, 12f)
                verticalLineToRelative(4f)
                quadToRelative(0f, 0.43f, 0.29f, 0.71f)
                reflectiveQuadTo(12f, 17f)
                reflectiveQuadToRelative(0.71f, -0.29f)
                close()
                moveToRelative(0f, -8f)
                quadTo(13f, 8.42f, 13f, 8f)
                quadTo(13f, 7.57f, 12.71f, 7.29f)
                reflectiveQuadTo(12f, 7f)
                reflectiveQuadTo(11.29f, 7.29f)
                reflectiveQuadTo(11f, 8f)
                quadToRelative(0f, 0.42f, 0.29f, 0.71f)
                reflectiveQuadTo(12f, 9f)
                reflectiveQuadTo(12.71f, 8.71f)
                close()
                moveTo(12f, 22f)
                quadTo(9.93f, 22f, 8.1f, 21.21f)
                quadTo(6.28f, 20.43f, 4.93f, 19.08f)
                quadTo(3.58f, 17.73f, 2.79f, 15.9f)
                reflectiveQuadTo(2f, 12f)
                quadTo(2f, 9.92f, 2.79f, 8.1f)
                quadTo(3.58f, 6.27f, 4.93f, 4.93f)
                quadTo(6.28f, 3.57f, 8.1f, 2.79f)
                quadTo(9.93f, 2f, 12f, 2f)
                reflectiveQuadToRelative(3.9f, 0.79f)
                reflectiveQuadToRelative(3.17f, 2.14f)
                quadToRelative(1.35f, 1.35f, 2.14f, 3.17f)
                quadTo(22f, 9.92f, 22f, 12f)
                reflectiveQuadToRelative(-0.79f, 3.9f)
                reflectiveQuadToRelative(-2.14f, 3.17f)
                quadToRelative(-1.35f, 1.35f, -3.17f, 2.14f)
                reflectiveQuadTo(12f, 22f)
                close()
              }
            }
            .build()
        return _info!!
      }

    private var _info: ImageVector? = null

    // ===== wallpaper =====
    @Suppress("CheckReturnValue")
    public val Wallpaper: ImageVector
      get() {
        if (_wallpaper != null) {
          return _wallpaper!!
        }
        _wallpaper =
          ImageVector.Builder(
              name = "wallpaper",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(5f, 21f)
                quadTo(4.18f, 21f, 3.59f, 20.41f)
                reflectiveQuadTo(3f, 19f)
                verticalLineTo(14f)
                quadTo(3f, 13.58f, 3.29f, 13.29f)
                reflectiveQuadTo(4f, 13f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(5f, 14f)
                verticalLineToRelative(5f)
                horizontalLineToRelative(5f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(11f, 20f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(10f, 21f)
                horizontalLineTo(5f)
                close()
                moveToRelative(14f, 0f)
                horizontalLineTo(14f)
                quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
                quadTo(13f, 20.43f, 13f, 20f)
                reflectiveQuadToRelative(0.29f, -0.71f)
                reflectiveQuadTo(14f, 19f)
                horizontalLineToRelative(5f)
                verticalLineTo(14f)
                quadToRelative(0f, -0.43f, 0.29f, -0.71f)
                reflectiveQuadTo(20f, 13f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(21f, 14f)
                verticalLineToRelative(5f)
                quadToRelative(0f, 0.82f, -0.59f, 1.41f)
                reflectiveQuadTo(19f, 21f)
                close()
                moveTo(11.25f, 16f)
                lineToRelative(2.6f, -3.48f)
                quadToRelative(0.15f, -0.2f, 0.4f, -0.2f)
                reflectiveQuadToRelative(0.4f, 0.2f)
                lineTo(17.4f, 16.2f)
                quadToRelative(0.2f, 0.25f, 0.05f, 0.53f)
                reflectiveQuadTo(17f, 17f)
                horizontalLineTo(7f)
                quadTo(6.7f, 17f, 6.55f, 16.73f)
                reflectiveQuadTo(6.6f, 16.2f)
                lineToRelative(2f, -2.68f)
                quadTo(8.75f, 13.33f, 9f, 13.33f)
                reflectiveQuadToRelative(0.4f, 0.2f)
                lineTo(11.25f, 16f)
                close()
                moveTo(3f, 5f)
                quadTo(3f, 4.17f, 3.59f, 3.59f)
                reflectiveQuadTo(5f, 3f)
                horizontalLineToRelative(5f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(11f, 4f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(10f, 5f)
                horizontalLineTo(5f)
                verticalLineToRelative(5f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(4f, 11f)
                reflectiveQuadTo(3.29f, 10.71f)
                quadTo(3f, 10.43f, 3f, 10f)
                verticalLineTo(5f)
                close()
                moveTo(21f, 5f)
                verticalLineToRelative(5f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(20f, 11f)
                reflectiveQuadTo(19.29f, 10.71f)
                quadTo(19f, 10.43f, 19f, 10f)
                verticalLineTo(5f)
                horizontalLineTo(14f)
                quadTo(13.58f, 5f, 13.29f, 4.71f)
                reflectiveQuadTo(13f, 4f)
                quadTo(13f, 3.57f, 13.29f, 3.29f)
                reflectiveQuadTo(14f, 3f)
                horizontalLineToRelative(5f)
                quadToRelative(0.83f, 0f, 1.41f, 0.59f)
                reflectiveQuadTo(21f, 5f)
                close()
                moveTo(14.43f, 9.57f)
                quadTo(14f, 9.15f, 14f, 8.5f)
                reflectiveQuadTo(14.43f, 7.43f)
                reflectiveQuadTo(15.5f, 7f)
                reflectiveQuadToRelative(1.07f, 0.43f)
                reflectiveQuadTo(17f, 8.5f)
                reflectiveQuadTo(16.58f, 9.57f)
                reflectiveQuadTo(15.5f, 10f)
                reflectiveQuadTo(14.43f, 9.57f)
                close()
              }
            }
            .build()
        return _wallpaper!!
      }

    private var _wallpaper: ImageVector? = null

    // ===== keyboard_arrow_down =====
    @Suppress("CheckReturnValue")
    public val KeyboardArrowDown: ImageVector
      get() {
        if (_keyboard_arrow_down != null) {
          return _keyboard_arrow_down!!
        }
        _keyboard_arrow_down =
          ImageVector.Builder(
              name = "keyboard_arrow_down",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(11.63f, 14.91f)
                quadTo(11.45f, 14.85f, 11.3f, 14.7f)
                lineTo(6.7f, 10.1f)
                quadTo(6.43f, 9.82f, 6.43f, 9.4f)
                quadTo(6.43f, 8.98f, 6.7f, 8.7f)
                reflectiveQuadTo(7.4f, 8.42f)
                reflectiveQuadTo(8.1f, 8.7f)
                lineTo(12f, 12.6f)
                lineTo(15.9f, 8.7f)
                quadTo(16.18f, 8.42f, 16.6f, 8.42f)
                reflectiveQuadTo(17.3f, 8.7f)
                reflectiveQuadToRelative(0.27f, 0.7f)
                reflectiveQuadTo(17.3f, 10.1f)
                lineToRelative(-4.6f, 4.6f)
                quadToRelative(-0.15f, 0.15f, -0.33f, 0.21f)
                reflectiveQuadTo(12f, 14.98f)
                reflectiveQuadTo(11.63f, 14.91f)
                close()
              }
            }
            .build()
        return _keyboard_arrow_down!!
      }

    private var _keyboard_arrow_down: ImageVector? = null

    // ===== share =====
    @Suppress("CheckReturnValue")
    public val Share: ImageVector
      get() {
        if (_share != null) {
          return _share!!
        }
        _share =
          ImageVector.Builder(
              name = "share",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(17f, 22f)
                quadToRelative(-1.25f, 0f, -2.13f, -0.88f)
                reflectiveQuadTo(14f, 19f)
                quadToRelative(0f, -0.15f, 0.08f, -0.7f)
                lineTo(7.05f, 14.2f)
                quadToRelative(-0.4f, 0.38f, -0.93f, 0.59f)
                reflectiveQuadTo(5f, 15f)
                quadTo(3.75f, 15f, 2.88f, 14.13f)
                reflectiveQuadTo(2f, 12f)
                reflectiveQuadTo(2.88f, 9.88f)
                reflectiveQuadTo(5f, 9f)
                quadTo(5.6f, 9f, 6.13f, 9.21f)
                reflectiveQuadTo(7.05f, 9.8f)
                lineTo(14.08f, 5.7f)
                quadTo(14.03f, 5.52f, 14.01f, 5.36f)
                reflectiveQuadTo(14f, 5f)
                quadTo(14f, 3.75f, 14.88f, 2.88f)
                reflectiveQuadTo(17f, 2f)
                reflectiveQuadToRelative(2.13f, 0.88f)
                reflectiveQuadTo(20f, 5f)
                reflectiveQuadTo(19.13f, 7.13f)
                reflectiveQuadTo(17f, 8f)
                quadTo(16.4f, 8f, 15.88f, 7.79f)
                reflectiveQuadTo(14.95f, 7.2f)
                lineTo(7.93f, 11.3f)
                quadToRelative(0.05f, 0.18f, 0.06f, 0.34f)
                reflectiveQuadTo(8f, 12f)
                reflectiveQuadTo(7.99f, 12.36f)
                reflectiveQuadTo(7.93f, 12.7f)
                lineToRelative(7.03f, 4.1f)
                quadToRelative(0.4f, -0.38f, 0.92f, -0.59f)
                reflectiveQuadTo(17f, 16f)
                quadToRelative(1.25f, 0f, 2.13f, 0.88f)
                reflectiveQuadTo(20f, 19f)
                reflectiveQuadToRelative(-0.88f, 2.13f)
                reflectiveQuadTo(17f, 22f)
                close()
              }
            }
            .build()
        return _share!!
      }

    private var _share: ImageVector? = null

    // ===== text_fields =====
    @Suppress("CheckReturnValue")
    public val TextFields: ImageVector
      get() {
        if (_text_fields != null) {
          return _text_fields!!
        }
        _text_fields =
          ImageVector.Builder(
              name = "text_fields",
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
            )
            .apply {
              path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
              ) {
                moveTo(7.44f, 19.56f)
                quadTo(7f, 19.13f, 7f, 18.5f)
                verticalLineTo(7f)
                horizontalLineTo(3.5f)
                quadTo(2.88f, 7f, 2.44f, 6.56f)
                reflectiveQuadTo(2f, 5.5f)
                reflectiveQuadTo(2.44f, 4.44f)
                reflectiveQuadTo(3.5f, 4f)
                horizontalLineToRelative(10f)
                quadToRelative(0.63f, 0f, 1.06f, 0.44f)
                reflectiveQuadTo(15f, 5.5f)
                reflectiveQuadTo(14.56f, 6.56f)
                reflectiveQuadTo(13.5f, 7f)
                horizontalLineTo(10f)
                verticalLineTo(18.5f)
                quadToRelative(0f, 0.63f, -0.44f, 1.06f)
                reflectiveQuadTo(8.5f, 20f)
                reflectiveQuadTo(7.44f, 19.56f)
                close()
                moveToRelative(9f, 0f)
                quadTo(16f, 19.13f, 16f, 18.5f)
                verticalLineTo(12f)
                horizontalLineTo(14.5f)
                quadToRelative(-0.63f, 0f, -1.06f, -0.44f)
                reflectiveQuadTo(13f, 10.5f)
                reflectiveQuadTo(13.44f, 9.44f)
                reflectiveQuadTo(14.5f, 9f)
                horizontalLineToRelative(6f)
                quadToRelative(0.63f, 0f, 1.06f, 0.44f)
                reflectiveQuadTo(22f, 10.5f)
                reflectiveQuadToRelative(-0.44f, 1.06f)
                reflectiveQuadTo(20.5f, 12f)
                horizontalLineTo(19f)
                verticalLineToRelative(6.5f)
                quadToRelative(0f, 0.63f, -0.44f, 1.06f)
                reflectiveQuadTo(17.5f, 20f)
                reflectiveQuadTo(16.44f, 19.56f)
                close()
              }
            }
            .build()
        return _text_fields!!
      }

    private var _text_fields: ImageVector? = null
}
