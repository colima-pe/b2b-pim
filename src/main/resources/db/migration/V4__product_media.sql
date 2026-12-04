-- File data lives here; the file itself lives in object storage
CREATE TABLE media_asset (
    id            UUID         PRIMARY KEY,
    bucket        VARCHAR(63)  NOT NULL,
    object_key    VARCHAR(300) NOT NULL,
    content_type  VARCHAR(100) NOT NULL,
    size_bytes    BIGINT       NOT NULL CHECK (size_bytes > 0),
    checksum      CHAR(64)     NOT NULL,                       -- SHA-256 in hex
    original_name VARCHAR(255),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (bucket, object_key)
);

ALTER TABLE product ADD COLUMN image_id UUID REFERENCES media_asset (id);
ALTER TABLE product DROP COLUMN image_url;
