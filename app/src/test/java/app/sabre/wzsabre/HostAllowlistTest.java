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
}
