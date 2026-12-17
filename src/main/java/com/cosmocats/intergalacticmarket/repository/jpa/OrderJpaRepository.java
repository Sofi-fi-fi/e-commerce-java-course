package com.cosmocats.intergalacticmarket.repository.jpa;

import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.repository.entity.OrderEntity;
import com.cosmocats.intergalacticmarket.repository.projection.PopularProductProjection;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, Long> {

    @Query("""
            select p.reference as productId, p.name as productName, sum(i.quantity) as totalQuantity
            from OrderEntity o
            join o.items i
            join i.product p
            where o.status <> :excludedStatus
            group by p.reference, p.name
            order by sum(i.quantity) desc, p.name, p.reference
            """)
    List<PopularProductProjection> findPopularProducts(@Param("excludedStatus") OrderStatus excludedStatus, Limit limit);
}
