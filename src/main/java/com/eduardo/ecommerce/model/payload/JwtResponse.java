package com.eduardo.ecommerce.model.payload;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class JwtResponse {
    private String token;
    private String type;
    private Integer userId;
    private String email;
    private List<String> roles;
}