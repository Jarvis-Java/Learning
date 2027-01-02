create table merchant(id uuid primary key,owner_id uuid not null,business_name varchar(180) not null,phone varchar(30) not null,status varchar(30) not null default 'PENDING_REVIEW',created_at timestamptz not null default now()); create table merchant_store(id uuid primary key,merchant_id uuid not null references merchant(id),name varchar(180) not null,address varchar(500) not null,latitude double precision not null,longitude double precision not null,active boolean not null default true);
insert into merchant(id,owner_id,business_name,phone,status) values
('51000000-0000-0000-0000-000000000001','52000000-0000-0000-0000-000000000001','Aundh Fresh Mart','+910000000001','ACTIVE'),
('51000000-0000-0000-0000-000000000002','52000000-0000-0000-0000-000000000002','Baner Daily Needs','+910000000002','ACTIVE');
insert into merchant_store(id,merchant_id,name,address,latitude,longitude) values
('41000000-0000-0000-0000-000000000001','51000000-0000-0000-0000-000000000001','Aundh Fresh Mart','Aundh, Pune, Maharashtra',18.5590,73.8070),
('41000000-0000-0000-0000-000000000002','51000000-0000-0000-0000-000000000002','Baner Daily Needs','Baner, Pune, Maharashtra',18.5595,73.7868);
