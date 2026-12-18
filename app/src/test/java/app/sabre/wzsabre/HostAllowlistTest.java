package app.sabre.wzsabre;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class HostAllowlistTest {
    private static final String HR = SabreResponseBuilder.HR_PACKAGE;
    private static final Set<String> NONE = Collections.emptySet();

    @Test public void noHostNamedRepliesToHighwayRadar() throws Exception {
        JSONObject hrHandshake = new JSONObject("{\"protocol_version\":1,\"response_action\":\"x\"}");
        assertNull(HostAllowlist.claimedHost(hrHandshake));
        assertEquals(HR, HostAllowlist.replyPackage(null, NONE));
        assertNull(HostAllowlist.claimedHost(new JSONObject("{\"host_package\":\"  \"}")));
        assertNull(HostAllowlist.claimedHost(null));
    }

    @Test public void highwayRadarNamingItselfIsStillHighwayRadar() {
        assertEquals(HR, HostAllowlist.replyPackage(HR, NONE));
    }

    @Test public void unknownHostGetsNothingUntilAllowed() throws Exception {
        String host = HostAllowlist.claimedHost(new JSONObject("{\"host_package\":\"app.vela\"}"));
        assertEquals("app.vela", host);
        assertNull(HostAllowlist.replyPackage(host, NONE));
        assertNull(HostAllowlist.replyPackage(host, new HashSet<>(Arrays.asList("org.other"))));
        assertEquals("app.vela", HostAllowlist.replyPackage(host, new HashSet<>(Arrays.asList("app.vela"))));
    }

    @Test public void allowingOneHostDoesNotAllowAnother() {
        Set<String> allowed = new HashSet<>(Arrays.asList("app.vela"));
        assertNull(HostAllowlist.replyPackage("app.velax", allowed));
        assertNull(HostAllowlist.replyPackage("app", allowed));
    }

    @Test public void packageNamesAreValidated() {
        assertTrue(HostAllowlist.validPackage("app.vela"));
        assertTrue(HostAllowlist.validPackage("com.example.nav_app2"));
        assertFalse(HostAllowlist.validPackage("vela"));
        assertFalse(HostAllowlist.validPackage("app..vela"));
        assertFalse(HostAllowlist.validPackage("app.vela\tevil"));
        assertFalse(HostAllowlist.validPackage("1app.vela"));
        assertFalse(HostAllowlist.validPackage(null));
    }

    @Test public void displayNameIsCleanedAndBounded() {
        assertEquals("app.vela", HostAllowlist.displayName(null, "app.vela"));
        assertEquals("app.vela", HostAllowlist.displayName("  ", "app.vela"));
        assertEquals("Vela Maps", HostAllowlist.displayName("Vela\tMaps\n", "app.vela").replaceAll(" +", " "));
        assertEquals(40, HostAllowlist.displayName("x".repeat(100), "app.vela").length());
    }

    @Test public void forgettingAPendingEntryMatchesWholePackage() {
        Set<String> pending = new HashSet<>(Arrays.asList("app.vela\tVela", "app.velax\tOther"));
        Set<String> left = HostAllowlist.without(pending, "app.vela");
        assertEquals(Collections.singleton("app.velax\tOther"), left);
    }

    // ---- known hosts (HostAllowlist.KNOWN) ----

    private static final String VELA_CERT = "29938b4858063e42e677ff95c901cd48248a7f032a3ae85f9b9e5617568b0d36";

    @Test public void velaIsKnownByItsPublishedCertificate() {
        // The fingerprint in Vela's README, 29:93:8B:...:0D:36, without colons.
        assertEquals(VELA_CERT, HostAllowlist.KNOWN.get("app.vela"));
        assertNull(HostAllowlist.KNOWN.get("app.vela.dev"));
    }

    @Test public void aKnownSignedHostIsAnsweredWithoutAsking() {
        assertEquals("app.vela", HostAllowlist.replyPackage("app.vela", NONE, NONE, true));
    }

    @Test public void aKnownHostWithAnotherSignerIsAskedAbout() {
        assertNull(HostAllowlist.replyPackage("app.vela", NONE, NONE, false));
    }

    @Test public void aKnownHostTheUserTurnedOffGetsNothing() {
        Set<String> denied = new HashSet<>(Arrays.asList("app.vela"));
        assertNull(HostAllowlist.replyPackage("app.vela", NONE, denied, true));
    }

    @Test public void knownHostsDoNotChangeHighwayRadarOrOthers() {
        assertEquals(HR, HostAllowlist.replyPackage(null, NONE, NONE, true));
        assertEquals(HR, HostAllowlist.replyPackage(HR, NONE, NONE, false));
        assertNull(HostAllowlist.replyPackage("org.other", NONE, NONE, false));
        Set<String> allowed = new HashSet<>(Arrays.asList("org.other"));
        assertEquals("org.other", HostAllowlist.replyPackage("org.other", allowed, NONE, false));
    }

    @Test public void signerMustBeExactlyTheListedOne() {
        Set<String> one = new HashSet<>(Arrays.asList(VELA_CERT));
        assertTrue(HostAllowlist.signerMatches(one, VELA_CERT));
        assertTrue(HostAllowlist.signerMatches(one, VELA_CERT.toUpperCase()));
        assertFalse(HostAllowlist.signerMatches(new HashSet<>(Arrays.asList("00" + VELA_CERT.substring(2))), VELA_CERT));
        assertFalse(HostAllowlist.signerMatches(new HashSet<>(Arrays.asList(VELA_CERT, "ab")), VELA_CERT));
        assertFalse(HostAllowlist.signerMatches(NONE, VELA_CERT));
        assertFalse(HostAllowlist.signerMatches(one, null));
    }

    @Test public void hexRoundTrips() {
        assertEquals(VELA_CERT, HostAllowlist.hex(HostAllowlist.unhex(VELA_CERT)));
        assertEquals(32, HostAllowlist.unhex(VELA_CERT).length);
    }

    @Test public void pendingRequestsAreCapped() {
        Set<String> pending = new HashSet<>();
        for (int i = 0; i < HostAllowlist.MAX_PENDING; i++) pending.add("com.example.app" + i + "\tApp " + i);
        assertFalse(HostAllowlist.roomToAsk(pending, "com.example.other"));
        // A host already waiting can ask again (its notification may have been dismissed).
        assertTrue(HostAllowlist.roomToAsk(pending, "com.example.app0"));
        pending.remove("com.example.app0\tApp 0");
        assertTrue(HostAllowlist.roomToAsk(pending, "com.example.other"));
    }
}
