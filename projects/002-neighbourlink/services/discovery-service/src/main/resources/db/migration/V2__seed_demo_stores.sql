INSERT INTO store_locations(id,merchant_id,store_name,category,address,latitude,longitude,location,discoverable) VALUES
('41000000-0000-0000-0000-000000000001','51000000-0000-0000-0000-000000000001','Aundh Fresh Mart','Grocery','Aundh, Pune, Maharashtra',18.5590,73.8070,ST_SetSRID(ST_MakePoint(73.8070,18.5590),4326)::geography,true),
('41000000-0000-0000-0000-000000000002','51000000-0000-0000-0000-000000000002','Baner Daily Needs','Grocery','Baner, Pune, Maharashtra',18.5595,73.7868,ST_SetSRID(ST_MakePoint(73.7868,18.5595),4326)::geography,true),
('41000000-0000-0000-0000-000000000003','51000000-0000-0000-0000-000000000003','Pune Care Pharmacy','Pharmacy','Pashan, Pune, Maharashtra',18.5370,73.7900,ST_SetSRID(ST_MakePoint(73.7900,18.5370),4326)::geography,true);
