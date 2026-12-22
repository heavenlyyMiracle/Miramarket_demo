-- PostgreSQL. Existing listing prices are whole amounts.
ALTER TABLE listings ALTER COLUMN price TYPE numeric(19, 2);
