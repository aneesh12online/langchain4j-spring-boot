create table if not exists chat_memory (
    memory_id  varchar(100) primary key,
    messages   text         not null,
    updated_at timestamp    not null
);
