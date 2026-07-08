package com.htc.dgft.controller;

import lombok.RequiredArgsConstructor;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/scheduler")
@RequiredArgsConstructor
public class QuartzTriggerController {

    private final Scheduler scheduler;

    @PostMapping("/trigger/push")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> triggerPushJob() {
        try {
            scheduler.triggerJob(new JobKey("dgftOrmPushJob", "dgftGroup"));
            return ResponseEntity.ok("Quartz DgftOrmPushJob triggered successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error triggering job: " + e.getMessage());
        }
    }

    @PostMapping("/trigger/api-push")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> triggerApiPushJob() {
        try {
            scheduler.triggerJob(new JobKey("dgftApiPushJob", "dgftGroup"));
            return ResponseEntity.ok("Quartz DgftApiPushJob triggered successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error triggering job: " + e.getMessage());
        }
    }

    @PostMapping("/trigger/enquiry")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> triggerEnquiryJob() {
        try {
            scheduler.triggerJob(new JobKey("dgftEnquiryJob", "dgftGroup"));
            return ResponseEntity.ok("Quartz DgftEnquiryJob triggered successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error triggering job: " + e.getMessage());
        }
    }

    @PostMapping("/trigger/processed-status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> triggerProcessedStatusJob() {
        try {
            scheduler.triggerJob(new JobKey("dgftProcessedStatusJob", "dgftGroup"));
            return ResponseEntity.ok("Quartz DgftProcessedStatusJob triggered successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error triggering job: " + e.getMessage());
        }
    }
}
