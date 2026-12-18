ALTER TABLE component_labels DROP CONSTRAINT component_labels_label_code_fkey;

ALTER TABLE labels RENAME COLUMN code TO value;

ALTER TABLE labels ADD COLUMN id UUID DEFAULT gen_random_uuid() NOT NULL;

ALTER TABLE labels DROP CONSTRAINT labels_pkey;
ALTER TABLE labels ADD CONSTRAINT labels_pkey PRIMARY KEY (id);
ALTER TABLE labels ADD CONSTRAINT labels_value_key UNIQUE (value);

ALTER TABLE labels DROP COLUMN name;

ALTER TABLE component_labels ADD COLUMN label_id UUID;
UPDATE component_labels cl SET label_id = l.id FROM labels l WHERE cl.label_code = l.value;
ALTER TABLE component_labels ALTER COLUMN label_id SET NOT NULL;

ALTER TABLE component_labels DROP CONSTRAINT component_labels_pkey;
ALTER TABLE component_labels ADD CONSTRAINT component_labels_pkey PRIMARY KEY (component_id, label_id);
ALTER TABLE component_labels DROP COLUMN label_code;

ALTER TABLE component_labels ADD CONSTRAINT component_labels_label_id_fkey FOREIGN KEY (label_id) REFERENCES labels(id);

-- DROP INDEX idx_component_labels_label;
CREATE INDEX idx_component_labels_label ON component_labels(label_id);
