package org.example.projeto.inventory.application;

import java.util.Map;
import java.util.TreeMap;
import org.example.projeto.inventory.domain.InsufficientStockException;
import org.example.projeto.inventory.domain.Order;
import org.example.projeto.inventory.domain.OrderStatus;
import org.example.projeto.inventory.domain.ProductNotFoundException;
import org.example.projeto.inventory.infrastructure.OrderRepository;
import org.example.projeto.inventory.infrastructure.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlaceOrderService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public PlaceOrderService(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    /**
     * Reserva estoque com UPDATE condicional atômico por item.
     * Debita sempre em ordem crescente de {@code productId} para evitar deadlock
     * entre pedidos multi-item concorrentes (ex.: A→B vs B→A).
     * Qualquer falha aborta a TX — nenhum débito parcial fica persistido.
     */
    @Transactional
    public Order place(PlaceOrderCommand command) {
        if (command.items() == null || command.items().isEmpty()) {
            throw new IllegalArgumentException("Pedido deve conter ao menos um item");
        }

        Map<Long, Integer> quantitiesByProduct = aggregateQuantities(command);

        for (Map.Entry<Long, Integer> entry : quantitiesByProduct.entrySet()) {
            Long productId = entry.getKey();
            int quantity = entry.getValue();

            if (!productRepository.existsById(productId)) {
                throw new ProductNotFoundException(productId);
            }

            int updated = productRepository.debitStock(productId, quantity);
            if (updated == 0) {
                throw new InsufficientStockException(productId, quantity);
            }
        }

        Order order = new Order(OrderStatus.CONFIRMED);
        quantitiesByProduct.forEach(order::addItem);
        return orderRepository.save(order);
    }

    /**
     * Agrega quantidades e mantém {@link TreeMap} ordenado por productId
     * (ordem estável de locks entre transações concorrentes).
     */
    private static Map<Long, Integer> aggregateQuantities(PlaceOrderCommand command) {
        Map<Long, Integer> aggregated = new TreeMap<>();
        for (PlaceOrderCommand.OrderLine line : command.items()) {
            if (line.productId() == null) {
                throw new IllegalArgumentException("productId é obrigatório");
            }
            if (line.quantity() <= 0) {
                throw new IllegalArgumentException("quantity deve ser maior que zero");
            }
            aggregated.merge(line.productId(), line.quantity(), Integer::sum);
        }
        return aggregated;
    }
}
