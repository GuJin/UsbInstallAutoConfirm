package com.gujin.usbinstallautoconfirm

import org.junit.Assert.*
import org.junit.Test

class PopupRuleTest {
    private fun dialog(name: String = "测试应用") = listOf(
        PopupRule.Element(PopupRule.TITLE, "USB安装提示", true, true, false),
        PopupRule.Element(PopupRule.DESCRIPTION, "正在通过USB安装此应用，是否继续？", true, true, false),
        PopupRule.Element("com.miui.securitycenter:id/name", name, true, true, false),
        PopupRule.Element(PopupRule.CONTINUE, "继续安装", true, true, true),
        PopupRule.Element("android:id/button1", "拒绝（8）", true, true, true)
    )

    @Test fun allApplicationNamesAreAccepted() {
        for (name in listOf("测试应用", "其他应用", "USB 安装自动确认", "")) {
            assertTrue(PopupRule.matches(PopupRule.PACKAGE, dialog(name)))
        }
        assertTrue(PopupRule.matches(PopupRule.PACKAGE, dialog().filterNot { it.id?.endsWith("/name") == true }))
    }

    @Test fun otherPackagesAndPermissionDialogsAreIgnored() {
        assertFalse(PopupRule.matches("com.android.settings", dialog()))
        for (id in listOf(PopupRule.TITLE, PopupRule.DESCRIPTION)) {
            assertFalse(PopupRule.matches(PopupRule.PACKAGE, dialog().filterNot { it.id == id }))
            val changed = dialog().map { if (it.id == id) it.copy(text = "其他权限申请") else it }
            assertFalse(PopupRule.matches(PopupRule.PACKAGE, changed))
        }
    }

    @Test fun refusalAndUnavailableButtonsAreNeverClicked() {
        for (bad in listOf(
            dialog()[3].copy(text = "拒绝"),
            dialog()[3].copy(enabled = false),
            dialog()[3].copy(visible = false),
            dialog()[3].copy(clickable = false)
        )) {
            assertFalse(PopupRule.matches(PopupRule.PACKAGE, dialog().toMutableList().apply { set(3, bad) }))
        }
    }

    @Test fun ambiguousDialogsAreIgnored() {
        for (node in dialog().filter { it.id in setOf(PopupRule.TITLE, PopupRule.DESCRIPTION, PopupRule.CONTINUE) }) {
            assertFalse(PopupRule.matches(PopupRule.PACKAGE, dialog() + node))
        }
    }
}
