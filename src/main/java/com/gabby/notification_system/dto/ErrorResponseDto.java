package com.gabby.notification_system.dto;

import lombok.Getter;
import lombok.AllArgsConstructor;

@Getter
@AllArgsConstructor
public class ErrorResponseDto {

    private final String code;
    private final String message;
}