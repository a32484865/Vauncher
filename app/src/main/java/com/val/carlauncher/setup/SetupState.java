package com.val.carlauncher.setup;

public final class SetupState {

    public static final int LAST = 4;
    private int step;
    private boolean finishing;

    public SetupState(int restored) {
        step = Math.max(0, Math.min(LAST, restored));
    }

    public int step() {
        return step;
    }

    public boolean finishing() {
        return finishing;
    }

    public void back() {
        if (!finishing && step > 0) step--;
    }

    public void next() {
        if (!finishing && step < LAST) step++;
    }

    public boolean finish() {
        if (finishing || step != LAST) return false;
        finishing = true;
        return true;
    }
}
