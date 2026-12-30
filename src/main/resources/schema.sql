CREATE TABLE IF NOT EXISTS pictures (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    animal       VARCHAR(10)              NOT NULL,
    content_type VARCHAR(50)              NOT NULL,
    source_url   VARCHAR(500)             NOT NULL,
    image_data   BLOB                     NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS pictures_by_animal ON pictures (animal, id);
