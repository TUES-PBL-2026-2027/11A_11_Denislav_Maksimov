-- An appointment is for one service or for one package of services, never for both.
alter table appointment alter column service_id drop not null;
alter table appointment add column package_id bigint;
alter table appointment add constraint fk_appointment_package foreign key (package_id) references service_package (id);
alter table appointment add constraint ck_appointment_item check (
    (service_id is not null and package_id is null) or (service_id is null and package_id is not null)
);

-- When the patient was reminded, so that nobody gets the same reminder twice.
alter table appointment add column reminded_at timestamp;
