create table if not exists chat_memory (
    memory_id  varchar(100) primary key,
    messages   text         not null,
    updated_at timestamp    not null
);

create table if not exists orders (
    order_number varchar(20)  primary key,
    customer     varchar(100) not null,
    item         varchar(200) not null,
    status       varchar(30)  not null
);
