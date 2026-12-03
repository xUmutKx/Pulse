package com.umutk.pulse.extras.ytx;

/**
 * The Rust feed trimmer (native/ytfeed, libpulse_ytfeed.so): a YouTube page cut down to its video entries and next-page token before
 * Kotlin reads it, so the home feed is read several times faster. Without the library {@link #trim} returns the page as it is.
 */
public final class YtFeedNative {
    static final boolean AVAILABLE;
    static {
        boolean ok;
        try { System.loadLibrary("pulse_ytfeed"); ok = true; } catch (Throwable t) { ok = false; }
        AVAILABLE = ok;
    }
    private YtFeedNative() {}

    static native String prune(String json);

    /** [json] with only what the feed reader needs, or [json] itself when the library is missing or the text is not JSON. */
    static String trim(String json) {
        if (!AVAILABLE || json == null || json.length() < 4096) return json;
        try { String p = prune(json); return p != null ? p : json; } catch (Throwable t) { return json; }
    }
}
