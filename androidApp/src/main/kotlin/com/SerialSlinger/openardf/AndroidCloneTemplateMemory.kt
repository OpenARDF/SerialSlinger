@file:Suppress("PackageName")

package com.SerialSlinger.openardf

import com.openardf.serialslinger.model.DeviceSettings
import com.openardf.serialslinger.model.DeviceSnapshot
import com.openardf.serialslinger.model.SavedCloneSettings

/** The template and its source identity must survive updates of clone targets together. */
internal class AndroidCloneTemplateMemory {
    var settings: DeviceSettings? = null
    var sourceDeviceUniqueId: String? = null
    var daysRemaining: Int? = null
    var timedEventEditsLocked: Boolean = false
    var sourceProduct: String? = null

    fun useSaved(record: SavedCloneSettings) {
        // Restore only the clone source. The visible form and clock belong to the target.
        settings = record.settings
        sourceDeviceUniqueId = record.sourceUid
        sourceProduct = record.sourceProduct
        daysRemaining = null
        timedEventEditsLocked = true
    }

    fun seedIfEmpty(snapshot: DeviceSnapshot?) {
        if (settings != null || snapshot == null) return
        load(snapshot, locked = false)
    }

    fun load(snapshot: DeviceSnapshot, locked: Boolean = true) {
        settings = snapshot.settings
        sourceProduct = snapshot.info.productName
        sourceDeviceUniqueId = snapshot.info.deviceUniqueId
        daysRemaining = snapshot.status.daysRemaining
        timedEventEditsLocked = locked
    }
}
