package com.caching.dto;

import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderDTO {
    private Long orderId;
    private String orderStatus;
    private List<OrderProductDTO> products;
    private Double total;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderProductDTO {
        private String productName;
        private Double price;
    }
}
