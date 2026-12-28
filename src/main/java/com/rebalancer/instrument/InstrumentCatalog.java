package com.rebalancer.instrument;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The way other modules read instruments, so they never query this module's tables (ADR-001). */
@Service
public class InstrumentCatalog {

	private final InstrumentRepository instruments;

	InstrumentCatalog(InstrumentRepository instruments) {
		this.instruments = instruments;
	}

	@Transactional(readOnly = true)
	public Map<UUID, PricedInstrument> findPriced(Collection<UUID> ids) {
		return instruments.findPriced(ids).stream()
				.collect(Collectors.toMap(PricedInstrument::id, Function.identity()));
	}

	@Transactional(readOnly = true)
	public List<PricedInstrument> findAllPriced() {
		return instruments.findAllPriced();
	}

}
