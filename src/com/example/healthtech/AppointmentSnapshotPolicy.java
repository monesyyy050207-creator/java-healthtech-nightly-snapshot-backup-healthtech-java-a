package com.example.healthtech;

import java.util.List;
import java.util.stream.Collectors;

public final class AppointmentSnapshotPolicy {
    public Decision decide(List<Appointment> appointments) {
        String records = appointments.stream()
                .map(a -> "{\"id\":\"" + json(a.id()) + "\",\"status\":\"" + json(a.status())
                        + "\",\"startTime\":\"" + json(a.startTime()) + "\"}")
                .collect(Collectors.joining(","));
        long active = appointments.stream().filter(a -> !a.status().equals("CANCELLED")).count();
        String message = "Appointment snapshot completed for " + active + " appointments.";
        return new Decision("[" + records + "]", message, active);
    }

    private String json(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public record Decision(String snapshotJson, String notification, long activeCount) {}
}
