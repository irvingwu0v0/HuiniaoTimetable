package com.irvingwu.huiniaotable

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.irvingwu.huiniaotable.notify.ClassNotifier
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** 真机通知构建冒烟测试：确保提醒与实时通知不会在系统 API 上崩溃。 */
@RunWith(AndroidJUnit4::class)
class NotificationInstrumentedTest {
    @Test
    fun liveUpdateNotificationDoesNotCrash() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertNotNull(ClassNotifier.previewLiveUpdate(context))
        ClassNotifier.clearNotifications(context)
    }

    @Test
    fun reminderNotificationDoesNotCrash() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertNotNull(ClassNotifier.previewReminder(context))
        ClassNotifier.clearNotifications(context)
    }
}
