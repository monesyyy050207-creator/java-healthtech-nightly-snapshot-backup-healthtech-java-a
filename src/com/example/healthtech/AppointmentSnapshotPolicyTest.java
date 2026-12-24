package com.example.healthtech;

import java.util.List;

public final class AppointmentSnapshotPolicyTest {
    public static void main(String[] args) {
        var decision = new AppointmentSnapshotPolicy().decide(List.of(
                new Appointment("a-1", "CONFIRMED", "Ada", "09:00"),
                new Appointment("a-2", "CANCELLED", "Bo", "10:00")));
        require(decision.activeCount() == 1, "only active appointments count");
        require(decision.snapshotJson().contains("a-1") && decision.snapshotJson().contains("a-2"), "all records are retained");
        require(!decision.notification().contains("Ada") && decision.notification().contains("1 appointments"), "notification is patient-safe");
        System.out.println("AppointmentSnapshotPolicyTest passed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
