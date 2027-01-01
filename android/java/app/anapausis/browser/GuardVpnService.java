package app.anapausis.browser;

import android.content.Intent;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;

/**
 * Device-wide Guard (EXPERIMENTAL SCAFFOLD — not yet functional).
 *
 * The design: a user-consented local VPN that intercepts DNS (UDP/53),
 * answers queries for Guard-listed domains with 0.0.0.0, and forwards
 * everything else to the real resolver through a protected socket. Full
 * packet forwarding for non-DNS traffic needs a connection-tracking relay
 * (a multi-day project with on-device testing) — this class establishes the
 * interface and the consent flow, and is deliberately inert until that
 * forwarding engine lands. It is NOT registered in the manifest as an
 * always-on service; the user must start it explicitly from Settings.
 *
 * Do not ship this behind a toggle that promises device-wide filtering yet.
 */
public class GuardVpnService extends VpnService {

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    /* Consent was granted by VpnService.prepare() in the calling activity. */
    try {
      ParcelFileDescriptor tun = new Builder()
          .setSession("Anapausis Device Guard")
          .setMtu(1500)
          .addAddress("10.111.0.1", 32)
          .addDnsServer("10.111.0.1")
          .addRoute("0.0.0.0", 0)
          .establish();
      /* TODO(design in ops/state.md): the packet loop reads IP packets from
       * tun, parses UDP/53 DNS queries, filters A/AAAA answers against the
       * Guard domain set, forwards the rest via protected sockets, and
       * writes replies back. Until that engine exists, tear down cleanly
       * so the device never loses connectivity behind a half-built filter. */
      if (tun != null) {
        try { tun.close(); } catch (Exception ignored) {}
      }
      stopSelf();
      return START_NOT_STICKY;
    } catch (Exception e) {
      stopSelf();
      return START_NOT_STICKY;
    }
  }
}
