package com.lingque.geo.flywheel.dto;

public record FlywheelAdvanceRequest(
    int stageIndex,
    String action, // ADVANCE, RESTART, SKIP
    String customParam
) {}
