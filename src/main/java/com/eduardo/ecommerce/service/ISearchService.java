package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.GlobalSearchResultDto;
import java.util.List;

public interface ISearchService {
    List<GlobalSearchResultDto> search(String query);
}
