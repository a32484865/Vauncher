package com.val.carlauncher.platform;
import static com.val.carlauncher.platform.RuntimeProfile.Stage.*;
public final class ProfileTest {
    private static void expect(String expected, String got) {
        if (!expected.equals(got)) throw new AssertionError(got);
    }
    public static void main(String[] args) {
        String device = RuntimeProfile.identify("TS18.3.1_20250716.185611_WINDOW-THEME1", "");
        expect("TS18ser", device);
        expect("TS18ser", RuntimeProfile.identify("", "TS18.3.1_20250716.185611"));
        expect("TS180ser", RuntimeProfile.identify("TS180.2", ""));
        expect("TS10ser", RuntimeProfile.identify("TS10.1", "TS18.3"));
        expect("Generic", RuntimeProfile.identify("", ""));
        RuntimeProfile current = new RuntimeProfile(device);
        current.register("BT",Release);
        expect("TS18ser-BT-1024x600-Release", current.format(1024,600));
        RuntimeProfile r = new RuntimeProfile(device);
        expect("TS18ser-None-1280x720-NA", r.format(1280,720));
        r.register("BT",Beta);
        expect("TS18ser-BT-1024x600-Beta", r.format(1024,600));
        r.register("MCU",Beta);
        expect("TS18ser-BT-MCU-1024x600-2b0r", r.format(1024,600));
        r.register("GPS",Release);
        expect("TS18ser-BT-MCU-GPS-1024x600-2b1r", r.format(1024,600));
        RuntimeProfile gps = new RuntimeProfile("Generic");
        gps.register("GPS",Release);
        expect("Generic-GPS-1920x1080-Release", gps.format(1920,1080));
        System.out.println("PASS: runtime profile examples and platform detection");
    }
}
