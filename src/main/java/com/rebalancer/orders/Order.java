package com.rebalancer.orders;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import com.rebalancer.common.Side;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "orders") // "order" is a reserved word in SQL
class Order {

	@Id
	private UUID id;

	private String clientOrderId;

	private UUID portfolioId;

	private UUID instrumentId;

	private String ticker;

	@Enumerated(EnumType.STRING)
	private Side side;

	@Column(precision = 19, scale = 4)
	private BigDecimal quantity;

	@Column(precision = 19, scale = 4)
	private BigDecimal filledQuantity;

	@Enumerated(EnumType.STRING)
	private OrderStatus status;

	private Instant createdAt;

	@Version
	private Long version;

	protected Order() {
	}

	Order(NewOrder source) {
		this.id = UUID.randomUUID();
		this.clientOrderId = source.clientOrderId();
		this.portfolioId = source.portfolioId();
		this.instrumentId = source.instrumentId();
		this.ticker = source.ticker();
		this.side = source.side();
		this.quantity = source.quantity();
		this.filledQuantity = BigDecimal.ZERO;
		this.status = OrderStatus.NEW;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
	}

	void addFill(BigDecimal fillQuantity) {
		filledQuantity = filledQuantity.add(fillQuantity);
		status = filledQuantity.compareTo(quantity) >= 0 ? OrderStatus.FILLED : OrderStatus.PARTIALLY_FILLED;
	}

	UUID getId() {
		return id;
	}

	UUID getPortfolioId() {
		return portfolioId;
	}

	UUID getInstrumentId() {
		return instrumentId;
	}

	String getTicker() {
		return ticker;
	}

	Side getSide() {
		return side;
	}

	BigDecimal getQuantity() {
		return quantity;
	}

	OrderStatus getStatus() {
		return status;
	}

	Instant getCreatedAt() {
		return createdAt;
	}

	OrderView toView() {
		return new OrderView(id, portfolioId, ticker, side, quantity, filledQuantity, status, createdAt);
	}

}
