package com.umutk.pulse.extras.maps

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** What may be called live, how the operator's clock is read, and what happens when it refuses. */
class LiveAgeTest {
    private val t0 = 1_798_466_400_000L   // 28 December 2026, 17:00 in Turkey, 14:00 UTC
    private val min = 60_000L
    private fun utc(t: Long) = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(t)
    private fun turkey(t: Long) = utc(t + 180 * min)
    private fun raw(date: String, lat: Double = 40.98, plate: String = "59 A 1") = LiveRaw(plate, lat, 27.51, 0f, 0, StampClock.utc(date), false)

    @Test fun aMovingBusIsLiveOnUtc() {
        val k = LiveTrack(StampClock())
        // the very first answer proves nothing yet: three hours old or new, both readings are possible
        assertEquals(LiveAge.Is.OLD, LiveAge.of(k.see(listOf(raw(utc(t0))), t0)[0], t0))
        val v = k.see(listOf(raw(utc(t0 + 30_000), 40.983)), t0 + 30_000)[0]
        assertEquals(LiveAge.Is.LIVE, LiveAge.of(v, t0 + 30_000)); assertEquals(t0 + 30_000, v.at)
        // no more answers: it stops being live by itself, with the time it was last seen
        assertEquals(LiveAge.Is.LIVE, LiveAge.of(v, t0 + 2 * min)); assertEquals(LiveAge.Is.OLD, LiveAge.of(v, t0 + 3 * min))
        assertEquals("17:00", LiveAge.clock(LiveAge.seen(v), t0 + 3 * min))
    }
    @Test fun oneWrongClockDoesNotTurnTheOthersRound() {
        // the service writes UTC; a bus whose own clock runs three hours ahead is read alone by Turkey's
        val k = LiveTrack(StampClock(false)); k.see(listOf(raw(turkey(t0), plate = "59 X 9")), t0)
        assertEquals(LiveAge.Is.LIVE, LiveAge.of(k.see(listOf(raw(utc(t0))), t0)[0], t0))
        // three of them: the service itself has gone over to Turkey's clock
        k.see(listOf("59 X 1", "59 X 2").map { raw(turkey(t0), plate = it) }, t0)
        assertEquals(t0 - 180 * min, k.see(listOf(raw(turkey(t0 - 180 * min), plate = "59 N 1")), t0)[0].at)
    }
    @Test fun turkeysClockIsProvenAtOnce() {
        val v = LiveTrack(StampClock()).see(listOf(raw(turkey(t0 - 20_000))), t0)[0]
        assertEquals(t0 - 20_000, v.at); assertEquals(LiveAge.Is.LIVE, LiveAge.of(v, t0))
    }
    @Test fun threeHoursOldIsNotNew() {
        // the fault: with Turkey's clock behind the Z, a bus last heard of three hours ago read as "now" and was called live
        val known = LiveTrack(StampClock(true)).see(listOf(raw(turkey(t0 - 180 * min))), t0)[0]
        assertEquals(LiveAge.Is.OLD, LiveAge.of(known, t0)); assertEquals("14:00", LiveAge.clock(LiveAge.seen(known), t0))
        // nothing known about the clock: not live, and no time is claimed
        val v = LiveTrack(StampClock()).see(listOf(raw(turkey(t0 - 180 * min))), t0)[0]
        assertEquals(LiveAge.Is.OLD, LiveAge.of(v, t0)); assertEquals(0L, LiveAge.seen(v))
        // another bus on the same answer that is on the road proves the clock for both
        val k = LiveTrack(StampClock()); k.see(listOf(raw(turkey(t0), plate = "59 B 2")), t0)
        assertEquals(t0 - 180 * min, k.see(listOf(raw(turkey(t0 - 180 * min))), t0)[0].at)
    }
    @Test fun sameReportAgainAndAgainIsNotLive() {
        // even if the clock is misread: a time that does not go on is as old as we have been reading it
        val k = LiveTrack(StampClock(false)); var v = k.see(listOf(raw(utc(t0))), t0)[0]; assertEquals(LiveAge.Is.LIVE, LiveAge.of(v, t0))
        val stuck = turkey(t0 - 179 * min)
        for (i in 0..13) v = k.see(listOf(raw(stuck, plate = "59 C 3")), t0 + i * 10_000)[0]
        assertEquals(LiveAge.Is.OLD, LiveAge.of(v, t0 + 130_000))
    }
    @Test fun aBusWithFreshReportsFromOnePlaceStands() {
        val k = LiveTrack(StampClock(false)); var v = k.see(listOf(raw(utc(t0))), t0)[0]
        for (i in 1..20) v = k.see(listOf(raw(utc(t0 + i * 10_000), 40.98 + (i % 2) * 0.00004)), t0 + i * 10_000)[0]
        assertEquals(LiveAge.Is.STILL, LiveAge.of(v, t0 + 200_000))
        v = k.see(listOf(raw(utc(t0 + 210_000), 40.982)), t0 + 210_000)[0]
        assertEquals(LiveAge.Is.LIVE, LiveAge.of(v, t0 + 210_000))
        // looked at again ten minutes later in the same place: it may have been round since
        v = k.see(listOf(raw(utc(t0 + 810_000), 40.982)), t0 + 810_000)[0]
        assertEquals(LiveAge.Is.LIVE, LiveAge.of(v, t0 + 810_000))
    }
    @Test fun withoutATimeOnlyAMoveCounts() {
        val k = LiveTrack(StampClock(false))
        assertEquals(LiveAge.Is.OLD, LiveAge.of(k.see(listOf(raw("")), t0)[0], t0))
        val v = k.see(listOf(raw("", 40.985)), t0 + 20_000)[0]
        assertEquals(LiveAge.Is.LIVE, LiveAge.of(v, t0 + 20_000)); assertEquals(LiveAge.Is.OLD, LiveAge.of(v, t0 + 4 * min))
    }
    @Test fun times() {
        assertEquals(t0, StampClock.utc("2026-12-28T14:00:00.123Z")); assertEquals(t0, StampClock.utc("2026-12-28 14:00:00"))
        assertEquals(t0, StampClock.utc("2026-12-28T17:00:00+03:00")); assertEquals(0L, StampClock.utc("null")); assertEquals(0L, StampClock.utc(""))
        assertEquals("27.12 17:00", LiveAge.clock(t0 - 24 * 60 * min, t0))
        assertEquals(120_000L, LiveFeed.wait("120", t0)); assertEquals(0L, LiveFeed.wait(null, t0)); assertEquals(60_000L, LiveFeed.wait("Mon, 28 Dec 2026 14:01:00 GMT", t0))
    }

    private var now = t0; private var asks = 0
    private fun feed(perMinute: Int = 40) = LiveFeed(8_000L, perMinute, 3) { now }
    private val bus = listOf(Tekulas.Vehicle("59 A 1", 40.98, 27.51, 0f, 0, t0, told = t0))

    @Test fun oneAnswerIsShared() = runBlocking {
        val f = feed(); repeat(5) { assertEquals(1, f.ask("32") { asks++; bus }.size) }; assertEquals(1, asks)
        (1..5).map { async { f.ask("33") { asks++; delay(20); bus } } }.awaitAll(); assertEquals(2, asks)
        now += 3_000; f.ask("32", force = true) { asks++; bus }; assertEquals(3, asks)
        assertEquals(LiveFeed.Why.FINE, f.state("32")!!.why); assertNull(f.state("99"))
    }
    @Test fun aRefusalIsRespectedAndSaid() = runBlocking {
        val f = feed(); f.ask("32") { bus }; now += 10_000
        val v = f.ask("32") { asks++; throw LiveRefused(429, 0L) }
        // the buses stay, and it is known why they are not newer
        assertEquals(1, v.size); assertEquals(LiveFeed.Why.REFUSED, f.state("32")!!.why); assertEquals(429, f.state("32")!!.code); assertEquals(1, asks)
        // no other line and no press of a button goes out while it rests
        now += 20_000; f.ask("33") { asks++; bus }; f.ask("32", force = true) { asks++; bus }; assertEquals(1, asks)
        assertEquals(LiveFeed.Why.REFUSED, f.state("33")!!.why)
        // the second time it rests twice as long, and as long as the operator says
        now += 11_000; f.ask("32") { asks++; throw LiveRefused(429, 0L) }; assertEquals(now + 60_000, f.state("32")!!.again)
        now += 61_000; f.ask("32") { throw LiveRefused(429, 300_000L) }; assertEquals(now + 300_000, f.state("32")!!.again)
        now += 301_000; f.ask("32") { asks++; bus }; assertEquals(3, asks); assertEquals(LiveFeed.Why.FINE, f.state("32")!!.why)
    }
    @Test fun askedAtOnceAndAllRefusedIsOneRefusal() = runBlocking {
        val f = feed(); (1..3).map { i -> async { f.ask("$i") { delay(10L * i); throw LiveRefused(403, 0L) } } }.awaitAll()
        assertEquals(now + 30_000, f.state("1")!!.again)
    }
    @Test fun oneOddLineDoesNotStopTheOthers() = runBlocking {
        val f = feed(); repeat(5) { f.ask("bos$it") { throw LiveOdd() } }
        assertEquals(LiveFeed.Why.ODD, f.state("bos1")!!.why); assertEquals(1, f.ask("32") { bus }.size)
        f.ask("bos1") { asks++; bus }; assertEquals(0, asks); f.ask("bos1", force = true) { asks++; bus }; assertEquals(1, asks)
    }
    @Test fun noConnectionHoldsNothingBack() = runBlocking {
        val f = feed(); f.ask("32") { throw java.net.UnknownHostException() }; assertEquals(LiveFeed.Why.OFFLINE, f.state("32")!!.why)
        now += 1_000; assertEquals(1, f.ask("32") { bus }.size)
        now += 10_000; f.ask("32") { throw java.net.SocketTimeoutException() }; assertEquals(LiveFeed.Why.DOWN, f.state("32")!!.why)
        f.ask("32") { asks++; bus }; assertEquals(0, asks); f.ask("32", force = true) { asks++; bus }; assertEquals(1, asks)
    }
    @Test fun noMoreThanTheMinutesShare() = runBlocking {
        val f = feed(40); repeat(100) { f.ask("a$it", aside = true) { asks++; bus } }; assertEquals(30, asks)
        repeat(30) { f.ask("b$it") { asks++; bus } }; assertEquals(40, asks)
        now += 60_000; f.ask("c") { asks++; bus }; assertEquals(41, asks)
    }
    @Test fun anEmptyAnswerKeepsTheLastPlacesForHalfAnHour() = runBlocking {
        val f = feed(); f.ask("32") { bus }; now += 5 * min
        val v = f.ask("32") { emptyList() }; assertEquals(1, v.size); assertTrue(LiveAge.old(v[0], now))
        val c = LiveAge.count(v, now); assertEquals(0, c.live); assertEquals(1, c.old); assertEquals(t0, c.last)
        now += 31 * min; assertTrue(f.ask("32") { emptyList() }.isEmpty()); assertFalse(f.state("32")!!.why != LiveFeed.Why.FINE)
    }
}
