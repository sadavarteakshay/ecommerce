package com.ecommerce.product.search;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.InnerField;
import org.springframework.data.elasticsearch.annotations.MultiField;

/** What is stored in Elasticsearch for one product. MySQL stays the source of truth. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "products", createIndex = false)
public class ProductDocument {

    @Id
    private String id;

    /** Same value as id; a regular keyword field, so results can be sorted by it. */
    @Field(type = FieldType.Keyword)
    private String productId;

    /** Analysed text for searching, plus a "title.keyword" sub-field because text fields cannot be sorted. */
    @MultiField(mainField = @Field(type = FieldType.Text, analyzer = "standard"),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword))
    private String title;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String description;

    /** Keyword with a lowercase normalizer would be nicer; plain keyword plus a case-insensitive term query is enough here. */
    @Field(type = FieldType.Keyword)
    private String category;

    @Field(type = FieldType.Double)
    private double price;

    @Field(type = FieldType.Keyword, index = false)
    private String image;
}
