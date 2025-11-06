--liquibase formatted sql
--changeset adistajku:rename-column-app_user splitStatements:true endDelimiter:;
ALTER TABLE app_user
    RENAME COLUMN is_active TO account_status;

ALTER TABLE app_user
    ALTER COLUMN account_status TYPE BOOLEAN
        USING account_status::boolean;
