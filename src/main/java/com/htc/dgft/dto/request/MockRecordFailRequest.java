package com.htc.dgft.dto.request;

import lombok.Data;

@Data
public class MockRecordFailRequest {
    private String ormNumber;
    private String errorCode;
    private String errorDetail;
}
