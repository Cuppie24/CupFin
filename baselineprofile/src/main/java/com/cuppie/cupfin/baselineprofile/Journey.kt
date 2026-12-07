package com.cuppie.cupfin.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

const val PACKAGE = "com.cuppie.cupfin"
private const val TIMEOUT = 5_000L

/** Waits for the first screen with real data (the app holds its first frame until then). */
fun MacrobenchmarkScope.waitForHome() {
    check(device.wait(Until.hasObject(By.text("Потрачено")), TIMEOUT)) { "Главная did not appear" }
}

private fun MacrobenchmarkScope.tap(selector: BySelector) {
    val node = device.wait(Until.findObject(selector), TIMEOUT) ?: error("Not found: $selector")
    node.click()
    device.waitForIdle()
}

/** A full-height fling over the middle of the screen, in the given direction of travel. */
private fun MacrobenchmarkScope.fling(direction: Direction) {
    val w = device.displayWidth
    val h = device.displayHeight
    val (from, to) = if (direction == Direction.DOWN) h * 3 / 4 to h / 4 else h / 4 to h * 3 / 4
    device.swipe(w / 2, from, w / 2, to, 8)
    // waitForIdle() does not wait for a Compose fling to end, and a tap during a fling only stops
    // the list instead of clicking: let it settle.
    Thread.sleep(FLING_SETTLE_MS)
    device.waitForIdle()
}

private const val FLING_SETTLE_MS = 1_200L

/**
 * What a user does most: every tab, scrolling, the period and filter panels, the add form with the
 * keypad, and the settings pages. Everything this touches goes into the profile.
 */
fun MacrobenchmarkScope.everydayJourney() {
    waitForHome()
    fling(Direction.DOWN)
    fling(Direction.UP)

    tap(By.text("Этот месяц"))
    device.pressBack()
    device.waitForIdle()

    tap(By.desc("История"))
    fling(Direction.DOWN)
    fling(Direction.DOWN)
    fling(Direction.UP)
    fling(Direction.UP)
    tap(By.desc("Фильтры"))
    tap(By.text("Готово"))

    tap(By.desc("Подписки"))
    tap(By.desc("Добавить подписку"))
    device.pressBack()
    device.waitForIdle()

    tap(By.desc("Главная"))
    tap(By.desc("Добавить расход"))
    for (key in listOf("1", "2", "5", "000")) tap(By.desc(key))
    tap(By.desc("Стереть"))
    device.pressBack()
    device.waitForIdle()

    tap(By.desc("Настройки"))
    tap(By.text("Месячные лимиты"))
    tap(By.text("Продукты"))
    device.pressBack()
    device.pressBack()
    device.waitForIdle()
}
