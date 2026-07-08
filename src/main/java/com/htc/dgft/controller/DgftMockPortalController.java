package com.htc.dgft.controller;

import com.htc.dgft.dto.request.MockBatchApproveRequest;
import com.htc.dgft.dto.request.MockBatchFailRequest;
import com.htc.dgft.dto.request.MockRecordApproveRequest;
import com.htc.dgft.dto.request.MockRecordFailRequest;
import com.htc.dgft.entity.DgftOrmMessageDetail;
import com.htc.dgft.entity.DgftOrmMessageMaster;
import com.htc.dgft.repository.DgftOrmMessageDetailRepository;
import com.htc.dgft.repository.DgftOrmMessageMasterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller providing a mock gateway to simulate DGFT portal responses.
 * Allows simulating approval or failure of ORM records in the staging details table.
 */
@Slf4j
@RestController
@RequestMapping("/api/mock-dgft")
@RequiredArgsConstructor
public class DgftMockPortalController {

    private final DgftOrmMessageDetailRepository detailRepo;
    private final DgftOrmMessageMasterRepository masterRepo;

    @PostMapping("/approve-record")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAKER', 'CHECKER')")
    public ResponseEntity<Object> approveRecord(@RequestBody MockRecordApproveRequest req) {
        try {
            if (req.getOrmNumber() == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "ormNumber is required"));
            }

            // Find detail records in PENDING status first
            List<DgftOrmMessageDetail> details = detailRepo.findByStatus("PENDING");
            DgftOrmMessageDetail targetDetail = details.stream()
                    .filter(d -> req.getOrmNumber().equals(d.getOrmNumber()))
                    .findFirst()
                    .orElse(null);

            if (targetDetail == null) {
                // Fallback to searching all details
                List<DgftOrmMessageDetail> allDetails = detailRepo.findAll();
                targetDetail = allDetails.stream()
                        .filter(d -> req.getOrmNumber().equals(d.getOrmNumber()))
                        .findFirst()
                        .orElse(null);
            }

            if (targetDetail == null) {
                return ResponseEntity.status(404).body(Map.of("error", "Detail record for ORM Number " + req.getOrmNumber() + " not found"));
            }

            targetDetail.setStatus("PROCESSED");
            targetDetail.setDgftAckStatus("Processed");
            targetDetail.setDgftErrorCodes(null);
            targetDetail.setDgftErrorDetails(null);
            detailRepo.save(targetDetail);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Successfully mocked approval for record " + req.getOrmNumber()
            ));
        } catch (Exception e) {
            log.error("Error setting mock record approval", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/fail-record")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAKER', 'CHECKER')")
    public ResponseEntity<Object> failRecord(@RequestBody MockRecordFailRequest req) {
        try {
            if (req.getOrmNumber() == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "ormNumber is required"));
            }

            // Find detail records in PENDING status first
            List<DgftOrmMessageDetail> details = detailRepo.findByStatus("PENDING");
            DgftOrmMessageDetail targetDetail = details.stream()
                    .filter(d -> req.getOrmNumber().equals(d.getOrmNumber()))
                    .findFirst()
                    .orElse(null);

            if (targetDetail == null) {
                // Fallback to searching all details
                List<DgftOrmMessageDetail> allDetails = detailRepo.findAll();
                targetDetail = allDetails.stream()
                        .filter(d -> req.getOrmNumber().equals(d.getOrmNumber()))
                        .findFirst()
                        .orElse(null);
            }

            if (targetDetail == null) {
                return ResponseEntity.status(404).body(Map.of("error", "Detail record for ORM Number " + req.getOrmNumber() + " not found"));
            }

            String errorCode = req.getErrorCode() != null ? req.getErrorCode() : "MOCK_ERR";
            String errorDetail = req.getErrorDetail() != null ? req.getErrorDetail() : "Mock record failure";

            targetDetail.setStatus("FAILED");
            targetDetail.setDgftAckStatus("Errored");
            targetDetail.setDgftErrorCodes(errorCode);
            targetDetail.setDgftErrorDetails(errorDetail);
            detailRepo.save(targetDetail);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Successfully mocked failure for record " + req.getOrmNumber()
            ));
        } catch (Exception e) {
            log.error("Error setting mock record failure", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/approve-batch")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAKER', 'CHECKER')")
    public ResponseEntity<Object> approveBatch(@RequestBody MockBatchApproveRequest req) {
        try {
            if (req.getUniqueTxId() == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "uniqueTxId is required"));
            }

            DgftOrmMessageMaster master = masterRepo.findByUniqueTxId(req.getUniqueTxId())
                    .orElse(null);

            if (master == null) {
                return ResponseEntity.status(404).body(Map.of("error", "Message master batch not found"));
            }

            List<DgftOrmMessageDetail> details = detailRepo.findByDgftOrmMessageMasterId(master.getId());
            if (details.isEmpty()) {
                return ResponseEntity.ok(Map.of("status", "success", "message", "No details found for this batch to approve"));
            }

            for (DgftOrmMessageDetail detail : details) {
                detail.setStatus("PROCESSED");
                detail.setDgftAckStatus("Processed");
                detail.setDgftErrorCodes(null);
                detail.setDgftErrorDetails(null);
            }
            detailRepo.saveAll(details);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Successfully mocked approval for all " + details.size() + " records in batch " + req.getUniqueTxId()
            ));
        } catch (Exception e) {
            log.error("Error setting mock batch approval", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/fail-batch")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAKER', 'CHECKER')")
    public ResponseEntity<Object> failBatch(@RequestBody MockBatchFailRequest req) {
        try {
            if (req.getUniqueTxId() == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "uniqueTxId is required"));
            }

            DgftOrmMessageMaster master = masterRepo.findByUniqueTxId(req.getUniqueTxId())
                    .orElse(null);

            if (master == null) {
                return ResponseEntity.status(404).body(Map.of("error", "Message master batch not found"));
            }

            List<DgftOrmMessageDetail> details = detailRepo.findByDgftOrmMessageMasterId(master.getId());
            if (details.isEmpty()) {
                return ResponseEntity.ok(Map.of("status", "success", "message", "No details found for this batch to fail"));
            }

            String errorCode = req.getErrorCode() != null ? req.getErrorCode() : "MOCK_BATCH_ERR";
            String errorDetail = req.getErrorDetail() != null ? req.getErrorDetail() : "Entire batch mock failed";

            for (DgftOrmMessageDetail detail : details) {
                detail.setStatus("FAILED");
                detail.setDgftAckStatus("Errored");
                detail.setDgftErrorCodes(errorCode);
                detail.setDgftErrorDetails(errorDetail);
            }
            detailRepo.saveAll(details);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Successfully mocked failure for all " + details.size() + " records in batch " + req.getUniqueTxId()
            ));
        } catch (Exception e) {
            log.error("Error setting mock batch failure", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
}
