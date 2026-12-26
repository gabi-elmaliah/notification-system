package com.gabby.notification_system.dto;

import com.gabby.notification_system.enums.ChannelType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationChannelRequestDto {

    @NotNull(message = "Channel type is required")
    private ChannelType channelType;

    @NotBlank(message = "Recipient is required")
    private String recipient;
}