package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.ClientePosInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClientePosInfoRepository extends JpaRepository<ClientePosInfo, Integer> {

    Optional<ClientePosInfo> findByClienteId(Integer clienteId);

    @Query("SELECT cpi FROM ClientePosInfo cpi WHERE cpi.esFrecuente = true")
    List<ClientePosInfo> findAllFrecuentes();

    @Query("SELECT COUNT(cpi) FROM ClientePosInfo cpi WHERE cpi.esFrecuente = true")
    Long countFrecuentes();

    // Búsqueda por RFC
    @Query("SELECT cpi FROM ClientePosInfo cpi " +
            "WHERE LOWER(cpi.rfc) LIKE LOWER(CONCAT('%', :rfc, '%'))")
    List<ClientePosInfo> findByRfcContaining(@Param("rfc") String rfc);

    // [NUEVO] Búsqueda por Razón Social
    @Query("SELECT cpi FROM ClientePosInfo cpi " +
            "WHERE LOWER(cpi.razonSocial) LIKE LOWER(CONCAT('%', :razon, '%'))")
    List<ClientePosInfo> findByRazonSocialContaining(@Param("razon") String razon);

    boolean existsByClienteId(Integer clienteId);
}