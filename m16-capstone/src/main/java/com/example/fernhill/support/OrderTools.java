package com.example.fernhill.support;

import com.example.fernhill.support.OrderRepository.Order;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import dev.langchain4j.exception.ToolErrorVisibleToLlm;
import org.springframework.stereotype.Component;

@Component
class OrderTools {

    private final OrderRepository orders;

    OrderTools(OrderRepository orders) {
        this.orders = orders;
    }

    @Tool("Returns the item and the status of one of the customer's orders")
    Order findOrder(@P("order number, for example FC-7") String orderNumber, @ToolMemoryId String customer) {
        return orders.find(customer, orderNumber)
                .orElseThrow(() -> ToolErrorVisibleToLlm.from("This customer has no order " + orderNumber));
    }

    @Tool(value = "Requests the return of a delivered order", requiresApproval = true)
    String requestReturn(@P("order number") String orderNumber, @ToolMemoryId String customer) {
        if (!orders.requestReturn(customer, orderNumber)) {
            throw ToolErrorVisibleToLlm.from("Order " + orderNumber + " cannot be returned");
        }
        return "Return requested. The customer gets a label by email.";
    }
}
