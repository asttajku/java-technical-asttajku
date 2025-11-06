--liquibase formatted sql
--changeset adistajku:create-multiple-tables splitStatements:true endDelimiter:;
CREATE TABLE IF NOT EXISTS app_user
(
    id           UUID PRIMARY KEY    NOT NULL,
    username     VARCHAR(255) UNIQUE NOT NULL,
    email        VARCHAR(255) UNIQUE NOT NULL,
    password     VARCHAR(255)        NOT NULL,
    role         VARCHAR(20)         NOT NULL,
    phone_number VARCHAR(50) UNIQUE  NOT NULL,
    is_active    VARCHAR(50)         NOT NULL,
    created_at   TIMESTAMP           NOT NULL
);


CREATE TABLE IF NOT EXISTS category
(
    id            UUID PRIMARY KEY NOT NULL,
    name          VARCHAR(255)     NOT NULL,
    status        VARCHAR(50)      NOT NULL,
    creation_date TIMESTAMP        NOT NULL
);


CREATE TABLE IF NOT EXISTS advertisement
(
    id          UUID PRIMARY KEY NOT NULL,
    status      VARCHAR(50)      NOT NULL,
    title       VARCHAR(255)     NOT NULL,
    description TEXT,
    category_id UUID             NOT NULL,
    condition   VARCHAR(50)      NOT NULL,
    price       DECIMAL(10, 2)   NOT NULL,
    images      VARCHAR(1000)    NOT NULL,
    user_id     UUID             NOT NULL,
    created_at  TIMESTAMP        NOT NULL,
    FOREIGN KEY (category_id) REFERENCES category (id),
    FOREIGN KEY (user_id) REFERENCES app_user (id)
);
