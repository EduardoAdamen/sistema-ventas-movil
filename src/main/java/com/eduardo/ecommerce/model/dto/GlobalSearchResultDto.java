package com.eduardo.ecommerce.model.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GlobalSearchResultDto {
    private Integer id;
    private String title;
    private String description;
    private String type;
    private String link;
}
