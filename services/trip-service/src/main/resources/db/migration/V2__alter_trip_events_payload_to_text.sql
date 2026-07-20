ALTER TABLE trip_events ALTER COLUMN payload TYPE TEXT USING payload::text;
