package dev.gym.companion

import android.app.Application
import android.net.Uri
import android.os.Looper
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.Logbook
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class GymViewModelTest {
    private val app = RuntimeEnvironment.getApplication() as Application
    private val vm = GymViewModel(app)

    @Before fun waitUntilIdle() {
        val deadline = System.currentTimeMillis() + 10_000
        while (vm.busy || vm.book == null) {
            assertTrue("Timed out", System.currentTimeMillis() < deadline)
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }

    private fun commit(next: Logbook) {
        vm.commit(next)
        waitUntilIdle()
        assertNull(vm.error)
    }

    @Test fun failedImportKeepsTheWorkoutsAndSaysWhy() {
        val workouts = Logbook(routine = listOf(Exercise("Press", 40_000)))
        commit(workouts)
        val file = File(app.cacheDir, "broken.json").apply { writeText("""{"version":2}""") }
        vm.importHistory(Uri.fromFile(file)) { fail("A broken file was imported") }
        waitUntilIdle()
        assertEquals(R.string.error_import_history, vm.error)
        assertEquals(workouts, vm.book)
        vm.dismissError()
        assertNull(vm.error)
    }

    @Test fun removedPhotoIsDeletedOnceNothingUsesIt() {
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
