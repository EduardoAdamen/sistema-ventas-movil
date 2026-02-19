package com.eduardo.ecommerce.model.payload;

import lombok.Builder;
import lombok.Data;

import java.util.Date;

@Data
@Builder
public class MensajeResponse {
    private Date timestamp;
    private int status;
    private boolean success;
    private String message;
    private Object data;
}
