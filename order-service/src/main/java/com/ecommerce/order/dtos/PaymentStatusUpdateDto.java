package com.ecommerce.order.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentStatusUpdateDto {
    @NotBlank
    private String status;
}
