package app.sabre.wzsabre;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Takes the Allow / Don't allow answer from the notification {@link HostAllowlist}
 * posts. Not exported: only this app's own PendingIntents reach it.
 */
public class HostApprovalReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String pkg = intent.getStringExtra(HostAllowlist.EXTRA_PACKAGE);
        if (pkg == null) return;
        if (HostAllowlist.ACTION_ALLOW.equals(intent.getAction())) {
            HostAllowlist.allow(context, pkg);
        } else if (HostAllowlist.ACTION_DENY.equals(intent.getAction())) {
            HostAllowlist.deny(context, pkg);
        }
    }
}
