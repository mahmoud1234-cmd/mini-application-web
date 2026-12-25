CREATE TABLE IF NOT EXISTS entrepreneur (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(40)    NOT NULL,
    ca_debut       NUMERIC(14, 2) CHECK (ca_debut >= 0),
    ca_mi_parcours NUMERIC(14, 2) CHECK (ca_mi_parcours >= 0),
    ca_fin         NUMERIC(14, 2) CHECK (ca_fin >= 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS entrepreneur_name_unique ON entrepreneur (LOWER(name));

INSERT INTO entrepreneur (name, ca_debut, ca_mi_parcours, ca_fin)
SELECT * FROM (VALUES
    ('E1', 1200, 1800, 2600),
    ('E2',  800,  800, NULL),
    ('E3',    0,  500, 1500),
    ('E4', 3000, NULL, 3600),
    ('E5',  500,  450,  400),
    ('E6', 1000, 1500, 15000)
) AS data (name, ca_debut, ca_mi_parcours, ca_fin)
WHERE NOT EXISTS (SELECT 1 FROM entrepreneur);
