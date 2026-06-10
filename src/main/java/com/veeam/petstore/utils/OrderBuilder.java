package com.veeam.petstore.utils;

import com.veeam.petstore.dto.Order;

public class OrderBuilder {

    private final Order order = new Order();

    public OrderBuilder withId(long id) {
        order.setId(id);
        return this;
    }

    public OrderBuilder withPetId(long petId) {
        order.setPetId(petId);
        return this;
    }

    public OrderBuilder withQuantity(int quantity) {
        order.setQuantity(quantity);
        return this;
    }

    public OrderBuilder withStatus(String status) {
        order.setStatus(status);
        return this;
    }

    public OrderBuilder withShipDate(String shipDate) {
        order.setShipDate(shipDate);
        return this;
    }

    public OrderBuilder withComplete(boolean complete) {
        order.setComplete(complete);
        return this;
    }

    public Order build() {
        return new Order(
            order.getId(),
            order.getPetId(),
            order.getQuantity(),
            order.getShipDate(),
            order.getStatus(),
            order.isComplete()
        );
    }
}
