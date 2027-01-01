package android.tw.john;

public class TWUtil {
    public static int opens, writes, closes;
    public static boolean fail, reject;
    public static TWUtil open(int client, short[] subscriptions, int arg) {
        if (client != 8 || arg != -1 || subscriptions.length != 4 || subscriptions[2] != 769)
            throw new AssertionError();
        opens++;
        return reject ? null : new TWUtil();
    }
    public int write(int group, int command, int value) {
        if (group != 769 || command != 192 || value != 8) throw new AssertionError();
        writes++;
        if (fail) throw new IllegalStateException();
        return 0;
    }
    public void close(boolean stop) {
        if (!stop) throw new AssertionError();
        closes++;
    }
}
