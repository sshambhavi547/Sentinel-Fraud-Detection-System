package com.frauddetect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScoreRequest {
    private Double amount;
    private Double userAvgAmount;
    private Long secondsSinceLastTxn;
    private Boolean isNewDevice;
    private String merchantCategory;
    private Integer hourOfDay;
}
