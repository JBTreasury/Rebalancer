package com.rebalancer.orders;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface OrderRepository extends JpaRepository<Order, UUID> {

	@Query(value = """
			select * from (
				select o.*, row_number() over (partition by portfolio_id order by created_at desc, ticker) as age
				from orders o where portfolio_id in (:portfolioIds)) ranked
			where age <= :limit order by created_at desc, ticker
			""", nativeQuery = true)
	List<Order> findRecent(Collection<UUID> portfolioIds, int limit);

	int countByPortfolioId(UUID portfolioId);

}
