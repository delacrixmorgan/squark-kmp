package com.delacrixmorgan.squark.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

private const val TIMEOUT_MS = 5_000L

/** The app under test. Passed in by the Baseline Profile Gradle plugin. */
val targetAppId: String
    get() = InstrumentationRegistry.getArguments().getString("targetAppId")
        ?: error("targetAppId not passed as instrumentation runner arg")

fun MacrobenchmarkScope.waitForTable(): UiObject2 =
    device.wait(Until.findObject(By.res("currency_table")), TIMEOUT_MS)
        ?: error("Currency table not found")

/** Swipes the conversion table, expands/collapses a row and swaps currencies. */
fun MacrobenchmarkScope.tableJourney() {
    val table = waitForTable()
    // Keep the gesture away from the screen edges so it isn't treated as system back.
    table.setGestureMargin(device.displayWidth / 5)

    repeat(2) {
        table.swipe(Direction.LEFT, 0.6F)
        device.waitForIdle()
    }
    repeat(2) {
        table.swipe(Direction.RIGHT, 0.6F)
        device.waitForIdle()
    }

    // Expand a row into its accordion, then collapse it again (any tap collapses it).
    device.findObjects(By.res("table_row")).getOrNull(2)?.let { row ->
        row.click()
        device.waitForIdle()
        waitForTable().click()
        device.waitForIdle()
    }

    // Swap twice so the persisted currency pair is unchanged.
    repeat(2) {
        device.findObject(By.desc("Swap"))?.click()
        device.waitForIdle()
    }
}

/** Opens the currency picker, scrolls the list, visits Settings, then returns to the table. */
fun MacrobenchmarkScope.currencyPickerJourney() {
    waitForTable()
    device.findObject(By.res("base_currency"))?.click() ?: return

    device.wait(Until.findObject(By.res("currency_list")), TIMEOUT_MS)?.let { list ->
        list.setGestureMargin(device.displayWidth / 5)
        list.fling(Direction.DOWN)
        device.waitForIdle()
        list.fling(Direction.UP)
        device.waitForIdle()
    }

    device.findObject(By.desc("Settings"))?.let { settingsTab ->
        settingsTab.click()
        device.waitForIdle()
    }

    // Back out to the table; the exact number of presses depends on the bottom-nav back stack.
    repeat(3) {
        if (device.hasObject(By.res("currency_table"))) return
        device.pressBack()
        device.waitForIdle()
    }
    waitForTable()
}
