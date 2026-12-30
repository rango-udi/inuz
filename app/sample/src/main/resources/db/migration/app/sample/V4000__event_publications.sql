-- Spring Modulith 2.2 UPDATE completion mode; migration owns the table, not Hibernate.
CREATE TABLE event_publication (
    id uuid PRIMARY KEY, publication_date timestamptz NOT NULL, listener_id varchar(255) NOT NULL,
    serialized_event text NOT NULL, event_type varchar(255) NOT NULL, completion_date timestamptz,
    last_resubmission_date timestamptz, completion_attempts integer NOT NULL DEFAULT 0, status varchar(255)
);
CREATE INDEX event_publication_incomplete_idx ON event_publication(publication_date) WHERE completion_date IS NULL;
GRANT SELECT, INSERT, UPDATE, DELETE ON event_publication TO "${appRole}";
