package app.service;

import app.model.*;
import app.repository.OrderRepository;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository repository;

    public Order create(Order order) {
        if (order.getDate() == null) {
            order.setDate(LocalDateTime.now());
        }
        order.setCost(calcCost(order.getProducts()));

        Order saved = repository.save(order);
        log.info("Created order: id={} with {} products", saved.getId(),
                saved.getProducts() == null ? 0 : saved.getProducts().size());

        return saved;
    }

    public Optional<Order> get(Long id) {
        log.info("Fetching order: id={}", id);
        return repository.findById(id);
    }

    public Optional<Order> update(Long id, Order order) {
        if (!repository.existsById(id)) {
            log.warn("Update failed: order id={} not found", id);
            return Optional.empty();
        }

        order.setId(id);
        if (order.getDate() == null) {
            order.setDate(LocalDateTime.now());
        }
        order.setCost(calcCost(order.getProducts()));

        Order saved = repository.save(order);
        log.info("Updated order: id={}", id);

        return Optional.of(saved);
    }

    public boolean delete(Long id) {
        boolean removed = repository.deleteById(id);

        if (removed) {
            log.info("Deleted order: id={}", id);
        } else {
            log.warn("Delete failed: order id={} not found", id);
        }

        return removed;
    }

    private BigDecimal calcCost(List<Product> products) {
        if (products == null || products.isEmpty()) return BigDecimal.ZERO;
        return products.stream()
                .map(p -> p.getCost() == null ? BigDecimal.ZERO : p.getCost())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
