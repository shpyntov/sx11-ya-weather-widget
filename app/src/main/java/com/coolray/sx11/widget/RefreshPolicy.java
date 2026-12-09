package com.coolray.sx11.widget;
final class RefreshPolicy {
    static long delayMillis(int minutes, boolean failed) { return (failed ? 30L : minutes)*60000L; }
}
