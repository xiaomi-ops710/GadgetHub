package com.amiami.gadgethub.appfunctions

import android.app.PendingIntent
import androidx.appfunctions.AppFunctionSerializable

/** A non-sensitive summary of a registered gadget in GadgetHub. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class GadgetSummaryItem(
    /** The unique numeric ID of the gadget. */
    val id: Long,
    /** The display model name of the gadget. */
    val name: String,
    /** The manufacturer or brand name, or empty if unset. */
    val manufacturer: String,
    /** The gadget category label (Smartphone, Tablet, Earphones, Smartwatch, or PC). */
    val category: String,
    /** The ownership status label (Owned, Wishlist, or Past). */
    val status: String,
    /** The primary usage role label, or empty if unset. */
    val role: String,
    /** A concise one-line highlight of key hardware specifications. */
    val keyHighlight: String,
)

/** Search result containing matching gadgets and the total matched count. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class GadgetSearchResult(
    /** Total number of matching gadgets before applying the result limit. */
    val totalMatchedCount: Int,
    /** List of matching gadget summaries, ordered by ownership and update recency. */
    val items: List<GadgetSummaryItem>,
)

/** A single key hardware specification label and value pair. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class GadgetSpecEntry(
    /** The specification attribute label (for example, SoC, CPU, ANC, or Battery). */
    val label: String,
    /** The formatted specification value. */
    val value: String,
)

/** Detailed non-sensitive hardware specifications for a single registered gadget. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class GadgetKeySpecsResult(
    /** The unique numeric ID of the gadget. */
    val id: Long,
    /** The display model name of the gadget. */
    val name: String,
    /** The manufacturer or brand name. */
    val manufacturer: String,
    /** The gadget category label. */
    val category: String,
    /** The ownership status label. */
    val status: String,
    /** A concise human-readable hardware summary sentence. */
    val summary: String,
    /** List of structured key hardware specification entries for this gadget's category. */
    val specs: List<GadgetSpecEntry>,
)

/** Result describing an in-app screen that can be opened via an immutable PendingIntent. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class OpenGadgetScreenResult(
    /** Canonical identifier of the target GadgetHub screen. */
    val screenName: String,
    /** Short Japanese description of the screen that will be opened. */
    val description: String,
    /** Explicit immutable PendingIntent that opens the requested GadgetHub screen. */
    val intentToOpen: PendingIntent,
)
