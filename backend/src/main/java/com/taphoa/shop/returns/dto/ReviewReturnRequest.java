package com.taphoa.shop.returns.dto;

import com.taphoa.shop.returns.ReturnStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewReturnRequest(@NotNull ReturnStatus status, @Size(max = 500) String note) {}
