--liquibase formatted sql
--changeset adistajku:name_column_unique splitStatements:true endDelimiter:;
alter table category
    add constraint uq_category_name unique (name);

alter table category
    rename column status to is_active;
