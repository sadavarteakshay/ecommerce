/**
 * Strategy 1: @MappedSuperclass.
 * The parent is not an entity and has no table; its fields are copied into each child's own table.
 * Good for sharing columns, but you cannot query "all users" polymorphically.
 */
package com.ecommerce.product.demo.inheritance.mappedsuperclass;
