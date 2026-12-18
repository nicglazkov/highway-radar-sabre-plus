package app.sabre.wzsabre;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.util.Log;

import org.json.JSONObject;

import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Which apps besides Highway Radar may receive this plugin's replies.
 *
 * A SABRE host other than Highway Radar names itself with an optional
 * {@code host_package} field in its handshake and fetch requests (the protocol
 * ignores unknown fields, so Highway Radar is unaffected). The first time an
 * unknown host asks, nothing is sent back: the user is asked once, by
 * notification and in the main screen, whether that app may receive alerts.
 * Once allowed, replies to it are pinned with {@code setPackage(host)}, exactly
 * as replies to Highway Radar are pinned today.
 *
 * Pinning is what keeps the alert list private, so the claim needs no proof: an
 * app that names another package only sends that package's replies to it, never
 * to itself. A request with no {@code host_package}, or naming Highway Radar,
 * behaves as before.
 *
 * A few hosts are known by package and signing certificate ({@link #KNOWN}). One of
 * those is answered without asking, as Highway Radar is, but only while the app
 * installed under that package is signed with the certificate listed for it, so an
 * app that merely takes the name is asked about like any other. The user can still
 * turn a known host off; it is then treated as denied.
 */
public final class HostAllowlist {
    private static final String TAG = "SABREHosts";

    /** Request field a host names itself with. */
    public static final String FIELD_PACKAGE = "host_package";
    /** Optional request field: the host's display name, shown when asking the user. */
    public static final String FIELD_NAME = "host_name";

    private static final String PREFS = "host_allowlist";
    private static final String K_ALLOWED = "allowed";
    private static final String K_DENIED = "denied";
    /** Pending requests, stored as "package\tname". */
    private static final String K_PENDING = "pending";

    private static final String CHANNEL_ID = "SabreHostChannel";
    private static final int NOTIFICATION_BASE = 4100;

    static final String ACTION_ALLOW = "app.sabre.wzsabre.HOST_ALLOW";
    static final String ACTION_DENY = "app.sabre.wzsabre.HOST_DENY";
    static final String EXTRA_PACKAGE = "host";

    private static final Pattern PACKAGE_NAME =
            Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
    private static final int MAX_NAME = 40;
    /** Most apps that can wait for an answer at once, so a flood of made-up names cannot fill the list. */
    static final int MAX_PENDING = 5;

    /**
     * Hosts answered without asking: package to the SHA-256 of the certificate its
     * published APKs are signed with, lower-case hex. Vela Maps publishes its fingerprint
     * in its README ("Check you got the real thing").
     */
    static final Map<String, String> KNOWN;
    static {
        Map<String, String> m = new HashMap<>();
        m.put("app.vela", "29938b4858063e42e677ff95c901cd48248a7f032a3ae85f9b9e5617568b0d36");
        KNOWN = Collections.unmodifiableMap(m);
    }

    private HostAllowlist() {}

    // ---- pure decisions, unit tested ----

    /** The package a request names as its host, or null when it names none (Highway Radar). */
    static String claimedHost(JSONObject req) {
        if (req == null) return null;
        String p = req.optString(FIELD_PACKAGE, "").trim();
        return p.isEmpty() ? null : p;
    }

    static boolean validPackage(String p) {
        return p != null && p.length() <= 255 && PACKAGE_NAME.matcher(p).matches();
    }

    /**
     * Where a reply to a request claiming {@code claimed} goes: Highway Radar when no
     * host is named, the host itself when the user allowed it, or null to send nothing.
     */
    static String replyPackage(String claimed, Set<String> allowed) {
        return replyPackage(claimed, allowed, Collections.<String>emptySet(), false);
    }

    /**
     * As {@link #replyPackage(String, Set)}, where {@code knownAndSigned} says the claimed
     * host is in {@link #KNOWN} and installed with its listed certificate: such a host is
     * answered unless the user denied it.
     */
    static String replyPackage(String claimed, Set<String> allowed, Set<String> denied, boolean knownAndSigned) {
        if (claimed == null || SabreResponseBuilder.HR_PACKAGE.equals(claimed)) {
            return SabreResponseBuilder.HR_PACKAGE;
        }
        if (allowed.contains(claimed)) return claimed;
        return knownAndSigned && !denied.contains(claimed) ? claimed : null;
    }

    /** Whether one certificate digest list is exactly the single listed digest. */
    static boolean signerMatches(Set<String> digests, String expected) {
        return expected != null && digests.size() == 1
                && digests.contains(expected.toLowerCase(Locale.ROOT));
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format(Locale.ROOT, "%02x", x));
        return sb.toString();
    }

    static byte[] unhex(String h) {
        byte[] out = new byte[h.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        return out;
    }

    /** Whether {@code pkg} is a {@link #KNOWN} host installed with its listed certificate. */
    static boolean knownAndSigned(Context c, String pkg) {
        String expected = pkg == null ? null : KNOWN.get(pkg);
        if (expected == null) return false;
        PackageManager pm = c.getPackageManager();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return pm.hasSigningCertificate(pkg, unhex(expected), PackageManager.CERT_INPUT_SHA256);
            }
            @SuppressWarnings("deprecation")
            PackageInfo info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES);
            Set<String> digests = new HashSet<>();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (Signature s : info.signatures) digests.add(hex(md.digest(s.toByteArray())));
            return signerMatches(digests, expected);
        } catch (Exception e) {
            return false;   // not installed, not visible, or unreadable: ask as for any host
        }
    }

    /** {@link #KNOWN} hosts installed with their listed certificate and not turned off. */
    public static Set<String> knownHosts(Context c) {
        Set<String> out = new HashSet<>();
        Set<String> d = denied(c);
        for (String pkg : KNOWN.keySet()) if (!d.contains(pkg) && knownAndSigned(c, pkg)) out.add(pkg);
        return out;
    }

    /** A host's self-reported name, cleaned for display, or the package when it gave none. */
    static String displayName(String name, String pkg) {
        if (name == null) return pkg;
        String n = name.replaceAll("[\\p{Cntrl}\\t]", " ").trim();
        if (n.isEmpty()) return pkg;
        return n.length() > MAX_NAME ? n.substring(0, MAX_NAME) : n;
    }

    // ---- storage ----

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static Set<String> allowed(Context c) {
        return new HashSet<>(prefs(c).getStringSet(K_ALLOWED, new HashSet<>()));
    }

    /** Hosts the user answered Don't allow (or turned off): listed so they can be allowed later. */
    public static Set<String> denied(Context c) {
        return new HashSet<>(prefs(c).getStringSet(K_DENIED, new HashSet<>()));
    }

    /** Pending requests as "package\tname". */
    public static Set<String> pending(Context c) {
        return new HashSet<>(prefs(c).getStringSet(K_PENDING, new HashSet<>()));
    }

    /**
     * Where to send the reply to {@code req}, or null to send nothing. With {@code ask}
     * (a handshake), a host not yet allowed or denied is put to the user.
     */
    public static synchronized String replyPackageFor(Context c, JSONObject req, boolean ask) {
        String claimed = claimedHost(req);
        String target = replyPackage(claimed, allowed(c), denied(c), knownAndSigned(c, claimed));
        if (ask && target == null && validPackage(claimed) && !denied(c).contains(claimed)) {
            ask(c, claimed, displayName(req.optString(FIELD_NAME, null), claimed));
        }
        return target;
    }

    public static synchronized void allow(Context c, String pkg) {
        if (!validPackage(pkg)) return;
        Set<String> a = allowed(c); a.add(pkg);
        Set<String> d = denied(c); d.remove(pkg);
        prefs(c).edit().putStringSet(K_ALLOWED, a).putStringSet(K_DENIED, d)
                .putStringSet(K_PENDING, without(pending(c), pkg)).apply();
        cancel(c, pkg);
        Log.d(TAG, "allowed " + pkg);
    }

    public static synchronized void deny(Context c, String pkg) {
        if (!validPackage(pkg)) return;
        Set<String> a = allowed(c); a.remove(pkg);
        Set<String> d = denied(c); d.add(pkg);
        prefs(c).edit().putStringSet(K_ALLOWED, a).putStringSet(K_DENIED, d)
                .putStringSet(K_PENDING, without(pending(c), pkg)).apply();
        cancel(c, pkg);
        Log.d(TAG, "denied " + pkg);
    }

    /** Forget a host entirely: it is asked about again the next time it connects. */
    public static synchronized void forget(Context c, String pkg) {
        Set<String> a = allowed(c); a.remove(pkg);
        Set<String> d = denied(c); d.remove(pkg);
        prefs(c).edit().putStringSet(K_ALLOWED, a).putStringSet(K_DENIED, d)
                .putStringSet(K_PENDING, without(pending(c), pkg)).apply();
        cancel(c, pkg);
    }

    /** Whether an exported entry point may hand control back to {@code pkg}. */
    public static boolean mayCallBack(Context c, String pkg) {
        return SabreResponseBuilder.HR_PACKAGE.equals(pkg) || allowed(c).contains(pkg)
                || (!denied(c).contains(pkg) && knownAndSigned(c, pkg));
    }

    /** Whether {@code pkg} may be added to the pending requests: it is already there, or there is room. */
    static boolean roomToAsk(Set<String> pending, String pkg) {
        return without(pending, pkg).size() < pending.size() || pending.size() < MAX_PENDING;
    }

    static Set<String> without(Set<String> pending, String pkg) {
        Set<String> out = new HashSet<>();
        for (String e : pending) if (!e.equals(pkg) && !e.startsWith(pkg + "\t")) out.add(e);
        return out;
    }

    // ---- asking the user ----

    /**
     * Records the request and posts its notification. A host that asks again while its
     * request is pending gets the notification again only when it is not showing (it
     * was dismissed, or notifications were off when it was first posted).
     */
    private static void ask(Context c, String pkg, String name) {
        if (!roomToAsk(pending(c), pkg)) {
            Log.w(TAG, "too many apps waiting for an answer, not asking about " + pkg);
            return;
        }
        Set<String> p = without(pending(c), pkg);
        p.add(pkg + "\t" + name);
        prefs(c).edit().putStringSet(K_PENDING, p).apply();
        if (showing(c, pkg)) return;
        Log.d(TAG, "asking about " + pkg);
        notifyRequest(c, pkg, name);
    }

    private static boolean showing(Context c, String pkg) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false;
        int id = notificationId(pkg);
        for (android.service.notification.StatusBarNotification n : nm.getActiveNotifications()) {
            if (n.getId() == id) return true;
        }
        return false;
    }

    private static int notificationId(String pkg) {
        return NOTIFICATION_BASE + (pkg.hashCode() & 0xff);
    }

    private static void cancel(Context c, String pkg) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(notificationId(pkg));
    }

    private static void notifyRequest(Context c, String pkg, String name) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                    "Apps asking for alerts", NotificationManager.IMPORTANCE_DEFAULT));
        }
        int id = notificationId(pkg);
        PendingIntent open = PendingIntent.getActivity(c, id,
                new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(c, CHANNEL_ID)
                : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.stat_sys_warning)
         .setContentTitle("Send alerts to " + name + "?")
         .setStyle(new Notification.BigTextStyle().bigText(name + " (" + pkg + ") asks for the alerts"
                 + " around the location it sends. Allow only an app you use as a navigation app."))
         .setContentText(pkg + " asks for alerts")
         .setAutoCancel(true)
         .setContentIntent(open)
         .addAction(new Notification.Action.Builder(null, "Allow", answer(c, pkg, true, id)).build())
         .addAction(new Notification.Action.Builder(null, "Don't allow", answer(c, pkg, false, id)).build());
        try {
            nm.notify(id, b.build());
        } catch (SecurityException e) {
            Log.w(TAG, "no notification permission; the request shows in the app");
        }
    }

    private static PendingIntent answer(Context c, String pkg, boolean allow, int id) {
        Intent i = new Intent(c, HostApprovalReceiver.class)
                .setAction(allow ? ACTION_ALLOW : ACTION_DENY)
                .putExtra(EXTRA_PACKAGE, pkg);
        return PendingIntent.getBroadcast(c, id * 2 + (allow ? 1 : 0), i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
