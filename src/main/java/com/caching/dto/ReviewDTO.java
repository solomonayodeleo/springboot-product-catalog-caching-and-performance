package com.caching.dto;

import lombok.*;
import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private String content;
    private Integer rating;
}
