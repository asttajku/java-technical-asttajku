--liquibase formatted sql
--changeset adistajku:advertisement_newcolumn splitStatements:true endDelimiter:;
alter table advertisement
    add column notification_sent boolean default false;