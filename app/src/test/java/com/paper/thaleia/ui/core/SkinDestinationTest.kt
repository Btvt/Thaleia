package com.paper.thaleia.ui.core

import com.paper.thaleia.ui.theme.SkinManager
import com.paper.thaleia.data.AppSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinDestinationTest {
    @Test
    fun `routes map to shared semantic destinations`() {
        assertEquals(SkinDestination.HOME, SkinDestinationMapper.fromRoute("home"))
        assertEquals(SkinDestination.CALENDAR, SkinDestinationMapper.fromRoute("calendar?month=2026-12"))
        assertEquals(SkinDestination.STATISTICS, SkinDestinationMapper.fromRoute("statistics"))
        assertEquals(SkinDestination.SETTINGS, SkinDestinationMapper.fromRoute("settings"))
        assertEquals(SkinDestination.APPEARANCE, SkinDestinationMapper.fromRoute("appearance"))
        assertEquals(SkinDestination.NOTIFICATIONS, SkinDestinationMapper.fromRoute("notifications"))
        assertEquals(SkinDestination.HELP, SkinDestinationMapper.fromRoute("help"))
        assertEquals(SkinDestination.CYCLE_PHASES, SkinDestinationMapper.fromRoute("cycle_phases"))
        assertEquals(SkinDestination.DAY_EDIT, SkinDestinationMapper.fromRoute("dayEdit/{date}"))
        assertNull(SkinDestinationMapper.fromRoute("unknown"))
        assertNull(SkinDestinationMapper.fromRoute(null))
    }

    @Test
    fun `every skin uses the same primary destinations`() {
        assertEquals(4, SkinDestinationMapper.primaryDestinations.size)
        assertTrue(SkinDestinationMapper.primaryDestinations.all { it.isPrimary })
        assertTrue(
            SkinDestinationMapper.primaryDestinations.containsAll(
                listOf(
                    SkinDestination.HOME,
                    SkinDestination.CALENDAR,
                    SkinDestination.STATISTICS,
                    SkinDestination.SETTINGS,
                ),
            ),
        )
    }

    @Test
    fun `every skin has metadata`() {
        assertEquals(4, SkinManager.skins.size)
        assertEquals(AppSkin.entries, SkinManager.skins)
        SkinManager.skins.forEach { skin ->
            val info = SkinManager.info(skin)
            assertTrue(info.nameRes != 0)
            assertTrue(info.taglineRes != 0)
            assertTrue(info.descriptionRes != 0)
            assertTrue(info.navigationRes != 0)
        }
    }
}
