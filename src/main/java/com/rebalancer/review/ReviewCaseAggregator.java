package com.rebalancer.review;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Groups signals in memory between saves, so a thousand duplicates in one second become one database
 * write and one case.
 */
@Component
class ReviewCaseAggregator {

	private Map<Key, Group> groups = new LinkedHashMap<>();

	synchronized void add(ReviewSignal signal) {
		groups.merge(new Key(signal.type(), signal.subject()), new Group(signal, 1),
				(known, added) -> new Group(added.signal(), known.count() + 1));
	}

	/** Returns the groups collected so far and starts again from empty. */
	synchronized List<Group> drain() {
		List<Group> drained = new ArrayList<>(groups.values());
		groups = new LinkedHashMap<>();
		return drained;
	}

	/** Puts groups back after a failed save, so they are tried again. */
	synchronized void restore(List<Group> unsaved) {
		unsaved.forEach(group -> groups.merge(new Key(group.signal().type(), group.signal().subject()), group,
				(newer, older) -> new Group(newer.signal(), newer.count() + older.count())));
	}

	record Group(ReviewSignal signal, int count) {
	}

	private record Key(ReviewType type, String subject) {
	}

}
