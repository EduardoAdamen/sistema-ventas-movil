package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.model.dto.GlobalSearchResultDto;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.repository.PedidoRepository;
import com.eduardo.ecommerce.repository.ProductoRepository;
import com.eduardo.ecommerce.service.ISearchService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class SearchServiceImpl implements ISearchService {

    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;

    public SearchServiceImpl(ProductoRepository productoRepository, PedidoRepository pedidoRepository, ClienteRepository clienteRepository) {
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GlobalSearchResultDto> search(String query) {
        if (query == null || query.trim().isEmpty() || query.length() < 3) {
            return new ArrayList<>(); // No buscar si el término es muy corto
        }

        // Ejecutar las 3 búsquedas en paralelo (usando streams)
        List<GlobalSearchResultDto> productos = productoRepository.searchByTerm(query).stream()
                .map(p -> GlobalSearchResultDto.builder()
                        .id(p.getId())
                        .title(p.getNombre())
                        .description("Producto | Stock: " + p.getStock())
                        .type("PRODUCTO")
                        .link("/admin/products/view/" + p.getId())
                        .build())
                .collect(Collectors.toList());

        List<GlobalSearchResultDto> pedidos = pedidoRepository.searchByTerm(query).stream()
                .map(p -> GlobalSearchResultDto.builder()
                        .id(p.getId())
                        .title("Pedido #" + p.getId())
                        .description("Cliente: " + p.getCliente().getNombre() + " | Estado: " + p.getEstado())
                        .type("PEDIDO")
                        .link("/admin/orders/" + p.getId())
                        .build())
                .collect(Collectors.toList());

        List<GlobalSearchResultDto> clientes = clienteRepository.searchByTerm(query).stream()
                .map(c -> GlobalSearchResultDto.builder()
                        .id(c.getId())
                        .title(c.getNombre() + " " + c.getApellido())
                        .description("Cliente | Email: " + c.getUsuario().getEmail())
                        .type("CLIENTE")
                        .link("/admin/users/view/" + c.getId()) // Asumiendo que tendrás esta ruta
                        .build())
                .collect(Collectors.toList());

        // Combinar todas las listas en una sola
        return Stream.of(productos, pedidos, clientes)
                .flatMap(List::stream)
                .collect(Collectors.toList());
    }
}
