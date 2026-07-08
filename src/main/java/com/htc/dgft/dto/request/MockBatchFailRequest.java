package com.htc.dgft.dto.request;

import lombok.Data;

@Data
public class MockBatchFailRequest {
    private String uniqueTxId;
    private String errorCode;
    private String errorDetail;
}
