-- Only partial effort belongs here. Completion stays explicit and can be reopened.
alter table roadmap_task add column practice_minutes integer default 0 not null;
alter table roadmap_task add constraint task_partial_effort
    check (practice_minutes >= 0 and practice_minutes < minutes);
