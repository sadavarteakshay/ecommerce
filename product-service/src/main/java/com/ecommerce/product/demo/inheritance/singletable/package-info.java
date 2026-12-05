/**
 * Strategy 2: SINGLE_TABLE.
 * One table holds the whole hierarchy and a discriminator column says which class a row is.
 * Fastest to query, but child-only columns must be nullable.
 */
package com.ecommerce.product.demo.inheritance.singletable;
