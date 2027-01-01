package dev.gym.companion

import android.app.Application
import android.os.Looper
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.Logbook
import java.io.File
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GymViewModelTest {
    private val app = RuntimeEnvironment.getApplication() as Application
    private val vm = GymViewModel(app)

    private fun waitUntilIdle() {
        val deadline = System.currentTimeMillis() + 10_000
        while (vm.busy || vm.book == null) {
            assertTrue("Timed out", System.currentTimeMillis() < deadline)
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        assertNull(vm.error)
    }

    private fun commit(next: Logbook) {
        vm.commit(next)
        waitUntilIdle()
    }

    @Test fun removedPhotoIsDeletedOnceNothingUsesIt() {
        waitUntilIdle()
        val photo = File(app.filesDir, "${UUID.randomUUID()}.jpg").apply { writeText("photo") }
        val press = Exercise("Press", 40000, photo = photo.name)
        commit(Logbook(active = GymDay(listOf(press)), routine = listOf(press)))
        val day = vm.book!!.active!!
        commit(vm.book!!.update(day.save(press.copy(photo = null))))
        assertTrue("The routine still uses the photo", photo.exists())
        commit(vm.book!!.finish())
        assertFalse(photo.exists())
    }
}
