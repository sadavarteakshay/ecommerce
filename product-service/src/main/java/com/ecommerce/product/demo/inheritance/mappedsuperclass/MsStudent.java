package com.ecommerce.product.demo.inheritance.mappedsuperclass;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ms_student")
public class MsStudent extends MsUser {
    private String batch;
}
