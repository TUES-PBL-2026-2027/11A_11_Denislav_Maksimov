-- Reference data that every clinic needs: diagnosis codes, services with prices,
-- laboratory tests, medicines and known drug interactions. All names are examples.

insert into icd10_code (code, name) values
    ('A09',   'Диария и гастроентерит с произход предполагаемо инфекциозен'),
    ('B34.9', 'Вирусна инфекция, неуточнена'),
    ('E11.9', 'Захарен диабет тип 2 без усложнения'),
    ('E78.5', 'Хиперлипидемия, неуточнена'),
    ('F41.9', 'Тревожно разстройство, неуточнено'),
    ('I10',   'Есенциална (първична) хипертония'),
    ('I20.9', 'Стенокардия, неуточнена'),
    ('J02.9', 'Остро възпаление на фаринкса, неуточнено'),
    ('J06.9', 'Остра инфекция на горните дихателни пътища, неуточнена'),
    ('J45.9', 'Астма, неуточнена'),
    ('K29.7', 'Гастрит, неуточнен'),
    ('M54.5', 'Болка в кръста'),
    ('N39.0', 'Инфекция на пикочните пътища с неуточнена локализация'),
    ('R51',   'Главоболие'),
    ('S93.4', 'Навяхване и разкъсване на глезенна става');

insert into service (code, name, duration_min, nhif_coverage_pct) values
    ('GP-CONS',  'Консултация с общопрактикуващ лекар', 20, 60),
    ('SPEC-CONS', 'Консултация със специалист',         30, 60),
    ('ECG',      'Електрокардиограма (ЕКГ)',            15, 60),
    ('BLOOD',    'Общ кръвен анализ',                   10, 60),
    ('VACC',     'Ваксинация',                          10, 60),
    ('PHYSIO',   'Физиотерапевтична процедура',         30, 0);

insert into service_price (service_id, price_cents, valid_from)
select id, 4000, date '2026-01-01' from service where code = 'GP-CONS'
union all select id, 6000, date '2026-01-01' from service where code = 'SPEC-CONS'
union all select id, 5000, date '2026-01-01' from service where code = 'ECG'
union all select id, 2500, date '2026-01-01' from service where code = 'BLOOD'
union all select id, 1500, date '2026-01-01' from service where code = 'VACC'
union all select id, 3000, date '2026-01-01' from service where code = 'PHYSIO';

insert into service_package (code, name) values ('PKG-CHECK', 'Профилактичен преглед');

insert into service_package_item (package_id, service_id)
select p.id, s.id from service_package p, service s
where p.code = 'PKG-CHECK' and s.code in ('GP-CONS', 'ECG', 'BLOOD');

insert into lab_test_type (code, name, unit, ref_min, ref_max) values
    ('GLU',  'Глюкоза',            'mmol/L', 3.900, 5.500),
    ('HGB',  'Хемоглобин',         'g/L',    120.000, 170.000),
    ('CHOL', 'Общ холестерол',     'mmol/L', null, 5.200),
    ('TSH',  'Тиреотропин (TSH)',  'mIU/L',  0.400, 4.000);

insert into medicine (name, active_substance) values
    ('Парацетамол',     'Paracetamol'),
    ('Ибупрофен',       'Ibuprofen'),
    ('Ацетилсалицилова киселина', 'Acetylsalicylic acid'),
    ('Варфарин',        'Warfarin'),
    ('Амоксицилин',     'Amoxicillin'),
    ('Метформин',       'Metformin');

insert into drug_interaction (medicine_a_id, medicine_b_id, warning)
select a.id, b.id, 'Повишен риск от кървене. Не се прилага без консултация с лекар.'
from medicine a, medicine b
where a.name = 'Варфарин' and b.name = 'Ацетилсалицилова киселина';

insert into drug_interaction (medicine_a_id, medicine_b_id, warning)
select a.id, b.id, 'Повишен риск от кървене. Не се прилага без консултация с лекар.'
from medicine a, medicine b
where a.name = 'Варфарин' and b.name = 'Ибупрофен';
