package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ModelTargets {

	private final ModelRepository models;

	private final ModelWeightRepository weights;

	ModelTargets(ModelRepository models, ModelWeightRepository weights) {
		this.models = models;
		this.weights = weights;
	}

	/** Adds a target and shrinks the others in proportion, so the cash target stays the same. */
	@Transactional
	public void addTarget(String modelName, UUID instrumentId, BigDecimal targetWeight) {
		UUID modelId = models.findByName(modelName).orElseThrow().getId();
		List<ModelWeight> existing = weights.findByModelId(modelId);
		BigDecimal total = existing.stream().map(ModelWeight::getTargetWeight).reduce(BigDecimal.ZERO, BigDecimal::add);

		// No save() call: Hibernate writes changes to loaded entities when the transaction commits
		existing.forEach(weight -> weight.setTargetWeight(weight.getTargetWeight()
				.multiply(total.subtract(targetWeight))
				.divide(total, 6, RoundingMode.HALF_UP)));
		weights.save(new ModelWeight(modelId, instrumentId, targetWeight));
	}

}
