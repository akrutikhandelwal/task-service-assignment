create table tasks (
    id uuid primary key,
    title varchar(255) not null,
    description text,
    status varchar(32) not null,
    priority varchar(32) not null,
    created_at timestamp(6) with time zone not null,
    updated_at timestamp(6) with time zone not null,
    version bigint not null
);

create index idx_tasks_status on tasks (status);
create index idx_tasks_priority on tasks (priority);
create index idx_tasks_status_priority on tasks (status, priority);
