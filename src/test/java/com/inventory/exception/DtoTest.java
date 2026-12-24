package com.inventory.exception;

import jakarta.validation.constraints.NotBlank;

public record DtoTest(
   @NotBlank
   String testValue
) {}