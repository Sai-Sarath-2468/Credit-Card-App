package com.creditcard.system.application.dto;

import com.creditcard.system.application.entity.ApplicationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ApplicationStatusHistoryResponse {

    private Long historyId;
    private ApplicationStatus status;
    private String note;
    private LocalDateTime changedAt;
}
