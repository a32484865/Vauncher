package com.val.carlauncher.platform.ts18;

import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;

/** TS18 305a only. Use public members on the installed vendor framework. */
final class Ts18Source {
    private Ts18Source() {}

    static Integer request(BooleanSupplier allowed) throws ReflectiveOperationException {
        Class<?> type = Class.forName("android.tw.john.TWUtil");
        Method open = type.getMethod("open", int.class, short[].class, int.class);
        Method close = type.getMethod("close", boolean.class);
        Method write = type.getMethod("write", int.class, int.class, int.class);
        short[] events = {0x112, 0x201, 0x301, (short) 0x9e08};
        if (!allowed.getAsBoolean()) return null;
        Object client = open.invoke(null, 8, events, -1);
        if (client == null) throw new IllegalStateException("TWUtil open failed");
        try {
            if (!allowed.getAsBoolean()) return null;
            return (Integer) write.invoke(client, 0x301, 0xc0, 8);
        } finally {
            close.invoke(client, true);
        }
    }
}
