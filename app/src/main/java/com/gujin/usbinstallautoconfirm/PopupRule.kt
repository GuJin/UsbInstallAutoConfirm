package com.gujin.usbinstallautoconfirm

/** Match only the actual Xiaomi USB dialog captured on this device. */
internal object PopupRule {
    const val PACKAGE = "com.miui.securitycenter"
    const val PANEL = "$PACKAGE:id/parentPanel"
    const val TITLE = "$PACKAGE:id/alertTitle"
    const val DESCRIPTION = "$PACKAGE:id/desc"
    const val CONTINUE = "android:id/button2"

    data class Element(
        val id: String?, val text: String, val visible: Boolean,
        val enabled: Boolean, val clickable: Boolean
    )

    fun matches(pkg: String?, elements: List<Element>): Boolean {
        if (pkg != PACKAGE) return false
        fun unique(id: String) = elements.filter { it.id == id && it.visible }.singleOrNull()
        if (clean(unique(TITLE)?.text.orEmpty()) != "USB安装提示" ||
            clean(unique(DESCRIPTION)?.text.orEmpty()) != "正在通过USB安装此应用，是否继续？") return false
        val button = unique(CONTINUE) ?: return false
        return clean(button.text) == "继续安装" && button.enabled && button.clickable
    }

    private fun clean(text: String) = text.filterNot(Char::isWhitespace)
}
