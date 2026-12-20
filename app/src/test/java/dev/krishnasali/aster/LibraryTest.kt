package dev.krishnasali.aster

import org.junit.Assert.*
import org.junit.Test

class LibraryTest {
    private val apps = listOf(Entry("com.calc/A", "Calculator"), Entry("maps/app", "Google Maps"),
        Entry("com.foo/C", "Café"), Entry("com.phone/X", "Phone"), Entry("com.office/Y", "Office"))

    @Test fun exactNameFirst() = assertEquals("Phone", search(apps, "PHONE").first().name)
    @Test fun ignoresAccents() = assertEquals("Café", search(apps, "cafe").single().name)
    @Test fun initialsWork() = assertEquals("Google Maps", search(apps, "gm").single().name)
    @Test fun emptySearchKeepsOrder() = assertEquals(apps, search(apps, " "))
    @Test fun staleAndDuplicatePins() =
        assertEquals(listOf(apps.first()), dock(listOf("gone", "com.calc/A", "com.calc/A"), apps))
    @Test fun spacesPreferDifferentApps() {
        assertEquals("com.phone/X", suggestions(apps, Space.DAILY).first())
        assertEquals("com.calc/A", suggestions(apps, Space.FOCUS).first())
    }
    @Test fun dockCapacity() = assertEquals(4, dock(apps.map { it.id }, apps).size)
    @Test fun reorder() = assertEquals(listOf("b", "a"), movePin(listOf("a", "b"), "b", -1))
    @Test fun boundaryMovesIgnored() = assertEquals(listOf("a"), movePin(listOf("a"), "a", -1))
    @Test fun sessionBounds() {
        assertEquals(0L, remaining(100, 200))
        assertEquals(45L, remaining(145, 100))
        assertEquals(SESSION_MS, remaining(SESSION_MS * 2, 0))
    }
}
