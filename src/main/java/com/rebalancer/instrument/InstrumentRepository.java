package com.rebalancer.instrument;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface InstrumentRepository extends JpaRepository<Instrument, UUID> {

	// One joined query, so loading many instruments never runs a price query for each
	@Query("""
			select new com.rebalancer.instrument.PricedInstrument(
				i.id, i.ticker, i.name, i.issuerId, i.sector, i.lotSize, i.issuerLimitExempt, p.price,
				i.volatility, i.expectedGrowth)
			from Instrument i join InstrumentPrice p on p.instrumentId = i.id
			where i.id in :ids
			""")
	List<PricedInstrument> findPriced(Collection<UUID> ids);

	@Query("""
			select new com.rebalancer.instrument.PricedInstrument(
				i.id, i.ticker, i.name, i.issuerId, i.sector, i.lotSize, i.issuerLimitExempt, p.price,
				i.volatility, i.expectedGrowth)
			from Instrument i join InstrumentPrice p on p.instrumentId = i.id
			order by i.ticker
			""")
	List<PricedInstrument> findAllPriced();

	boolean existsByTicker(String ticker);

	@Query("""
			select new com.rebalancer.instrument.PricedInstrument(
				i.id, i.ticker, i.name, i.issuerId, i.sector, i.lotSize, i.issuerLimitExempt, p.price,
				i.volatility, i.expectedGrowth)
			from Instrument i join InstrumentPrice p on p.instrumentId = i.id
			where i.ticker = :ticker
			""")
	Optional<PricedInstrument> findPricedByTicker(String ticker);

}
