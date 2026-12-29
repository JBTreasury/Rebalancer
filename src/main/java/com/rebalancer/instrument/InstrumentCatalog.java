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

	private final InstrumentPriceRepository prices;

	InstrumentCatalog(InstrumentRepository instruments, InstrumentPriceRepository prices) {
		this.instruments = instruments;
		this.prices = prices;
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

	@Transactional(readOnly = true)
	public PricedInstrument findByTicker(String ticker) {
		return instruments.findPricedByTicker(ticker)
				.orElseThrow(() -> new IllegalArgumentException("Unknown ticker " + ticker));
	}

	@Transactional(readOnly = true)
	public boolean exists(String ticker) {
		return instruments.existsByTicker(ticker);
	}

	@Transactional
	public UUID add(NewInstrument source) {
		// Flushed so the price row, which refers to the instrument, is inserted after it
		Instrument instrument = instruments.saveAndFlush(new Instrument(source));
		prices.saveAndFlush(new InstrumentPrice(instrument.getId(), source.price()));
		return instrument.getId();
	}

}
