package com.ecommerce.product.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.product.exceptions.InvalidQueryException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PageRequestsTest {

    @Test
    void defaultsToAscendingWhenDirectionMissing() {
        Pageable pageable = PageRequests.of(1, 10, "title");

        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getSort().getOrderFor("title").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void noSortMeansUnsorted() {
        assertThat(PageRequests.of(0, 20, null).getSort().isUnsorted()).isTrue();
        assertThat(PageRequests.of(0, 20, "  ").getSort().isUnsorted()).isTrue();
    }

    @Test
    void descIsRespected() {
        assertThat(PageRequests.of(0, 5, "price,desc").getSort().getOrderFor("price").isDescending()).isTrue();
    }

    @Test
    void rejectsBadInput() {
        assertThatThrownBy(() -> PageRequests.of(-1, 10, null)).isInstanceOf(InvalidQueryException.class);
        assertThatThrownBy(() -> PageRequests.of(0, 0, null)).isInstanceOf(InvalidQueryException.class);
        assertThatThrownBy(() -> PageRequests.of(0, 101, null)).isInstanceOf(InvalidQueryException.class);
        assertThatThrownBy(() -> PageRequests.of(0, 10, "deleted")).isInstanceOf(InvalidQueryException.class);
        assertThatThrownBy(() -> PageRequests.of(0, 10, "price,sideways")).isInstanceOf(InvalidQueryException.class);
    }
}
