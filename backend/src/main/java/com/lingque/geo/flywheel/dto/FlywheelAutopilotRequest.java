package com.lingque.geo.flywheel.dto;

public record FlywheelAutopilotRequest(
    boolean enabled,
    int intervalHours,
    boolean autoPublish
) {}
