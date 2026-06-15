package com.veeam.petstore.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(setterPrefix = "with")
public class Order {
    private long id;
    private long petId;
    private int quantity;
    private String shipDate;
    private String status;    // "placed" | "approved" | "delivered"
    private boolean complete;
}
