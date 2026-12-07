package com.elbadaernu.vr.backdesk.ui.launcher.components

/**
 * 连续点击手势检测器：仅在相邻点击间隔不超过 [maxGapMillis] 时累计，达到 [requiredTaps] 次后触发一次。
 *
 * 用于把不希望直接暴露在界面上的入口（例如「已隐藏应用」）改为隐藏手势：
 * 间隔超时即视为新一轮点击重新计数，触发后自动复位，避免零散点击被误拼成一次手势。
 */
class RepeatedTapDetector(
    private val requiredTaps: Int,
    private val maxGapMillis: Long,
) {
    init {
        require(requiredTaps > 0) { "requiredTaps must be positive" }
        require(maxGapMillis > 0) { "maxGapMillis must be positive" }
    }

    private var tapCount = 0
    private var lastTapAtMillis: Long? = null

    /**
     * 记录一次点击。
     *
     * @return true 表示本次点击凑满连击，且内部计数已复位；调用方应执行隐藏入口的跳转。
     */
    fun onTap(nowMillis: Long): Boolean {
        val previousTapAtMillis = lastTapAtMillis
        tapCount = if (previousTapAtMillis == null || nowMillis - previousTapAtMillis > maxGapMillis) {
            1
        } else {
            tapCount + 1
        }
        lastTapAtMillis = nowMillis
        if (tapCount < requiredTaps) {
            return false
        }
        reset()
        return true
    }

    /** 清空当前计数，例如手势被其他操作打断时。 */
    fun reset() {
        tapCount = 0
        lastTapAtMillis = null
    }
}
