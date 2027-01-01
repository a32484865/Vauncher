package com.val.carlauncher.platform.ts18;

/** Main-thread state. A missed broadcast is not evidence of disconnection. */
public final class SourceGate {
    private boolean projection, call, known;
    public void event(String status) {
        if ("CONNECTED".equals(status) || "MAIN_PAGE_SHOW".equals(status)) {
            projection = true;
            known = true;
        } else if ("DISCONNECT".equals(status)) {
            projection = call = false;
            known = true;
        } else if ("PHONE_CALL_ON".equals(status)) call = true;
        else if ("PHONE_CALL_OFF".equals(status)) call = false;
    }
    public boolean blocked(boolean guard, boolean automatic, boolean bootCarplay) {
        return call || (guard && (projection || (automatic && (!known || bootCarplay))));
    }
}
