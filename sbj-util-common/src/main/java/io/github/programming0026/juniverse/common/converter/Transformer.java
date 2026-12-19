package io.github.programming0026.juniverse.common.converter;

import java.util.Collections;
import java.util.List;

/**
 * The Interface Transformer.
 *
 * @param <D> the generic type
 * @param <E> the element type
 * @author Java Universe
 */
public interface Transformer <D, E>{
	/**
	 * Transform.
	 *
	 * @param entity the entity
	 * @return the d
	 */
	D transform(E entity);

	/**
	 * Transform.
	 *
	 * @param entity the entity
	 * @return the list
	 */
	default List<D> transform(List<E> entity) {
		if (entity == null) {
			return Collections.emptyList();
		}
		return entity.stream().map(this::transform).toList();
	}
}
