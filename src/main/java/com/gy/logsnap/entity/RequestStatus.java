package com.gy.logsnap.entity;

public enum RequestStatus {
    OPEN,
    IN_PROGRESS,
    APPROVED,
    REJECTED,
    CLOSED;

    public boolean isActive() {
        return this == OPEN || this == IN_PROGRESS;
    }
}
