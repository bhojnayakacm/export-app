package com.exportapp.api.catalog;

/**
 * Surface finish of a slab/tile variant. Mirrors the CHECK constraint on
 * product_variants.finish — keep the two lists in sync via a migration.
 */
public enum Finish {
	POLISHED,
	MATT,
	HONED,
	LEATHERED,
	FLAMED,
	BRUSHED
}
