package org.gobziii.catalogservice.infrastructure.persistence.repository

import jakarta.persistence.criteria.Predicate
import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.domain.model.CardStatus
import org.gobziii.catalogservice.infrastructure.persistence.entity.CardEntity
import org.springframework.data.jpa.domain.Specification

object CardSpecifications {
    fun byFilters(rarity: CardRarity?, status: CardStatus?, query: String?): Specification<CardEntity> {
        return Specification { root, _, cb ->
            val predicates = mutableListOf<Predicate>()

            rarity?.let { predicates += cb.equal(root.get<CardRarity>("rarity"), it) }
            status?.let { predicates += cb.equal(root.get<CardStatus>("status"), it) }
            if (!query.isNullOrBlank()) {
                val normalized = "%${query.trim().lowercase()}%"
                predicates += cb.or(
                    cb.like(cb.lower(root.get("name")), normalized),
                    cb.like(cb.lower(root.get("code")), normalized),
                    cb.like(cb.lower(root.get("description")), normalized)
                )
            }

            cb.and(*predicates.toTypedArray())
        }
    }
}

