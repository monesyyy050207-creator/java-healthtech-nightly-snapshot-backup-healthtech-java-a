package com.example.healthtech;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

public final class NightlySnapshotService {
    private final AppointmentSnapshotPolicy policy;
    private final InfraiStorageClient storage;
    private final String bucket;

    public NightlySnapshotService(AppointmentSnapshotPolicy policy, InfraiStorageClient storage, String bucket) {
        this.policy = policy;
        this.storage = storage;
        this.bucket = bucket;
    }

    public String run(LocalDate date, List<Appointment> appointments) throws IOException, InterruptedException {
        storage.createBucket(bucket);
        AppointmentSnapshotPolicy.Decision decision = policy.decide(appointments);
        String key = "snapshots/" + date.minusDays(1) + ".json";
        storage.putSnapshot(bucket, key, decision.snapshotJson(), "nightly-" + date.minusDays(1));
        return "Snapshot ready: " + key + "; notification=" + decision.notification();
    }
}
