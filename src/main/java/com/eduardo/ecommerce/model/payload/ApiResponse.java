package com.eduardo.ecommerce.model.payload;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiResponse {

    @Builder.Default
    private Date timestamp = new Date();
    private int status;
    private boolean success;
    private String message;
    private Object data;
    private String path;

    public ApiResponse(String message, String path, int status, boolean success, Object data) {
        this.timestamp = new Date();
        this.status = status;
        this.success = success;
        this.message = message;
        this.data = data;
        this.path = path != null ? path.replace("uri=", "") : null;
    }

    public ApiResponse(String message, String path) {
        this(message, path, 400, false, null);
    }
}
