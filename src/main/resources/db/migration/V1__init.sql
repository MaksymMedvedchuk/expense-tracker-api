-- Initial schema: users, categories, expenses.
-- Rules that hold regardless of time are mirrored here as constraints, so data stays valid
-- even when it is written around the domain or by concurrent requests.

create table users (
    id       uuid         primary key,
    username varchar(50)  not null,
    email    varchar(255) not null
);

create unique index ux_users_username on users (lower(username));
create unique index ux_users_email on users (lower(email));

create table categories (
    id   uuid        primary key,
    name varchar(50) not null,
    type varchar(20) not null,
    constraint ck_categories_name_not_blank check (btrim(name) <> ''),
    constraint ck_categories_type check (type in ('FIXED', 'VARIABLE'))
);

-- Names are stored as entered and are unique ignoring case, like CategoryRepository.existsByNameIgnoreCase.
create unique index ux_categories_name on categories (lower(name));

create table expenses (
    id           uuid          primary key,
    amount       numeric(19,2) not null,
    currency     char(3)       not null,
    expense_date date          not null,
    description  varchar(200),
    category_id  uuid          not null,
    constraint ck_expenses_amount_positive check (amount > 0),
    constraint fk_expenses_category foreign key (category_id) references categories (id) on delete restrict
);

-- PostgreSQL does not index foreign keys automatically.
create index ix_expenses_expense_date on expenses (expense_date);
create index ix_expenses_category_id on expenses (category_id);
