--liquibase formatted sql
--changeset adistajku:rename_creationdate splitStatements:true endDelimiter:;
alter table category
    rename column creation_date to created_at;
