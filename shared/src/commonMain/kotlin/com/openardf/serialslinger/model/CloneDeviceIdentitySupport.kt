package com.openardf.serialslinger.model

enum class CloneDeviceIdentityComparison {
    DIFFERENT,
    SAME,
    UNAVAILABLE,
}

object CloneDeviceIdentitySupport {
    fun compare(
        templateSourceDeviceUniqueId: String?,
        targetDeviceUniqueId: String?,
    ): CloneDeviceIdentityComparison {
        val sourceId = templateSourceDeviceUniqueId.normalizedDeviceUniqueId()
        val targetId = targetDeviceUniqueId.normalizedDeviceUniqueId()
        return when {
            sourceId == null && targetId == null -> CloneDeviceIdentityComparison.UNAVAILABLE
            sourceId == targetId -> CloneDeviceIdentityComparison.SAME
            else -> CloneDeviceIdentityComparison.DIFFERENT
        }
    }

    // Headless callers have no operator confirmation and must still reject a self-clone.
    fun requireDifferentDevice(
        templateSourceDeviceUniqueId: String?,
        targetDeviceUniqueId: String?,
    ) {
        if (compare(templateSourceDeviceUniqueId, targetDeviceUniqueId) != CloneDeviceIdentityComparison.SAME) {
            return
        }
        val sourceId = requireNotNull(templateSourceDeviceUniqueId.normalizedDeviceUniqueId())
        error(
            "Clone cancelled because the attached SignalSlinger is the same unit that supplied " +
                "the clone template (unit $sourceId). Use Clone in the app to confirm a restore to the original source.",
        )
    }

    private fun String?.normalizedDeviceUniqueId(): String? =
        this
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?.uppercase()
}
