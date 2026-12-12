// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk;

import com.aurora.gplayapi.network.DefaultHttpClient;
import com.aurora.gplayapi.network.IHttpClient;

/** gplayapi'nin DefaultHttpClient'ı Kotlin'de "internal"; Java üzerinden erişilir. */
public final class GpHttp {
    private GpHttp() {}
    public static IHttpClient get() { return DefaultHttpClient.INSTANCE; }
}
