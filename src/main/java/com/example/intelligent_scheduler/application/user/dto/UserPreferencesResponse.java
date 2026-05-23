package com.example.intelligent_scheduler.application.user.dto;

import java.time.LocalTime;
import java.util.UUID;

public record UserPreferencesResponse(
        UUID id,
        LocalTime workingHourStart,
        LocalTime workingHourEnd,
        String timezone
) {
}
