package com.taphoa.shop.review.dto;

import jakarta.validation.constraints.NotNull;
public record ReviewVisibilityRequest(@NotNull Boolean visible) {}
