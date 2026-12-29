package com.rebalancer.portfolio;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface ModelWeightRepository extends JpaRepository<ModelWeight, ModelWeight.Key> {

	List<ModelWeight> findByModelId(UUID modelId);

	List<ModelWeight> findByModelIdIn(Collection<UUID> modelIds);

}
