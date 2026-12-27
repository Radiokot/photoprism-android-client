package ua.com.radiokot.photoprism

import org.junit.Assert
import org.junit.Test
import ua.com.radiokot.photoprism.features.gallery.data.model.GalleryMedia

class GalleryMediaLiveTest {
    @Test
    fun shouldAllowUnknownDuration() {
        val live = GalleryMedia.TypeData.Live(
            fullDurationMs = null,
            kind = GalleryMedia.TypeData.Live.Kind.OTHER,
        )

        Assert.assertNull(live.fullDurationMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun shouldRejectZeroDuration() {
        GalleryMedia.TypeData.Live(
            fullDurationMs = 0L,
            kind = GalleryMedia.TypeData.Live.Kind.OTHER,
        )
    }
}
