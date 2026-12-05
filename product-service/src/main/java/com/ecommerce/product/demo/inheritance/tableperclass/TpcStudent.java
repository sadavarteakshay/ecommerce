package com.ecommerce.product.demo.inheritance.tableperclass;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "tpc_student")
public class TpcStudent extends TpcUser {
    private String batch;
}
