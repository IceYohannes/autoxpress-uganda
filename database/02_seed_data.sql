-- =====================================================================
--  AutoXpress Uganda -- DEMO DATA (made-up, for testing and the demo)
--  Run AFTER 01_schema.sql
-- =====================================================================
USE autoxpress_db;

-- Logins (password is stored as SHA-256 of 'username:password', never plain text)
--   admin / admin123     sales / sales123     store / store123     clinic / clinic123
INSERT INTO employee (full_name, phone, role, username, password_hash) VALUES
('Moses Kato',       '0772 100 001', 'ADMIN',  'admin',  SHA2('admin:admin123', 256)),
('Sarah Nakato',     '0752 100 002', 'SALES',  'sales',  SHA2('sales:sales123', 256)),
('Ivan Ssemwogerere','0701 100 003', 'STORE',  'store',  SHA2('store:store123', 256)),
('Peter Okello',     '0782 100 004', 'CLINIC', 'clinic', SHA2('clinic:clinic123', 256));

INSERT INTO country (country_code, country_name) VALUES
('IT','Italy'), ('DE','Germany'), ('JP','Japan'), ('KE','Kenya'), ('CN','China');

INSERT INTO supplier (supplier_name, country_code, phone, email, address) VALUES
('Pirelli Export Milano',      'IT', '+39 02 0000 111',  'export@example-it.com', 'Milan, Italy'),
('Autoteile Hamburg GmbH',     'DE', '+49 40 0000 222',  'sales@example-de.com',  'Hamburg, Germany'),
('Osaka Used Tyre Traders',    'JP', '+81 6 0000 333',   'info@example-jp.com',   'Osaka, Japan'),
('Mombasa Motor Spares Ltd',   'KE', '+254 41 000 444',  'orders@example-ke.com', 'Mombasa, Kenya'),
('Guangzhou Auto Parts Co.',   'CN', '+86 20 0000 555',  'trade@example-cn.com',  'Guangzhou, China');

INSERT INTO category (category_name, item_kind) VALUES
('Passenger car tires', 'TIRE'),
('SUV / 4x4 tires',      'TIRE'),
('Truck & bus tires',    'TIRE'),
('Brake parts',          'SPARE_PART'),
('Filters',              'SPARE_PART'),
('Suspension parts',     'SPARE_PART'),
('Engine parts',         'SPARE_PART');

INSERT INTO product (product_code, product_name, category_id, brand, item_condition, tire_size, part_number, vehicle_fit, reorder_level) VALUES
('TYR-0001','Cinturato P1 tire',         1,'Pirelli',    'NEW', '195/65R15', NULL,         'Toyota Premio, Allion',   8),
('TYR-0002','Ecopia EP150 tire (used)',  1,'Bridgestone','USED','185/70R14', NULL,         'Toyota Corolla, Probox',  10),
('TYR-0003','Dueler A/T tire (used)',    2,'Bridgestone','USED','265/65R17', NULL,         'Toyota Prado, Hilux',     6),
('TYR-0004','Scorpion ATR tire',         2,'Pirelli',    'NEW', '265/70R16', NULL,         'Toyota Land Cruiser',     4),
('TYR-0005','Truck drive tire',          3,'Linglong',   'NEW', '315/80R22.5',NULL,        'Isuzu FVZ, Fuso Fighter', 4),
('SPR-0001','Front brake pads (set)',    4,'Bosch',      'NEW', NULL, '0986AB1234',        'Toyota Premio, Allion',   5),
('SPR-0002','Oil filter',                5,'Mann',       'NEW', NULL, 'W712/75',           'VW Golf, Passat',         10),
('SPR-0003','Air filter',                5,'Toyota',     'NEW', NULL, '17801-21050',       'Toyota Corolla, Fielder', 10),
('SPR-0004','Shock absorber (front)',    6,'KYB',        'NEW', NULL, '334410',            'Toyota Noah, Voxy',       4),
('SPR-0005','Timing belt kit',           7,'Gates',      'NEW', NULL, 'K015603XS',         'Fiat Punto, Doblo',       4);

-- The '4quire' book: batches received
INSERT INTO import_batch (batch_no, supplier_id, date_received, invoice_ref, shipping_cost, received_by, notes) VALUES
('AX-2026-001', 1, '2026-11-02', 'PIR-INV-7781',  4500000, 3, 'Via Mombasa port'),
('AX-2026-002', 3, '2026-11-10', 'OSK-2211',      3800000, 3, 'Used tires, graded A'),
('AX-2026-003', 2, '2026-11-15', 'AH-55190',      2100000, 3, NULL),
('AX-2026-004', 5, '2026-11-20', 'GZ-000918',     2600000, 3, 'Truck tires + filters'),
('AX-2026-005', 4, '2026-11-28', 'MMS-3341',       600000, 3, 'By road via Malaba');

-- batch_item ids will be 1..12 in this order
INSERT INTO batch_item (batch_id, product_id, quantity_received, quantity_in_stock, unit_cost, resale_price) VALUES
(1, 1, 40, 0, 210000, 290000),   -- 1  Pirelli P1 new
(1, 4, 12, 0, 520000, 690000),   -- 2  Pirelli Scorpion
(2, 2, 60, 0,  75000, 130000),   -- 3  used Bridgestone 185/70R14
(2, 3, 20, 0, 160000, 250000),   -- 4  used Dueler 265/65R17
(3, 6, 25, 0,  95000, 150000),   -- 5  Bosch brake pads
(3, 7, 50, 0,  18000,  35000),   -- 6  Mann oil filter
(3, 9, 10, 0, 170000, 260000),   -- 7  KYB shock
(3,10,  4, 0, 310000, 450000),   -- 8  Gates timing kit
(4, 5, 16, 0, 780000, 980000),   -- 9  Linglong truck tire
(4, 8, 30, 0,  14000,  30000),   -- 10 Toyota air filter
(5, 6, 10, 0,  85000, 140000),   -- 11 brake pads (Kenya batch, cheaper)
(5, 2, 20, 0,  80000, 130000);   -- 12 used Bridgestone (Kenya batch)
-- (quantity_in_stock is set automatically by trigger trg_batch_item_before_insert)

INSERT INTO customer (customer_type, customer_name, contact_person, phone, email, address, tin, credit_limit, date_registered) VALUES
('INDIVIDUAL',  'Walk-in Customer',            NULL,              NULL,           NULL, 'Kisenyi', NULL,        0,         '2026-11-01'),
('INDIVIDUAL',  'John Mugisha',                NULL,              '0772 555 101', NULL, 'Ntinda',  NULL,        0,         '2026-11-03'),
('INDIVIDUAL',  'Grace Achieng',               NULL,              '0751 555 102', NULL, 'Mengo',   NULL,        500000,    '2026-11-05'),
('ORGANIZATION','Kampala Boda Fleet Ltd',      'Robert Lubega',   '0414 555 103', 'fleet@example.ug', 'Industrial Area', '1000123456', 10000000, '2026-11-06'),
('ORGANIZATION','Nile Safari Tours',           'Agnes Atim',      '0414 555 104', 'ops@example.ug',   'Kololo',          '1000654321',  6000000, '2026-11-08'),
('ORGANIZATION','Mbale Transporters Co-op',    'Hassan Wamala',   '0454 555 105', NULL,               'Mbale',           '1000777888',  8000000, '2026-11-12');

INSERT INTO clinic_service (service_name, standard_charge) VALUES
('Puncture repair (tubeless)', 10000),
('Puncture repair (tube)',     7000),
('Wheel balancing',            15000),
('Wheel alignment',            40000),
('Tire fitting / changing',    10000),
('Valve replacement',           5000),
('Tire rotation',              20000),
('Sidewall patch / vulcanise', 35000);

-- The sales book
INSERT INTO sale (customer_id, employee_id, sale_date, payment_terms, due_date, notes) VALUES
(2, 2, '2026-11-25 10:15:00', 'CASH',   NULL,         NULL),                       -- sale 1
(4, 2, '2026-11-26 11:40:00', 'CREDIT', '2026-12-26', 'Monthly fleet account'),    -- sale 2
(5, 2, '2026-11-29 09:05:00', 'CREDIT', '2026-12-05', 'Safari vans'),              -- sale 3 (overdue)
(1, 2, '2026-12-01 15:30:00', 'CASH',   NULL,         NULL),                       -- sale 4
(6, 2, '2026-12-02 12:00:00', 'CREDIT', '2027-01-02', 'Truck tires');              -- sale 5

INSERT INTO sale_item (sale_id, batch_item_id, quantity, unit_price) VALUES
(1, 1, 4, 290000),               -- 4 Pirelli P1
(1, 6, 1,  35000),               -- oil filter
(2, 3, 10, 125000),              -- 10 used Bridgestone (discounted)
(2, 5,  4, 150000),              -- 4 brake pad sets
(3, 4,  8, 245000),              -- 8 used Dueler
(4, 10, 2,  30000),              -- 2 air filters
(5, 9,  6, 970000);              -- 6 truck tires

INSERT INTO payment (sale_id, job_id, amount, payment_date, method, reference, received_by) VALUES
(1, NULL, 1195000, '2026-11-25 10:15:00', 'CASH',         NULL,          2),
(2, NULL, 1000000, '2026-12-01 09:00:00', 'BANK',         'STB-882100',  2),
(3, NULL,  500000, '2026-11-29 09:05:00', 'MOBILE_MONEY', 'MTN-77612',   2),
(4, NULL,   60000, '2026-12-01 15:30:00', 'CASH',         NULL,          2),
(5, NULL, 2000000, '2026-12-03 14:00:00', 'CHEQUE',       'CHQ-001234',  2);

-- The tire clinic book
INSERT INTO clinic_job (customer_id, vehicle_reg, vehicle_make, tire_details, problem, date_in, date_out, status, technician_id, payment_terms) VALUES
(2, 'UBA 123X', 'Toyota Premio', '195/65R15 front left', 'Nail puncture',          '2026-11-27 08:30:00', '2026-11-27 09:10:00', 'COLLECTED',   4, 'CASH'),
(4, 'UFZ 456K', 'Bajaj Boxer',   'Rear tube tire',       'Puncture x2 + valve',    '2026-12-02 10:00:00', '2026-12-02 10:45:00', 'COLLECTED',   4, 'CREDIT'),
(5, 'UBK 789L', 'Toyota Hiace',  'All four wheels',      'Vibration at speed',     '2026-12-04 14:00:00', NULL,                  'IN_PROGRESS', 4, 'CASH');

INSERT INTO clinic_job_service (job_id, service_id, quantity, charge) VALUES
(1, 1, 1, 10000),
(1, 3, 1, 15000),
(2, 2, 2,  7000),
(2, 6, 1,  5000),
(3, 3, 4, 15000),
(3, 4, 1, 40000);

INSERT INTO payment (sale_id, job_id, amount, payment_date, method, reference, received_by) VALUES
(NULL, 1, 25000, '2026-11-27 09:10:00', 'CASH', NULL, 4);
