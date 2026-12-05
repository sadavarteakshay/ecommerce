package com.ecommerce.product.demo.inheritance.mappedsuperclass;

import com.ecommerce.product.entities.BaseEntity;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@MappedSuperclass
public abstract class MsUser extends BaseEntity {
    private String name;
}
