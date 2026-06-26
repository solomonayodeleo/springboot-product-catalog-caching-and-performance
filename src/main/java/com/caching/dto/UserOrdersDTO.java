package com.caching.dto;

import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserOrdersDTO {
    private String username;
    
    @com.fasterxml.jackson.annotation.JsonProperty("Orders")
    private List<OrderDTO> orders;
}
