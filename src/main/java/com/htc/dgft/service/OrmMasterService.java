package com.htc.dgft.service;

import com.htc.dgft.entity.DgftOrmMaster;
import com.htc.dgft.entity.DgftOrmMasterHis;
import com.htc.dgft.exception.ResourceNotFoundException;
import com.htc.dgft.repository.DgftOrmMasterHisRepository;
import com.htc.dgft.repository.DgftOrmMasterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrmMasterService {

    private final DgftOrmMasterRepository ormMasterRepository;
    private final DgftOrmMasterHisRepository ormMasterHisRepository;

    public List<DgftOrmMaster> getAllRecords() {
        return ormMasterRepository.findAll();
    }

    public DgftOrmMaster getRecordById(String id) {
        return ormMasterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ORM Record not found with id: " + id));
    }

    @Transactional
    public DgftOrmMaster createRecord(DgftOrmMaster entity) {
        entity.setStatus("ACTIVE");
        entity.setFlag("N");
        entity.setDgftFlag("F");
        entity.setDgftStatus("Awaiting request initiated");
        return ormMasterRepository.save(entity);
    }

    @Transactional
    public void cancelRecord(String id, boolean workflow) {
        DgftOrmMaster record = getRecordById(id);
        
        // Save History Snapshot
        createHistorySnapshot(record, "CANCELLED");
        
        // Update columns depending on workflow
        record.setStatus("CANCELLED");
        record.setDgftFlag("C");
        if (workflow) {
            record.setFlag("V");
            record.setDgftStatus("Awaiting Workflow approval");
        } else {
            record.setFlag("C");
            record.setDgftStatus("Awaiting request initiated");
        }
        
        ormMasterRepository.save(record);
    }

    @Transactional
    public String processBulkCancellation(org.springframework.web.multipart.MultipartFile file, boolean workflow) {
        List<String> ackLogs = new java.util.ArrayList<>();
        int successCount = 0;
        int failedCount = 0;
        
        ackLogs.add("--- BULK CANCELLATION ACKNOWLEDGMENT ---");
        ackLogs.add("Timestamp: " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        ackLogs.add("Original File: " + file.getOriginalFilename());
        ackLogs.add("Workflow Enabled: " + workflow);
        ackLogs.add("----------------------------------------");
        
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(file.getInputStream()))) {
            String line;
            boolean isFirstLine = true;
            int lineNumber = 1;
            
            while ((line = reader.readLine()) != null) {
                if (isFirstLine) {
                    isFirstLine = false;
                    lineNumber++;
                    continue;
                }
                
                if (line.trim().isEmpty()) {
                    lineNumber++;
                    continue;
                }
                
                String ormNumber = line.split("\\|")[0].split(",")[0].trim();
                
                if (ormNumber.isEmpty()) {
                    ackLogs.add("Line " + lineNumber + " - FAILED: Empty ORM Number");
                    failedCount++;
                    lineNumber++;
                    continue;
                }
                
                java.util.Optional<DgftOrmMaster> optionalOrm = ormMasterRepository.findByOrmNumber(ormNumber);
                if (optionalOrm.isEmpty()) {
                    ackLogs.add("Line " + lineNumber + " [" + ormNumber + "] - FAILED: ORM Record not found");
                    failedCount++;
                } else {
                    DgftOrmMaster record = optionalOrm.get();
                    createHistorySnapshot(record, "CANCELLED");
                    
                    record.setStatus("CANCELLED");
                    record.setDgftFlag("C");
                    if (workflow) {
                        record.setFlag("V");
                        record.setDgftStatus("Awaiting Workflow approval");
                    } else {
                        record.setFlag("C");
                        record.setDgftStatus("Awaiting request initiated");
                    }
                    
                    ormMasterRepository.save(record);
                    ackLogs.add("Line " + lineNumber + " [" + ormNumber + "] - SUCCESS");
                    successCount++;
                }
                lineNumber++;
            }
            
            // Write ACK file
            String baseFilename = file.getOriginalFilename() != null ? file.getOriginalFilename().replace(".csv", "") : "bulk_cancel";
            String ackFilename = "ack_cancel_" + baseFilename + "_" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt";
            java.nio.file.Path ackDirPath = java.nio.file.Paths.get("acks");
            if (!java.nio.file.Files.exists(ackDirPath)) {
                java.nio.file.Files.createDirectories(ackDirPath);
            }
            java.nio.file.Path ackFilePath = ackDirPath.resolve(ackFilename);
            java.nio.file.Files.write(ackFilePath, ackLogs, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);
            
            return "Bulk cancellation completed. Processed " + successCount + " records successfully. Failed: " + failedCount + ". ACK file generated at: " + ackFilePath.toAbsolutePath().toString();
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to process bulk cancellation CSV file: " + e.getMessage());
        }
    }

    private void createHistorySnapshot(DgftOrmMaster orm, String triggerStatus) {
        DgftOrmMasterHis his = new DgftOrmMasterHis();
        his.setTriggerDate(LocalDateTime.now());
        his.setOrmId(orm.getId());
        his.setTriggerStatus(triggerStatus);
        
        his.setOrmNumber(orm.getOrmNumber());
        his.setOrmAmount(orm.getOrmAmount());
        his.setOrmDate(orm.getOrmDate());
        his.setAdCode(orm.getAdCode());
        his.setOrmCurrency(orm.getOrmCurrency());
        his.setIeCode(orm.getIeCode());
        his.setBeneficiaryName(orm.getBeneficiaryName());
        his.setPurposeCode(orm.getPurposeCode());
        his.setStatus(orm.getStatus());
        his.setBankUniqueTransactionId(orm.getBankUniqueTransactionId());
        
        ormMasterHisRepository.save(his);
    }
}
