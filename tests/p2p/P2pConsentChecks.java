package com.shilapi.xcertplay.network;
public final class P2pConsentChecks {
    static P2pResetTicket fresh() { return new P2pResetTicket("A", true, "owner", "iface", 100); }
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        P2pResetTicket first = fresh();
        check(first.consume(fresh(), 60099));
        check(!first.consume(fresh(), 60099));
        check(!fresh().consume(fresh(), 60100));
        check(!fresh().consume(fresh(), 99));
        check(!new P2pResetTicket(" ", true, null, null, 100).valid(101));
        for (P2pResetTicket changed : new P2pResetTicket[] {
            new P2pResetTicket("B", true, "owner", "iface", 100),
            new P2pResetTicket("A", false, "owner", "iface", 100),
            new P2pResetTicket("A", true, "other", "iface", 100),
            new P2pResetTicket("A", true, "owner", "other", 100), null
        }) {
            P2pResetTicket once = fresh();
            check(!once.consume(changed, 101));
            check(!once.consume(fresh(), 102));
        }
        System.out.println("P2P consent checks passed");
    }
}
