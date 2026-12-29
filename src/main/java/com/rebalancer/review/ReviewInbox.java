package com.rebalancer.review;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import com.rebalancer.review.ReviewCaseAggregator.Group;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Collects things a person should look at. Signals wait in memory for up to a second, outside the
 * transaction that sent them, so a refused request is still reported after its own changes roll back.
 */
@Service
public class ReviewInbox {

	private static final int LATEST = 100;

	private final ReviewCaseAggregator aggregator;

	private final JdbcTemplate jdbc;

	private final TransactionTemplate transaction;

	ReviewInbox(ReviewCaseAggregator aggregator, JdbcTemplate jdbc, TransactionTemplate transaction) {
		this.aggregator = aggregator;
		this.jdbc = jdbc;
		this.transaction = transaction;
	}

	@EventListener
	void onSignal(ReviewSignal signal) {
		aggregator.add(signal);
	}

	@Scheduled(fixedDelay = 1000)
	void save() {
		List<Group> groups = aggregator.drain();
		if (groups.isEmpty()) {
			return;
		}
		try {
			transaction.executeWithoutResult(status -> groups.forEach(this::save));
		}
		catch (RuntimeException exception) {
			aggregator.restore(groups);
			throw exception;
		}
	}

	private void save(Group group) {
		ReviewSignal signal = group.signal();
		jdbc.update("""
				insert into review_case (id, type, subject, detail, status, signals) values (?, ?, ?, ?, 'OPEN', ?)
				on conflict (type, subject) where status <> 'RESOLVED' do update
				set signals = review_case.signals + excluded.signals, detail = excluded.detail, last_seen = now()
				""", UUID.randomUUID(), signal.type().name(), signal.subject(), signal.detail(), group.count());
	}

	/** Unresolved cases first, then the most recent. */
	public List<ReviewCase> latest() {
		return jdbc.query("select * from review_case order by (status = 'RESOLVED'), last_seen desc limit ?",
				ReviewInbox::toCase, LATEST);
	}

	public ReviewCase find(UUID id) {
		return jdbc.query("select * from review_case where id = ?", ReviewInbox::toCase, id).stream().findFirst()
				.orElseThrow(() -> ReviewCaseException.notFound(id));
	}

	public ReviewCase acknowledge(UUID id) {
		return move(id, ReviewStatus.ACKNOWLEDGED, "OPEN");
	}

	public ReviewCase resolve(UUID id) {
		return move(id, ReviewStatus.RESOLVED, "OPEN", "ACKNOWLEDGED");
	}

	// The status check is part of the update, so two people cannot both handle the same case
	private ReviewCase move(UUID id, ReviewStatus to, String... from) {
		int updated = jdbc.update("update review_case set status = ? where id = ? and status = any (?)", to.name(), id,
				from);
		ReviewCase found = find(id);
		if (updated == 0) {
			throw ReviewCaseException.wrongStatus(id, to);
		}
		return found;
	}

	private static ReviewCase toCase(ResultSet row, int number) throws SQLException {
		return new ReviewCase(row.getObject("id", UUID.class), ReviewType.valueOf(row.getString("type")),
				row.getString("subject"), row.getString("detail"), ReviewStatus.valueOf(row.getString("status")),
				row.getInt("signals"), row.getTimestamp("first_seen").toInstant(),
				row.getTimestamp("last_seen").toInstant());
	}

}
