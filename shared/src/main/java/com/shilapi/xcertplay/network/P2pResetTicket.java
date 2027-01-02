package com.shilapi.xcertplay.network;

import java.util.Objects;

/** Short-lived, process-local consent target. Never parcel the peer details or persist consent. */
public final class P2pResetTicket {
    private final String name, owner, iface;
    private final boolean localOwner;
    private final long issuedAt;
    private boolean consumed;

    P2pResetTicket(String name, boolean localOwner, String owner, String iface, long now) {
        this.name = name;
        this.localOwner = localOwner;
        this.owner = owner;
        this.iface = iface;
        this.issuedAt = now;
    }

    public boolean valid(long now) {
        return name != null && !name.trim().isEmpty() && now >= issuedAt && now - issuedAt < 60000L;
    }

    synchronized boolean consume(P2pResetTicket current, long now) {
        if (consumed) return false;
        consumed = true;
        return valid(now) && current != null && localOwner == current.localOwner
                && name.equals(current.name) && Objects.equals(owner, current.owner)
                && Objects.equals(iface, current.iface);
    }
}
