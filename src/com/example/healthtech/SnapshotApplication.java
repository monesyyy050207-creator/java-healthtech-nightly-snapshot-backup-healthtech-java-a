package com.example.healthtech;

import java.time.LocalDate;
import java.util.List;

public final class SnapshotApplication {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("Set INFRAI_API_KEY before running");
        String bucket = System.getenv().getOrDefault("INFRAI_BUCKET", "healthtech-nightly-snapshots");
        List<Appointment> appointments = List.of(
                new Appointment("a-100", "CONFIRMED", "Mina Chen", "09:00"),
                new Appointment("a-101", "CANCELLED", "Jon Bell", "10:30"));
        NightlySnapshotService service = new NightlySnapshotService(
                new AppointmentSnapshotPolicy(), new InfraiStorageClient(key), bucket);
        System.out.println(service.run(LocalDate.now(), appointments));
    }
}
