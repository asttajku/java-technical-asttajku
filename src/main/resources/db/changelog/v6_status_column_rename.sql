--liquibase formatted sql
--changeset adistajku:status_column_rename splitStatements:true endDelimiter:;
alter table advertisement
    rename column status to is_active;

alter table advertisement
    alter column title type varchar(120);

alter table advertisement
    drop column images,
    add column updated_at    TIMESTAMP,
    add column contact_email VARCHAR(255),
    add column contact_phone VARCHAR(50),
    add column expires_at    TIMESTAMP;

create table advertisement_image
(
    advertisement_id UUID         NOT NULL,
    s3_key           VARCHAR(255) NOT NULL,
    content_type     VARCHAR(50)  NOT NULL,
    position         INTEGER      NOT NULL,
    size_bytes       BIGINT       NOT NULL,
    PRIMARY KEY (advertisement_id, position),
    FOREIGN KEY (advertisement_id) REFERENCES advertisement (id)
);
