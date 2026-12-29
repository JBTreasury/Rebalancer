package com.rebalancer.instrument;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface InstrumentPriceRepository extends JpaRepository<InstrumentPrice, UUID> {

}
