-- Add audit trail columns for regulatory compliance
-- Tracks who created and last modified each task

alter table tasks
    add column created_by varchar(255) not null default 'system',
    add column last_modified_by varchar(255) not null default 'system';

-- Remove defaults after adding columns (for future inserts, application will provide values)
alter table tasks
    alter column created_by drop default,
    alter column last_modified_by drop default;

-- Add index for audit queries
create index idx_tasks_created_by on tasks (created_by);
create index idx_tasks_last_modified_by on tasks (last_modified_by);
