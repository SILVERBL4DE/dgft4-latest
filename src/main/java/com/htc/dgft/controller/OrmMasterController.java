package com.htc.dgft.controller;

import com.htc.dgft.entity.DgftOrmMaster;
import com.htc.dgft.dto.request.DgftOrmMasterRequest;
import com.htc.dgft.dto.response.DgftOrmMasterResponseVO;
import com.htc.dgft.mapper.OrmMapper;
import com.htc.dgft.service.OrmMasterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/orm")
@RequiredArgsConstructor
public class OrmMasterController {

    private final OrmMasterService ormMasterService;
    private final OrmMapper ormMapper;

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAKER', 'CHECKER', 'VIEWER')")
    public ResponseEntity<List<DgftOrmMasterResponseVO>> getAllRecords() {
        return ResponseEntity.ok(ormMapper.toResponseVOList(ormMasterService.getAllRecords()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAKER', 'CHECKER', 'VIEWER')")
    public ResponseEntity<DgftOrmMasterResponseVO> getRecordById(@PathVariable String id) {
        return ResponseEntity.ok(ormMapper.toResponseVO(ormMasterService.getRecordById(id)));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("@ormSecurity.canModify(#id)")
    public ResponseEntity<Void> cancelRecord(
            @PathVariable String id,
            @RequestParam(value = "workflow", defaultValue = "false") boolean workflow) {
        ormMasterService.cancelRecord(id, workflow);
        return ResponseEntity.ok().build();
    }

    @PostMapping(value = "/bulk-cancel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'MAKER')")
    public ResponseEntity<String> bulkCancelOrms(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "workflow", defaultValue = "false") boolean workflow) {
        String result = ormMasterService.processBulkCancellation(file, workflow);
        return ResponseEntity.ok(result);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MAKER')")
    public ResponseEntity<DgftOrmMasterResponseVO> createRecord(@jakarta.validation.Valid @RequestBody DgftOrmMasterRequest request) {
        DgftOrmMaster entity = ormMapper.toEntity(request);
        DgftOrmMaster savedEntity = ormMasterService.createRecord(entity);
        return ResponseEntity.ok(ormMapper.toResponseVO(savedEntity));
    }
}
