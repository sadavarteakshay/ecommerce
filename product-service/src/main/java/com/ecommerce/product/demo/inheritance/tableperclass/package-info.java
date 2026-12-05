/**
 * Strategy 4: TABLE_PER_CLASS.
 * Every concrete class gets a table with all inherited columns repeated; polymorphic queries use UNION.
 * Needs a generator that works without IDENTITY, which is why the entities use UUIDs.
 */
package com.ecommerce.product.demo.inheritance.tableperclass;
