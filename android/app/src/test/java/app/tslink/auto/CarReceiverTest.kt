package app.tslink.auto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarReceiverTest {
    private val car = "AA:BB:CC:DD:EE:FF"
    private val on = "android.bluetooth.device.action.ACL_CONNECTED"
    private val off = "android.bluetooth.device.action.ACL_DISCONNECTED"

    @Test fun carConnectStartsAndDisconnectStops() {
        assertEquals(CarReceiver.Action.START, decide(on, car, car))
        assertEquals(CarReceiver.Action.STOP, decide(off, car, car))
        assertEquals(CarReceiver.Action.START, decide(on, car.lowercase(), car))
    }

    @Test fun otherDevicesAndNoCarDoNothing() {
        assertEquals(CarReceiver.Action.NONE, decide(on, "11:22:33:44:55:66", car))
        assertEquals(CarReceiver.Action.NONE, decide(on, car, null))
        assertEquals(CarReceiver.Action.NONE, decide(on, null, car))
        assertEquals(CarReceiver.Action.NONE, decide("android.intent.action.BOOT_COMPLETED", car, car))
    }

    @Test fun disconnectMatchesCaseInsensitivelyToo() {
        assertEquals(CarReceiver.Action.STOP, decide(off, car.lowercase(), car))
        assertEquals(CarReceiver.Action.STOP, decide(off, car, car.lowercase()))
    }

    @Test fun nullOrUnrelatedActionsDoNothing() {
        assertEquals(CarReceiver.Action.NONE, decide(null, car, car))
        assertEquals(CarReceiver.Action.NONE, decide("android.bluetooth.device.action.ACL_DISCONNECT_REQUESTED", car, car))
        assertEquals(CarReceiver.Action.NONE, decide(off, "11:22:33:44:55:66", car))
        assertEquals(CarReceiver.Action.NONE, decide(off, null, car))
        assertEquals(CarReceiver.Action.NONE, decide(off, car, null))
        // Prefix of the car's address isn't the car.
        assertEquals(CarReceiver.Action.NONE, decide(on, "AA:BB:CC:DD:EE", car))
    }
}

class CarStopJobTest {
    @Test fun stopsHoweverItWasStartedUnlessTheCarCameBack() {
        assertTrue(CarStopJob.shouldStop(lastConnect = 100, disconnectedAt = 200))
        assertFalse(CarStopJob.shouldStop(lastConnect = 300, disconnectedAt = 200))
        assertFalse(CarStopJob.shouldStop(lastConnect = 200, disconnectedAt = 200))
        assertFalse("no disconnect time in the job", CarStopJob.shouldStop(lastConnect = 100, disconnectedAt = 0))
    }

    @Test fun aManualStopSurvivesABluetoothDropoutButNotTheNextDrive() {
        val gap = CarReceiver.DROPOUT_MS
        assertTrue(CarReceiver.startsOnConnect(userStopped = false, lastDisconnect = 1000, now = 1001))
        assertFalse(CarReceiver.startsOnConnect(userStopped = true, lastDisconnect = 1000, now = 1000 + gap - 1))
        assertTrue(CarReceiver.startsOnConnect(userStopped = true, lastDisconnect = 1000, now = 1000 + gap))
        assertTrue("never disconnected yet: a long time ago", CarReceiver.startsOnConnect(userStopped = true, lastDisconnect = 0, now = gap))
    }

    @Test fun carHotspotIsRecognizedByItsAddress() {
        assertTrue(app.tslink.engine.hasCarAddress(listOf("192.168.50.254", "9.9.0.1")))
        assertFalse(app.tslink.engine.hasCarAddress(listOf("192.168.50.254", "10.12.3.1")))
        assertFalse(app.tslink.engine.hasCarAddress(emptyList()))
    }

    @Test fun onlyAHotspotInterfaceCounts() {
        for (n in listOf("ap_br_wlan2", "wlan1", "softap0", "ap0")) assertTrue(n, app.tslink.engine.isHotspotInterface(n))
        for (n in listOf("tun0", "rmnet0", "lo", "ppp0")) assertFalse(n, app.tslink.engine.isHotspotInterface(n))
    }

    @Test fun aHotspotAlreadyInCarModeIsLeftAlone() {
        assertFalse(app.tslink.engine.hotspotNeedsStart(on = true, carUp = true))
        assertTrue(app.tslink.engine.hotspotNeedsStart(on = true, carUp = false))
        assertTrue(app.tslink.engine.hotspotNeedsStart(on = false, carUp = true))
    }
}
