--liquibase formatted sql
--changeset adistajku:category_column_type splitStatements:true endDelimiter:;
alter table category
    alter column is_active type boolean
        using is_active::boolean;