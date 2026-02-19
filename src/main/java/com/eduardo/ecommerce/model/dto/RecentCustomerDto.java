package com.eduardo.ecommerce.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecentCustomerDto {
    private Integer id;
    private String nombreCompleto;
    private String email;
    private Date fechaRegistro;
}