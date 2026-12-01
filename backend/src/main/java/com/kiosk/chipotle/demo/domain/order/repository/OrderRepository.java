package com.kiosk.chipotle.demo.domain.order.repository;

import com.kiosk.chipotle.demo.domain.order.entity.Order;
import com.kiosk.chipotle.demo.domain.order.entity.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"items"})
    List<Order> findByStatusInOrderByCreatedAtAsc(Collection<OrderStatus> statuses);

    @EntityGraph(attributePaths = {"items"})
    List<Order> findByStatusOrderByCreatedAtAsc(OrderStatus status);

    Optional<Order> findByOrderNo(String orderNo);
}