package com.coolray.sx11.widget;
final class RefreshPolicy {
    static boolean fresh(long now,long fix){return fix>0&&now>=fix&&now-fix<300000L;}
    static long delayMillis(int minutes, boolean failed) { return (failed ? 30L : minutes)*60000L; }
}
