package com.htc.dgft.service;

import com.htc.dgft.entity.DgftOrmMessageDetail;
import com.htc.dgft.entity.DgftOrmMessageMaster;
import com.htc.dgft.entity.DgftOrmMsgTxStatusLog;
import com.htc.dgft.repository.DgftOrmMessageDetailRepository;
import com.htc.dgft.repository.DgftOrmMessageMasterRepository;
import com.htc.dgft.repository.DgftOrmMsgTxStatusLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service to execute step 5(i) and 5(ii) (DGFT API Processed Status Service Scheduler).
 * Performs status checking based on mock reviews.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DgftProcessedStatusService {

    private final DgftOrmMessageMasterRepository messageMasterRepo;
    private final DgftOrmMessageDetailRepository detailRepo;
    private final DgftOrmMsgTxStatusLogRepository logRepo;
    private final ObjectMapper objectMapper;

    @Transactional
    public void checkProcessedStatus() {
        // Fetch masters that are successfully pushed or currently pending process
        List<DgftOrmMessageMaster> masters = new ArrayList<>();
        masters.addAll(messageMasterRepo.findByStatus("MSG_PUSH_SUCCESS"));
        masters.addAll(messageMasterRepo.findByStatus("MSG_PUSH_PENDING_PROCESS"));

        if (masters.isEmpty()) {
            log.info("No batches in MSG_PUSH_SUCCESS or MSG_PUSH_PENDING_PROCESS status found to verify status");
            return;
        }

        for (DgftOrmMessageMaster master : masters) {
            List<DgftOrmMessageDetail> details = detailRepo.findByDgftOrmMessageMasterId(master.getId());
            if (details.isEmpty()) {
                continue;
            }

            // Check if any record in this batch has been reviewed
            boolean hasReviews = details.stream()
                    .anyMatch(d -> "PROCESSED".equals(d.getStatus()) || "FAILED".equals(d.getStatus()));

            if (!hasReviews) {
                // If not reviewed yet, transition to MSG_PUSH_PENDING_PROCESS / PENDING / Validated
                // Only update if not already in MSG_PUSH_PENDING_PROCESS status
                if ("MSG_PUSH_SUCCESS".equals(master.getStatus())) {
                    master.setStatus("MSG_PUSH_PENDING_PROCESS");
                    master.setDgftAckStatus("Validated");
                    master.setDgftLastTxStatusInitTime(LocalDateTime.now());
                    
                    String responseJson = buildMockPendingJson(master);
                    master.setDgftLastTxStatusJsonObj(responseJson);
                    messageMasterRepo.save(master);

                    details.forEach(detail -> {
                        detail.setStatus("PENDING");
                        detail.setDgftAckStatus("Validated");
                    });
                    detailRepo.saveAll(details);

                    saveStatusLog(master, responseJson);
                    log.info("Batch {} transitioned to MSG_PUSH_PENDING_PROCESS (Pending Review)", master.getUniqueTxId());
                }
            } else {
                // If some or all records are reviewed, finalize the batch processing
                // For any unreviewed details, default them to PROCESSED/Processed
                details.forEach(detail -> {
                    if ("PENDING".equals(detail.getStatus())) {
                        detail.setStatus("PROCESSED");
                        detail.setDgftAckStatus("Processed");
                    }
                });

                boolean allFailed = details.stream().allMatch(d -> "FAILED".equals(d.getStatus()));

                String finalMasterStatus;
                String finalMasterAckStatus;

                if (allFailed) {
                    finalMasterStatus = "MSG_PUSH_PROCESS_FAILED";
                    finalMasterAckStatus = "FAILED";

                    details.forEach(detail -> {
                        detail.setStatus("FAILED");
                        detail.setDgftAckStatus("Errored");
                    });
                } else {
                    finalMasterStatus = "MSG_PUSH_FULLY_PROCESSED";
                    finalMasterAckStatus = "Processed";

                    details.forEach(detail -> {
                        if ("FAILED".equals(detail.getStatus())) {
                            detail.setDgftAckStatus("Errored");
                        } else {
                            detail.setStatus("PROCESSED");
                            detail.setDgftAckStatus("Processed");
                        }
                    });
                }

                master.setStatus(finalMasterStatus);
                master.setDgftAckStatus(finalMasterAckStatus);
                master.setDgftLastTxStatusInitTime(LocalDateTime.now());

                String responseJson = buildMockFinalizedJson(master, details);
                master.setDgftLastTxStatusJsonObj(responseJson);
                messageMasterRepo.save(master);

                detailRepo.saveAll(details);
                saveStatusLog(master, responseJson);
                log.info("Batch {} finalized. Status: {}, Ack Status: {}", master.getUniqueTxId(), finalMasterStatus, finalMasterAckStatus);
            }
        }
    }

    private void saveStatusLog(DgftOrmMessageMaster master, String json) {
        DgftOrmMsgTxStatusLog logEntry = new DgftOrmMsgTxStatusLog();
        logEntry.setDgftOrmMessageMaster(master);
        logEntry.setDgftTxStatusJsonObj(json);
        logRepo.save(logEntry);
    }

    private String buildMockPendingJson(DgftOrmMessageMaster master) {
        try {
            ApiResponsePayload response = new ApiResponsePayload(
                    "PENDING",
                    "Validated",
                    "MSG_PUSH_PENDING_PROCESS",
                    master.getUniqueTxId(),
                    "Batch is awaiting government review/approval"
            );
            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            return "{\"status\":\"PENDING\"}";
        }
    }

    private String buildMockFinalizedJson(DgftOrmMessageMaster master, List<DgftOrmMessageDetail> details) {
        try {
            List<RecordStatusPayload> records = new ArrayList<>();
            for (DgftOrmMessageDetail d : details) {
                records.add(new RecordStatusPayload(d.getOrmNumber(), d.getStatus(), d.getDgftAckStatus(), d.getDgftErrorCodes(), d.getDgftErrorDetails()));
            }
            FinalResponsePayload response = new FinalResponsePayload(
                    master.getStatus(),
                    master.getDgftAckStatus(),
                    master.getUniqueTxId(),
                    records
            );
            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            return "{\"status\":\"FINALIZED\"}";
        }
    }

    private record ApiResponsePayload(
            String status,
            String dgftAckStatus,
            String messageMasterStatus,
            String uniqueTxId,
            String description
    ) {}

    private record RecordStatusPayload(
            String ormNumber,
            String status,
            String dgftAckStatus,
            String errorCode,
            String errorDetail
    ) {}

    private record FinalResponsePayload(
            String status,
            String dgftAckStatus,
            String uniqueTxId,
            List<RecordStatusPayload> records
    ) {}
}
