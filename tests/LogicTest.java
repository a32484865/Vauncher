package com.val.carlauncher;

import com.val.carlauncher.media.PlaybackProgress;
import com.val.carlauncher.startup.WakeGate;
import com.val.carlauncher.vehicle.DriveState;

public class LogicTest {
    static int count;

    static void check(boolean ok) {
        if (!ok) throw new AssertionError("Case " + (count + 1));
        count++;
    }

    public static void main(String[] args) {
        DriveState d = new DriveState();
        check(!d.valid(0));
        check(d.speed(0, false) == -1);
        d.accept(1000, 20, 90);
        check(d.speed(1000, false) == 72);
        check(d.speed(1000, true) == 45);
        check(d.direction(1000).equals("東"));
        check(d.next(1000) == 4000);
        d.accept(2000, Float.NaN, Float.NaN);
        check(d.speed(3999, false) == 72);
        check(d.speed(4000, false) == -1);
        check(d.direction(6000).equals("--"));
        check(d.valid(16999));
        check(!d.valid(17000));
        d.accept(18000, 0, 0);
        check(d.speed(18001, false) == 0);
        d.accept(17000, 99, 90);
        check(d.speed(18002, false) == 0);
        d.reset();
        check(!d.valid(18003));
        check(PlaybackProgress.progress(60000, 1000, 2000, 1, true, 240000) == 61000);
        check(PlaybackProgress.progress(60000, 1000, 2000, 1, false, 240000) == 60000);
        check(PlaybackProgress.progress(60000, 0, 2000, 1, true, 240000) == 60000);
        check(PlaybackProgress.progress(60000, 1000, 2000, 2, true, 61000) == 61000);
        check(PlaybackProgress.progress(60000, 1000, 2000, 2, true, 0) == 62000);
        check(PlaybackProgress.progress(-1, 1000, 2000, 1, true, 240000) == 0);
        WakeGate g = new WakeGate();
        check(g.wake(40000));
        g.sleep(50000);
        check(g.wake(79999));
        g.sleep(90000);
        g.sleep(100000);
        check(g.wake(120000));
        check(!g.wake(120001));
        check(g.wake(300000));
        g.sleep(310000);
        check(g.wake(350000));
        g.sleep(351000);
        check(g.asleep());
        check(!g.wake(353999));
        check(!g.asleep());
        check(!g.wake(354000));
        g.sleep(355000);
        check(g.wake(358000));
        check(!g.wake(358001));
        g.sleep(360000);
        check(g.wake(360000 + 24L * 3600000));
        check(WakeGate.homeShown(true, true, true, false));
        check(!WakeGate.homeShown(true, false, true, false));
        check(WakeGate.homeShown(false, false, true, true));
        check(!WakeGate.homeShown(false, false, false, true));
        check(!WakeGate.homeShown(false, true, true, false));
        System.out.println("PASS: " + count + " checks");
    }
}
