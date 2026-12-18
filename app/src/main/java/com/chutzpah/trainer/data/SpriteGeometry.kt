package com.chutzpah.trainer.data

/** Coordinates are normalized using each source canvas height, not its current visible bounding box.
 * The union and pivot are constant for the full set, so expression changes do not zoom or jump. */
data class Envelope(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top
}
data class Placement(val x: Float, val y: Float, val width: Float, val height: Float, val scale: Float)

object SpriteGeometry {
    fun envelope(frames: Collection<FrameEntry>): Envelope? {
        val boxes = frames.mapNotNull { frame ->
            val w = frame.size.getOrNull(0)?.toFloat() ?: return@mapNotNull null
            val h = frame.size.getOrNull(1)?.toFloat() ?: return@mapNotNull null
            if (w <= 0 || h <= 0 || frame.alphaBox.size != 4) return@mapNotNull null
            val b = frame.alphaBox
            Envelope((b[0] - w / 2f) / h, b[1] / h, (b[2] - w / 2f) / h, b[3] / h)
        }
        if (boxes.isEmpty()) return null
        return Envelope(boxes.minOf { it.left }, boxes.minOf { it.top }, boxes.maxOf { it.right }, boxes.maxOf { it.bottom })
    }
    fun fit(frame: FrameEntry, union: Envelope, slotWidth: Float, slotHeight: Float,
        widthFraction: Float = .76f, heightFraction: Float = .90f, baseline: Boolean = false): Placement? {
        val w = frame.size.getOrNull(0)?.toFloat() ?: return null
        val h = frame.size.getOrNull(1)?.toFloat() ?: return null
        if (w <= 0 || h <= 0 || union.width <= 0 || union.height <= 0 || slotWidth <= 0 || slotHeight <= 0) return null
        val scale = minOf(slotWidth * widthFraction.coerceIn(.1f, 1f) / union.width,
            slotHeight * heightFraction.coerceIn(.1f, 1f) / union.height)
        val cx = slotWidth / 2f - (union.left + union.right) * scale / 2f
        val cy = if (baseline) slotHeight * .96f - union.bottom * scale
            else slotHeight / 2f - (union.top + union.bottom) * scale / 2f
        return Placement(cx - w / h * scale / 2f, cy, w / h * scale, scale, scale)
    }
}
