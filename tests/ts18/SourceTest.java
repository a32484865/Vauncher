package com.val.carlauncher.platform.ts18;
import android.tw.john.TWUtil;

public final class SourceTest {
    static int checks;
    static void check(boolean value) {
        if (!value) throw new AssertionError("check " + checks);
        checks++;
    }
    public static void main(String[] args) throws Exception {
        SourceGate gate = new SourceGate();
        check(gate.blocked(true, true, false));
        check(!gate.blocked(true, false, false));
        gate.event("CONNECTED");
        check(gate.blocked(true,false,false));
        check(!gate.blocked(false,true,false));
        gate.event("PHONE_CALL_ON");
        check(gate.blocked(false,false,false));
        gate.event("PHONE_CALL_OFF");
        check(gate.blocked(true,true,false));
        gate.event("DISCONNECT");
        check(!gate.blocked(true,true,false));
        check(gate.blocked(true,true,true));
        gate.event("MAIN_PAGE_SHOW");
        check(gate.blocked(true,true,false));
        check(Ts18Source.request(() -> false) == null && TWUtil.opens == 0);
        check(Ts18Source.request(() -> true) == 0 && TWUtil.closes == 1);
        check(Ts18Source.request(() -> TWUtil.opens == 1) == null && TWUtil.closes == 2);
        TWUtil.fail = true;
        try { Ts18Source.request(() -> true); throw new AssertionError(); }
        catch (java.lang.reflect.InvocationTargetException expected) { check(TWUtil.closes == 3); }
        TWUtil.reject = true;
        try { Ts18Source.request(() -> true); throw new AssertionError(); }
        catch (IllegalStateException expected) { check(TWUtil.writes == 2 && TWUtil.closes == 3); }
        System.out.println("PASS: " + checks + " Bluetooth source checks (mock framework)");
    }
}
