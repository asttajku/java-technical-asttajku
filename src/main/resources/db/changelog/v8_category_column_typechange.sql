--liquibase formatted sql
--changeset adistajku:category_column_typechange splitStatements:true endDelimiter:;
ALTER TABLE category
    ALTER COLUMN is_active TYPE VARCHAR(50)
        USING is_active::VARCHAR;
