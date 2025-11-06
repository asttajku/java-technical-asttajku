--liquibase formatted sql
--changeset adistajku:add_superadmin splitStatements:true endDelimiter:;
insert into app_user (id, username, email, password, role, phone_number, account_status, created_at)
values ('a92b080a-7b70-4fb7-a37a-ce464a1d9290',
        'superadmin',
        'superadmin@admin.com',
        '$2a$10$wG3roWvKpwbK.bEZWASqHeLWLto0xfppLb.wu/5FFybvJQmFayltu',
        'SUPER_ADMIN',
        '+385123456789',
        true,
        CURRENT_TIMESTAMP);
