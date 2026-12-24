package com.example.fernhill.support;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class OrderRepository {

    record Order(String orderNumber, String item, String status) {}

    private final JdbcClient jdbc;

    OrderRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The customer is part of the query, so an order of somebody else does not exist here. */
    Optional<Order> find(String customer, String orderNumber) {
        return jdbc.sql("select order_number, item, status from orders where customer = ? and order_number = ?")
                .params(customer, orderNumber).query(Order.class).optional();
    }

    /** Returns false when the order is not in a state that can be returned, also on a second call. */
    boolean requestReturn(String customer, String orderNumber) {
        return jdbc.sql("""
                        update orders set status = 'RETURN_REQUESTED'
                        where customer = ? and order_number = ? and status = 'DELIVERED'
                        """)
                .params(customer, orderNumber).update() == 1;
    }
}
