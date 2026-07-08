package com.htc.dgft.scheduler;

import com.htc.dgft.service.DgftProcessedStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quartz job that implements Instruction 5 (DGFT API Processed Status Service Scheduler).
 * Periodically checks message masters and updates their status from pending push success
 * to pending process or fully processed/failed based on mock user reviews.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DgftProcessedStatusJob implements Job {

    private final DgftProcessedStatusService processedStatusService;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) throws JobExecutionException {
        try {
            log.info("Starting DGFT API Processed Status Job execution");
            processedStatusService.checkProcessedStatus();
            log.info("DGFT API Processed Status Job completed successfully");
        } catch (Exception e) {
            log.error("Error executing DGFT API Processed Status Job", e);
            throw new JobExecutionException("Processed status batch failed", e, false);
        }
    }
}
